package dev.debarker;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = DeBarker.MOD_ID)
public class MachineGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper ->
                helper.register(Identifier.fromNamespaceAndPath(DeBarker.MOD_ID, "machine"),
                        (Consumer<GameTestHelper>) MachineGameTest::testMachine));
    }

    private static void testMachine(GameTestHelper test) {
        BlockPos pos = BlockPos.ZERO;
        test.setBlock(pos, DeBarker.DEBARKER.get());
        DebarkerBlockEntity machine = test.getBlockEntity(pos, DebarkerBlockEntity.class);
        test.assertTrue(machine.canPlaceItem(0, new ItemStack(Items.OAK_LOG)), "Oak logs should be accepted");
        test.assertTrue(!machine.canPlaceItem(0, new ItemStack(Items.STONE)), "Stone should be rejected");
        test.assertTrue(!machine.canPlaceItem(1, new ItemStack(Items.OAK_LOG)), "Output should reject insertion");
        test.assertTrue(test.getLevel().getCapability(Capabilities.Item.BLOCK, test.absolutePos(pos), Direction.UP) != null,
                "Input capability is missing");
        test.assertTrue(test.getLevel().getCapability(Capabilities.Item.BLOCK, test.absolutePos(pos), Direction.DOWN) != null,
                "Output capability is missing");
        test.assertTrue(machine.getSlotsForFace(Direction.UP)[0] == 0 && machine.getSlotsForFace(Direction.DOWN)[0] == 1,
                "Sided slots are incorrect");

        Player player = test.makeMockPlayer(GameType.CREATIVE);
        DebarkerMenu serverMenu = (DebarkerMenu) machine.createMenu(1, player.getInventory());
        DebarkerMenu clientMenu = new DebarkerMenu(1, player.getInventory());
        for (DebarkerMenu menu : new DebarkerMenu[] {serverMenu, clientMenu}) {
            test.assertTrue(menu.getSlot(0).x == 22 && menu.getSlot(0).y == 42
                            && menu.getSlot(1).x == 138 && menu.getSlot(1).y == 42,
                    "Machine slots must align with the artwork");
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    var slot = menu.getSlot(2 + row * 9 + col);
                    test.assertTrue(slot.x == 8 + col * 18 && slot.y == 122 + row * 18,
                            "Inventory slots must align with the panel");
                }
            }
            for (int col = 0; col < 9; col++) {
                var slot = menu.getSlot(29 + col);
                test.assertTrue(slot.x == 8 + col * 18 && slot.y == 180,
                        "Hotbar slots must align with the panel");
            }
        }
        serverMenu.addSlotListener(new ContainerListener() {
            @Override
            public void slotChanged(AbstractContainerMenu menu, int index, ItemStack stack) {
            }

            @Override
            public void dataChanged(AbstractContainerMenu menu, int index, int value) {
                clientMenu.setData(index, value);
            }
        });
        test.assertTrue(clientMenu.getProgress() == 0.0F, "Progress should start empty");
        test.assertTrue(!clientMenu.isProcessing(), "The saw must be idle without input");
        assertVisibleInput(test, machine, ItemStack.EMPTY);
        machine.setItem(0, new ItemStack(Items.OAK_LOG, 2));
        assertVisibleInput(test, machine, new ItemStack(Items.OAK_LOG));
        for (int i = 0; i < 19; i++) machine.tick();
        serverMenu.broadcastChanges();
        test.assertTrue(clientMenu.getProgress() > 0.0F && clientMenu.getProgress() < 1.0F,
                "The menu should receive in-progress updates from the server");
        test.assertTrue(clientMenu.isProcessing(), "The saw must run while processing");
        test.assertTrue(machine.getItem(1).isEmpty(), "Processing finished too early");
        machine.tick();
        serverMenu.broadcastChanges();
        test.assertTrue(clientMenu.getProgress() == 0.0F, "Progress should reset after completing an item");
        test.assertTrue(clientMenu.isProcessing(), "The saw must keep running between items");
        test.assertTrue(machine.getItem(0).getCount() == 1 && machine.getItem(1).is(Items.STRIPPED_OAK_LOG),
                "Expected one stripped oak log");

        machine.setItem(1, new ItemStack(Items.STRIPPED_OAK_LOG, 64));
        for (int i = 0; i < 20; i++) machine.tick();
        serverMenu.broadcastChanges();
        test.assertTrue(!clientMenu.isProcessing(), "The saw must stop when the output is full");
        test.assertTrue(machine.getItem(0).getCount() == 1 && machine.getItem(1).getCount() == 64,
                "A full output must not consume input");
        assertVisibleInput(test, machine, new ItemStack(Items.OAK_LOG));
        machine.setItem(1, ItemStack.EMPTY);
        for (int i = 0; i < 10; i++) machine.tick();
        serverMenu.broadcastChanges();
        test.assertTrue(clientMenu.getProgress() > 0.0F, "Progress should be visible while processing");
        test.assertTrue(clientMenu.isProcessing(), "The saw must restart when output space is available");
        machine.setItem(1, new ItemStack(Items.STRIPPED_OAK_LOG, 64));
        machine.tick();
        serverMenu.broadcastChanges();
        test.assertTrue(clientMenu.getProgress() == 0.0F, "Blocked output should reset the displayed progress");
        test.assertTrue(!clientMenu.isProcessing(), "The saw must stop when processing is blocked");
        machine.setItem(1, new ItemStack(Items.STRIPPED_BIRCH_LOG));
        for (int i = 0; i < 20; i++) machine.tick();
        test.assertTrue(machine.getItem(0).getCount() == 1 && machine.getItem(1).is(Items.STRIPPED_BIRCH_LOG),
                "A different output must block processing");
        machine.setItem(1, ItemStack.EMPTY);
        for (int i = 0; i < 19; i++) machine.tick();
        machine.setItem(0, new ItemStack(Items.BIRCH_LOG));
        machine.tick();
        test.assertTrue(machine.getItem(1).isEmpty(), "Changing input must reset progress");
        assertVisibleInput(test, machine, new ItemStack(Items.BIRCH_LOG));

        machine.setItem(0, new ItemStack(Items.OAK_LOG, 64));
        for (int i = 0; i < 20 * 64 - 1; i++) machine.tick();
        test.assertTrue(machine.getItem(0).getCount() == 1
                        && machine.getItem(1).is(Items.STRIPPED_OAK_LOG)
                        && machine.getItem(1).getCount() == 63,
                "A full stack should be processed one item every 20 ticks");
        machine.tick();
        test.assertTrue(machine.getItem(0).isEmpty() && machine.getItem(1).getCount() == 64,
                "All 64 input items should become 64 stripped logs");
        assertVisibleInput(test, machine, ItemStack.EMPTY);
        serverMenu.broadcastChanges();
        test.assertTrue(!clientMenu.isProcessing(), "The saw must stop when the input is exhausted");

        machine.setItem(0, new ItemStack(Items.OAK_LOG, 2));
        machine.removeItem(1, 1);
        for (int i = 0; i < 20; i++) machine.tick();
        test.assertTrue(machine.getItem(0).getCount() == 1 && machine.getItem(1).getCount() == 64,
                "Processing should fill the last output slot");
        for (int i = 0; i < 80; i++) machine.tick();
        test.assertTrue(machine.getItem(0).getCount() == 1, "Full output must pause processing");
        machine.removeItem(1, 1);
        for (int i = 0; i < 20; i++) machine.tick();
        test.assertTrue(machine.getItem(0).isEmpty() && machine.getItem(1).getCount() == 64,
                "Processing must resume after output is removed");

        machine.setItem(0, ItemStack.EMPTY);
        machine.setItem(1, ItemStack.EMPTY);
        testMining(test, pos);
        test.setBlock(pos.above(), Blocks.HOPPER);
        test.setBlock(pos.below(), Blocks.HOPPER);
        HopperBlockEntity top = test.getBlockEntity(pos.above(), HopperBlockEntity.class);
        HopperBlockEntity bottom = test.getBlockEntity(pos.below(), HopperBlockEntity.class);
        top.setItem(0, new ItemStack(Items.BIRCH_LOG, 3));
        test.succeedWhen(() -> test.assertTrue(bottom.getItem(0).is(Items.STRIPPED_BIRCH_LOG)
                        && bottom.getItem(0).getCount() == 3,
                "Hoppers should process and extract every item in the input stack"));
    }

    private static void assertVisibleInput(GameTestHelper test, DebarkerBlockEntity machine, ItemStack expected) {
        var registries = test.getLevel().registryAccess();
        var tag = machine.getUpdateTag(registries);
        DebarkerBlockEntity clientCopy = new DebarkerBlockEntity(machine.getBlockPos(), machine.getBlockState());
        clientCopy.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
        ItemStack visible = clientCopy.getItem(DebarkerBlockEntity.INPUT);
        test.assertTrue(ItemStack.matches(visible, expected), "Client update must contain one visible input item");
        test.assertTrue(clientCopy.getItem(DebarkerBlockEntity.OUTPUT).isEmpty(),
                "Client render update must not include the output inventory");
    }

    private static void testMining(GameTestHelper test, BlockPos pos) {
        var state = test.getBlockState(pos);
        BlockPos absolutePos = test.absolutePos(pos);
        ServerPlayer player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        test.assertTrue(!state.canHarvestBlock(test.getLevel(), absolutePos, player),
                "An empty hand must not harvest the machine");
        for (var item : new net.minecraft.world.item.Item[] {
                Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.GOLDEN_PICKAXE, Items.IRON_AXE}) {
            player.getInventory().setSelectedItem(new ItemStack(item));
            test.assertTrue(!state.canHarvestBlock(test.getLevel(), absolutePos, player),
                    item + " must not harvest the machine");
        }
        for (var item : new net.minecraft.world.item.Item[] {
                Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE}) {
            player.getInventory().setSelectedItem(new ItemStack(item));
            test.assertTrue(state.canHarvestBlock(test.getLevel(), absolutePos, player),
                    item + " should harvest the machine");
        }
        test.assertTrue(new ItemStack(Items.IRON_PICKAXE).getDestroySpeed(state) > 1.0F,
                "The pickaxe must be the effective mining tool");

        DebarkerBlockEntity machine = test.getBlockEntity(pos, DebarkerBlockEntity.class);
        machine.setItem(DebarkerBlockEntity.INPUT, new ItemStack(Items.OAK_LOG, 3));
        machine.setItem(DebarkerBlockEntity.OUTPUT, new ItemStack(Items.STRIPPED_OAK_LOG, 2));
        player.getInventory().setSelectedItem(new ItemStack(Items.STONE_PICKAXE));
        test.assertTrue(player.gameMode.destroyBlock(absolutePos), "The machine should be breakable");
        test.assertItemEntityNotPresent(DeBarker.DEBARKER_ITEM.get(), pos, 2.0);
        assertDroppedCount(test, absolutePos, Items.OAK_LOG, 3);
        assertDroppedCount(test, absolutePos, Items.STRIPPED_OAK_LOG, 2);
        test.despawnItem(pos, 2.0);

        test.setBlock(pos, DeBarker.DEBARKER.get());
        machine = test.getBlockEntity(pos, DebarkerBlockEntity.class);
        machine.setItem(DebarkerBlockEntity.INPUT, new ItemStack(Items.OAK_LOG, 3));
        machine.setItem(DebarkerBlockEntity.OUTPUT, new ItemStack(Items.STRIPPED_OAK_LOG, 2));
        player.getInventory().setSelectedItem(new ItemStack(Items.IRON_PICKAXE));
        test.assertTrue(player.gameMode.destroyBlock(absolutePos), "The machine should be breakable with iron");
        assertDroppedCount(test, absolutePos, DeBarker.DEBARKER_ITEM.get(), 1);
        assertDroppedCount(test, absolutePos, Items.OAK_LOG, 3);
        assertDroppedCount(test, absolutePos, Items.STRIPPED_OAK_LOG, 2);
        test.despawnItem(pos, 2.0);
        test.setBlock(pos, DeBarker.DEBARKER.get());
    }

    private static void assertDroppedCount(GameTestHelper test, BlockPos pos, net.minecraft.world.item.Item item, int count) {
        int actual = test.getLevel().getEntities(EntityTypes.ITEM, new AABB(pos).inflate(2.0),
                        entity -> entity.isAlive() && entity.getItem().is(item))
                .stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        test.assertTrue(actual == count, "Expected " + count + " dropped " + item + ", got " + actual);
    }
}
