package com.nexolith.supersuits;

import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTags {
  public static final TagKey<Item> SUIT_HELMETS = ItemTags.create(
    SuperSuits.id("suit_helmets")
  );

  private ModTags() {}
}
