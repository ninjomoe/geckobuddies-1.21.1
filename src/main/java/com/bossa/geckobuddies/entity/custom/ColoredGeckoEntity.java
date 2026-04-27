package com.bossa.geckobuddies.entity.custom;

import com.bossa.geckobuddies.GeckoBuddies;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public class ColoredGeckoEntity extends LeopardGeckoEntity {

    public ColoredGeckoEntity(EntityType<? extends LeopardGeckoEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return GeckoBuddies.COLORED_GECKO.get().create(level);
    }

    @Override
    public ResourceLocation getNormalTexturePath() {
        return this.getVariant() == 1 ? 
                ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/yellow_colored_gecko.png") :
                ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/black_colored_gecko.png");
    }

    @Override
    public ResourceLocation getSleepingTexturePath() {
        return this.getVariant() == 1 ? 
                ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/yellow_colored_gecko_sleeping.png") :
                ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/black_colored_gecko_sleeping.png");
    }
}
