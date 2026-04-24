package com.bossa.geckobuddies.entity.client;

import com.bossa.geckobuddies.entity.custom.LeopardGeckoEntity;
import com.bossa.geckobuddies.GeckoBuddies;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

public class LeopardGeckoModel extends GeoModel<LeopardGeckoEntity> {
    @Override
    public ResourceLocation getModelResource(LeopardGeckoEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "geo/leopard_gecko.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(LeopardGeckoEntity animatable) {
        if (animatable.isSleepingTime()) {
            return ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/leopard_gecko_sleeping.png");
        }
        return ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/leopard_gecko.png");
    }

    @Override
    public ResourceLocation getAnimationResource(LeopardGeckoEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "animations/leopard_gecko.rp_anim.json");
    }

    @Override
    public void setCustomAnimations(LeopardGeckoEntity animatable, long instanceId, AnimationState<LeopardGeckoEntity> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        GeoBone root = getAnimationProcessor().getBone("root");

        if (root != null) {
            // Apply the individual entity's smoothed rotation values
            root.setRotX(animatable.visualClimbRotX * Mth.DEG_TO_RAD);
            root.setRotY(animatable.visualClimbRotY * Mth.DEG_TO_RAD);
            
            // Ensure local position is reset to 0
            root.setPosY(0);
            root.setPosZ(0);
        }
    }
}
