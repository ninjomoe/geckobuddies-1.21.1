package com.bossa.geckobuddies.entity.custom;

import com.bossa.geckobuddies.GeckoBuddies;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public class BeardedDragonEntity extends LeopardGeckoEntity {

    public BeardedDragonEntity(EntityType<? extends LeopardGeckoEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return GeckoBuddies.BEARDED_DRAGON.get().create(level);
    }

    @Override
    public ResourceLocation getNormalTexturePath() {
        return ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/bearded_dragon.png");
    }

    @Override
    public ResourceLocation getSleepingTexturePath() {
        return ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/bearded_dragon_sleeping.png");
    }
}
