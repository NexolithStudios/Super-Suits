package com.nexolith.supersuits;

import com.nexolith.supersuits.advancement.ModTriggers;
import com.nexolith.supersuits.data.SuitOwnership;
import com.nexolith.supersuits.suit.SuitPieces;
import com.nexolith.supersuits.suit.SuitType;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = SuperSuits.MOD_ID)
public final class CommonEvents {
  @SubscribeEvent
  static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
    if (event.getEntity() instanceof ServerPlayer sp) SuitOwnership.sync(sp);
  }

  @SubscribeEvent
  static void onEquipmentChange(LivingEquipmentChangeEvent event) {
    if (
      !(event.getEntity() instanceof ServerPlayer player) ||
      !event.getSlot().isArmor()
    ) return;
    SuitType suit = SuitPieces.completeSuit(SuitPieces.worn(player));
    if (suit != null) ModTriggers.SUIT_EQUIPPED.get().trigger(player, suit);
  }
}
