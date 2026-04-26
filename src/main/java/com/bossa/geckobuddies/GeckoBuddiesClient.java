package com.bossa.geckobuddies;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

// Entity renderer imports
import com.bossa.geckobuddies.entity.client.LeopardGeckoRenderer;

@Mod(value = GeckoBuddies.MODID, dist = Dist.CLIENT)
public class GeckoBuddiesClient {
    public GeckoBuddiesClient(IEventBus modEventBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modEventBus.addListener(this::onClientSetup);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        GeckoBuddies.LOGGER.info("HELLO FROM CLIENT SETUP");
        GeckoBuddies.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());

        EntityRenderers.register(GeckoBuddies.LEOPARD_GECKO.get(), LeopardGeckoRenderer::new);
        EntityRenderers.register(GeckoBuddies.BEARDED_DRAGON.get(), LeopardGeckoRenderer::new);
        EntityRenderers.register(GeckoBuddies.COLORED_GECKO.get(), LeopardGeckoRenderer::new);
        EntityRenderers.register(GeckoBuddies.TOKAY_GECKO.get(), LeopardGeckoRenderer::new);
    }
}
