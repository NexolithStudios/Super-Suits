package com.nexolith.supersuits.sound;

import com.nexolith.supersuits.SuperSuits;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
  public static final DeferredRegister<SoundEvent> SOUNDS =
    DeferredRegister.create(Registries.SOUND_EVENT, SuperSuits.MOD_ID);

  public static final DeferredHolder<SoundEvent, SoundEvent> POD_RETRO =
    register("drop_pod.retro");
  public static final DeferredHolder<SoundEvent, SoundEvent> POD_LAND =
    register("drop_pod.land");
  public static final DeferredHolder<SoundEvent, SoundEvent> POD_IMPACT =
    register("drop_pod.impact");
  public static final DeferredHolder<SoundEvent, SoundEvent> POD_HISS =
    register("drop_pod.hiss");
  public static final DeferredHolder<SoundEvent, SoundEvent> POD_SERVO =
    register("drop_pod.servo");
  public static final DeferredHolder<SoundEvent, SoundEvent> POD_SERVO_IN =
    register("drop_pod.servo_in");
  public static final DeferredHolder<SoundEvent, SoundEvent> POD_CLUNK =
    register("drop_pod.clunk");
  public static final DeferredHolder<SoundEvent, SoundEvent> POD_READY =
    register("drop_pod.ready");
  public static final DeferredHolder<SoundEvent, SoundEvent> POD_IGNITE =
    register("drop_pod.ignite");
  public static final DeferredHolder<SoundEvent, SoundEvent> POD_LAUNCH =
    register("drop_pod.launch");

  private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
    return SOUNDS.register(name, () ->
      SoundEvent.createVariableRangeEvent(SuperSuits.id(name))
    );
  }

  private ModSounds() {}
}
