package com.nexolith.supersuits.datagen;

import com.nexolith.customizableadvancements.api.AdvancementTab;
import com.nexolith.customizableadvancements.api.TabStyle;
import com.nexolith.supersuits.SuperSuits;
import java.util.List;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

/** Every advancement tab the mod generates. Add new tabs to the list. */
public final class ModAdvancements {
  public static List<AdvancementTab> tabs(HolderLookup.Provider registries) {
    return List.of(suits());
  }

  // Placeholder criteria use vanilla items; swap them for suit triggers once those exist.
  private static AdvancementTab suits() {
    ResourceLocation bricks = ResourceLocation.withDefaultNamespace(
      "textures/block/polished_blackstone_bricks.png"
    );
    ResourceLocation glass = ResourceLocation.withDefaultNamespace(
      "textures/block/tinted_glass.png"
    );

    return AdvancementTab.builder(SuperSuits.id("suits"))
      .order(0)
      .background(bricks)
      .layer(TabStyle.Layer.tiled(bricks, 16))
      .layer(
        TabStyle.Layer.tiled(glass, 32).parallax(0.4f).alpha(0.35f).scroll(6, 2)
      )
      .darken(0.55f)
      .lines("#2A3340", "#00E5FF")
      .titleColor("#00E5FF")
      .root(n ->
        n
          .icon(Items.IRON_CHESTPLATE)
          .title("Super Suits")
          .description("Gear up with Nexolith tech.")
          .criterion("tick", PlayerTrigger.TriggerInstance.tick())
          .silent()
          .at(0, 0)
      )
      .node("raw_materials", "root", n ->
        n
          .icon(Items.IRON_INGOT)
          .title("Raw Materials")
          .description("Collect iron for your first suit.")
          .criterion(
            "iron",
            InventoryChangeTrigger.TriggerInstance.hasItems(Items.IRON_INGOT)
          )
          .at(1, 0)
      )
      .node("power_core", "raw_materials", n ->
        n
          .icon(Items.REDSTONE_BLOCK)
          .title("Power Core")
          .description("Every suit needs a heart.")
          .criterion(
            "core",
            InventoryChangeTrigger.TriggerInstance.hasItems(
              Items.REDSTONE_BLOCK
            )
          )
          .at(2, -0.8f)
      )
      .node("plating", "raw_materials", n ->
        n
          .icon(Items.IRON_BLOCK)
          .title("Armor Plating")
          .description("Reinforce the frame.")
          .criterion(
            "plating",
            InventoryChangeTrigger.TriggerInstance.hasItems(Items.IRON_BLOCK)
          )
          .at(2, 0.8f)
      )
      .node("first_suit", "power_core", n ->
        n
          .goal()
          .icon(Items.IRON_CHESTPLATE)
          .title("Suit Up")
          .description("Build your first suit.")
          .criterion(
            "suit",
            InventoryChangeTrigger.TriggerInstance.hasItems(
              Items.IRON_CHESTPLATE
            )
          )
          .xp(50)
          .at(3, 0)
      )
      .node("ace_pilot", "first_suit", n ->
        n
          .challenge()
          .icon(Items.ELYTRA)
          .title("Ace Pilot")
          .description("Take to the skies.")
          .criterion(
            "elytra",
            InventoryChangeTrigger.TriggerInstance.hasItems(Items.ELYTRA)
          )
          .xp(250)
          .at(4, 0)
      )
      .build();
  }

  private ModAdvancements() {}
}
