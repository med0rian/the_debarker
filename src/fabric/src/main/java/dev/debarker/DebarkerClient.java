package dev.debarker;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class DebarkerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(DeBarker.BLOCK_ENTITY.get(), FabricRenderer::new);
        MenuScreens.register(DeBarker.MENU.get(), DebarkerScreen::new);
    }

    private static class FabricRenderer extends DebarkerRenderer {
        private FabricRenderer(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public boolean shouldRenderOffScreen() {
            return true;
        }
    }
}
