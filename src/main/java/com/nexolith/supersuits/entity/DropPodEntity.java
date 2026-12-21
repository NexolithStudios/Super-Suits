package com.nexolith.supersuits.entity;

import com.nexolith.supersuits.advancement.ModTriggers;
import com.nexolith.supersuits.sound.ModSounds;
import com.nexolith.supersuits.suit.SuitPieces;
import com.nexolith.supersuits.suit.SuitType;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class DropPodEntity extends Entity implements GeoEntity {
  public enum State {
    FALLING,
    BRAKING,
    LANDED,
    DEPARTING,
  }

  private static final EntityDataAccessor<Byte> STATE =
    SynchedEntityData.defineId(DropPodEntity.class, EntityDataSerializers.BYTE);
  private static final EntityDataAccessor<Long> STATE_START =
    SynchedEntityData.defineId(DropPodEntity.class, EntityDataSerializers.LONG);
  private static final List<EntityDataAccessor<ItemStack>> SUIT = List.of(
    SynchedEntityData.defineId(
      DropPodEntity.class,
      EntityDataSerializers.ITEM_STACK
    ),
    SynchedEntityData.defineId(
      DropPodEntity.class,
      EntityDataSerializers.ITEM_STACK
    ),
    SynchedEntityData.defineId(
      DropPodEntity.class,
      EntityDataSerializers.ITEM_STACK
    ),
    SynchedEntityData.defineId(
      DropPodEntity.class,
      EntityDataSerializers.ITEM_STACK
    )
  );

  // Timeline in ticks, matched to the animation lengths
  // LANDED:    land 1.2s | open 2.4s | eject 2.6s | idle_open
  public static final int T_OPEN = 24;
  public static final int T_EJECT = T_OPEN + 48;
  public static final int READY = T_EJECT + 52;
  // DEPARTING: close 2.4s | depart 1.0s | thrust
  public static final int T_IGNITE = 48;
  public static final int T_RISE = T_IGNITE + 20;
  private static final int T_DESPAWN = T_RISE + 120;

  private static final double BRAKE_HEIGHT = 24.0;
  private static final double TERMINAL_SPEED = -2.5;
  private static final double TOUCHDOWN_SPEED = -0.45;
  private static final double SUIT_REACH = 0.9;

  private static final RawAnimation FALLING_ANIM =
    RawAnimation.begin().thenLoop("falling");
  private static final RawAnimation BRAKING_ANIM = RawAnimation.begin()
    .thenPlay("deploy")
    .thenLoop("braking");
  private static final RawAnimation LANDED_ANIM = RawAnimation.begin()
    .thenPlay("land")
    .thenPlay("open")
    .thenPlay("eject")
    .thenLoop("idle_open");
  private static final RawAnimation IDLE_OPEN_ANIM =
    RawAnimation.begin().thenLoop("idle_open");
  private static final RawAnimation DEPART_ANIM = RawAnimation.begin()
    .thenPlay("close")
    .thenPlay("depart")
    .thenLoop("thrust");
  private static final RawAnimation THRUST_ANIM = RawAnimation.begin().thenLoop(
    "thrust"
  );

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);
  private final DropPodEffects effects = new DropPodEffects(this);

  private State timelineState;
  private int timelineTick = -1;
  private State animState;
  private RawAnimation animChoice = FALLING_ANIM;
  private @Nullable UUID owner;
  private int departIn = -1;

  public @Nullable ArmorStand display;

  public DropPodEntity(EntityType<? extends DropPodEntity> type, Level level) {
    super(type, level);
    entityData.set(STATE_START, level.getGameTime());
  }

  /** Drops an empty pod five blocks in front of the player, facing them. */
  public static DropPodEntity deploy(ServerPlayer player) {
    return deploy(player, List.of());
  }

  /** Drops a pod carrying the suit (head to feet) five blocks in front of the player, facing them. */
  public static DropPodEntity deploy(
    ServerPlayer player,
    List<ItemStack> suit
  ) {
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
    pod.owner = player.getUUID();
    for (int i = 0; i < suit.size(); i++) pod.entityData.set(
      SUIT.get(i),
      suit.get(i)
    );
    level.addFreshEntity(pod);
    return pod;
  }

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

  public boolean hasSuit() {
    return SUIT.stream().anyMatch(slot -> !entityData.get(slot).isEmpty());
  }

  public ItemStack suitPiece(int index) {
    return entityData.get(SUIT.get(index));
  }

  /** Where the suit stands once the cradle is lowered, in world space. */
  public Vec3 suitSpot() {
    return position().add(
      new Vec3(0, 2.2 / 16, -28.5 / 16).yRot(
        (180f - getYRot()) * Mth.DEG_TO_RAD
      )
    );
  }

  private void giveSuit(ServerPlayer player) {
    List<ItemStack> suit = new ArrayList<>(4);
    for (EntityDataAccessor<ItemStack> slot : SUIT) {
      suit.add(entityData.get(slot).copy());
      entityData.set(slot, ItemStack.EMPTY);
    }
    SuitType type = SuitPieces.completeSuit(suit);
    SuitPieces.equip(player, suit);
    if (type != null) ModTriggers.SUIT_DELIVERED.get().trigger(player, type);
    level().playSound(
      null,
      getX(),
      getY(),
      getZ(),
      ModSounds.POD_CLUNK.get(),
      SoundSource.NEUTRAL,
      1f,
      1.2f
    );
    level().playSound(
      null,
      getX(),
      getY(),
      getZ(),
      ModSounds.POD_HISS.get(),
      SoundSource.NEUTRAL,
      1f,
      1f
    );
    departIn = 40;
  }

  public void startDeparture() {
    if (isReady()) setState(State.DEPARTING);
  }

  public double heightAboveGround(double max) {
    Vec3 from = position();
    BlockHitResult hit = level().clip(
      new ClipContext(
        from,
        from.add(0, -max, 0),
        ClipContext.Block.COLLIDER,
        ClipContext.Fluid.ANY,
        this
      )
    );
    return hit.getType() == HitResult.Type.MISS
      ? max
      : from.y - hit.getLocation().y;
  }

  @Override
  public void tick() {
    super.tick();
    switch (getState()) {
      case FALLING -> tickFalling();
      case BRAKING -> tickBraking();
      case LANDED -> tickLanded();
      case DEPARTING -> tickDeparting();
    }
    runTimeline();
    if (level().isClientSide) effects.clientTick(getState(), stateTicks());
  }

  private void tickFalling() {
    setDeltaMovement(
      0,
      Math.max(getDeltaMovement().y - 0.1, TERMINAL_SPEED),
      0
    );
    move(MoverType.SELF, getDeltaMovement());
    if (level().isClientSide) return;

    if (onGround()) {
      land();
    } else if (heightAboveGround(BRAKE_HEIGHT + 2) <= BRAKE_HEIGHT) {
      setState(State.BRAKING);
    }
  }

  private void tickBraking() {
    double vy = getDeltaMovement().y;
    vy =
      vy < TOUCHDOWN_SPEED
        ? Math.min(vy + 0.14, TOUCHDOWN_SPEED)
        : TOUCHDOWN_SPEED;
    setDeltaMovement(0, vy, 0);
    move(MoverType.SELF, getDeltaMovement());
    if (!level().isClientSide && onGround()) land();
  }

  private void land() {
    setDeltaMovement(Vec3.ZERO);
    setState(State.LANDED);
  }

  private void tickLanded() {
    if (level().isClientSide) return;
    if (departIn > 0 && --departIn == 0) startDeparture();
    if (!isReady() || !hasSuit() || owner == null) return;
    if (
      level().getPlayerByUUID(owner) instanceof ServerPlayer player &&
      player.position().distanceToSqr(suitSpot()) < SUIT_REACH * SUIT_REACH
    ) {
      giveSuit(player);
    }
  }

  private void tickDeparting() {
    int t = stateTicks();
    if (t < T_RISE) return;

    double vy = Math.min(getDeltaMovement().y + 0.035, 1.6);
    setDeltaMovement(0, vy, 0);
    setPos(getX(), getY() + vy, getZ());
    if (!level().isClientSide && t > T_DESPAWN) discard();
  }

  /** Fires each timeline tick exactly once per side, without replaying old events after a reload. */
  private void runTimeline() {
    State state = getState();
    int now = stateTicks();
    if (state != timelineState) {
      timelineTick = timelineState == null && now > 2 ? now : -1;
      timelineState = state;
    }
    for (int t = Math.max(timelineTick + 1, now - 4); t <= now; t++) {
      effects.onEvent(state, t);
    }
    timelineTick = now;
  }

  /** Right-click also works: the owner takes the suit, and an empty pod is sent home. */
  @Override
  public InteractionResult interact(Player player, InteractionHand hand) {
    if (!isReady()) return InteractionResult.PASS;
    if (!level().isClientSide && player instanceof ServerPlayer serverPlayer) {
      if (!hasSuit()) {
        startDeparture();
      } else if (serverPlayer.getUUID().equals(owner)) {
        giveSuit(serverPlayer);
      }
    }
    return InteractionResult.sidedSuccess(level().isClientSide);
  }

  @Override
  public boolean isPickable() {
    return true;
  }

  @Override
  public AABB getBoundingBoxForCulling() {
    return getBoundingBox().inflate(2.5, 1.0, 2.5);
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder builder) {
    builder.define(STATE, (byte) 0);
    builder.define(STATE_START, 0L);
    for (EntityDataAccessor<ItemStack> slot : SUIT)
      builder.define(slot, ItemStack.EMPTY);
  }

  @Override
  protected void readAdditionalSaveData(CompoundTag tag) {
    owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    ListTag suit = tag.getList("Suit", Tag.TAG_COMPOUND);
    for (int i = 0; i < Math.min(4, suit.size()); i++) {
      entityData.set(
        SUIT.get(i),
        ItemStack.parseOptional(registryAccess(), suit.getCompound(i))
      );
    }
    if (tag.contains("PodState")) entityData.set(
      STATE,
      tag.getByte("PodState")
    );
    if (tag.contains("PodStateStart")) entityData.set(
      STATE_START,
      tag.getLong("PodStateStart")
    );
  }

  @Override
  protected void addAdditionalSaveData(CompoundTag tag) {
    if (owner != null) tag.putUUID("Owner", owner);
    ListTag suit = new ListTag();
    for (EntityDataAccessor<ItemStack> slot : SUIT)
      suit.add(entityData.get(slot).saveOptional(registryAccess()));
    tag.put("Suit", suit);
    tag.putByte("PodState", entityData.get(STATE));
    tag.putLong("PodStateStart", entityData.get(STATE_START));
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    controllers.add(
      new AnimationController<>(this, "main", 2, state ->
        state.setAndContinue(chooseAnimation())
      )
    );
  }

  /** Picks the chain once per state, skipping intros if the pod was loaded mid-sequence. */
  private RawAnimation chooseAnimation() {
    State state = getState();
    if (state != animState) {
      animState = state;
      int t = stateTicks();
      animChoice = switch (state) {
        case FALLING -> FALLING_ANIM;
        case BRAKING -> BRAKING_ANIM;
        case LANDED -> t >= READY ? IDLE_OPEN_ANIM : LANDED_ANIM;
        case DEPARTING -> t >= T_RISE ? THRUST_ANIM : DEPART_ANIM;
      };
    }
    return animChoice;
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
