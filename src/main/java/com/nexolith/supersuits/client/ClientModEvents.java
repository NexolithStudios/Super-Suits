package com.nexolith.supersuits.client;

import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.block.entity.ModBlockEntities;
import com.nexolith.supersuits.client.hud.SuitHud;
import com.nexolith.supersuits.client.particle.PodParticle;
import com.nexolith.supersuits.client.renderer.DropPodRenderer;
import com.nexolith.supersuits.client.renderer.FlyingSuitRenderer;
import com.nexolith.supersuits.client.renderer.SuitGantryRenderer;
import com.nexolith.supersuits.entity.ModEntities;
import com.nexolith.supersuits.particle.ModParticles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = SuperSuits.MOD_ID, value = Dist.CLIENT)
public final class ClientModEvents {
  @SubscribeEvent
  static void registerKeys(RegisterKeyMappingsEvent event) {
    event.register(ModKeys.TOGGLE_MASK);
    event.register(ModKeys.SUIT_MENU);
  }

  @SubscribeEvent
  static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
    event.registerEntityRenderer(
      ModEntities.DROP_POD.get(),
      DropPodRenderer::new
    );
    event.registerEntityRenderer(
      ModEntities.FLYING_SUIT.get(),
      FlyingSuitRenderer::new
    );
    event.registerBlockEntityRenderer(
      ModBlockEntities.SUIT_GANTRY.get(),
      SuitGantryRenderer::new
    );
  }

  @SubscribeEvent
  static void registerLayers(RegisterGuiLayersEvent event) {
    event.registerAbove(
      VanillaGuiLayers.CAMERA_OVERLAYS,
      SuperSuits.id("suit_hud"),
      SuitHud::render
    );
  }

  @SubscribeEvent
  static void registerParticles(RegisterParticleProvidersEvent event) {
    event.registerSpriteSet(ModParticles.POD_FLAME.get(), s ->
      new PodParticle.Provider(s, PodParticle.Kind.FLAME)
    );
    event.registerSpriteSet(ModParticles.POD_SMOKE.get(), s ->
      new PodParticle.Provider(s, PodParticle.Kind.SMOKE)
    );
    event.registerSpriteSet(ModParticles.POD_DUST.get(), s ->
      new PodParticle.Provider(s, PodParticle.Kind.DUST)
    );
    event.registerSpriteSet(ModParticles.POD_STEAM.get(), s ->
      new PodParticle.Provider(s, PodParticle.Kind.STEAM)
    );
    event.registerSpriteSet(ModParticles.POD_SPARK.get(), s ->
      new PodParticle.Provider(s, PodParticle.Kind.SPARK)
    );
  }
}
