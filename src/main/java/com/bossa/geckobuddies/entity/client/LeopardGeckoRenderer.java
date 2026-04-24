package com.bossa.geckobuddies.entity.client;

import com.bossa.geckobuddies.entity.custom.LeopardGeckoEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class LeopardGeckoRenderer extends GeoEntityRenderer<LeopardGeckoEntity> {
    public LeopardGeckoRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new LeopardGeckoModel());
    }
}
