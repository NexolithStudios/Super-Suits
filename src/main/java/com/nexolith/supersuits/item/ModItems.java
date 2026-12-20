package com.nexolith.supersuits.item;

import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.block.ModBlocks;
import com.nexolith.supersuits.suit.ModSuits;
import com.nexolith.supersuits.suit.SuitType;
import java.util.List;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
  public static final DeferredRegister.Items ITEMS =
    DeferredRegister.createItems(SuperSuits.MOD_ID);

  public static final SuitSet MARK_I = suit(ModSuits.MARK_I);
  public static final SuitSet VANGUARD = suit(ModSuits.VANGUARD);

  public static final DeferredItem<BlockItem> SUIT_GANTRY =
    ITEMS.registerSimpleBlockItem(ModBlocks.SUIT_GANTRY);

  private static SuitSet suit(SuitType type) {
    String name = type.id().getPath();
    return new SuitSet(
      piece(type, name + "_helmet", ArmorItem.Type.HELMET),
      piece(type, name + "_chestplate", ArmorItem.Type.CHESTPLATE),
      piece(type, name + "_leggings", ArmorItem.Type.LEGGINGS),
      piece(type, name + "_boots", ArmorItem.Type.BOOTS)
    );
  }

  private static DeferredItem<SuitArmorItem> piece(
    SuitType type,
    String name,
    ArmorItem.Type slot
  ) {
    return ITEMS.register(name, () ->
      new SuitArmorItem(
        type,
        ModArmorMaterials.SUIT,
        slot,
        new Item.Properties().durability(slot.getDurability(40)).fireResistant()
      )
    );
  }

  public record SuitSet(
    DeferredItem<SuitArmorItem> helmet,
    DeferredItem<SuitArmorItem> chestplate,
    DeferredItem<SuitArmorItem> leggings,
    DeferredItem<SuitArmorItem> boots
  ) {
    public List<DeferredItem<SuitArmorItem>> all() {
      return List.of(helmet, chestplate, leggings, boots);
    }
  }

  private ModItems() {}
}
