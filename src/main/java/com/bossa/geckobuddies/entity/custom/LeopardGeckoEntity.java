package com.bossa.geckobuddies.entity.custom;

import com.bossa.geckobuddies.GeckoBuddies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

// Import for PathType
import net.minecraft.world.level.pathfinder.PathType;


@SuppressWarnings("resource")
public class LeopardGeckoEntity extends TamableAnimal implements GeoAnimatable {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final EntityDataAccessor<Boolean> PREVIOUSLY_SLEEPING = SynchedEntityData.defineId(LeopardGeckoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_FLAGS_ID = SynchedEntityData.defineId(LeopardGeckoEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> CLIMBING_WALL_DIRECTION = SynchedEntityData.defineId(LeopardGeckoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(LeopardGeckoEntity.class, EntityDataSerializers.INT);

    // Client-side visual rotation tracking
    public float visualClimbRotX = 0;
    public float visualClimbRotY = 0;
    public float visualClimbRotZ = 0;
    public boolean forceClimb = false;

    private int climbCooldown; // New field for cooldown
    private boolean wasActivelyClimbing; // New field to track active climbing state for hitbox refresh
    private boolean goalDrivenClimbing; // Whether climbing is controlled by the goal

    public LeopardGeckoEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
        // Set pathfinding to consider water as traversable
        this.setPathfindingMalus(PathType.WATER, 0.0F);
    }

    @Override
    protected void defineSynchedData(@Nonnull SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PREVIOUSLY_SLEEPING, false);
        builder.define(DATA_FLAGS_ID, (byte)0);
        builder.define(CLIMBING_WALL_DIRECTION, -1);
        builder.define(VARIANT, 0);
    }

    @Override
    public void addAdditionalSaveData(@Nonnull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("Variant", this.getVariant());
        compound.putInt("ClimbCooldown", this.climbCooldown); // Save cooldown
    }

    @Override
    public void readAdditionalSaveData(@Nonnull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setVariant(compound.getInt("Variant"));
        this.climbCooldown = compound.getInt("ClimbCooldown"); // Load cooldown
    }

    @Override
    public @Nonnull SpawnGroupData finalizeSpawn(@Nonnull ServerLevelAccessor level, @Nonnull DifficultyInstance difficulty, @Nonnull MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        this.setVariant(this.random.nextInt(2));
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }


    public int getVariant() {
        return this.entityData.get(VARIANT);
    }

    public void setVariant(int variant) {
        this.entityData.set(VARIANT, variant);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.15D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @SuppressWarnings("unused")
    public static boolean canSpawn(EntityType<? extends Animal> entityType, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getRawBrightness(pos, 0) >= 8 && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    public float getScale() {
        return this.isBaby() ? 0.5F : 1.0F;
    }

    @Override
    protected @Nonnull PathNavigation createNavigation(@Nonnull Level level) {
        // Keep WallClimberNavigation for land and wall climbing
        return new WallClimberNavigation(this, level);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.SPIDER_EYE);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(@Nonnull ServerLevel level, @Nonnull AgeableMob otherParent) {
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

        // Add swimming goals with appropriate priorities
        this.goalSelector.addGoal(6, new TryFindWaterGoal(this)); // Same priority as GeckoClimbGoal, will run if canUse() is true
        this.goalSelector.addGoal(6, new GeckoClimbGoal(this)); // Existing goal
        this.goalSelector.addGoal(7, new RandomSwimmingGoal(this, 1.0D, 40)); // Same priority as RandomStrollGoal, will run if canUse() is true
        this.goalSelector.addGoal(7, new RandomStrollGoal(this, 1.0D)); // Existing goal
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this)); // Existing goal
    }


    @SuppressWarnings("resource")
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
            // Anti-clumping push away
            List<LeopardGeckoEntity> others = this.level().getEntitiesOfClass(LeopardGeckoEntity.class, this.getBoundingBox().inflate(0.05D));
            for (LeopardGeckoEntity other : others) {
                if (other != this) {
                    Vec3 pushVec = this.position().subtract(other.position()).normalize().scale(0.02D);
                    this.setDeltaMovement(this.getDeltaMovement().add(pushVec.x, 0, pushVec.z));
                }
            }

            boolean sleeping = isSleepingTime();
            List<Direction> walls = getAdjacentWalls();
            // Check if being tempted by a player with spider eye
            boolean isBeingTempted = false;
            List<Player> nearbyPlayers = this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(8.0D));
            for (Player player : nearbyPlayers) {
                ItemStack heldItem = player.getMainHandItem();
                if (heldItem.is(Items.SPIDER_EYE)) {
                    isBeingTempted = true;
                    break;
                }
            }
            
            // Climbing is controlled by goal-driven mode or when being tempted
            if (goalDrivenClimbing) {
                // In goal-driven mode, climbing is controlled by the goal
                // But if sleeping, always stop climbing
                if (sleeping) {
                    this.setClimbing(false);
                }
            } else if (isBeingTempted) {
                // When being tempted with food, allow climbing to follow the player
                this.setClimbing(!sleeping && !walls.isEmpty());
            } else {
                // In normal mode, geckos stay on the ground
                this.setClimbing(false);
            }

            if (!walls.isEmpty() && !sleeping) {
                Direction bestWall = walls.get(0);
                float bestDiff = Float.MAX_VALUE;
                for (Direction wall : walls) {
                    float diff = Math.abs(Mth.wrapDegrees(this.getYRot() - getYawForDirection(wall)));
                    if (diff < bestDiff) {
                        bestDiff = diff;
                        bestWall = wall;
                    }
                }

                this.entityData.set(CLIMBING_WALL_DIRECTION, bestWall.get3DDataValue());

                if (!this.onGround()) {
                    float targetYaw = getYawForDirection(bestWall);
                    this.setYRot(targetYaw);
                    this.setYHeadRot(targetYaw);
                    this.yBodyRot = targetYaw;
                }
            } else {
                this.entityData.set(CLIMBING_WALL_DIRECTION, -1);
            }

            boolean currentSleeping = isSleepingTime();
            if (currentSleeping != this.entityData.get(PREVIOUSLY_SLEEPING)) {
                this.entityData.set(PREVIOUSLY_SLEEPING, currentSleeping);
            }

            // Prevent drowning
            if (this.isInWater()) {
                this.setAirSupply(this.getMaxAirSupply());
            }

            // Detect if the "actively climbing" state changed to update hitbox
            boolean activelyClimbing = this.isClimbing() && !this.onGround();
            if (activelyClimbing != this.wasActivelyClimbing) {
                this.wasActivelyClimbing = activelyClimbing;
                this.refreshDimensions();
            }

            if (this.climbCooldown > 0) this.climbCooldown--; // Decrement cooldown
        }

        if (isSleepingTime()) {
            if (this.getNavigation().getPath() != null) this.getNavigation().stop();
            this.setDeltaMovement(this.getDeltaMovement().multiply(0, 1, 0));
        }

    }

    // Returns the yaw angle for the ENTITY to face with its BELLY towards the given direction
    private float getYawForDirection(Direction dir) {
        return switch (dir) {
            case NORTH -> 180f; // Entity faces North (front to North wall)
            case SOUTH -> 0f;   // Entity faces South (front to South wall)
            case WEST -> 90f;   // Entity faces West (front to West wall)
            case EAST -> 270f;  // Entity faces East (front to East wall)
            default -> 0f;
        };
    }

    private void updateVisualRotation() {
        float targetX = 0;
        float targetY = 0;
        float targetZ = 0;

        boolean shouldRotateUp = this.isClimbing() && !this.onGround();

        if (shouldRotateUp) {
            Direction dir = getClimbingWallDirection();
            if (dir != null) {
                if (this.getDeltaMovement().y < -0.05) { // Moving down
                    targetX = -90f; // Flip Y by 180 to keep belly to wall when head is down
                    targetY = 180f;
                    targetZ = 0f;
                } else { // Moving up or stationary
                    targetX = 90f; // Head up
                    targetY = 0f;  // Normal orientation
                    targetZ = 0f;
                }
            }
        } else {
            targetX = 0f;
            targetY = 0f;
            targetZ = 0f;
        }

        this.visualClimbRotX = Mth.lerp(0.3f, this.visualClimbRotX, targetX);

        float yDiff = Mth.wrapDegrees(targetY - this.visualClimbRotY);
        this.visualClimbRotY += yDiff * 0.3f;

        float zDiff = Mth.wrapDegrees(targetZ - this.visualClimbRotZ);
        this.visualClimbRotZ += zDiff * 0.3f;
    }


    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, @Nullable DamageSource source) {
        return false;
    }

    private List<Direction> getAdjacentWalls() {
        List<Direction> walls = new ArrayList<>();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (this.level().getBlockState(this.blockPosition().relative(direction)).isCollisionShapeFullBlock(this.level(), this.blockPosition().relative(direction))) {
                walls.add(direction);
            }
        }
        return walls;
    }

    @Override
    public boolean onClimbable() {
        return this.isClimbing();
    }

    public boolean isClimbing() {
        return (this.entityData.get(DATA_FLAGS_ID) & 1) != 0;
    }

    @Override
    public @Nonnull EntityDimensions getDefaultDimensions(@Nonnull Pose pose) {
        EntityDimensions baseDimensions = super.getDefaultDimensions(pose);
        // Only apply taller hitbox if actively climbing (on wall and not on ground)
        if (this.isClimbing() && !this.onGround()) {
            return EntityDimensions.scalable(baseDimensions.width(), baseDimensions.height() + 0.5F);
        }
        return baseDimensions;
    }


    public void setClimbing(boolean climbing) {
        byte b0 = this.entityData.get(DATA_FLAGS_ID);
        byte b1;
        if (climbing) b1 = (byte)(b0 | 1);
        else b1 = (byte)(b0 & -2);

        if (b0 != b1) { // Only update if the state actually changes
            this.entityData.set(DATA_FLAGS_ID, b1);
            // refreshDimensions() is now handled in tick() based on wasActivelyClimbing
        }
    }

    public void setGoalDrivenClimbing(boolean value) {
        this.goalDrivenClimbing = value;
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
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(@Nullable DamageSource damageSource) {
        return SoundEvents.AXOLOTL_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AXOLOTL_DEATH;
    }

    @Override
    public @Nonnull InteractionResult mobInteract(@Nonnull Player player, @Nonnull InteractionHand hand) {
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

    private PlayState predicate(software.bernie.geckolib.animation.AnimationState<LeopardGeckoEntity> animationState) {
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
        boolean isMovingInWater = this.isInWater() && this.getDeltaMovement().horizontalDistanceSqr() > 0.0001D;


        if (isMovingOnGround || isMovingOnWall || isMovingInWater) {
            return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.walk", Animation.LoopType.LOOP));
        }

        return animationState.setAndContinue(RawAnimation.begin().then("animation.sf_nba.lizard.idle", Animation.LoopType.LOOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    // --- Axolotl-like swimming logic ---
    // Removed @Override public boolean canBreatheUnderwater() { return true; }

    @SuppressWarnings("deprecation")
    @Override
    public boolean isPushedByFluid() {
        return false; // Axolotls are not pushed by fluid
    }

    @Override
    public void travel(@Nonnull Vec3 pTravelVector) {
        if (this.isEffectiveAi() && this.isInWater()) {
            // Apply buoyancy
            this.setDeltaMovement(this.getDeltaMovement().add(0.0D, 0.03D, 0.0D)); // Axolotl-like buoyancy

            // Get the current movement speed attribute
            float speed = this.getSpeed() * 0.25F; // This is the movement speed attribute, scaled down for water

            // Apply movement relative to the entity's orientation and input vector
            // pTravelVector.y will be non-zero if the AI wants to move up/down
            this.moveRelative(speed, pTravelVector);

            // Move the entity based on the calculated delta movement
            this.move(MoverType.SELF, this.getDeltaMovement());

            // Apply drag/friction in water
            // Axolotls have a specific drag, often around 0.9D
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));

            // If there's no vertical input from AI, gently reduce vertical velocity
            // This prevents them from floating up indefinitely or sinking too fast when idle
            if (pTravelVector.y == 0.0D && this.getTarget() == null) {
                this.setDeltaMovement(this.getDeltaMovement().multiply(1.0D, 0.9D, 1.0D));
            }

        } else {
            super.travel(pTravelVector);
        }
    }

    // --- Texture Path Methods ---
    public ResourceLocation getNormalTexturePath() {
        return this.getVariant() == 1 ?
                ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/white_leopard_gecko.png") :
                ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/leopard_gecko.png");
    }

    public ResourceLocation getSleepingTexturePath() {
        return this.getVariant() == 1 ?
                ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/white_leopard_gecko_sleeping.png") :
                ResourceLocation.fromNamespaceAndPath(GeckoBuddies.MODID, "textures/entity/leopard_gecko_sleeping.png");
    }

    static class GeckoClimbGoal extends Goal {
        private final LeopardGeckoEntity gecko;
        private BlockPos targetWallPos;      // The wall position to climb
        private BlockPos groundTargetPos;    // The ground position to climb down to
        private int chillDuration;
        private ClimbPhase currentPhase = ClimbPhase.IDLE;
        private int timer;

        private enum ClimbPhase {
            IDLE,           // Not doing anything
            APPROACH,       // Moving towards the wall
            CLIMB_UP,       // Climbing up the wall
            CHILL,          // Resting at the top
            CLIMB_DOWN,     // Climbing down to ground
            RETURN_GROUND   // Moving back to ground level away from wall
        }

        public GeckoClimbGoal(LeopardGeckoEntity gecko) {
            this.gecko = gecko;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            // Only activate when cooldown is done and gecko is idle
            if (gecko.isSleepingTime() || gecko.isOrderedToSit() || gecko.isInWater()) {
                return false;
            }
            
            // Don't climb if the gecko is interested in something (being tamed, following owner, etc.)
            if (gecko.getTarget() != null || gecko.getLastHurtByMob() != null) {
                return false;
            }
            
            if (gecko.climbCooldown > 0) {
                return false;
            }

            // Find a suitable wall position to climb
            targetWallPos = findWallPos();
            if (targetWallPos == null) return false;

            // Check if other geckos are already there
            List<LeopardGeckoEntity> buddies = gecko.level().getEntitiesOfClass(LeopardGeckoEntity.class,
                    new net.minecraft.world.phys.AABB(targetWallPos).inflate(1.5D));
            if (buddies.size() > 1) {
                return false;
            }

            return true;
        }

        @Override
        public boolean canContinueToUse() {
            if (gecko.isSleepingTime() || gecko.isOrderedToSit() || gecko.isInWater()) {
                return false;
            }
            return currentPhase != ClimbPhase.IDLE;
        }

        @Override
        public void start() {
            gecko.setGoalDrivenClimbing(true);
            currentPhase = ClimbPhase.APPROACH;
            gecko.getNavigation().moveTo(targetWallPos.getX(), targetWallPos.getY(), targetWallPos.getZ(), 1.0D);
            timer = 0;
        }

        @Override
        public void tick() {
            timer++;

            switch (currentPhase) {
                case APPROACH:
                    // Enable climbing when approaching the wall
                    gecko.setClimbing(true);
                    
                    // Check if we've reached the wall position
                    if (gecko.getNavigation().isDone() || gecko.distanceToSqr(targetWallPos.getX() + 0.5, targetWallPos.getY(), targetWallPos.getZ() + 0.5) < 2.0) {
                        // Check if we're adjacent to a wall
                        if (!gecko.getAdjacentWalls().isEmpty()) {
                            currentPhase = ClimbPhase.CLIMB_UP;
                            // Set target higher up the wall
                            targetWallPos = targetWallPos.above(3 + gecko.getRandom().nextInt(4));
                            gecko.getNavigation().moveTo(targetWallPos.getX(), targetWallPos.getY(), targetWallPos.getZ(), 1.0D);
                        } else {
                            // Can't find wall, abort
                            stop();
                        }
                    }
                    break;

                case CLIMB_UP:
                    // Keep climbing flag active
                    gecko.setClimbing(true);
                    
                    // Give a small upward boost to help climbing
                    if (gecko.onGround() && !gecko.getAdjacentWalls().isEmpty()) {
                        gecko.setDeltaMovement(gecko.getDeltaMovement().add(0, 0.3, 0));
                    }
                    
                    // Check if we've reached the target height
                    if (gecko.blockPosition().getY() >= targetWallPos.getY() - 1 || timer > 600) { // 30 seconds max climb
                        // Start chilling
                        chillDuration = 100 + gecko.getRandom().nextInt(1100); // 5-60 seconds (100-1200 ticks)
                        currentPhase = ClimbPhase.CHILL;
                        gecko.getNavigation().stop();
                        gecko.setDeltaMovement(Vec3.ZERO);
                    }
                    break;

                case CHILL:
                    // Keep climbing flag active to stay on wall
                    gecko.setClimbing(true);
                    gecko.getNavigation().stop();
                    gecko.setDeltaMovement(Vec3.ZERO);
                    
                    chillDuration--;
                    if (chillDuration <= 0) {
                        // Time to climb down - find a ground position
                        groundTargetPos = findGroundPosition();
                        if (groundTargetPos != null) {
                            currentPhase = ClimbPhase.CLIMB_DOWN;
                            gecko.getNavigation().moveTo(groundTargetPos.getX(), groundTargetPos.getY(), groundTargetPos.getZ(), 1.0D);
                        } else {
                            // Can't find ground, just stop
                            stop();
                        }
                    }
                    break;

                case CLIMB_DOWN:
                    // Keep climbing while descending
                    gecko.setClimbing(true);
                    
                    // Check if we've reached near ground level
                    if (gecko.onGround() || gecko.blockPosition().getY() <= groundTargetPos.getY() + 1) {
                        currentPhase = ClimbPhase.RETURN_GROUND;
                        gecko.getNavigation().moveTo(groundTargetPos.getX(), groundTargetPos.getY(), groundTargetPos.getZ(), 1.0D);
                    }
                    break;

                case RETURN_GROUND:
                    // Still climbing but moving away from wall on ground
                    gecko.setClimbing(true);
                    
                    if (gecko.getNavigation().isDone() || gecko.distanceToSqr(groundTargetPos.getX() + 0.5, groundTargetPos.getY(), groundTargetPos.getZ() + 0.5) < 2.0) {
                        stop();
                    }
                    break;

                case IDLE:
                default:
                    break;
            }
        }

        @Override
        public void stop() {
            gecko.setGoalDrivenClimbing(false);
            gecko.setClimbing(false);
            gecko.forceClimb = false;
            gecko.getNavigation().stop();
            currentPhase = ClimbPhase.IDLE;
            chillDuration = 0;
            
            // Set cooldown: ~5 minutes (6000 ticks = 5 minutes at 20 ticks/second)
            gecko.climbCooldown = 6000;
            
            super.stop();
        }

        @Nullable
        private BlockPos findWallPos() {
            BlockPos pos = gecko.blockPosition();
            // Search for a wall position to climb
            for (int i = 0; i < 30; i++) {
                BlockPos randomPos = pos.offset(gecko.getRandom().nextInt(8) - 4, 0, gecko.getRandom().nextInt(8) - 4);
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos wallPos = randomPos.relative(dir);
                    if (gecko.level().getBlockState(wallPos).isCollisionShapeFullBlock(gecko.level(), wallPos)) {
                        // Check if there's space above to climb
                        boolean hasSpaceAbove = true;
                        for (int y = 1; y <= 5; y++) {
                            if (!gecko.level().isEmptyBlock(randomPos.above(y))) {
                                hasSpaceAbove = false;
                                break;
                            }
                        }
                        if (hasSpaceAbove) {
                            return randomPos;
                        }
                    }
                }
            }
            return null;
        }

        @Nullable
        private BlockPos findGroundPosition() {
            BlockPos pos = gecko.blockPosition();
            // Find a ground position near the gecko to return to
            for (int i = 0; i < 20; i++) {
                BlockPos randomPos = pos.offset(gecko.getRandom().nextInt(6) - 3, -gecko.getRandom().nextInt(10), gecko.getRandom().nextInt(6) - 3);
                
                // Check if this position has a solid block below it (ground)
                if (randomPos.getY() > 0) {
                    BlockPos below = randomPos.below();
                    if (gecko.level().getBlockState(below).isFaceSturdy(gecko.level(), below, Direction.UP)) {
                        // Check if the position itself is walkable (air or passable)
                        if (gecko.level().isEmptyBlock(randomPos) || gecko.level().getBlockState(randomPos).canBeReplaced()) {
                            return randomPos;
                        }
                    }
                }
            }
            // Fallback: just return a position below the current location
            for (int y = pos.getY() - 1; y > 0; y--) {
                BlockPos checkPos = new BlockPos(pos.getX(), y, pos.getZ());
                if (gecko.level().getBlockState(checkPos.below()).isFaceSturdy(gecko.level(), checkPos.below(), Direction.UP)) {
                    return checkPos;
                }
            }
            return pos.below(5); // Last resort fallback
        }
    }
}