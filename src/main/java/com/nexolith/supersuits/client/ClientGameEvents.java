package com.nexolith.supersuits.client;

import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.client.hud.SuitHud;
import com.nexolith.supersuits.client.screen.SuitCallScreen;
import com.nexolith.supersuits.network.ToggleMaskPayload;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = SuperSuits.MOD_ID, value = Dist.CLIENT)
public final class ClientGameEvents {
  @SubscribeEvent
  static void onTick(ClientTickEvent.Post event) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null) return;

    while (ModKeys.TOGGLE_MASK.consumeClick()) PacketDistributor.sendToServer(
      ToggleMaskPayload.INSTANCE
    );
    while (ModKeys.SUIT_MENU.consumeClick()) mc.setScreen(new SuitCallScreen());

    SuitHud.tick(mc);
  }

  @SubscribeEvent
  static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
    ClientSuitData.set(List.of());
    SuitHud.reset();
  }
}
