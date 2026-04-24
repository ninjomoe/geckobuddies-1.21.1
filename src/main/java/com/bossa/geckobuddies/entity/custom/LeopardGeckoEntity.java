package com.bossa.geckobuddies.entity.custom;

import com.bossa.geckobuddies.GeckoBuddies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;

public class LeopardGeckoEntity extends TamableAnimal implements GeoAnimatable {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final EntityDataAccessor<Boolean> PREVIOUSLY_SLEEPING = SynchedEntityData.defineId(LeopardGeckoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_FLAGS_ID = SynchedEntityData.defineId(LeopardGeckoEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> CLIMBING_WALL_DIRECTION = SynchedEntityData.defineId(LeopardGeckoEntity.class, EntityDataSerializers.INT);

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
        this.goalSelector.addGoal(6, new RandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public boolean isSleepingTime() {
        long time = this.level().getDayTime() % 24000;
        return time >= 13000 && time <= 23000;
    }

    @Override
    public void tick() {
        super.tick();
        
        if (!this.level().isClientSide) {
            this.setClimbing(this.horizontalCollision);

            if (this.horizontalCollision) {
                Direction wallDirection = null;
                BlockPos pos = this.blockPosition();
                if (this.level().getBlockState(pos.west()).isSolid()) wallDirection = Direction.WEST;
                else if (this.level().getBlockState(pos.east()).isSolid()) wallDirection = Direction.EAST;
                else if (this.level().getBlockState(pos.north()).isSolid()) wallDirection = Direction.NORTH;
                else if (this.level().getBlockState(pos.south()).isSolid()) wallDirection = Direction.SOUTH;

                this.entityData.set(CLIMBING_WALL_DIRECTION, wallDirection != null ? wallDirection.get3DDataValue() : -1);
            } else {
                this.entityData.set(CLIMBING_WALL_DIRECTION, -1);
            }
            
            boolean currentSleeping = isSleepingTime();
            if (currentSleeping != this.entityData.get(PREVIOUSLY_SLEEPING)) {
                this.entityData.set(PREVIOUSLY_SLEEPING, currentSleeping);
            }
        }

        if (isSleepingTime()) {
            if (this.getNavigation().getPath() != null) {
                this.getNavigation().stop();
            }
            this.setDeltaMovement(this.getDeltaMovement().multiply(0, 1, 0)); // Stop horizontal movement
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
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
        if (climbing) {
            b0 = (byte)(b0 | 1);
        } else {
            b0 = (byte)(b0 & -2);
        }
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

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isSleepingTime()) {
            return InteractionResult.PASS;
        }

        ItemStack itemstack = player.getItemInHand(hand);

        if (this.isFood(itemstack) && this.getAge() == 0 && !this.isInLove() && this.isTame()) {
            this.usePlayerItem(player, hand, itemstack);
            this.setInLove(player);
            return InteractionResult.SUCCESS;
        }

        if (itemstack.is(Items.SPIDER_EYE) && !this.isTame()) {
            if (this.level().isClientSide) {
                return InteractionResult.CONSUME;
            } else {
                if (!player.getAbilities().instabuild) {
                    itemstack.shrink(1);
                }

                if (this.random.nextInt(3) == 0) { // 1 in 3 chance to tame
                    this.tame(player);
                    this.navigation.stop();
                    this.setTarget(null);
                    this.setOrderedToSit(true);
                    this.level().broadcastEntityEvent(this, (byte)7); // Hearts
                } else {
                    this.level().broadcastEntityEvent(this, (byte)6); // Smoke
                }

                return InteractionResult.SUCCESS;
            }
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
        controllers.add(new AnimationController<>(this, "controller", 5, this::predicate));
    }

    private PlayState predicate(AnimationState<LeopardGeckoEntity> animationState) {
        boolean isSleeping = isSleepingTime();
        
        if (isSleeping) {
            return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.sleep", Animation.LoopType.HOLD_ON_LAST_FRAME));
        }

        if (this.entityData.get(PREVIOUSLY_SLEEPING) && !isSleeping) {
            return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.wake", Animation.LoopType.PLAY_ONCE));
        }

        if (this.isInSittingPose()) {
            return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.sit", Animation.LoopType.LOOP));
        }

        // Use more robust movement detection for ground and climbing
        boolean isMovingOnGround = this.getDeltaMovement().horizontalDistanceSqr() > 0.0001D; // Lower threshold for slow movement
        boolean isClimbingAndMoving = this.isClimbing() && Math.abs(this.getDeltaMovement().y) > 0.01;

        if (isMovingOnGround || isClimbingAndMoving) {
            return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.walk", Animation.LoopType.LOOP));
        }

        return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.idle", Animation.LoopType.LOOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
