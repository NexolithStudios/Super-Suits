package com.nexolith.supersuits.client.advancement;

import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.client.advancement.screen.ModAdvancementScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = SuperSuits.MOD_ID, value = Dist.CLIENT)
public final class AdvancementScreenHandler {
  @SubscribeEvent
  static void onOpen(ScreenEvent.Opening event) {
    if (!(event.getNewScreen() instanceof AdvancementsScreen)) return;
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null) return;
    event.setNewScreen(
      new ModAdvancementScreen(
        mc.player.connection.getAdvancements(),
        event.getCurrentScreen()
      )
    );
  }
}
