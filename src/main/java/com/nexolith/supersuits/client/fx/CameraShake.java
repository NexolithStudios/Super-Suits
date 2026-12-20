package com.nexolith.supersuits.client.fx;

import com.nexolith.supersuits.SuperSuits;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Trauma-based camera shake; respects the vanilla "Screen Effect Scale" option. */
@EventBusSubscriber(modid = SuperSuits.MOD_ID, value = Dist.CLIENT)
public final class CameraShake {
  private static float trauma;

  public static void add(float amount) {
    trauma = Math.min(1f, trauma + amount);
  }

  /** Adds shake that falls off with the local player's distance from the source. */
  public static void addFrom(Vec3 source, float strength, double radius) {
    Player player = Minecraft.getInstance().player;
    if (player == null) return;
    double distance = player.position().distanceTo(source);
    if (distance < radius) add(strength * (float) (1 - distance / radius));
  }

  @SubscribeEvent
  static void onTick(ClientTickEvent.Post event) {
    trauma = Math.max(0f, trauma - 0.03f);
  }

  @SubscribeEvent
  static void onCamera(ViewportEvent.ComputeCameraAngles event) {
    if (trauma <= 0f) return;
    float scale = Minecraft.getInstance()
      .options.screenEffectScale()
      .get()
      .floatValue();
    float shake = trauma * trauma * scale;
    if (shake <= 0f) return;

    double t = (System.nanoTime() / 1.0e9) * 24.0;
    event.setYaw(event.getYaw() + shake * 2.5f * (float) Math.sin(t * 1.3));
    event.setPitch(
      event.getPitch() + shake * 2.0f * (float) Math.sin(t * 1.7 + 1.0)
    );
    event.setRoll(
      event.getRoll() + shake * 3.0f * (float) Math.sin(t * 2.3 + 2.0)
    );
  }

  private CameraShake() {}
}
