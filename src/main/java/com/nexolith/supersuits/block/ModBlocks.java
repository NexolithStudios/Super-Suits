package com.nexolith.supersuits.block;

import com.nexolith.supersuits.SuperSuits;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
  public static final DeferredRegister.Blocks BLOCKS =
    DeferredRegister.createBlocks(SuperSuits.MOD_ID);

  public static final DeferredBlock<SuitGantryBlock> SUIT_GANTRY =
    BLOCKS.register("suit_gantry", () ->
      new SuitGantryBlock(
        BlockBehaviour.Properties.of()
          .mapColor(MapColor.METAL)
          .strength(5f, 6f)
          .requiresCorrectToolForDrops()
          .sound(SoundType.NETHERITE_BLOCK)
          .noOcclusion()
      )
    );

  private ModBlocks() {}
}
