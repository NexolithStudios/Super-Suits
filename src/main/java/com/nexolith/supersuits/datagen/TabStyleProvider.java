package com.nexolith.supersuits.datagen;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.nexolith.supersuits.advancement.TabStyle;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Writes assets/<namespace>/advancement_tabs/<tab>/root.json for every generated tab. */
public final class TabStyleProvider implements DataProvider {
  private final PackOutput.PathProvider paths;
  private final CompletableFuture<HolderLookup.Provider> lookup;

  public TabStyleProvider(
    PackOutput output,
    CompletableFuture<HolderLookup.Provider> lookup
  ) {
    this.paths = output.createPathProvider(
      PackOutput.Target.RESOURCE_PACK,
      "advancement_tabs"
    );
    this.lookup = lookup;
  }

  @Override
  public CompletableFuture<?> run(CachedOutput cache) {
    return lookup.thenCompose(registries ->
      CompletableFuture.allOf(
        ModAdvancements.tabs(registries)
          .stream()
          .map(tab -> {
            JsonElement json = TabStyle.CODEC.encodeStart(
              JsonOps.INSTANCE,
              tab.style()
            ).getOrThrow();
            return DataProvider.saveStable(
              cache,
              json,
              paths.json(tab.rootId())
            );
          })
          .toArray(CompletableFuture[]::new)
      )
    );
  }

  @Override
  public String getName() {
    return "Super Suits advancement tab styles";
  }
}
