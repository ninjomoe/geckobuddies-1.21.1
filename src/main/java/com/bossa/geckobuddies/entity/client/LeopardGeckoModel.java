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

            if (animatable.isClimbing()) {
                Direction dir = animatable.getClimbingWallDirection();
                if (dir != null) {
                    targetRotX = 90; // Rotate 90 degrees on X-axis to make it vertical

                    // Determine target Y rotation based on the wall's direction
                    // Assuming the model's default "forward" is South (0 degrees yaw)
                    switch (dir) {
                        case NORTH: targetRotY = 180; break; // Wall is North, gecko should face North
                        case SOUTH: targetRotY = 0; break;    // Wall is South, gecko should face South
                        case WEST:  targetRotY = 90; break;   // Wall is West, gecko should face West
                        case EAST:  targetRotY = 270; break;  // Wall is East, gecko should face East
                    }

                    // Adjust targetRotY relative to the entity's current yaw
                    // This ensures the model's "forward" aligns with the wall's normal
                    targetRotY = (targetRotY - animatable.getYRot());
                }
            }

            // Smoothly interpolate rotations
            root.setRotX(Mth.lerp(0.15f, root.getRotX(), targetRotX * Mth.DEG_TO_RAD));
            root.setRotY(Mth.lerp(0.15f, root.getRotY(), targetRotY * Mth.DEG_TO_RAD));
            // Reset local position if not climbing, or keep it at 0 for now
            root.setPosY(Mth.lerp(0.15f, root.getPosY(), 0));
            root.setPosZ(Mth.lerp(0.15f, root.getPosZ(), 0));
        }
    }
}
