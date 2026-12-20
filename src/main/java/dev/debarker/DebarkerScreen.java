package dev.debarker;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = DeBarker.MOD_ID, value = Dist.CLIENT)
public class DebarkerScreen extends AbstractContainerScreen<DebarkerMenu> {
    private static final Identifier MACHINE_TEXTURE =
            Identifier.fromNamespaceAndPath(DeBarker.MOD_ID, "textures/gui/debarker_machine.png");
    private int sawTicks;

    public DebarkerScreen(DebarkerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 204);
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(DeBarker.MENU.get(), DebarkerScreen::new);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        sawTicks = menu.isProcessing() ? sawTicks + 1 : 0;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        graphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE_TEXTURE, leftPos, topPos,
                0, 0, 176, 117, 352, 234, 352, 234);

        if (menu.isProcessing()) {
            int sawOffset = sawTicks / 3 % 2 == 0 ? -1 : 1;
            graphics.enableScissor(leftPos + 72, topPos + 47, leftPos + 104, topPos + 63);
            graphics.blit(RenderPipelines.GUI_TEXTURED, MACHINE_TEXTURE, leftPos + 72 + sawOffset, topPos + 47,
                    144, 94, 32, 16, 64, 32, 352, 234);
            graphics.disableScissor();
        }

        rect(graphics, 78, 71, 98, 76, 0xff3a2416);
        rect(graphics, 79, 72, 97, 75, 0xff604019);
        int progressWidth = Mth.ceil(menu.getProgress() * 18.0F);
        if (progressWidth > 0) {
            rect(graphics, 79, 72, 79 + progressWidth, 75, 0xffffc65b);
        }

        drawSlot(graphics, 22, 42);
        drawSlot(graphics, 138, 42);

        rect(graphics, 0, 104, 176, 204, 0xff261b16);
        rect(graphics, 1, 105, 175, 203, 0xff654b35);
        rect(graphics, 2, 106, 174, 202, 0xff332820);
        rect(graphics, 3, 107, 173, 108, 0xffa07a4d);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(graphics, 8 + col * 18, 122 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(graphics, 8 + col * 18, 180);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xffffe6b8, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        if (hoveredSlot == null || hoveredSlot.hasItem() || !menu.getCarried().isEmpty()) {
            return;
        }
        if (hoveredSlot == menu.getSlot(DebarkerBlockEntity.INPUT)) {
            graphics.setTooltipForNextFrame(font, Component.translatable("gui.debarker.input"), mouseX, mouseY);
        } else if (hoveredSlot == menu.getSlot(DebarkerBlockEntity.OUTPUT)) {
            graphics.setTooltipForNextFrame(font, Component.translatable("gui.debarker.output"), mouseX, mouseY);
        }
    }

    private void drawSlot(GuiGraphicsExtractor graphics, int x, int y) {
        rect(graphics, x - 1, y - 1, x + 17, y + 17, 0xff1d1612);
        rect(graphics, x, y, x + 16, y + 16, 0xff483a2d);
        rect(graphics, x, y, x + 16, y + 1, 0xff2b211b);
        rect(graphics, x, y, x + 1, y + 16, 0xff2b211b);
        rect(graphics, x, y + 16, x + 17, y + 17, 0xff927552);
        rect(graphics, x + 16, y, x + 17, y + 16, 0xff927552);
    }

    private void rect(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color) {
        graphics.fill(leftPos + x1, topPos + y1, leftPos + x2, topPos + y2, color);
    }
}
