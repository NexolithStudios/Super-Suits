package com.nexolith.supersuits.datagen;

import com.nexolith.customizableadvancements.api.datagen.AdvancementTabs;
import com.nexolith.supersuits.SuperSuits;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = SuperSuits.MOD_ID)
public final class DataGenerators {
  @SubscribeEvent
  static void gatherData(GatherDataEvent event) {
    AdvancementTabs.register(event, SuperSuits.MOD_ID, ModAdvancements::tabs);
  }

  private DataGenerators() {}
}
