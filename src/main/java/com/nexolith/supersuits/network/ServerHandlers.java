package com.nexolith.supersuits.network;

import com.nexolith.supersuits.ModTags;
import com.nexolith.supersuits.advancement.ModTriggers;
import com.nexolith.supersuits.block.entity.SuitGantryBlockEntity;
import com.nexolith.supersuits.data.OwnedSuit;
import com.nexolith.supersuits.data.SuitOwnership;
import com.nexolith.supersuits.entity.DropPodEntity;
import com.nexolith.supersuits.entity.FlyingSuitEntity;
import com.nexolith.supersuits.item.ModComponents;
import com.nexolith.supersuits.item.SuitArmorItem;
import com.nexolith.supersuits.suit.ModSuits;
import com.nexolith.supersuits.suit.SuitType;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

final class ServerHandlers {
  static void toggleMask(ToggleMaskPayload payload, IPayloadContext ctx) {
    Player player = ctx.player();
    ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
    if (!helmet.is(ModTags.SUIT_HELMETS)) return;

    boolean open = !helmet.getOrDefault(ModComponents.MASK_OPEN.get(), false);
    helmet.set(ModComponents.MASK_OPEN.get(), open);
    if (
      player instanceof ServerPlayer serverPlayer &&
      helmet.getItem() instanceof SuitArmorItem armor
    ) ModTriggers.MASK_TOGGLED.get().trigger(serverPlayer, armor.suit());
    player
      .level()
      .playSound(
        null,
        player.blockPosition(),
        open ? SoundEvents.PISTON_CONTRACT : SoundEvents.PISTON_EXTEND,
        SoundSource.PLAYERS,
        0.5f,
        1.6f
      );
  }

  static void callSuit(CallSuitPayload payload, IPayloadContext ctx) {
    if (!(ctx.player() instanceof ServerPlayer player)) return;

    OwnedSuit owned = SuitOwnership.get(player)
      .stream()
      .filter(s -> s.gantry().equals(payload.gantry()))
      .findFirst()
      .orElse(null);
    if (owned == null) return;

    SuitType type = ModSuits.get(owned.suitId());
    ServerLevel level = player.server.getLevel(owned.gantry().dimension());
    SuitGantryBlockEntity gantry =
      level != null &&
      level.getBlockEntity(owned.gantry().pos()) instanceof
        SuitGantryBlockEntity found
        ? found
        : null;

    // The gantry was broken, emptied, or now holds a different suit
    if (
      type == null ||
      gantry == null ||
      !gantry.canUse(player) ||
      gantry.completeSuit() != type
    ) {
      SuitOwnership.unbind(player, owned.gantry());
      player.displayClientMessage(
        Component.translatable("message.supersuits.suit_missing"),
        true
      );
      return;
    }

    List<ItemStack> suit = gantry.takeSuit();

    switch (type.delivery()) {
      case FLY_TO -> FlyingSuitEntity.launch(
        player,
        type,
        suit,
        owned.gantry()
      );
      case DROP_POD -> DropPodEntity.deploy(player, suit);
    }

    player.displayClientMessage(
      Component.translatable("message.supersuits.calling", type.displayName()),
      true
    );
  }

  private ServerHandlers() {}
}
