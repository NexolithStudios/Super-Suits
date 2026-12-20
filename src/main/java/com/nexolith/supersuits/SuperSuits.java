package com.nexolith.supersuits;

import com.nexolith.supersuits.data.ModAttachments;
import com.nexolith.supersuits.entity.ModEntities;
import com.nexolith.supersuits.item.ModComponents;
import com.nexolith.supersuits.network.ModNetwork;
import com.nexolith.supersuits.particle.ModParticles;
import com.nexolith.supersuits.sound.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(SuperSuits.MOD_ID)
public class SuperSuits {
  public static final String MOD_ID = "supersuits";

  public SuperSuits(IEventBus modBus) {
    ModAttachments.ATTACHMENTS.register(modBus);
    ModComponents.COMPONENTS.register(modBus);
    ModParticles.PARTICLES.register(modBus);
    ModSounds.SOUNDS.register(modBus);
    ModEntities.ENTITIES.register(modBus);
    modBus.addListener(ModNetwork::register);
  }

  public static ResourceLocation id(String path) {
    return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
  }
}
