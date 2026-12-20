package com.nexolith.supersuits.block.entity;

import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
  public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
    DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SuperSuits.MOD_ID);

  public static final DeferredHolder<
    BlockEntityType<?>,
    BlockEntityType<SuitGantryBlockEntity>
  > SUIT_GANTRY = BLOCK_ENTITIES.register("suit_gantry", () ->
    BlockEntityType.Builder.of(
      SuitGantryBlockEntity::new,
      ModBlocks.SUIT_GANTRY.get()
    ).build(null)
  );

  private ModBlockEntities() {}
}
