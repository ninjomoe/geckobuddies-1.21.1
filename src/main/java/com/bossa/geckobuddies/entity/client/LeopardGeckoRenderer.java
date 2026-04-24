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
        if (entity.isBaby()) {
            poseStack.scale(0.3f, 0.3f, 0.3f);
        } else {
            poseStack.scale(0.6f, 0.6f, 0.6f);
        }
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }
}
