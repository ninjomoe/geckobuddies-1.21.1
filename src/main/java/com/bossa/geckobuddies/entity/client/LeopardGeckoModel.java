package com.bossa.geckobuddies.entity.client;

import com.bossa.geckobuddies.GeckoBuddies;
import com.bossa.geckobuddies.entity.custom.LeopardGeckoEntity;
import net.minecraft.resources.ResourceLocation;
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
}
