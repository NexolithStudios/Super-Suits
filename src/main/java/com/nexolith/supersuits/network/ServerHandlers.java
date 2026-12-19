package com.nexolith.supersuits.network;

import com.nexolith.supersuits.ModTags;
import com.nexolith.supersuits.data.OwnedSuit;
import com.nexolith.supersuits.data.SuitOwnership;
import com.nexolith.supersuits.entity.DropPodEntity;
import com.nexolith.supersuits.item.ModComponents;
import com.nexolith.supersuits.suit.DeliveryMethod;
import com.nexolith.supersuits.suit.ModSuits;
import com.nexolith.supersuits.suit.SuitType;
import net.minecraft.network.chat.Component;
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
    if (type == null) return;

    // Phase 2: verify gantry still holds the suit and take it off

    if (type.delivery() == DeliveryMethod.DROP_POD) DropPodEntity.deploy(
      player
    );

    player.displayClientMessage(
      Component.translatable("message.supersuits.calling", type.displayName()),
      true
    );
  }

  private ServerHandlers() {}
}
