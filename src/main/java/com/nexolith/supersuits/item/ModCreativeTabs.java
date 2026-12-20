package com.nexolith.supersuits.item;

import com.nexolith.supersuits.SuperSuits;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
  public static final DeferredRegister<CreativeModeTab> TABS =
    DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SuperSuits.MOD_ID);

  public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN =
    TABS.register("main", () ->
      CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.supersuits"))
        .icon(() -> new ItemStack(ModItems.MARK_I.helmet().get()))
        .displayItems((params, output) -> {
          output.accept(ModItems.SUIT_GANTRY.get());
          for (ModItems.SuitSet set : List.of(
            ModItems.MARK_I,
            ModItems.VANGUARD
          )) {
            set.all().forEach(item -> output.accept(item.get()));
          }
        })
        .build()
    );

  private ModCreativeTabs() {}
}
