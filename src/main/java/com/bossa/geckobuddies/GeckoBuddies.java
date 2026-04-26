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

// Entity imports
import com.bossa.geckobuddies.entity.custom.*;
import com.bossa.geckobuddies.sound.ModSounds;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

@Mod(GeckoBuddies.MODID)
public class GeckoBuddies {
    public static final String MODID = "geckobuddies";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);

    // Entities
    public static final DeferredHolder<EntityType<?>, EntityType<LeopardGeckoEntity>> LEOPARD_GECKO = ENTITY_TYPES.register("leopard_gecko", 
            () -> EntityType.Builder.of(LeopardGeckoEntity::new, MobCategory.CREATURE)
            .sized(0.25f, 0.6f) 
            .build("leopard_gecko"));

    public static final DeferredHolder<EntityType<?>, EntityType<BeardedDragonEntity>> BEARDED_DRAGON = ENTITY_TYPES.register("bearded_dragon", 
            () -> EntityType.Builder.of(BeardedDragonEntity::new, MobCategory.CREATURE)
            .sized(0.25f, 0.6f) 
            .build("bearded_dragon"));

    public static final DeferredHolder<EntityType<?>, EntityType<ColoredGeckoEntity>> COLORED_GECKO = ENTITY_TYPES.register("colored_gecko", 
            () -> EntityType.Builder.of(ColoredGeckoEntity::new, MobCategory.CREATURE)
            .sized(0.25f, 0.6f) 
            .build("colored_gecko"));

    public static final DeferredHolder<EntityType<?>, EntityType<TokayGeckoEntity>> TOKAY_GECKO = ENTITY_TYPES.register("tokay_gecko", 
            () -> EntityType.Builder.of(TokayGeckoEntity::new, MobCategory.CREATURE)
            .sized(0.25f, 0.6f) 
            .build("tokay_gecko"));

    // Spawn Eggs
    public static final DeferredItem<Item> LEOPARD_GECKO_SPAWN_EGG = ITEMS.register("leopard_gecko_spawn_egg", 
            () -> new DeferredSpawnEggItem(LEOPARD_GECKO, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));

    public static final DeferredItem<Item> BEARDED_DRAGON_SPAWN_EGG = ITEMS.register("bearded_dragon_spawn_egg", 
            () -> new DeferredSpawnEggItem(BEARDED_DRAGON, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));

    public static final DeferredItem<Item> COLORED_GECKO_SPAWN_EGG = ITEMS.register("colored_gecko_spawn_egg", 
            () -> new DeferredSpawnEggItem(COLORED_GECKO, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));

    public static final DeferredItem<Item> TOKAY_GECKO_SPAWN_EGG = ITEMS.register("tokay_gecko_spawn_egg", 
            () -> new DeferredSpawnEggItem(TOKAY_GECKO, 0xFFFFFF, 0xFFFFFF, new Item.Properties()));

    // Creative Tab
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GECKO_TAB = CREATIVE_MODE_TABS.register("gecko_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.gecko_tab"))
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> LEOPARD_GECKO_SPAWN_EGG.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(LEOPARD_GECKO_SPAWN_EGG.get());
                output.accept(BEARDED_DRAGON_SPAWN_EGG.get());
                output.accept(COLORED_GECKO_SPAWN_EGG.get());
                output.accept(TOKAY_GECKO_SPAWN_EGG.get());
            }).build());

    public GeckoBuddies(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        
        ModSounds.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
        modEventBus.addListener(this::registerAttributes);
        modEventBus.addListener(this::registerSpawnPlacements);
        modEventBus.addListener(this::addCreative);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {}

    private void addCreative(BuildCreativeModeTabContentsEvent event) {}

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {}

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(LEOPARD_GECKO.get(), LeopardGeckoEntity.createAttributes().build());
        event.put(BEARDED_DRAGON.get(), BeardedDragonEntity.createAttributes().build());
        event.put(COLORED_GECKO.get(), ColoredGeckoEntity.createAttributes().build());
        event.put(TOKAY_GECKO.get(), TokayGeckoEntity.createAttributes().build());
    }

    private void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(LEOPARD_GECKO.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LeopardGeckoEntity::canSpawn, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(BEARDED_DRAGON.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LeopardGeckoEntity::canSpawn, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(COLORED_GECKO.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LeopardGeckoEntity::canSpawn, RegisterSpawnPlacementsEvent.Operation.OR);
        event.register(TOKAY_GECKO.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LeopardGeckoEntity::canSpawn, RegisterSpawnPlacementsEvent.Operation.OR);
    }
}
