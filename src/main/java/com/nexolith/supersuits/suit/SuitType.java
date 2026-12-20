package com.nexolith.supersuits.suit;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** @param hudColor RGB tint for the visor HUD, e.g. 0x5AB4FF */
public record SuitType(ResourceLocation id, DeliveryMethod delivery, int hudColor) {
  /** Returns the translated display name for this suit type. */
  public Component displayName() {
    return Component.translatable(
      "suit." + id.getNamespace() + "." + id.getPath()
    );
  }
}
