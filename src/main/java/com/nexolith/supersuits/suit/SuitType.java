package com.nexolith.supersuits.suit;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public record SuitType(ResourceLocation id, DeliveryMethod delivery) {
  public Component displayName() {
    return Component.translatable(
      "suit." + id.getNamespace() + "." + id.getPath()
    );
  }
}
