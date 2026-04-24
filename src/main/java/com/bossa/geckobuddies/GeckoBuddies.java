package com.bossa.geckobuddies;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

// GeckoLib import
import software.bernie.geckolib.GeckoLib;

// Entity imports
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import com.bossa.geckobuddies.entity.custom.LeopardGeckoEntity;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(GeckoBuddies.MODID)
public class GeckoBuddies {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "geckobuddies";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();
    // Create a Deferred Register to hold Blocks which will all be registered under the "geckobuddies" namespace
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    // Create a Deferred Register to hold Items which will all be registered under the "geckobuddies" namespace
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "geckobuddies" namespace
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    // Create a Deferred Register to hold EntityTypes which will all be registered under the "geckobuddies" namespace
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);

    // Register the Leopard Gecko entity first so we can use it in the spawn egg
    public static final DeferredHolder<EntityType<?>, EntityType<LeopardGeckoEntity>> LEOPARD_GECKO = ENTITY_TYPES.register("leopard_gecko", () -> EntityType.Builder.of(LeopardGeckoEntity::new, MobCategory.CREATURE)
            .sized(0.3f, 0.2f) // Hitbox reduced from 0.6x0.4 to 0.3x0.2
            .build("leopard_gecko"));

    // Create Leopard Gecko Spawn Egg using DeferredSpawnEggItem. 
    // Setting colors to 0xFFFFFF (white) ensures the custom texture is not tinted.
    public static final DeferredItem<Item> LEOPARD_GECKO_SPAWN_EGG = ITEMS.register("leopard_gecko_spawn_egg", 
            () -> new DeferredSpawnEggItem(LEOPARD_GECKO, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));

    // Creates a creative tab with the id "geckobuddies:gecko_tab" for the gecko spawn egg
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GECKO_TAB = CREATIVE_MODE_TABS.register("gecko_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.gecko_tab"))
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> LEOPARD_GECKO_SPAWN_EGG.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(LEOPARD_GECKO_SPAWN_EGG.get());
            }).build());

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public GeckoBuddies(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register the Deferred Register to the mod event bus so blocks get registered
        BLOCKS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so items get registered
        ITEMS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so tabs get registered
        CREATIVE_MODE_TABS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so entity types get registered
        ENTITY_TYPES.register(modEventBus);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (GeckoBuddies) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);

        // Register entity attributes
        modEventBus.addListener(this::registerAttributes);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");

        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }

        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());

        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        // Example method - can be removed if not needed
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");
    }

    // Register entity attributes
    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(LEOPARD_GECKO.get(), LeopardGeckoEntity.createAttributes().build());
    }
}
