package dev.debarker;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(modid = DeBarker.MOD_ID, value = Dist.CLIENT)
public class DebarkerRenderer implements BlockEntityRenderer<DebarkerBlockEntity, DebarkerRenderer.RenderState> {
    private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();
    private static final float LOG_FRONT_Z = -2.5F / 16.0F;
    private static final float LOG_BACK_Z = 4.25F / 16.0F;
    private final BlockModelResolver blockModels;

    public DebarkerRenderer(BlockEntityRendererProvider.Context context) {
        blockModels = context.blockModelResolver();
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(DeBarker.BLOCK_ENTITY.get(), DebarkerRenderer::new);
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(DebarkerBlockEntity entity, RenderState state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTicks, cameraPosition, breakProgress);
        ItemStack input = entity.getItem(DebarkerBlockEntity.INPUT);
        state.visible = input.getItem() instanceof BlockItem;
        if (input.getItem() instanceof BlockItem blockItem) {
            BlockState wood = blockItem.getBlock().defaultBlockState();
            if (wood.hasProperty(BlockStateProperties.AXIS)) {
                wood = wood.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
            }
            blockModels.update(state.wood, wood, DISPLAY_CONTEXT);
        } else {
            state.wood.clear();
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        if (!state.visible) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(6.0F / 16.0F, 4.5F / 16.0F, LOG_FRONT_Z);
        poseStack.scale(4.0F / 16.0F, 4.0F / 16.0F, LOG_BACK_Z - LOG_FRONT_Z);
        state.wood.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(DebarkerBlockEntity entity) {
        return new AABB(entity.getBlockPos()).expandTowards(0, 0, LOG_FRONT_Z);
    }

    public static class RenderState extends BlockEntityRenderState {
        private final BlockModelRenderState wood = new BlockModelRenderState();
        private boolean visible;
    }
}
