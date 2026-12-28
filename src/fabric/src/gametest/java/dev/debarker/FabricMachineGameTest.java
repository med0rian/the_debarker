package dev.debarker;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class FabricMachineGameTest {
    @GameTest
    public void machineAndSidedStorage(GameTestHelper test) {
        BlockPos pos = new BlockPos(2, 1, 2);
        test.setBlock(pos, DeBarker.DEBARKER.get());
        DebarkerBlockEntity machine = test.getBlockEntity(pos, DebarkerBlockEntity.class);
        BlockPos worldPos = test.absolutePos(pos);
        var input = ItemStorage.SIDED.find(test.getLevel(), worldPos, Direction.UP);
        var output = ItemStorage.SIDED.find(test.getLevel(), worldPos, Direction.DOWN);
        test.assertTrue(input != null && output != null, "Sided item storage must be available");
        try (Transaction transaction = Transaction.openOuter()) {
            test.assertTrue(input.insert(ItemVariant.of(Items.STONE), 1, transaction) == 0,
                    "The input must reject unsupported items");
            test.assertTrue(input.insert(ItemVariant.of(Items.OAK_LOG), 1, transaction) == 1,
                    "The input must accept logs");
            test.assertTrue(output.insert(ItemVariant.of(Items.OAK_LOG), 1, transaction) == 0,
                    "The output must reject insertion");
            transaction.commit();
        }
        for (int i = 0; i < DebarkerBlockEntity.PROCESS_TICKS; i++) {
            machine.tick();
        }
        test.assertTrue(ItemStack.isSameItemSameComponents(machine.getItem(DebarkerBlockEntity.OUTPUT),
                new ItemStack(Items.STRIPPED_OAK_LOG)), "The machine must strip the log");
        try (Transaction transaction = Transaction.openOuter()) {
            test.assertTrue(output.extract(ItemVariant.of(Items.STRIPPED_OAK_LOG), 1, transaction) == 1,
                    "The output must allow extraction from below");
            transaction.commit();
        }
        test.succeed();
    }
}
