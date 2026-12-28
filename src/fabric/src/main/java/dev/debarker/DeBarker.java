package dev.debarker;

import java.util.function.Supplier;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public class DeBarker implements ModInitializer {
        public static final String MOD_ID = "debarker";

        private static final Identifier ID = Identifier.fromNamespaceAndPath(MOD_ID, "debarker");
        private static final Identifier CLEARANCE_ID = Identifier.fromNamespaceAndPath(MOD_ID, "clearance");
        private static final DebarkerBlock DEBARKER_BLOCK = Registry.register(BuiltInRegistries.BLOCK, ID,
                        new DebarkerBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, ID))
                                        .mapColor(MapColor.METAL).strength(3.0F).sound(SoundType.METAL)
                                        .requiresCorrectToolForDrops().noOcclusion()));
        private static final DebarkerClearanceBlock CLEARANCE_BLOCK = Registry.register(BuiltInRegistries.BLOCK,
                        CLEARANCE_ID, new DebarkerClearanceBlock(BlockBehaviour.Properties.of()
                                        .setId(ResourceKey.create(Registries.BLOCK, CLEARANCE_ID)).noCollision()
                                        .strength(-1.0F, 3600000.0F).pushReaction(PushReaction.IMMOVEABLE)
                                        .noLootTable()));
        private static final BlockItem DEBARKER_ITEM = Registry.register(BuiltInRegistries.ITEM, ID,
                        new BlockItem(DEBARKER_BLOCK,
                                        new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ID))
                                                        .useBlockDescriptionPrefix()));
        private static final BlockEntityType<DebarkerBlockEntity> DEBARKER_BLOCK_ENTITY = Registry.register(
                        BuiltInRegistries.BLOCK_ENTITY_TYPE, ID,
                        FabricBlockEntityTypeBuilder.create(DebarkerBlockEntity::new, DEBARKER_BLOCK).build());
        private static final MenuType<DebarkerMenu> DEBARKER_MENU = Registry.register(BuiltInRegistries.MENU, ID,
                        new MenuType<>(DebarkerMenu::new, FeatureFlags.DEFAULT_FLAGS));

        public static final Supplier<DebarkerBlock> DEBARKER = () -> DEBARKER_BLOCK;
        public static final Supplier<DebarkerClearanceBlock> CLEARANCE = () -> CLEARANCE_BLOCK;
        public static final Supplier<BlockEntityType<DebarkerBlockEntity>> BLOCK_ENTITY = () -> DEBARKER_BLOCK_ENTITY;
        public static final Supplier<MenuType<DebarkerMenu>> MENU = () -> DEBARKER_MENU;

        @Override
        public void onInitialize() {
                CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
                                .register(output -> output.accept(DEBARKER_ITEM));
        }
}
