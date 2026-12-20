package com.nexolith.supersuits.suit;

import com.nexolith.supersuits.item.SuitArmorItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Helpers for a suit as four stacks ordered head, chest, legs, feet. */
public final class SuitPieces {
  public static final EquipmentSlot[] SLOTS = {
    EquipmentSlot.HEAD,
    EquipmentSlot.CHEST,
    EquipmentSlot.LEGS,
    EquipmentSlot.FEET,
  };

  /** Returns the index of an armor slot in the suit piece ordering. */
  public static int index(EquipmentSlot slot) {
    return switch (slot) {
      case HEAD -> 0;
      case CHEST -> 1;
      case LEGS -> 2;
      case FEET -> 3;
      default -> throw new IllegalArgumentException(
        "Not an armor slot: " + slot
      );
    };
  }

  /**
   * Returns the suit type when all four stacks belong to the same suit and
   * occupy the expected slots; otherwise, returns {@code null}.
   *
   * @param pieces stacks ordered head, chest, legs, feet
   */
  public static @Nullable SuitType completeSuit(List<ItemStack> pieces) {
    SuitType type = null;
    for (int i = 0; i < 4; i++) {
      if (
        !(pieces.get(i).getItem() instanceof SuitArmorItem armor) ||
        armor.getEquipmentSlot() != SLOTS[i]
      ) {
        return null;
      }
      if (type == null) type = armor.suit();
      else if (type != armor.suit()) return null;
    }
    return type;
  }

  /** The player's current armor stacks (live references). */
  public static List<ItemStack> worn(Player player) {
    List<ItemStack> out = new ArrayList<>(4);
    for (EquipmentSlot slot : SLOTS) out.add(player.getItemBySlot(slot));
    return out;
  }

  /** Puts the suit on, moving whatever armor was there into the inventory (or dropping it). */
  public static void equip(ServerPlayer player, List<ItemStack> pieces) {
    for (int i = 0; i < 4; i++) {
      ItemStack piece = pieces.get(i);
      if (piece.isEmpty()) continue;
      ItemStack old = player.getItemBySlot(SLOTS[i]).copy();
      player.setItemSlot(SLOTS[i], piece);
      if (!old.isEmpty() && !player.getInventory().add(old)) player.drop(
        old,
        false
      );
    }
  }

  private SuitPieces() {}
}
