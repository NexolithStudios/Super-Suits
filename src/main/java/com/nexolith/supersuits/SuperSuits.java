package com.nexolith.supersuits;

import com.nexolith.supersuits.data.ModAttachments;
import com.nexolith.supersuits.item.ModComponents;
import com.nexolith.supersuits.network.ModNetwork;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(SuperSuits.MODID)
public class SuperSuits {

  public static final String MODID = "supersuits";

  public SuperSuits(IEventBus modBus) {
    ModAttachments.ATTACHMENTS.register(modBus);
    ModComponents.COMPONENTS.register(modBus);
    modBus.addListener(ModNetwork::register);
  }

  public static ResourceLocation id(String path) {
    return ResourceLocation.fromNamespaceAndPath(MODID, path);
  }
}
