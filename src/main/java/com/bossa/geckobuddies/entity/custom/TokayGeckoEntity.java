package com.bossa.geckobuddies.entity.custom;

import com.bossa.geckobuddies.GeckoBuddies;
import com.bossa.geckobuddies.sound.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public class TokayGeckoEntity extends LeopardGeckoEntity {

    public TokayGeckoEntity(EntityType<? extends LeopardGeckoEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return GeckoBuddies.TOKAY_GECKO.get().create(level);
    }

    @Override
    public ResourceLocation getNormalTexturePath() {
        return ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/tokay_gecko.png");
    }

    @Override
    public ResourceLocation getSleepingTexturePath() {
        return ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/tokay_gecko_sleeping.png");
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.TOKAY_GECKO_IDLE.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F; // Reduces overall volume (including idle sounds) by 50%
    }
}
