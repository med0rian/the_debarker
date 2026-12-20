package dev.debarker;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = DeBarker.MOD_ID)
public class MachineGameTest {
        @SubscribeEvent
        public static void register(RegisterEvent event) {
                event.register(Registries.TEST_FUNCTION,
                                helper -> helper.register(Identifier.fromNamespaceAndPath(DeBarker.MOD_ID, "machine"),
                                                (Consumer<GameTestHelper>) MachineGameTest::testMachine));
        }

        private static void testMachine(GameTestHelper test) {
                testCrafting(test);
                testClearance(test);
                BlockPos pos = BlockPos.ZERO;
                test.setBlock(pos, DeBarker.DEBARKER.get());
                DebarkerBlockEntity machine = test.getBlockEntity(pos, DebarkerBlockEntity.class);
                test.assertTrue(machine.canPlaceItem(0, new ItemStack(Items.OAK_LOG)), "Oak logs should be accepted");
                test.assertTrue(!machine.canPlaceItem(0, new ItemStack(Items.STONE)), "Stone should be rejected");
                test.assertTrue(!machine.canPlaceItem(1, new ItemStack(Items.OAK_LOG)),
                                "Output should reject insertion");
                test.assertTrue(test.getLevel().getCapability(Capabilities.Item.BLOCK, test.absolutePos(pos),
                                Direction.UP) != null,
                                "Input capability is missing");
                test.assertTrue(test.getLevel().getCapability(Capabilities.Item.BLOCK, test.absolutePos(pos),
                                Direction.DOWN) != null,
                                "Output capability is missing");
                test.assertTrue(machine.getSlotsForFace(Direction.UP)[0] == 0
                                && machine.getSlotsForFace(Direction.DOWN)[0] == 1,
                                "Sided slots are incorrect");

                Player player = test.makeMockPlayer(GameType.CREATIVE);
                DebarkerMenu serverMenu = (DebarkerMenu) machine.createMenu(1, player.getInventory());
                DebarkerMenu clientMenu = new DebarkerMenu(1, player.getInventory());
                for (DebarkerMenu menu : new DebarkerMenu[] { serverMenu, clientMenu }) {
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
                for (int i = 0; i < 19; i++)
                        machine.tick();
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
                for (int i = 0; i < 20; i++)
                        machine.tick();
                serverMenu.broadcastChanges();
                test.assertTrue(!clientMenu.isProcessing(), "The saw must stop when the output is full");
                test.assertTrue(machine.getItem(0).getCount() == 1 && machine.getItem(1).getCount() == 64,
                                "A full output must not consume input");
                assertVisibleInput(test, machine, new ItemStack(Items.OAK_LOG));
                machine.setItem(1, ItemStack.EMPTY);
                for (int i = 0; i < 10; i++)
                        machine.tick();
                serverMenu.broadcastChanges();
                test.assertTrue(clientMenu.getProgress() > 0.0F, "Progress should be visible while processing");
                test.assertTrue(clientMenu.isProcessing(), "The saw must restart when output space is available");
                machine.setItem(1, new ItemStack(Items.STRIPPED_OAK_LOG, 64));
                machine.tick();
                serverMenu.broadcastChanges();
                test.assertTrue(clientMenu.getProgress() == 0.0F, "Blocked output should reset the displayed progress");
                test.assertTrue(!clientMenu.isProcessing(), "The saw must stop when processing is blocked");
                machine.setItem(1, new ItemStack(Items.STRIPPED_BIRCH_LOG));
                for (int i = 0; i < 20; i++)
                        machine.tick();
                test.assertTrue(machine.getItem(0).getCount() == 1 && machine.getItem(1).is(Items.STRIPPED_BIRCH_LOG),
                                "A different output must block processing");
                machine.setItem(1, ItemStack.EMPTY);
                for (int i = 0; i < 19; i++)
                        machine.tick();
                machine.setItem(0, new ItemStack(Items.BIRCH_LOG));
                machine.tick();
                test.assertTrue(machine.getItem(1).isEmpty(), "Changing input must reset progress");
                assertVisibleInput(test, machine, new ItemStack(Items.BIRCH_LOG));

                machine.setItem(0, new ItemStack(Items.OAK_LOG, 64));
                for (int i = 0; i < 20 * 64 - 1; i++)
                        machine.tick();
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
                for (int i = 0; i < 20; i++)
                        machine.tick();
                test.assertTrue(machine.getItem(0).getCount() == 1 && machine.getItem(1).getCount() == 64,
                                "Processing should fill the last output slot");
                for (int i = 0; i < 80; i++)
                        machine.tick();
                test.assertTrue(machine.getItem(0).getCount() == 1, "Full output must pause processing");
                machine.removeItem(1, 1);
                for (int i = 0; i < 20; i++)
                        machine.tick();
                test.assertTrue(machine.getItem(0).isEmpty() && machine.getItem(1).getCount() == 64,
                                "Processing must resume after output is removed");

                machine.setItem(0, ItemStack.EMPTY);
                machine.setItem(1, ItemStack.EMPTY);
                testMining(test, pos);
                test.setBlock(pos.above(), Blocks.HOPPER);
                test.setBlock(pos.below(), Blocks.HOPPER);
                test.setBlock(pos.south(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.NORTH));
                HopperBlockEntity top = test.getBlockEntity(pos.above(), HopperBlockEntity.class);
                HopperBlockEntity bottom = test.getBlockEntity(pos.below(), HopperBlockEntity.class);
                HopperBlockEntity back = test.getBlockEntity(pos.south(), HopperBlockEntity.class);
                top.setItem(0, new ItemStack(Items.BIRCH_LOG, 3));
                back.setItem(0, new ItemStack(Items.BIRCH_LOG, 2));
                test.succeedWhen(() -> test.assertTrue(bottom.getItem(0).is(Items.STRIPPED_BIRCH_LOG)
                                && bottom.getItem(0).getCount() == 5,
                                "Top and back hoppers should feed the machine and the bottom hopper extract the output"));
        }

        @SuppressWarnings("removal")
        private static void testCrafting(GameTestHelper test) {
                var level = test.getLevel();
                var recipeId = ResourceKey.<Recipe<?>>create(Registries.RECIPE,
                                Identifier.fromNamespaceAndPath(DeBarker.MOD_ID, "debarker"));
                var holder = level.recipeAccess().byKey(recipeId).orElseThrow();
                test.assertTrue(holder.value() instanceof ShapedRecipe, "The machine recipe must be shaped");
                ShapedRecipe recipe = (ShapedRecipe) holder.value();
                CraftingInput input = CraftingInput.of(3, 3, List.of(
                                new ItemStack(Items.OAK_LOG), new ItemStack(Items.STONECUTTER),
                                new ItemStack(Items.BIRCH_LOG),
                                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.IRON_AXE),
                                new ItemStack(Items.IRON_INGOT),
                                new ItemStack(Items.CRIMSON_STEM), new ItemStack(Items.REDSTONE_TORCH),
                                new ItemStack(Items.SPRUCE_LOG)));
                test.assertTrue(recipe.matches(input, level), "The chosen pattern with mixed logs should match");
                test.assertTrue(recipe.assemble(input).is(DeBarker.DEBARKER_ITEM.get()),
                                "The recipe must produce a debarker");
                test.assertTrue(recipe.getRemainingItems(input).get(4).isEmpty(), "The iron axe should be consumed");
                test.assertTrue(!recipe.matches(CraftingInput.of(1, 1, List.of(new ItemStack(Items.COBBLESTONE))),
                                level),
                                "The old placeholder recipe must not match");
                test.assertTrue(!recipe.matches(CraftingInput.of(2, 2, List.of(
                                new ItemStack(Items.OAK_LOG), new ItemStack(Items.STONECUTTER),
                                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.IRON_AXE))), level),
                                "The recipe must not fit in the player crafting grid");
                CraftingInput wrongAxe = CraftingInput.of(3, 3, List.of(
                                new ItemStack(Items.OAK_LOG), new ItemStack(Items.STONECUTTER),
                                new ItemStack(Items.OAK_LOG),
                                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.STONE_AXE),
                                new ItemStack(Items.IRON_INGOT),
                                new ItemStack(Items.OAK_LOG), new ItemStack(Items.REDSTONE_TORCH),
                                new ItemStack(Items.OAK_LOG)));
                test.assertTrue(!recipe.matches(wrongAxe, level), "The recipe must require an iron axe");
                CraftingInput wrongLayout = CraftingInput.of(3, 3, List.of(
                        new ItemStack(Items.OAK_LOG), new ItemStack(Items.IRON_AXE), new ItemStack(Items.OAK_LOG),
                        new ItemStack(Items.IRON_INGOT), new ItemStack(Items.STONECUTTER), new ItemStack(Items.IRON_INGOT),
                        new ItemStack(Items.OAK_LOG), new ItemStack(Items.REDSTONE_TORCH), new ItemStack(Items.OAK_LOG)));
                test.assertTrue(!recipe.matches(wrongLayout, level), "The ingredients must be in the chosen arrangement");

                var server = level.getServer();
                var unlock = server.getAdvancements()
                                .get(Identifier.fromNamespaceAndPath(DeBarker.MOD_ID, "recipes/debarker"));
                var achievement = server.getAdvancements()
                                .get(Identifier.fromNamespaceAndPath(DeBarker.MOD_ID, "craft_debarker"));
                test.assertTrue(unlock != null && achievement != null, "Recipe and crafting advancements must load");
                ServerPlayer player = test.makeMockServerPlayerInLevel();
                var inventory = player.getInventory();
                for (var item : List.of(Items.OAK_LOG, Items.STONECUTTER, Items.IRON_INGOT, Items.IRON_AXE)) {
                        inventory.clearContent();
                        ItemStack stack = new ItemStack(item);
                        inventory.setItem(0, stack);
                        player.inventoryMenu.broadcastChanges();
                        test.assertTrue(!player.getRecipeBook().contains(recipeId),
                                        "The recipe must stay locked until every ingredient has been obtained");
                }
                inventory.clearContent();
                ItemStack torch = new ItemStack(Items.REDSTONE_TORCH);
                inventory.setItem(0, torch);
                player.inventoryMenu.broadcastChanges();
                test.assertTrue(player.getAdvancements().getOrStartProgress(unlock).isDone(),
                                "Obtaining all ingredient types should complete the recipe advancement");
                test.assertTrue(player.getRecipeBook().contains(recipeId),
                                "The recipe should unlock after all ingredients");
                test.assertTrue(!player.getAdvancements().getOrStartProgress(achievement).isDone(),
                                "Unlocking the recipe alone must not grant the crafting achievement");
                test.setBlock(BlockPos.ZERO, Blocks.CRAFTING_TABLE);
                CraftingMenu crafting = new CraftingMenu(1, inventory,
                                ContainerLevelAccess.create(level, test.absolutePos(BlockPos.ZERO)));
                for (int slot = 0; slot < input.size(); slot++) {
                    crafting.getSlot(slot + 1).setByPlayer(input.getItem(slot).copy());
                }
                var resultSlot = crafting.getSlot(0);
                test.assertTrue(resultSlot.getItem().is(DeBarker.DEBARKER_ITEM.get()),
                                "The crafting table must offer the debarker");
                ItemStack result = resultSlot.remove(1);
                resultSlot.onTake(player, result);
                test.assertTrue(player.getAdvancements().getOrStartProgress(achievement).isDone(),
                                "Crafting the debarker should grant the achievement");
                for (int slot = 1; slot <= 9; slot++) {
                    test.assertTrue(!crafting.getSlot(slot).hasItem(), "Crafting should consume every ingredient");
                }
                server.getPlayerList().remove(player);
        }

        private static void testClearance(GameTestHelper test) {
                var level = test.getLevel();
                BlockPos pos = BlockPos.ZERO;
                BlockPos front = pos.relative(DebarkerBlock.FRONT);
                BlockPos absolutePos = test.absolutePos(pos);
                BlockPos absoluteFront = test.absolutePos(front);
                test.setBlock(pos, Blocks.AIR);
                test.setBlock(pos.below(), Blocks.STONE);
                test.setBlock(front.below(), Blocks.STONE);
                test.setBlock(front, Blocks.STONE);
                Player player = test.makeMockPlayer(GameType.SURVIVAL);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DeBarker.DEBARKER_ITEM.get()));
                BlockPos support = test.absolutePos(pos.below());
                var placeMachine = new UseOnContext(player, InteractionHand.MAIN_HAND,
                                new BlockHitResult(Vec3.atCenterOf(support), Direction.UP, support, false));
                test.assertTrue(!DeBarker.DEBARKER_ITEM.get().useOn(placeMachine).consumesAction(),
                                "A machine must not be placed with an occupied front");
                test.assertTrue(test.getBlockState(front).is(Blocks.STONE), "Placement must not remove the obstacle");

                test.setBlock(front, Blocks.AIR);
                test.assertTrue(DeBarker.DEBARKER_ITEM.get().useOn(placeMachine).consumesAction(),
                                "A machine should be placeable when its front is clear");
                var clearance = test.getBlockState(front);
                test.assertTrue(clearance.is(DeBarker.CLEARANCE.get()), "The front must be reserved immediately");
                test.assertTrue(clearance.getRenderShape() == RenderShape.INVISIBLE
                                && clearance.getShape(level, absoluteFront).isEmpty()
                                && clearance.getCollisionShape(level, absoluteFront).isEmpty(),
                                "The reserved space must be invisible and allow entities through");
                test.assertTrue(!clearance.canBeReplaced(Fluids.WATER)
                                && clearance.getPistonPushReaction() == PushReaction.IMMOVEABLE,
                                "Fluids and pistons must not replace the reservation");
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
                BlockPos frontSupport = test.absolutePos(front.below());
                var placeFront = new UseOnContext(player, InteractionHand.MAIN_HAND,
                                new BlockHitResult(Vec3.atCenterOf(frontSupport), Direction.UP, frontSupport, false));
                test.assertTrue(!Items.STONE.useOn(placeFront).consumesAction()
                                && test.getBlockState(front).is(DeBarker.CLEARANCE.get()),
                                "A player must not place a block in the reserved space");
                test.assertTrue(level.destroyBlock(absolutePos, true, player), "The machine should be removable");
                test.assertTrue(test.getBlockState(front).isAir(), "Removing the machine must release its front");
                test.despawnItem(pos, 2.0);

                test.setBlock(front, Blocks.COBBLESTONE);
                test.setBlock(pos, DeBarker.DEBARKER.get());
                DebarkerBlockEntity legacy = test.getBlockEntity(pos, DebarkerBlockEntity.class);
                legacy.setItem(DebarkerBlockEntity.INPUT, new ItemStack(Items.OAK_LOG));
                for (int tick = 0; tick < DebarkerBlockEntity.PROCESS_TICKS; tick++) {
                        legacy.tick();
                }
                test.assertTrue(test.getBlockState(front).is(Blocks.COBBLESTONE)
                                && legacy.getItem(DebarkerBlockEntity.OUTPUT).is(Items.STRIPPED_OAK_LOG),
                                "Existing obstructed machines must keep their blocks and continue processing");
                test.setBlock(pos, Blocks.AIR);
                test.assertTrue(test.getBlockState(front).is(Blocks.COBBLESTONE),
                                "Removing an obstructed legacy machine must not remove the existing block");
                test.despawnItem(pos, 2.0);
                test.setBlock(pos, DeBarker.DEBARKER.get());
                legacy = test.getBlockEntity(pos, DebarkerBlockEntity.class);
                test.setBlock(front, Blocks.AIR);
                legacy.tick();
                test.assertTrue(test.getBlockState(front).is(DeBarker.CLEARANCE.get()),
                                "An existing machine must reserve the space once it becomes free");
                test.setBlock(pos, Blocks.AIR);
                test.assertTrue(test.getBlockState(front).isAir(), "Removing a migrated machine must release its front");
                test.despawnItem(pos, 2.0);

                test.setBlock(pos, DeBarker.DEBARKER.get());
                test.getBlockEntity(pos, DebarkerBlockEntity.class).tick();
                test.assertTrue(test.getBlockState(front).is(DeBarker.CLEARANCE.get()), "Expected a reservation");
                level.setBlock(absolutePos, Blocks.AIR.defaultBlockState(),
                                Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
                test.assertTrue(test.getBlockState(front).is(DeBarker.CLEARANCE.get()),
                                "The test must simulate a missed removal callback");
                test.getBlockState(front).tick(level, absoluteFront, level.getRandom());
                test.assertTrue(test.getBlockState(front).isAir(), "An orphaned reservation must remove itself");
        }

        private static void assertVisibleInput(GameTestHelper test, DebarkerBlockEntity machine, ItemStack expected) {
                var registries = test.getLevel().registryAccess();
                var tag = machine.getUpdateTag(registries);
                DebarkerBlockEntity clientCopy = new DebarkerBlockEntity(machine.getBlockPos(),
                                machine.getBlockState());
                clientCopy.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
                ItemStack visible = clientCopy.getItem(DebarkerBlockEntity.INPUT);
                test.assertTrue(ItemStack.matches(visible, expected),
                                "Client update must contain one visible input item");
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
                                Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.GOLDEN_PICKAXE, Items.IRON_AXE }) {
                        player.getInventory().setSelectedItem(new ItemStack(item));
                        test.assertTrue(!state.canHarvestBlock(test.getLevel(), absolutePos, player),
                                        item + " must not harvest the machine");
                }
                for (var item : new net.minecraft.world.item.Item[] {
                                Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE }) {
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

        private static void assertDroppedCount(GameTestHelper test, BlockPos pos, net.minecraft.world.item.Item item,
                        int count) {
                int actual = test.getLevel().getEntities(EntityTypes.ITEM, new AABB(pos).inflate(2.0),
                                entity -> entity.isAlive() && entity.getItem().is(item))
                                .stream().mapToInt(entity -> entity.getItem().getCount()).sum();
                test.assertTrue(actual == count, "Expected " + count + " dropped " + item + ", got " + actual);
        }
}
