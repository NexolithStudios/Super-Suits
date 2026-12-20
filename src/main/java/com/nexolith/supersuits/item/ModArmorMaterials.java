package com.nexolith.supersuits.item;

import com.nexolith.supersuits.SuperSuits;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModArmorMaterials {
  public static final DeferredRegister<ArmorMaterial> MATERIALS =
    DeferredRegister.create(Registries.ARMOR_MATERIAL, SuperSuits.MOD_ID);

  public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SUIT =
    MATERIALS.register("suit", () -> {
      EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(
        ArmorItem.Type.class
      );
      defense.put(ArmorItem.Type.HELMET, 3);
      defense.put(ArmorItem.Type.CHESTPLATE, 8);
      defense.put(ArmorItem.Type.LEGGINGS, 6);
      defense.put(ArmorItem.Type.BOOTS, 3);
      defense.put(ArmorItem.Type.BODY, 11);
      return new ArmorMaterial(
        defense,
        15,
        SoundEvents.ARMOR_EQUIP_NETHERITE,
        () -> Ingredient.of(Items.NETHERITE_SCRAP),
        List.of(new ArmorMaterial.Layer(SuperSuits.id("suit"))),
        3.0f,
        0.1f
      );
    });

  private ModArmorMaterials() {}
}
