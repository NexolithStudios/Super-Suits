package com.nexolith.supersuits.suit;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** @param hudColor RBG tint for the visor HUD, e.g. 0x5AB4FF */
public record SuitType(ResourceLocation id, DeliveryMethod delivery, int hudColor) {
  public Component displayName() {
    return Component.translatable(
      "suit." + id.getNamespace() + "." + id.getPath()
    );
  }
}
