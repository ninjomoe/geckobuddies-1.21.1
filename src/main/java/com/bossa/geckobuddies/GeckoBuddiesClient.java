package com.bossa.geckobuddies;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

// Entity renderer imports
import com.bossa.geckobuddies.entity.client.LeopardGeckoRenderer;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = GeckoBuddies.MODID, dist = Dist.CLIENT)
// You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
@EventBusSubscriber(modid = GeckoBuddies.MODID, value = Dist.CLIENT)
public class GeckoBuddiesClient {
    public GeckoBuddiesClient(ModContainer container) {
        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        // Do not forget to add translations for your config options to the en_us.json file.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        // Some client setup code
        GeckoBuddies.LOGGER.info("HELLO FROM CLIENT SETUP");
        GeckoBuddies.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());

        // Register entity renderers
        EntityRenderers.register(GeckoBuddies.LEOPARD_GECKO.get(), LeopardGeckoRenderer::new);
    }
}
