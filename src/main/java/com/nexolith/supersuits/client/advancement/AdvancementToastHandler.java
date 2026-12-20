package com.nexolith.supersuits.client.advancement;

import com.nexolith.supersuits.SuperSuits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ToastAddEvent;

@EventBusSubscriber(modid = SuperSuits.MOD_ID, value = Dist.CLIENT)
public final class AdvancementToastHandler {
  @SubscribeEvent
  static void onToast(ToastAddEvent event) {
    if (!(event.getToast() instanceof AdvancementToast vanilla)) return;

    vanilla.advancement
      .value()
      .display()
      .ifPresent(display -> {
        event.setCanceled(true);
        Minecraft.getInstance()
          .getToasts()
          .addToast(new ModAdvancementToast(display));
      });
  }
}
