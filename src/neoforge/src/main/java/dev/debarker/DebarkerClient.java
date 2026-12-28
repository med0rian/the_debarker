package dev.debarker;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = DeBarker.MOD_ID, value = Dist.CLIENT)
public class DebarkerClient {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(DeBarker.BLOCK_ENTITY.get(), NeoForgeRenderer::new);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(DeBarker.MENU.get(), DebarkerScreen::new);
    }

    private static class NeoForgeRenderer extends DebarkerRenderer {
        private NeoForgeRenderer(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public AABB getRenderBoundingBox(DebarkerBlockEntity entity) {
            return new AABB(entity.getBlockPos()).expandTowards(0, 0, -2.5F / 16.0F);
        }
    }
}
