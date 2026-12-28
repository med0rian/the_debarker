package dev.debarker;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public class DebarkerBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int PROCESS_TICKS = 20;
    private static final int[] INPUT_SLOTS = { INPUT };
    private static final int[] OUTPUT_SLOTS = { OUTPUT };
    private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private int progress;
    private boolean processing;
    private ItemStack progressInput = ItemStack.EMPTY;
    private ItemStack lastSyncedInput = ItemStack.EMPTY;
    private boolean reservationFailed;
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> processing ? 1 : 0;
                default -> throw new IndexOutOfBoundsException(index);
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> progress = value;
                case 1 -> processing = value != 0;
                default -> throw new IndexOutOfBoundsException(index);
            }
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public DebarkerBlockEntity(BlockPos pos, BlockState state) {
        super(DeBarker.BLOCK_ENTITY.get(), pos, state);
    }

    public void tick() {
        reserveFront();
        ItemStack input = getItem(INPUT);
        if (!ItemStack.isSameItemSameComponents(input, progressInput)) {
            progress = 0;
            progressInput = input.copyWithCount(1);
        }
        ItemStack result = Stripping.result(input);
        ItemStack output = getItem(OUTPUT);
        if (!canProcess(result)) {
            processing = false;
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            syncVisibleInput();
            return;
        }
        processing = true;
        if (++progress >= PROCESS_TICKS) {
            progress = 0;
            input.shrink(1);
            if (output.isEmpty()) {
                items.set(OUTPUT, result);
            } else {
                output.grow(1);
            }
            processing = canProcess(Stripping.result(input));
        }
        setChanged();
        syncVisibleInput();
    }

    void reserveFront() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockPos front = worldPosition.relative(DebarkerBlock.FRONT);
        if (level.isInWorldBounds(front) && level.getWorldBorder().isWithinBounds(front)
                && level.isLoaded(front) && level.isEmptyBlock(front)) {
            if (level.setBlockAndUpdate(front, DeBarker.CLEARANCE.get().defaultBlockState())) {
                reservationFailed = false;
            } else if (!reservationFailed) {
                LOGGER.warn("Could not reserve the space in front of Debarker at {}", worldPosition);
                reservationFailed = true;
            }
        } else {
            reservationFailed = false;
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide()) {
            BlockPos front = pos.relative(DebarkerBlock.FRONT);
            if (level.isLoaded(front) && level.getBlockState(front).is(DeBarker.CLEARANCE.get())
                    && !level.removeBlock(front, false)) {
                LOGGER.warn("Could not release the reserved space in front of Debarker at {}", pos);
            }
        }
    }

    private void syncVisibleInput() {
        ItemStack input = getItem(INPUT);
        if (level != null && !level.isClientSide() && !ItemStack.isSameItemSameComponents(input, lastSyncedInput)) {
            lastSyncedInput = input.copyWithCount(1);
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
            NonNullList<ItemStack> visibleItems = NonNullList.withSize(2, ItemStack.EMPTY);
            visibleItems.set(INPUT, getItem(INPUT).copyWithCount(1));
            ContainerHelper.saveAllItems(output, visibleItems, true);
            return output.buildResult();
        }
    }

    private boolean canProcess(ItemStack result) {
        ItemStack output = getItem(OUTPUT);
        return !result.isEmpty() && (output.isEmpty()
                || (ItemStack.isSameItemSameComponents(result, output) && output.getCount() < output.getMaxStackSize()));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT && !Stripping.result(stack).isEmpty();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return slot == INPUT && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return slot == OUTPUT && direction == Direction.DOWN;
    }

    @Override
    public int getContainerSize() {
        return 2;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.debarker.debarker");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new DebarkerMenu(id, inventory, this, menuData);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(2, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        progress = Math.clamp(input.getIntOr("progress", 0), 0, PROCESS_TICKS - 1);
        processing = false;
        progressInput = getItem(INPUT).copyWithCount(1);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("progress", progress);
    }
}
