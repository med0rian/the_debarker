package dev.debarker;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;

@Mod(DeBarker.MOD_ID)
public class DeBarker {
        public static final String MOD_ID = "debarker";

        private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
        private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
        private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister
                        .create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
        private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);

        public static final DeferredBlock<DebarkerBlock> DEBARKER = BLOCKS.registerBlock(
                        "debarker", DebarkerBlock::new, properties -> properties.mapColor(MapColor.METAL)
                                        .strength(3.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()
                                        .noOcclusion());
        public static final DeferredBlock<DebarkerClearanceBlock> CLEARANCE = BLOCKS.registerBlock(
                        "clearance", DebarkerClearanceBlock::new, properties -> properties.noCollision()
                                        .strength(-1.0F, 3600000.0F).pushReaction(PushReaction.IMMOVEABLE).noLootTable());
        public static final DeferredItem<BlockItem> DEBARKER_ITEM = ITEMS.registerSimpleBlockItem("debarker", DEBARKER);
        public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DebarkerBlockEntity>> BLOCK_ENTITY = BLOCK_ENTITIES
                        .register("debarker",
                                        () -> new BlockEntityType<>(DebarkerBlockEntity::new, false, DEBARKER.get()));
        public static final DeferredHolder<MenuType<?>, MenuType<DebarkerMenu>> MENU = MENUS.register("debarker",
                        () -> new MenuType<>(DebarkerMenu::new, FeatureFlags.DEFAULT_FLAGS));

        public DeBarker(IEventBus modEventBus) {
                BLOCKS.register(modEventBus);
                ITEMS.register(modEventBus);
                BLOCK_ENTITIES.register(modEventBus);
                MENUS.register(modEventBus);
                modEventBus.addListener(this::addCreative);
                modEventBus.addListener(this::registerCapabilities);
        }

        private void addCreative(BuildCreativeModeTabContentsEvent event) {
                if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                        event.accept(DEBARKER_ITEM);
                }
        }

        private void registerCapabilities(RegisterCapabilitiesEvent event) {
                event.registerBlockEntity(Capabilities.Item.BLOCK, BLOCK_ENTITY.get(), WorldlyContainerWrapper::new);
        }
}
