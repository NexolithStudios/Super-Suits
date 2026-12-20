package com.nexolith.supersuits.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

public class PodParticle extends TextureSheetParticle {
  public enum Kind {
    FLAME,
    SMOKE,
    DUST,
    STEAM,
    SPARK,
  }

  private final SpriteSet sprites;
  private final Kind kind;
  private final float startSize;
  private final float endSize;
  private final float startAlpha;

  protected PodParticle(
    ClientLevel level,
    double x,
    double y,
    double z,
    double vx,
    double vy,
    double vz,
    SpriteSet sprites,
    Kind kind
  ) {
    super(level, x, y, z);
    this.sprites = sprites;
    this.kind = kind;
    this.xd = vx;
    this.yd = vy;
    this.zd = vz;

    float size;
    float growth;
    float alpha;
    switch (kind) {
      case FLAME -> {
        lifetime = 8 + random.nextInt(6);
        size = 0.3f + random.nextFloat() * 0.2f;
        growth = 0.15f;
        alpha = 0.95f;
        friction = 0.86f;
        gravity = 0f;
        hasPhysics = false;
      }
      case SMOKE -> {
        lifetime = 50 + random.nextInt(40);
        size = 0.5f + random.nextFloat() * 0.3f;
        growth = 3.2f;
        alpha = 0.75f;
        friction = 0.93f;
        gravity = -0.012f;
        hasPhysics = true;
        float grey = 0.22f + random.nextFloat() * 0.1f;
        setColor(grey, grey, grey);
      }
      case DUST -> {
        lifetime = 35 + random.nextInt(25);
        size = 0.6f + random.nextFloat() * 0.4f;
        growth = 2.6f;
        alpha = 0.85f;
        friction = 0.9f;
        gravity = 0.003f;
        hasPhysics = true;
        float tone = 0.9f + random.nextFloat() * 0.15f;
        setColor(0.62f * tone, 0.58f * tone, 0.52f * tone);
      }
      case STEAM -> {
        lifetime = 16 + random.nextInt(10);
        size = 0.25f + random.nextFloat() * 0.15f;
        growth = 4f;
        alpha = 0.55f;
        friction = 0.88f;
        gravity = -0.04f;
        hasPhysics = false;
        float white = 0.92f + random.nextFloat() * 0.08f;
        setColor(white, white, white);
      }
      default -> {
        // SPARK
        lifetime = 10 + random.nextInt(12);
        size = 0.05f + random.nextFloat() * 0.04f;
        growth = 0.5f;
        alpha = 1f;
        friction = 0.97f;
        gravity = 0.75f;
        hasPhysics = true;
        setColor(1f, 0.75f + random.nextFloat() * 0.2f, 0.35f);
      }
    }

    this.startSize = size;
    this.endSize = size * growth;
    this.startAlpha = alpha;
    this.quadSize = size;
    this.alpha = alpha;
    setSpriteFromAge(sprites);
  }

  @Override
  public void tick() {
    super.tick();
    if (removed) return;

    setSpriteFromAge(sprites);
    float life = (float) age / lifetime;
    float eased = 1f - (1f - life) * (1f - life);
    quadSize = Mth.lerp(eased, startSize, endSize);
    alpha =
      startAlpha *
      (kind == Kind.FLAME || kind == Kind.SPARK ? 1f - life * life : 1f - life);
  }

  @Override
  public ParticleRenderType getRenderType() {
    return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
  }

  @Override
  public int getLightColor(float partialTick) {
    return kind == Kind.FLAME || kind == Kind.SPARK
      ? LightTexture.FULL_BRIGHT
      : super.getLightColor(partialTick);
  }

  public record Provider(
    SpriteSet sprites,
    Kind kind
  ) implements ParticleProvider<SimpleParticleType> {
    @Override
    public Particle createParticle(
      SimpleParticleType type,
      ClientLevel level,
      double x,
      double y,
      double z,
      double vx,
      double vy,
      double vz
    ) {
      return new PodParticle(level, x, y, z, vx, vy, vz, sprites, kind);
    }
  }
}
