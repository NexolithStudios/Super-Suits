package com.nexolith.supersuits.datagen;

import com.nexolith.customizableadvancements.api.AdvancementTab;
import com.nexolith.customizableadvancements.api.TabStyle;
import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.advancement.ModTriggers;
import com.nexolith.supersuits.advancement.SuitTrigger;
import com.nexolith.supersuits.block.ModBlocks;
import com.nexolith.supersuits.item.ModItems;
import com.nexolith.supersuits.suit.DeliveryMethod;
import com.nexolith.supersuits.suit.ModSuits;
import com.nexolith.supersuits.suit.SuitType;
import java.util.List;
import java.util.Locale;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.ItemUsedOnLocationTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;

/** Every advancement tab the mod generates. Add new tabs to the list. */
public final class ModAdvancements {

  /** Shared sidebar group, so other Nexolith mods' tabs collapse in with this one. */
  private static final String GROUP = "Nexolith Studios";

  public static List<AdvancementTab> tabs(HolderLookup.Provider registries) {
    return List.of(suits());
  }

  private static AdvancementTab suits() {
    ResourceLocation bricks = ResourceLocation.withDefaultNamespace(
      "textures/block/polished_blackstone_bricks.png"
    );
    ResourceLocation glass = ResourceLocation.withDefaultNamespace(
      "textures/block/tinted_glass.png"
    );

    return AdvancementTab.builder(SuperSuits.id("suits"))
      .order(0)
      .group(GROUP)
      .background(bricks)
      .layer(TabStyle.Layer.tiled(bricks, 16))
      .layer(
        TabStyle.Layer.tiled(glass, 32).parallax(0.4f).alpha(0.35f).scroll(6, 2)
      )
      .darken(0.55f)
      .lines("#2A3340", "#00E5FF")
      .dashLocked()
      .titleColor("#00E5FF")
      .root(n ->
        n
          .icon(ModItems.MARK_I.helmet())
          .title("Super Suits")
          .description("Nexolith tech, ready to wear.")
          .criterion("tick", PlayerTrigger.TriggerInstance.tick())
          .page(
            "Nexolith Studios builds suits for people who would rather not be the softest thing in the room. " +
              "Every frame is modular, every plate replaceable, and every suit answers to one owner."
          )
          .silent()
          .at(0, 0)
      )
      .node("suit_up", "root", n ->
        n
          .goal()
          .icon(ModItems.MARK_I.chestplate())
          .title("Suit Up")
          .description("Wear all four pieces of a suit.")
          .criterion(
            "suit",
            equipped(SuitTrigger.Instance.any()),
            "Wear a complete suit"
          )
          .xp(50)
          .at(1, 0)
      )
      .node("visor_check", "suit_up", n ->
        n
          .icon(ModItems.VANGUARD.helmet())
          .title("Visor Check")
          .description("Open or close your faceplate.")
          .criterion(
            "mask",
            ModTriggers.MASK_TOGGLED.get().createCriterion(
              SuitTrigger.Instance.any()
            ),
            "Toggle the faceplate"
          )
          .page(
            "Closing the faceplate boots the visor: compass, hull and armor readouts, flight data, " +
              "and a targeting reticle that locks on well past arm's reach."
          )
          .at(2, -0.8f)
      )
      .node("full_roster", "visor_check", n -> {
        n
          .challenge()
          .icon(ModItems.VANGUARD.chestplate())
          .title("Full Roster")
          .description("Wear every suit Nexolith makes.")
          .xp(250)
          .at(3, -0.8f);
        for (SuitType suit : ModSuits.all()) {
          n.criterion(
            suit.id().getPath(),
            equipped(SuitTrigger.Instance.suit(suit)),
            "Wear the " + englishName(suit)
          );
        }
      })
      .node("gantry", "suit_up", n ->
        n
          .icon(ModItems.SUIT_GANTRY)
          .title("Suit Gantry")
          .description("Place a Suit Gantry.")
          .criterion(
            "placed",
            ItemUsedOnLocationTrigger.TriggerInstance.placedBlock(
              ModBlocks.SUIT_GANTRY.get()
            ),
            "Place a Suit Gantry"
          )
          .page(
            "The gantry holds a suit between missions. Sneak with an empty hand to dock the suit you're " +
              "wearing, or slot pieces in one at a time. A complete suit binds to you and can be called with G."
          )
          .at(2, 0.8f)
      )
      .node("docked", "gantry", n ->
        n
          .icon(ModItems.MARK_I.leggings())
          .title("Docked")
          .description("Store a complete suit in a gantry.")
          .criterion(
            "docked",
            ModTriggers.SUIT_DOCKED.get().createCriterion(
              SuitTrigger.Instance.any()
            ),
            "Dock a complete suit"
          )
          .at(3, 0.8f)
      )
      .node("incoming", "docked", n ->
        n
          .icon(ModItems.MARK_I.boots())
          .title("Incoming!")
          .description("Call a suit that flies to you.")
          .criterion(
            "flew_in",
            delivered(SuitTrigger.Instance.delivery(DeliveryMethod.FLY_TO)),
            "Catch a suit in flight"
          )
          .accent("#5AB4FF")
          .page(
            "Lightweight frames like the Mark I fly themselves to their owner on boot thrusters, then " +
              "open up and close around you mid-stride. Stand still; it aims for you."
          )
          .at(4, 0.2f)
      )
      .node("special_delivery", "docked", n ->
        n
          .icon(ModItems.VANGUARD.boots())
          .title("Special Delivery")
          .description("Receive a suit by drop pod.")
          .criterion(
            "drop_pod",
            delivered(SuitTrigger.Instance.delivery(DeliveryMethod.DROP_POD)),
            "Step into a pod-delivered suit"
          )
          .accent("#FFB347")
          .page(
            "Heavy frames like the Vanguard are too much to fly. They come down in an NS-01 drop pod, " +
              "which brakes hard, lands in front of you, and lowers the suit on its cradle. Walk in."
          )
          .at(4, 1.4f)
      )
      .build();
  }

  private static Criterion<SuitTrigger.Instance> equipped(
    SuitTrigger.Instance instance
  ) {
    return ModTriggers.SUIT_EQUIPPED.get().createCriterion(instance);
  }

  private static Criterion<SuitTrigger.Instance> delivered(
    SuitTrigger.Instance instance
  ) {
    return ModTriggers.SUIT_DELIVERED.get().createCriterion(instance);
  }

  /** "mark_i" -> "Mark I", for English criterion names (lang isn't loaded during datagen). */
  private static String englishName(SuitType suit) {
    StringBuilder out = new StringBuilder();
    for (String word : suit.id().getPath().split("_")) {
      if (out.length() > 0) out.append(' ');
      if (word.matches("[ivx]+")) out.append(word.toUpperCase(Locale.ROOT));
      else out
        .append(Character.toUpperCase(word.charAt(0)))
        .append(word.substring(1));
    }
    return out.toString();
  }

  private ModAdvancements() {}
}
