package com.nexolith.supersuits.particle;

import com.nexolith.supersuits.SuperSuits;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {
  public static final DeferredRegister<ParticleType<?>> PARTICLES =
    DeferredRegister.create(Registries.PARTICLE_TYPE, SuperSuits.MOD_ID);

  public static final DeferredHolder<
    ParticleType<?>,
    SimpleParticleType
  > POD_FLAME = register("pod_flame");
  public static final DeferredHolder<
    ParticleType<?>,
    SimpleParticleType
  > POD_SMOKE = register("pod_smoke");
  public static final DeferredHolder<
    ParticleType<?>,
    SimpleParticleType
  > POD_DUST = register("pod_dust");
  public static final DeferredHolder<
    ParticleType<?>,
    SimpleParticleType
  > POD_STEAM = register("pod_steam");
  public static final DeferredHolder<
    ParticleType<?>,
    SimpleParticleType
  > POD_SPARK = register("pod_spark");

  private static DeferredHolder<ParticleType<?>, SimpleParticleType> register(
    String name
  ) {
    return PARTICLES.register(name, () -> new SimpleParticleType(true));
  }

  private ModParticles() {}
}
