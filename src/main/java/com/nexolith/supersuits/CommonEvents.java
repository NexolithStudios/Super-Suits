package com.nexolith.supersuits;

import com.nexolith.supersuits.data.SuitOwnership;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = SuperSuits.MOD_ID)
public final class CommonEvents {
  @SubscribeEvent
  static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
    if (event.getEntity() instanceof ServerPlayer sp) SuitOwnership.sync(sp);
  }
}
