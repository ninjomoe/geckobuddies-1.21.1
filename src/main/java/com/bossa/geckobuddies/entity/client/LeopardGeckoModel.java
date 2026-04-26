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
            return animatable.getSleepingTexturePath();
        }
        return animatable.getNormalTexturePath();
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
            // Apply individual visual rotations
            root.setRotX(animatable.visualClimbRotX * Mth.DEG_TO_RAD);
            root.setRotY(animatable.visualClimbRotY * Mth.DEG_TO_RAD);

            // Local position adjustments while climbing
            float targetPosY = 0;
            float targetPosZ = 0;

            if (animatable.isClimbing() && !animatable.onGround()) {
                // Tweak these values to make the belly touch the wall
                // targetPosY: Moves it towards/away from wall
                // targetPosZ: Lifts it higher/lower
                targetPosY = 1.0f; 
                targetPosZ = 1.5f;
            }

            root.setPosY(Mth.lerp(0.15f, root.getPosY(), targetPosY));
            root.setPosZ(Mth.lerp(0.15f, root.getPosZ(), targetPosZ));
        }
    }
}
