package com.nexolith.supersuits.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class DropPodEntity extends Entity implements GeoEntity {
  public enum State {
    FALLING,
    LANDED,
    DEPARTING,
  }

  private static final EntityDataAccessor<Byte> STATE =
    SynchedEntityData.defineId(DropPodEntity.class, EntityDataSerializers.BYTE);
  private static final EntityDataAccessor<Long> STATE_START =
    SynchedEntityData.defineId(DropPodEntity.class, EntityDataSerializers.LONG);

  // Tick timings, matched to the animation lengths
  private static final int OPEN_SOUND = 20; // after land (1.0s)
  private static final int EJECT_START = 50; // + open (1.5s)
  private static final int CLAMPS_RELEASE = 78; // eject 1.4s in
  public static final int READY = 86; // + eject (1.8s)
  private static final int RISE_START = 44; // close (1.6s) + depart (0.6s)
  private static final int DESPAWN = RISE_START + 100;

  private static final RawAnimation FALLING_ANIM =
    RawAnimation.begin().thenLoop("falling");
  private static final RawAnimation LANDED_ANIM = RawAnimation.begin()
    .thenPlay("land")
    .thenPlay("open")
    .thenPlay("eject")
    .thenLoop("idle_open");
  private static final RawAnimation DEPART_ANIM = RawAnimation.begin()
    .thenPlay("close")
    .thenPlay("depart")
    .thenLoop("thrust");

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);

  public DropPodEntity(EntityType<? extends DropPodEntity> type, Level level) {
    super(type, level);
  }

  /** Drops a pod 5 blocks in front of the player, facing them. */
  public static DropPodEntity deploy(ServerPlayer player) {
    ServerLevel level = player.serverLevel();
    Vec3 target = player
      .position()
      .add(Vec3.directionFromRotation(0, player.getYRot()).scale(5));

    // Climb up to 60 blocks until something solid is in the way
    BlockPos.MutableBlockPos pos = BlockPos.containing(target).mutable();
    int top = pos.getY();
    for (int i = 0; i < 60; i++) {
      pos.move(Direction.UP);
      if (
        !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
      ) break;
      top = pos.getY();
    }

    DropPodEntity pod = new DropPodEntity(ModEntities.DROP_POD.get(), level);
    pod.moveTo(
      target.x,
      Math.max(target.y, top - 5),
      target.z,
      player.getYRot() + 180f,
      0f
    );
    pod.setDeltaMovement(0, -1.5, 0);
    level.addFreshEntity(pod);
    return pod;
  }

  // ---------- state ----------

  public State getState() {
    return State.values()[entityData.get(STATE)];
  }

  private void setState(State state) {
    entityData.set(STATE, (byte) state.ordinal());
    entityData.set(STATE_START, level().getGameTime());
  }

  public int stateTicks() {
    return (int) (level().getGameTime() - entityData.get(STATE_START));
  }

  public boolean isReady() {
    return getState() == State.LANDED && stateTicks() >= READY;
  }

  public void startDeparture() {
    setState(State.DEPARTING);
    sound(SoundEvents.PISTON_CONTRACT, 1f, 0.7f);
  }

  // ---------- ticking ----------

  @Override
  public void tick() {
    super.tick();
    switch (getState()) {
      case FALLING -> tickFalling();
      case LANDED -> tickLanded();
      case DEPARTING -> tickDeparting();
    }
  }

  private void tickFalling() {
    setDeltaMovement(0, Math.max(getDeltaMovement().y - 0.08, -2.5), 0);
    move(MoverType.SELF, getDeltaMovement());

    if (level().isClientSide) {
      thrusterParticles();
    } else if (onGround()) {
      land();
    }
  }

  private void land() {
    setDeltaMovement(Vec3.ZERO);
    setState(State.LANDED);

    ServerLevel level = (ServerLevel) level();
    var ground = level.getBlockState(blockPosition().below());
    level.sendParticles(
      new BlockParticleOption(ParticleTypes.BLOCK, ground),
      getX(),
      getY() + 0.2,
      getZ(),
      120,
      2.0,
      0.2,
      2.0,
      0.25
    );
    level.sendParticles(
      ParticleTypes.CAMPFIRE_COSY_SMOKE,
      getX(),
      getY() + 0.5,
      getZ(),
      25,
      1.8,
      0.3,
      1.8,
      0.03
    );
    level.sendParticles(
      ParticleTypes.EXPLOSION,
      getX(),
      getY() + 0.5,
      getZ(),
      3,
      1.2,
      0.2,
      1.2,
      0
    );
    level.playSound(
      null,
      getX(),
      getY(),
      getZ(),
      SoundEvents.GENERIC_EXPLODE,
      SoundSource.NEUTRAL,
      1.2f,
      1.3f
    );
  }

  private void tickLanded() {
    if (level().isClientSide) return;
    int t = stateTicks();
    if (t == OPEN_SOUND) sound(SoundEvents.PISTON_CONTRACT, 1f, 0.6f);
    if (t == OPEN_SOUND + 8) sound(SoundEvents.IRON_DOOR_OPEN, 1f, 0.7f);
    if (t == EJECT_START) sound(SoundEvents.PISTON_EXTEND, 1f, 0.8f);
    if (t == CLAMPS_RELEASE) sound(SoundEvents.IRON_TRAPDOOR_OPEN, 1f, 1.2f);
  }

  private void tickDeparting() {
    int t = stateTicks();
    if (t < RISE_START) return;
    if (t == RISE_START && !level().isClientSide) sound(
      SoundEvents.FIREWORK_ROCKET_LAUNCH,
      3f,
      0.5f
    );

    double vy = Math.min(getDeltaMovement().y + 0.04, 1.8);
    setDeltaMovement(0, vy, 0);
    setPos(getX(), getY() + vy, getZ());

    if (level().isClientSide) {
      thrusterParticles();
    } else if (t > DESPAWN) {
      discard();
    }
  }

  private void thrusterParticles() {
    float yaw = -getYRot() * Mth.DEG_TO_RAD;
    for (int i = 0; i < 4; i++) {
      Vec3 off = new Vec3(
        (i & 1) == 0 ? 0.44 : -0.44,
        0.4,
        (i & 2) == 0 ? 0.44 : -0.44
      ).yRot(yaw);
      double x = getX() + off.x,
        y = getY() + off.y,
        z = getZ() + off.z;
      level().addParticle(
        ParticleTypes.SOUL_FIRE_FLAME,
        x,
        y,
        z,
        (random.nextDouble() - 0.5) * 0.05,
        -0.3,
        (random.nextDouble() - 0.5) * 0.05
      );
      if (random.nextInt(3) == 0) level().addParticle(
        ParticleTypes.LARGE_SMOKE,
        x,
        y - 0.3,
        z,
        0,
        -0.05,
        0
      );
    }
  }

  private void sound(SoundEvent event, float volume, float pitch) {
    level().playSound(
      null,
      getX(),
      getY(),
      getZ(),
      event,
      SoundSource.NEUTRAL,
      volume,
      pitch
    );
  }

  // ---------- interaction ----------

  // TEMP: until suits exist, right-clicking an open pod sends it away
  @Override
  public InteractionResult interact(Player player, InteractionHand hand) {
    if (!isReady()) return InteractionResult.PASS;
    if (!level().isClientSide) startDeparture();
    return InteractionResult.sidedSuccess(level().isClientSide);
  }

  @Override
  public boolean isPickable() {
    return true;
  }

  // ---------- data ----------

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    builder.define(STATE, (byte) 0);
    builder.define(STATE_START, 0L);
  }

  @Override
  protected void readAdditionalSaveData(CompoundTag tag) {
    entityData.set(STATE, tag.getByte("PodState"));
    entityData.set(STATE_START, tag.getLong("PodStateStart"));
  }

  @Override
  protected void addAdditionalSaveData(CompoundTag tag) {
    tag.putByte("PodState", entityData.get(STATE));
    tag.putLong("PodStateStart", entityData.get(STATE_START));
  }

  // ---------- GeckoLib ----------

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    controllers.add(
      new AnimationController<>(this, "main", 0, state ->
        state.setAndContinue(
          switch (getState()) {
            case FALLING -> FALLING_ANIM;
            case LANDED -> LANDED_ANIM;
            case DEPARTING -> DEPART_ANIM;
          }
        )
      )
    );
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
