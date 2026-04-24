package com.bossa.geckobuddies.entity.client;

import com.bossa.geckobuddies.entity.custom.LeopardGeckoEntity;
import com.bossa.geckobuddies.GeckoBuddies;
import net.minecraft.core.Direction;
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
            float targetRotX = 0;
            float targetRotY = 0;
            float targetPosY_local = 0; // Reverted to 0
            float targetPosZ_local = 0; // Reverted to 0

            if (animatable.isClimbing()) {
                Direction dir = animatable.getClimbingWallDirection();
                if (dir != null) {
                    targetRotX = 90; // Face up the wall

                    float desiredYaw;
                    switch (dir) {
                        case NORTH: desiredYaw = 180; break;
                        case SOUTH: desiredYaw = 0; break;
                        case WEST:  desiredYaw = 90; break;
                        case EAST:  desiredYaw = 270; break;
                        default: desiredYaw = animatable.getYRot();
                    }

                    targetRotY = Mth.wrapDegrees(desiredYaw - animatable.getYRot());
                }
            }

            // Smoothly interpolate rotations and positions
            root.setRotX(Mth.lerp(0.15f, root.getRotX(), targetRotX * Mth.DEG_TO_RAD));
            root.setRotY(Mth.lerp(0.02f, root.getRotY(), targetRotY * Mth.DEG_TO_RAD));
            
            root.setPosY(Mth.lerp(0.15f, root.getPosY(), targetPosY_local));
            root.setPosZ(Mth.lerp(0.15f, root.getPosZ(), targetPosZ_local));
        }
    }
}
