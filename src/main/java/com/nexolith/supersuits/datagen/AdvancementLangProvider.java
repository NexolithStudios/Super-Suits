package com.nexolith.supersuits.datagen;

import com.google.gson.JsonObject;
import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.advancement.AdvancementTab;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

/**
 * Writes assets/supersuits_generated/lang/<locale>.json from the builders' translate() calls.
 * A separate namespace means these never collide with hand-written lang files;
 * Minecraft merges every namespace's lang files.
 */
public final class AdvancementLangProvider implements DataProvider {
  private static final String NAMESPACE = SuperSuits.MOD_ID + "_generated";

  private final PackOutput.PathProvider paths;
  private final CompletableFuture<HolderLookup.Provider> lookup;

  public AdvancementLangProvider(
    PackOutput output,
    CompletableFuture<HolderLookup.Provider> lookup
  ) {
    this.paths = output.createPathProvider(
      PackOutput.Target.RESOURCE_PACK,
      "lang"
    );
    this.lookup = lookup;
  }

  @Override
  public CompletableFuture<?> run(CachedOutput cache) {
    return lookup.thenCompose(registries -> {
      Map<String, Map<String, String>> merged = new TreeMap<>();
      for (AdvancementTab tab : ModAdvancements.tabs(registries)) {
        tab
          .translations()
          .forEach((locale, entries) ->
            merged.computeIfAbsent(locale, l -> new TreeMap<>()).putAll(entries)
          );
      }

      return CompletableFuture.allOf(
        merged
          .entrySet()
          .stream()
          .map(entry -> {
            JsonObject json = new JsonObject();
            entry.getValue().forEach(json::addProperty);
            return DataProvider.saveStable(
              cache,
              json,
              paths.json(
                ResourceLocation.fromNamespaceAndPath(NAMESPACE, entry.getKey())
              )
            );
          })
          .toArray(CompletableFuture[]::new)
      );
    });
  }

  @Override
  public String getName() {
    return "Super Suits advancement translations";
  }
}
