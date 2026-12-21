package com.nexolith.supersuits.entity;

import com.nexolith.supersuits.advancement.ModTriggers;
import com.nexolith.supersuits.particle.ModParticles;
import com.nexolith.supersuits.sound.ModSounds;
import com.nexolith.supersuits.suit.ModSuits;
import com.nexolith.supersuits.suit.SuitPieces;
import com.nexolith.supersuits.suit.SuitType;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A called suit flying to its owner, then wrapping around them. Carries the actual armor stacks. */
public class FlyingSuitEntity extends Entity implements GeoEntity {
  public enum Phase {
    FLYING,
    WRAPPING,
  }

  private static final EntityDataAccessor<String> SUIT_ID =
    SynchedEntityData.defineId(
      FlyingSuitEntity.class,
      EntityDataSerializers.STRING
    );
  private static final EntityDataAccessor<Integer> TARGET =
    SynchedEntityData.defineId(
      FlyingSuitEntity.class,
      EntityDataSerializers.INT
    );
  private static final EntityDataAccessor<Byte> PHASE =
    SynchedEntityData.defineId(
      FlyingSuitEntity.class,
      EntityDataSerializers.BYTE
    );

  /** The wrap animation (1.2s) plus the 6-tick blend into it. */
  public static final int WRAP_TICKS = 30;
  private static final int MAX_FLIGHT_TICKS = 600;
  private static final double MAX_SPEED = 1.8;
  private static final double GANTRY_LAUNCH_RANGE = 64;

  private static final RawAnimation FLY = RawAnimation.begin().thenLoop("fly");
  private static final RawAnimation WRAP = RawAnimation.begin().thenPlayAndHold(
    "wrap"
  );

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);
  private final NonNullList<ItemStack> pieces = NonNullList.withSize(
    4,
    ItemStack.EMPTY
  );
  private @Nullable UUID owner;
  private int phaseTicks;
  private int ownerMissingTicks;
  private float lean;
  private float leanO;

  public FlyingSuitEntity(
    EntityType<? extends FlyingSuitEntity> type,
    Level level
  ) {
    super(type, level);
    noPhysics = true;
  }

  /** Launches from the gantry if it's close, otherwise from the sky about 32 blocks away. */
  public static void launch(
    ServerPlayer player,
    SuitType type,
    List<ItemStack> suit,
    GlobalPos gantry
  ) {
    ServerLevel level = player.serverLevel();
    Vec3 start;
    if (
      gantry.dimension() == level.dimension() &&
      Vec3.atCenterOf(gantry.pos()).distanceTo(player.position()) <
      GANTRY_LAUNCH_RANGE
    ) {
      start = Vec3.atBottomCenterOf(gantry.pos()).add(0, 0.2, 0);
    } else {
      double angle = player.getRandom().nextDouble() * Mth.TWO_PI;
      start = player
        .position()
        .add(Math.cos(angle) * 32, 18, Math.sin(angle) * 32);
    }

    FlyingSuitEntity entity = new FlyingSuitEntity(
      ModEntities.FLYING_SUIT.get(),
      level
    );
    entity.owner = player.getUUID();
    entity.entityData.set(SUIT_ID, type.id().toString());
    entity.entityData.set(TARGET, player.getId());
    for (int i = 0; i < 4; i++) entity.pieces.set(i, suit.get(i));
    entity.moveTo(start.x, start.y, start.z, player.getYRot(), 0f);
    entity.setDeltaMovement(0, 0.6, 0);
    level.addFreshEntity(entity);
    entity.sound(ModSounds.POD_IGNITE, 2f, 1.4f);
  }

  public Phase getPhase() {
    return Phase.values()[entityData.get(PHASE)];
  }

  public ResourceLocation suitId() {
    String id = entityData.get(SUIT_ID);
    return id.isEmpty() ? ModSuits.MARK_I.id() : ResourceLocation.parse(id);
  }

  /** Forward lean in degrees, for the renderer. */
  public float lean(float partialTick) {
    return Mth.lerp(partialTick, leanO, lean);
  }

  private @Nullable Player target() {
    if (!level().isClientSide && owner != null) {
      Player player = level().getPlayerByUUID(owner);
      if (
        player != null && player.getId() != entityData.get(TARGET)
      ) entityData.set(TARGET, player.getId());
      return player;
    }
    return level().getEntity(entityData.get(TARGET)) instanceof Player player
      ? player
      : null;
  }

  @Override
  public void tick() {
    super.tick();
    phaseTicks++;
    Player target = target();

    if (!level().isClientSide) {
      // Owner logged out, died or changed dimension: drop the suit rather than lose it
      if (target == null || !target.isAlive()) {
        if (++ownerMissingTicks > 100) {
          dropSuit();
          discard();
        }
        return;
      }
      ownerMissingTicks = 0;
    }
    if (target == null) return;

    if (getPhase() == Phase.FLYING) {
      tickFlying(target);
    } else {
      tickWrapping(target);
    }
    if (level().isClientSide) clientTick();
  }

  private void tickFlying(Player target) {
    Vec3 to = target.position().subtract(position());
    double distance = to.length();
    double speed = Math.min(MAX_SPEED, 0.35 + phaseTicks * 0.05);
    if (distance < 8) speed = Math.min(speed, Math.max(0.3, distance * 0.3));

    Vec3 desired = distance > 1.0E-4 ? to.scale(speed / distance) : Vec3.ZERO;
    Vec3 velocity = getDeltaMovement().lerp(desired, 0.18);
    setDeltaMovement(velocity);
    setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
    if (velocity.horizontalDistanceSqr() > 1.0E-4) {
      setYRot(
        (float) (Mth.atan2(velocity.z, velocity.x) * Mth.RAD_TO_DEG) - 90f
      );
    }

    if (
      !level().isClientSide && (distance < 1.2 || phaseTicks > MAX_FLIGHT_TICKS)
    ) {
      entityData.set(PHASE, (byte) Phase.WRAPPING.ordinal());
      phaseTicks = 0;
      setDeltaMovement(Vec3.ZERO);
      setPos(target.position());
      sound(ModSounds.POD_SERVO, 1f, 1.3f);
    }
  }

  private void tickWrapping(Player target) {
    setDeltaMovement(Vec3.ZERO);
    setPos(target.position());
    setYRot(target.yBodyRot);
    if (level().isClientSide) return;

    if (phaseTicks == 22) sound(ModSounds.POD_HISS, 0.8f, 1.5f); // faceplate seals
    if (phaseTicks >= WRAP_TICKS) {
      if (target instanceof ServerPlayer serverPlayer) {
        SuitPieces.equip(serverPlayer, new ArrayList<>(pieces));
        SuitType type = ModSuits.get(suitId());
        if (type != null) ModTriggers.SUIT_DELIVERED.get().trigger(
          serverPlayer,
          type
        );
      }
      for (int i = 0; i < 4; i++) pieces.set(i, ItemStack.EMPTY);
      sound(ModSounds.POD_CLUNK, 1f, 1.4f);
      discard();
    }
  }

  private void clientTick() {
    leanO = lean;
    float goal =
      getPhase() == Phase.FLYING
        ? (float) Math.min(70, getDeltaMovement().horizontalDistance() * 45)
        : 0f;
    lean += (goal - lean) * 0.25f;
    if (getPhase() != Phase.FLYING) return;

    // Boot thrusters: the model leans around a pivot 1 block up, so the feet swing back
    float yaw = getYRot() * Mth.DEG_TO_RAD;
    float tilt = lean * Mth.DEG_TO_RAD;
    Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
    Vec3 down = new Vec3(0, -Mth.cos(tilt), 0).subtract(
      forward.scale(Mth.sin(tilt))
    );
    Vec3 feet = position().add(0, 1, 0).add(down);
    Vec3 side = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw)).scale(0.12);
    Vec3 exhaust = down.scale(0.35).add(getDeltaMovement().scale(0.5));

    for (int s = -1; s <= 1; s += 2) {
      Vec3 p = feet.add(side.scale(s));
      level().addParticle(
        ModParticles.POD_FLAME.get(),
        true,
        p.x,
        p.y,
        p.z,
        exhaust.x,
        exhaust.y,
        exhaust.z
      );
      if (random.nextInt(3) == 0) level().addParticle(
        ModParticles.POD_SMOKE.get(),
        p.x,
        p.y,
        p.z,
        0,
        0,
        0
      );
    }
  }

  private void dropSuit() {
    for (int i = 0; i < 4; i++) {
      if (!pieces.get(i).isEmpty()) spawnAtLocation(pieces.get(i));
      pieces.set(i, ItemStack.EMPTY);
    }
  }

  private void sound(
    DeferredHolder<SoundEvent, SoundEvent> sound,
    float volume,
    float pitch
  ) {
    level().playSound(
      null,
      getX(),
      getY() + 1,
      getZ(),
      sound.get(),
      SoundSource.PLAYERS,
      volume,
      pitch
    );
  }

  @Override
  public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
    super.onSyncedDataUpdated(key);
    if (PHASE.equals(key)) phaseTicks = 0;
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    builder.define(SUIT_ID, "");
    builder.define(TARGET, -1);
    builder.define(PHASE, (byte) 0);
  }

  @Override
  protected void readAdditionalSaveData(CompoundTag tag) {
    entityData.set(SUIT_ID, tag.getString("Suit"));
    entityData.set(PHASE, tag.getByte("Phase"));
    owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    ContainerHelper.loadAllItems(tag, pieces, registryAccess());
  }

  @Override
  protected void addAdditionalSaveData(CompoundTag tag) {
    tag.putString("Suit", entityData.get(SUIT_ID));
    tag.putByte("Phase", entityData.get(PHASE));
    if (owner != null) tag.putUUID("Owner", owner);
    ContainerHelper.saveAllItems(tag, pieces, registryAccess());
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    controllers.add(
      new AnimationController<>(this, "main", 6, state ->
        state.setAndContinue(getPhase() == Phase.WRAPPING ? WRAP : FLY)
      )
    );
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
