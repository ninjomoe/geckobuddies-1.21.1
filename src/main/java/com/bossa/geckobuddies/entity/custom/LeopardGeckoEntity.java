package com.bossa.geckobuddies.entity.custom;

import com.bossa.geckobuddies.GeckoBuddies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.EnumSet;

public class LeopardGeckoEntity extends TamableAnimal implements GeoAnimatable {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final EntityDataAccessor<Boolean> PREVIOUSLY_SLEEPING = SynchedEntityData.defineId(LeopardGeckoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_FLAGS_ID = SynchedEntityData.defineId(LeopardGeckoEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> CLIMBING_WALL_DIRECTION = SynchedEntityData.defineId(LeopardGeckoEntity.class, EntityDataSerializers.INT);

    // Client-side visual rotation tracking
    public float visualClimbRotX = 0;
    public float visualClimbRotY = 0;
    private boolean isFacingDown = false;

    private int chillTicks = 0;

    public LeopardGeckoEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PREVIOUSLY_SLEEPING, false);
        builder.define(DATA_FLAGS_ID, (byte)0);
        builder.define(CLIMBING_WALL_DIRECTION, -1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.15D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    public float getScale() {
        return this.isBaby() ? 0.5F : 1.0F;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.SPIDER_EYE);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return GeckoBuddies.LEOPARD_GECKO.get().create(level);
    }

    @Override
    public double getTick(Object animatable) {
        return this.tickCount;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.25D));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.0D, 10.0F, 2.0F));
        this.goalSelector.addGoal(5, new TemptGoal(this, 1.2D, Ingredient.of(Items.SPIDER_EYE), false));
        this.goalSelector.addGoal(6, new GeckoClimbGoal(this));
        this.goalSelector.addGoal(7, new RandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    public boolean isSleepingTime() {
        long time = this.level().getDayTime() % 24000;
        return time >= 13000 && time <= 23000;
    }

    @Override
    public void tick() {
        super.tick();
        
        if (this.level().isClientSide) {
            updateVisualRotation();
        } else {
            boolean sleeping = isSleepingTime();
            Direction wallDir = sleeping ? null : getAdjacentWall();
            this.setClimbing(wallDir != null);
            this.entityData.set(CLIMBING_WALL_DIRECTION, wallDir != null ? wallDir.get3DDataValue() : -1);

            boolean currentSleeping = isSleepingTime();
            if (currentSleeping != this.entityData.get(PREVIOUSLY_SLEEPING)) {
                this.entityData.set(PREVIOUSLY_SLEEPING, currentSleeping);
            }
        }

        if (isSleepingTime()) {
            if (this.getNavigation().getPath() != null) this.getNavigation().stop();
            this.setDeltaMovement(this.getDeltaMovement().multiply(0, 1, 0));
        }
    }

    private void updateVisualRotation() {
        float targetX = 0;
        float targetY = 0;

        boolean shouldRotateUp = this.isClimbing() && !this.onGround();

        if (shouldRotateUp) {
            Direction dir = getClimbingWallDirection();
            if (dir != null) {
                // Determine if we should face down or up based on Y velocity
                if (this.getDeltaMovement().y < -0.02) {
                    isFacingDown = true;
                } else if (this.getDeltaMovement().y > 0.02) {
                    isFacingDown = false;
                }

                targetX = isFacingDown ? -90f : 90f;

                float desiredYaw;
                switch (dir) {
                    case NORTH: desiredYaw = 180f; break;
                    case SOUTH: desiredYaw = 0f; break;
                    case WEST:  desiredYaw = 90f; break;
                    case EAST:  desiredYaw = 270f; break;
                    default: desiredYaw = this.getYRot();
                }
                targetY = Mth.wrapDegrees(desiredYaw - this.getYRot());
            }
        } else {
            isFacingDown = false;
        }

        this.visualClimbRotX = Mth.lerp(0.15f, this.visualClimbRotX, targetX);
        this.visualClimbRotY = Mth.lerp(0.05f, this.visualClimbRotY, targetY);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    private Direction getAdjacentWall() {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos blockpos = this.blockPosition().relative(direction);
            if (this.level().getBlockState(blockpos).isSolid()) {
                return direction;
            }
        }
        return null;
    }

    @Override
    public boolean onClimbable() {
        return this.isClimbing();
    }

    public boolean isClimbing() {
        return (this.entityData.get(DATA_FLAGS_ID) & 1) != 0;
    }

    public void setClimbing(boolean climbing) {
        byte b0 = this.entityData.get(DATA_FLAGS_ID);
        if (climbing) b0 = (byte)(b0 | 1);
        else b0 = (byte)(b0 & -2);
        this.entityData.set(DATA_FLAGS_ID, b0);
    }

    public Direction getClimbingWallDirection() {
        int value = this.entityData.get(CLIMBING_WALL_DIRECTION);
        return value == -1 ? null : Direction.from3DDataValue(value);
    }

    @Override
    public boolean isImmobile() {
        return super.isImmobile() || isSleepingTime();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null; // Silent when idle
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isSleepingTime()) return InteractionResult.PASS;
        ItemStack itemstack = player.getItemInHand(hand);

        if (this.isFood(itemstack) && this.getAge() == 0 && !this.isInLove() && this.isTame()) {
            this.usePlayerItem(player, hand, itemstack);
            this.setInLove(player);
            return InteractionResult.SUCCESS;
        }

        if (itemstack.is(Items.SPIDER_EYE) && !this.isTame()) {
            if (this.level().isClientSide) return InteractionResult.CONSUME;
            if (!player.getAbilities().instabuild) itemstack.shrink(1);
            if (this.random.nextInt(3) == 0) {
                this.tame(player);
                this.navigation.stop();
                this.setTarget(null);
                this.setOrderedToSit(true);
                this.level().broadcastEntityEvent(this, (byte)7);
            } else {
                this.level().broadcastEntityEvent(this, (byte)6);
            }
            return InteractionResult.SUCCESS;
        }

        if (this.isTame() && this.isOwnedBy(player)) {
            if (!this.level().isClientSide) {
                this.setOrderedToSit(!this.isOrderedToSit());
                this.navigation.stop();
                this.setTarget(null);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        return super.mobInteract(player, hand);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 5, this::predicate)
                .setSoundKeyframeHandler(event -> {}));
    }

    private PlayState predicate(AnimationState<LeopardGeckoEntity> animationState) {
        if (isSleepingTime()) {
            return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.sleep", Animation.LoopType.HOLD_ON_LAST_FRAME));
        }

        if (this.entityData.get(PREVIOUSLY_SLEEPING) && !isSleepingTime()) {
            return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.wake", Animation.LoopType.PLAY_ONCE));
        }

        if (this.isInSittingPose()) {
            return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.sit", Animation.LoopType.LOOP));
        }

        boolean isMovingOnGround = this.getDeltaMovement().horizontalDistanceSqr() > 0.0001D;
        boolean isMovingOnWall = this.isClimbing() && Math.abs(this.getDeltaMovement().y) > 0.01;

        if (isMovingOnGround || isMovingOnWall) {
            return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.walk", Animation.LoopType.LOOP));
        }

        return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.idle", Animation.LoopType.LOOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    // --- Texture Path Methods ---
    public ResourceLocation getNormalTexturePath() {
        return ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/leopard_gecko.png");
    }

    public ResourceLocation getSleepingTexturePath() {
        return ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/leopard_gecko_sleeping.png");
    }

    static class GeckoClimbGoal extends Goal {
        private final LeopardGeckoEntity gecko;
        private BlockPos targetPos;

        public GeckoClimbGoal(LeopardGeckoEntity gecko) {
            this.gecko = gecko;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (gecko.isSleepingTime() || gecko.isOrderedToSit() || gecko.getRandom().nextInt(500) != 0) {
                return false;
            }
            targetPos = findWallPos();
            return targetPos != null;
        }

        @Override
        public boolean canContinueToUse() {
            return targetPos != null && !gecko.getNavigation().isDone() && !gecko.isSleepingTime() && !gecko.isOrderedToSit();
        }

        @Override
        public void start() {
            gecko.getNavigation().moveTo(targetPos.getX(), targetPos.getY(), targetPos.getZ(), 1.0D);
        }

        @Override
        public void tick() {
            if (gecko.isClimbing() && gecko.getRandom().nextInt(40) == 0 && gecko.chillTicks <= 0) {
                gecko.chillTicks = 100 + gecko.getRandom().nextInt(200);
            }

            if (gecko.chillTicks > 0) {
                gecko.chillTicks--;
                gecko.getNavigation().stop();
                gecko.setDeltaMovement(Vec3.ZERO);
            } else if (gecko.getNavigation().isDone() && targetPos != null) {
                 if (!gecko.isClimbing()) {
                     targetPos = targetPos.above(2);
                     gecko.getNavigation().moveTo(targetPos.getX(), targetPos.getY(), targetPos.getZ(), 1.0D);
                 }
            }
        }

        @Nullable
        private BlockPos findWallPos() {
            BlockPos pos = gecko.blockPosition();
            for (int i = 0; i < 10; i++) {
                BlockPos randomPos = pos.offset(gecko.getRandom().nextInt(10) - 5, gecko.getRandom().nextInt(4) - 2, gecko.getRandom().nextInt(10) - 5);
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    if (gecko.level().getBlockState(randomPos.relative(dir)).isSolid()) {
                        return randomPos;
                    }
                }
            }
            return null;
        }
    }
}
