package com.nexolith.supersuits.block.entity;

import com.nexolith.supersuits.data.OwnedSuit;
import com.nexolith.supersuits.data.SuitOwnership;
import com.nexolith.supersuits.item.ModComponents;
import com.nexolith.supersuits.item.SuitArmorItem;
import com.nexolith.supersuits.suit.SuitPieces;
import com.nexolith.supersuits.suit.SuitType;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SuitGantryBlockEntity
  extends BlockEntity
  implements GeoBlockEntity
{
  private static final RawAnimation HOLDING = RawAnimation.begin().thenLoop(
    "idle_holding"
  );
  private static final RawAnimation EMPTY = RawAnimation.begin().thenLoop(
    "idle_empty"
  );
  private static final RawAnimation RELEASE = RawAnimation.begin().thenPlay(
    "release"
  );
  private static final RawAnimation RECEIVE = RawAnimation.begin().thenPlay(
    "receive"
  );

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);
  private final NonNullList<ItemStack> pieces = NonNullList.withSize(
    4,
    ItemStack.EMPTY
  );
  private @Nullable UUID owner;

  /** Client only: an invisible armor stand used to render the stored suit. */
  public @Nullable ArmorStand display;

  public SuitGantryBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntities.SUIT_GANTRY.get(), pos, state);
  }

  // ---------- queries ----------

  public ItemStack piece(int index) {
    return pieces.get(index);
  }

  public boolean isEmpty() {
    return pieces.stream().allMatch(ItemStack::isEmpty);
  }

  public @Nullable SuitType completeSuit() {
    return SuitPieces.completeSuit(pieces);
  }

  public boolean canUse(Player player) {
    return owner == null || owner.equals(player.getUUID());
  }

  private GlobalPos globalPos() {
    return GlobalPos.of(level.dimension(), worldPosition);
  }

  private @Nullable SuitType storedType() {
    for (ItemStack stack : pieces) {
      if (stack.getItem() instanceof SuitArmorItem armor) return armor.suit();
    }
    return null;
  }

  // ---------- interactions (server) ----------

  /** Right-click with a suit piece: slot it in. */
  public void insertPiece(ServerPlayer player, ItemStack stack) {
    if (!checkOwner(player)) return;
    SuitArmorItem armor = (SuitArmorItem) stack.getItem();
    int index = SuitPieces.index(armor.getEquipmentSlot());

    if (!pieces.get(index).isEmpty()) {
      message(player, "slot_full");
      return;
    }
    SuitType stored = storedType();
    if (stored != null && stored != armor.suit()) {
      message(player, "wrong_suit");
      return;
    }

    pieces.set(index, stack.copyWithCount(1));
    stack.consume(1, player);
    owner = player.getUUID();
    afterChange(player);
  }

  /** Sneak + empty hand: dock the suit you're wearing, or take the stored pieces back. */
  public void dockOrRetrieve(ServerPlayer player) {
    if (!checkOwner(player)) return;
    List<ItemStack> worn = SuitPieces.worn(player);

    if (isEmpty() && SuitPieces.completeSuit(worn) != null) {
      for (int i = 0; i < 4; i++) {
        pieces.set(i, worn.get(i).copy());
        player.setItemSlot(SuitPieces.SLOTS[i], ItemStack.EMPTY);
      }
      pieces.get(0).remove(ModComponents.MASK_OPEN.get());
      owner = player.getUUID();
      afterChange(player);
    } else if (!isEmpty()) {
      for (int i = 0; i < 4; i++) {
        ItemStack copy = pieces.get(i).copy();
        if (!copy.isEmpty() && !player.getInventory().add(copy)) player.drop(
          copy,
          false
        );
        pieces.set(i, ItemStack.EMPTY);
      }
      afterChange(player);
    }
  }

  /** Empty hand: step into the stored suit. */
  public void suitUp(ServerPlayer player) {
    if (!checkOwner(player)) return;
    if (completeSuit() == null) {
      message(player, isEmpty() ? "empty" : "incomplete");
      return;
    }
    SuitPieces.equip(player, takeSuit());
  }

  /** Removes and returns the stored suit (for suit-up or a call). Plays the release animation. */
  public List<ItemStack> takeSuit() {
    List<ItemStack> out = new ArrayList<>(4);
    for (int i = 0; i < 4; i++) {
      out.add(pieces.get(i));
      pieces.set(i, ItemStack.EMPTY);
    }
    unbindOwner();
    owner = null;
    triggerAnim("main", "release");
    sync();
    return out;
  }

  public void dropContents() {
    unbindOwner();
    Containers.dropContents(level, worldPosition, pieces);
  }

  private void afterChange(ServerPlayer player) {
    SuitType complete = completeSuit();
    if (complete != null) {
      SuitOwnership.bind(player, new OwnedSuit(complete.id(), globalPos()));
      triggerAnim("main", "receive");
      message(player, "bound", complete.displayName());
    } else {
      SuitOwnership.unbind(player, globalPos());
    }
    if (isEmpty()) owner = null;
    sync();
  }

  private void unbindOwner() {
    if (owner != null && level instanceof ServerLevel serverLevel) {
      ServerPlayer player = serverLevel
        .getServer()
        .getPlayerList()
        .getPlayer(owner);
      if (player != null) SuitOwnership.unbind(player, globalPos());
    }
  }

  private boolean checkOwner(ServerPlayer player) {
    if (canUse(player)) return true;
    message(player, "not_owner");
    return false;
  }

  private static void message(ServerPlayer player, String key, Object... args) {
    player.displayClientMessage(
      Component.translatable("message.supersuits.gantry." + key, args),
      true
    );
  }

  private void sync() {
    setChanged();
    if (level != null) level.sendBlockUpdated(
      worldPosition,
      getBlockState(),
      getBlockState(),
      Block.UPDATE_CLIENTS
    );
  }

  // ---------- save + client sync ----------

  @Override
  protected void saveAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.saveAdditional(tag, registries);
    ContainerHelper.saveAllItems(tag, pieces, registries);
    if (owner != null) tag.putUUID("Owner", owner);
  }

  @Override
  protected void loadAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.loadAdditional(tag, registries);
    for (int i = 0; i < 4; i++) pieces.set(i, ItemStack.EMPTY);
    ContainerHelper.loadAllItems(tag, pieces, registries);
    owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    return saveWithoutMetadata(registries);
  }

  @Override
  public Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  // ---------- GeckoLib ----------

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    controllers.add(
      new AnimationController<>(this, "main", 4, state ->
        state.setAndContinue(isEmpty() ? EMPTY : HOLDING)
      )
        .triggerableAnim("release", RELEASE)
        .triggerableAnim("receive", RECEIVE)
    );
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
