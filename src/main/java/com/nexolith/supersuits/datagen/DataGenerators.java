package com.nexolith.supersuits.datagen;

import com.nexolith.supersuits.SuperSuits;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.AdvancementProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = SuperSuits.MOD_ID)
public final class DataGenerators {

  @SubscribeEvent
  static void gatherData(GatherDataEvent event) {
    DataGenerator generator = event.getGenerator();
    PackOutput output = generator.getPackOutput();
    CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();

    generator.addProvider(
      event.includeServer(),
      new AdvancementProvider(
        output,
        lookup,
        event.getExistingFileHelper(),
        List.of((registries, saver, files) ->
          ModAdvancements.tabs(registries).forEach(tab ->
            tab.saveAdvancements(saver)
          )
        )
      )
    );

    generator.addProvider(
      event.includeClient(),
      new TabStyleProvider(output, lookup)
    );
    generator.addProvider(
      event.includeClient(),
      new AdvancementLangProvider(output, lookup)
    );
  }

  private DataGenerators() {}
}
