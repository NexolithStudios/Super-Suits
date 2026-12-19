package com.nexolith.supersuits.item;

import com.mojang.serialization.Codec;
import com.nexolith.supersuits.SuperSuits;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
  public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
    DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, SuperSuits.MOD_ID);

  public static final DeferredHolder<
    DataComponentType<?>,
    DataComponentType<Boolean>
  > MASK_OPEN = COMPONENTS.register("mask_open", () ->
    DataComponentType.<Boolean>builder()
      .persistent(Codec.BOOL)
      .networkSynchronized(ByteBufCodecs.BOOL)
      .build()
  );

  private ModComponents() {}
}
