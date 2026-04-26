package com.bossa.geckobuddies.entity.client;

import com.bossa.geckobuddies.entity.custom.LeopardGeckoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class LeopardGeckoRenderer extends GeoEntityRenderer<LeopardGeckoEntity> {
    public LeopardGeckoRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new LeopardGeckoModel());
    }

    @Override
    public void render(LeopardGeckoEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        
        // Both adults and babies now appear at 0.5x scale
        float scale = 0.5f;
        
        poseStack.scale(scale, scale, scale);
        
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }
}
