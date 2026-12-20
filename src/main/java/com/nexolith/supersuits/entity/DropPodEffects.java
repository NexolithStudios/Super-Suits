package com.nexolith.supersuits.entity;

import static com.nexolith.supersuits.entity.DropPodEntity.READY;
import static com.nexolith.supersuits.entity.DropPodEntity.T_EJECT;
import static com.nexolith.supersuits.entity.DropPodEntity.T_IGNITE;
import static com.nexolith.supersuits.entity.DropPodEntity.T_OPEN;
import static com.nexolith.supersuits.entity.DropPodEntity.T_RISE;

import com.nexolith.supersuits.client.fx.CameraShake;
import com.nexolith.supersuits.particle.ModParticles;
import com.nexolith.supersuits.sound.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Drop pod timeline effects: sounds on the server, particles and camera shake on the client. */
final class DropPodEffects {
  private static final double[] SIDES = { -1, 1 };
  private static final double[][] NOZZLES = {
    { 7.5, 7.5 },
    { -7.5, 7.5 },
    { 7.5, -7.5 },
    { -7.5, -7.5 },
  };
  private static final double[][] FEET = {
    { 24.6, -17.2 },
    { -24.6, -17.2 },
    { 24.6, 17.2 },
    { -24.6, 17.2 },
  };

  private final DropPodEntity pod;
  private final RandomSource random = RandomSource.create();

  DropPodEffects(DropPodEntity pod) {
    this.pod = pod;
  }

  /** Runs once for every timeline tick of the current state. */
  void onEvent(DropPodEntity.State state, int t) {
    if (pod.level().isClientSide) {
      clientEvent(state, t);
    } else {
      serverEvent(state, t);
    }
  }

  // ---------- server: sounds ----------

  private void serverEvent(DropPodEntity.State state, int t) {
    switch (state) {
      case BRAKING -> {
        if (t == 0) sound(ModSounds.POD_RETRO, 4f, 1f);
      }
      case LANDED -> {
        switch (t) {
          case 0 -> {
            sound(ModSounds.POD_LAND, 4f, 1f);
            sound(ModSounds.POD_IMPACT, 2f, 1f);
          }
          case T_OPEN -> sound(ModSounds.POD_SERVO, 0.8f, 1.6f); // latch
          case T_OPEN + 4 -> sound(ModSounds.POD_HISS, 1.5f, 0.8f); // cap pressure release
          case T_OPEN + 10 -> sound(ModSounds.POD_HISS, 1f, 1.2f); // side vents
          case T_OPEN + 14 -> sound(ModSounds.POD_SERVO, 1.2f, 0.7f); // doors
          case T_OPEN + 36 -> sound(ModSounds.POD_CLUNK, 1f, 1f); // doors stop
          case T_EJECT -> sound(ModSounds.POD_SERVO, 1f, 0.8f); // carriage
          case T_EJECT + 18 -> sound(ModSounds.POD_SERVO_IN, 1f, 0.8f); // posts drop
          case T_EJECT + 26 -> sound(ModSounds.POD_CLUNK, 1.2f, 0.8f); // posts hit ground
          case T_EJECT + 28 -> sound(ModSounds.POD_SERVO, 1f, 0.6f); // platform lowers
          case T_EJECT + 44 -> {
            // clamps release
            sound(ModSounds.POD_HISS, 1.2f, 1.4f);
            sound(ModSounds.POD_CLUNK, 1f, 1.3f);
          }
          case READY -> sound(ModSounds.POD_READY, 1f, 1f);
          default -> {
          }
        }
      }
      case DEPARTING -> {
        switch (t) {
          case 0 -> sound(ModSounds.POD_SERVO_IN, 1f, 1.3f); // clamps
          case 4 -> sound(ModSounds.POD_SERVO_IN, 1f, 0.7f); // platform up
          case 16 -> sound(ModSounds.POD_SERVO_IN, 1f, 0.9f); // posts up
          case 20 -> sound(ModSounds.POD_SERVO_IN, 1f, 0.75f); // carriage in
          case 26 -> sound(ModSounds.POD_SERVO, 1.2f, 0.65f); // doors
          case 39 -> {
            // door slam
            sound(ModSounds.POD_CLUNK, 1.4f, 0.9f);
            sound(ModSounds.POD_IMPACT, 1f, 1.2f);
          }
          case 42 -> sound(ModSounds.POD_SERVO, 0.8f, 1.6f); // latch
          case 46 -> sound(ModSounds.POD_HISS, 1f, 1.1f); // cap seals
          case T_IGNITE -> sound(ModSounds.POD_IGNITE, 3f, 1f);
          case T_RISE -> sound(ModSounds.POD_LAUNCH, 4f, 1f);
          default -> {
          }
        }
      }
      default -> {
      }
    }
  }

  private void sound(
    DeferredHolder<SoundEvent, SoundEvent> sound,
    float volume,
    float pitch
  ) {
    pod
      .level()
      .playSound(
        null,
        pod.getX(),
        pod.getY() + 1.5,
        pod.getZ(),
        sound.get(),
        SoundSource.NEUTRAL,
        volume,
        pitch * (0.95f + random.nextFloat() * 0.1f)
      );
  }

  // ---------- client: one-shot effects ----------

  private void clientEvent(DropPodEntity.State state, int t) {
    switch (state) {
      case BRAKING -> {
        if (t == 0) {
          thrusterBurst(24);
          CameraShake.addFrom(pod.position(), 0.25f, 40);
        }
      }
      case LANDED -> {
        if (t == 0) {
          impact();
        } else if (t == T_OPEN) {
          sparks(at(0, 38, -23), 4, 0.12);
        } else if (t >= T_OPEN + 4 && t <= T_OPEN + 7) {
          capSteam();
        } else if (t >= T_OPEN + 10 && t <= T_OPEN + 13) {
          sideVents(4, 0.3);
        } else if (t == T_EJECT + 26) {
          for (double side : SIDES) dustPuff(at(11.5 * side, 0.3, -37), 10);
        } else if (t == T_EJECT + 42) {
          for (double side : SIDES) {
            dustPuff(at(9.5 * side, 0.3, -38.5), 4);
            dustPuff(at(9.5 * side, 0.3, -19.5), 4);
          }
        } else if (t >= T_EJECT + 44 && t <= T_EJECT + 46) {
          clampSteam();
        } else if (t > READY && (t - READY) % 60 == 30) {
          sideVents(2, 0.12);
        }
      }
      case DEPARTING -> {
        if (t == 39) {
          dustPuff(at(0, 0.3, -24), 12);
        } else if (t == 46) {
          capSteam();
        } else if (t == T_IGNITE) {
          thrusterBurst(32);
          dustRing(pod.getY() + 0.15, 40, 0.5);
          CameraShake.addFrom(pod.position(), 0.35f, 32);
        } else if (t == T_RISE) {
          CameraShake.addFrom(pod.position(), 0.3f, 32);
        }
      }
      default -> {
      }
    }
  }

  // ---------- client: continuous effects ----------

  void clientTick(DropPodEntity.State state, int t) {
    switch (state) {
      case FALLING -> {
        Vec3 top = at(0, 82, 0);
        for (int i = 0; i < 2; i++) spawn(
          ModParticles.POD_SMOKE.get(),
          top.add(spread(0.35)),
          Vec3.ZERO,
          true
        );
        if (random.nextInt(2) == 0) {
          Vec3 hull = at(rnd(22), 12 + random.nextDouble() * 40, rnd(22));
          spawn(
            ModParticles.POD_SPARK.get(),
            hull,
            pod.getDeltaMovement().scale(0.4).add(spread(0.05)),
            true
          );
        }
      }
      case BRAKING -> {
        thrusters(0, 2, 0.75, true);
        groundEffects(1f);
      }
      case LANDED -> {
        if (t < 60 && random.nextInt(2) == 0) {
          double a = random.nextDouble() * Mth.TWO_PI;
          double r = 1.5 + random.nextDouble() * 1.5;
          spawn(
            ModParticles.POD_DUST.get(),
            pod.position().add(Math.cos(a) * r, 0.2, Math.sin(a) * r),
            new Vec3(Math.cos(a) * 0.02, 0.01, Math.sin(a) * 0.02),
            false
          );
        }
      }
      case DEPARTING -> {
        if (t < T_IGNITE) return;
        float ramp = Math.min(1f, (t - T_IGNITE) / 20f);
        double hover = 6 * Math.min(1.0, (t - T_IGNITE) / 12.0);
        thrusters(
          hover,
          1 + Math.round(2 * ramp),
          0.5 + 0.4 * ramp,
          t >= T_RISE
        );
        groundEffects(0.4f + 0.6f * ramp);
      }
    }
  }

  // ---------- effect building blocks ----------

  private void impact() {
    Vec3 c = pod.position();

    // Expanding dust shockwave
    for (int i = 0; i < 56; i++) {
      double a = (i / 56.0) * Mth.TWO_PI;
      Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
      spawn(
        ModParticles.POD_DUST.get(),
        c.add(out.scale(1.4)).add(0, 0.2, 0),
        out.scale(0.45 + random.nextDouble() * 0.2).add(0, 0.02, 0),
        false
      );
    }
    // Heavy smoke billows
    for (int i = 0; i < 14; i++) {
      spawn(
        ModParticles.POD_SMOKE.get(),
        c.add(rnd(1.6), 0.5 + random.nextDouble() * 0.4, rnd(1.6)),
        new Vec3(rnd(0.08), 0.04 + random.nextDouble() * 0.05, rnd(0.08)),
        false
      );
    }
    // Ground debris
    BlockState ground = pod.level().getBlockState(pod.blockPosition().below());
    if (!ground.isAir()) {
      BlockParticleOption debris = new BlockParticleOption(
        ParticleTypes.BLOCK,
        ground
      );
      for (int i = 0; i < 40; i++) {
        spawn(
          debris,
          c.add(rnd(2.2), 0.1, rnd(2.2)),
          new Vec3(rnd(0.4), 0.25 + random.nextDouble() * 0.35, rnd(0.4)),
          false
        );
      }
    }
    // Sparks off the landing feet
    for (double[] foot : FEET) sparks(at(foot[0], 0.5, foot[1]), 6, 0.3);

    CameraShake.addFrom(c, 0.9f, 48);
  }

  private void thrusters(
    double hoverPx,
    int flames,
    double power,
    boolean force
  ) {
    Vec3 motion = pod.getDeltaMovement();
    for (double[] n : NOZZLES) {
      Vec3 nozzle = at(n[0], 5 + hoverPx, n[1]);
      for (int i = 0; i < flames; i++) {
        Vec3 vel = new Vec3(
          rnd(0.05),
          -power * (0.8 + random.nextDouble() * 0.4),
          rnd(0.05)
        ).add(motion);
        spawn(
          ModParticles.POD_FLAME.get(),
          nozzle.add(spread(0.08)),
          vel,
          force
        );
      }
      if (random.nextInt(2) == 0) {
        spawn(
          ModParticles.POD_SMOKE.get(),
          nozzle.add(0, -0.4, 0),
          new Vec3(rnd(0.06), -power * 0.4, rnd(0.06)).add(motion.scale(0.5)),
          force
        );
      }
    }
  }

  private void thrusterBurst(int count) {
    for (double[] n : NOZZLES) {
      Vec3 nozzle = at(n[0], 5, n[1]);
      for (int i = 0; i < count / 4; i++) {
        spawn(
          ModParticles.POD_FLAME.get(),
          nozzle,
          new Vec3(rnd(0.2), -0.4 - random.nextDouble() * 0.6, rnd(0.2)).add(
            pod.getDeltaMovement()
          ),
          true
        );
      }
    }
  }

  private void groundEffects(float strength) {
    double h = pod.heightAboveGround(12);
    if (h >= 12) return;
    float k = strength * (float) (1 - h / 12);
    dustRing(pod.getY() - h + 0.15, 1 + Math.round(6 * k), 0.25 + 0.35 * k);
  }

  private void dustRing(double y, int count, double speed) {
    for (int i = 0; i < count; i++) {
      double a = random.nextDouble() * Mth.TWO_PI;
      Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
      Vec3 pos = new Vec3(pod.getX(), y, pod.getZ()).add(
        out.scale(1.2 + random.nextDouble())
      );
      spawn(
        ModParticles.POD_DUST.get(),
        pos,
        out.scale(speed * (0.8 + random.nextDouble() * 0.4)).add(0, 0.015, 0),
        false
      );
    }
  }

  private void dustPuff(Vec3 pos, int count) {
    for (int i = 0; i < count; i++) {
      double a = random.nextDouble() * Mth.TWO_PI;
      spawn(
        ModParticles.POD_DUST.get(),
        pos,
        new Vec3(Math.cos(a) * 0.12, 0.02, Math.sin(a) * 0.12),
        false
      );
    }
  }

  private void sparks(Vec3 pos, int count, double speed) {
    for (int i = 0; i < count; i++) {
      spawn(
        ModParticles.POD_SPARK.get(),
        pos,
        new Vec3(rnd(speed), speed * (0.6 + random.nextDouble()), rnd(speed)),
        false
      );
    }
  }

  private void capSteam() {
    for (double x : SIDES) {
      for (double z : SIDES) {
        Vec3 out = dir(x, 0, z).normalize();
        for (int i = 0; i < 3; i++) {
          spawn(
            ModParticles.POD_STEAM.get(),
            at(9 * x, 63, 9 * z),
            out.scale(0.08).add(0, 0.18, 0).add(spread(0.03)),
            false
          );
        }
      }
    }
  }

  private void sideVents(int count, double speed) {
    for (double side : SIDES) {
      Vec3 out = dir(side, 0.12, 0);
      for (int i = 0; i < count; i++) {
        spawn(
          ModParticles.POD_STEAM.get(),
          at(24 * side, 38 + rnd(4), rnd(4)),
          out.scale(speed).add(spread(0.03)),
          false
        );
      }
    }
  }

  private void clampSteam() {
    for (double side : SIDES) {
      Vec3 p = at(10.25 * side, 19, -22.5);
      for (int i = 0; i < 3; i++) {
        spawn(
          ModParticles.POD_STEAM.get(),
          p,
          dir(side * 0.4, 1, 0).scale(0.12).add(spread(0.02)),
          false
        );
      }
      sparks(p, 2, 0.1);
    }
  }

  // ---------- helpers ----------

  /** Model-space pixel position (Blockbench coordinates) to a world position. */
  private Vec3 at(double x, double y, double z) {
    return pod.position().add(dir(x, y, z).scale(1 / 16.0));
  }

  /** Rotates a model-space vector into world space using the pod's facing. */
  private Vec3 dir(double x, double y, double z) {
    return new Vec3(x, y, z).yRot((180f - pod.getYRot()) * Mth.DEG_TO_RAD);
  }

  private Vec3 spread(double r) {
    return new Vec3(rnd(r), rnd(r), rnd(r));
  }

  private double rnd(double r) {
    return (random.nextDouble() * 2 - 1) * r;
  }

  private void spawn(ParticleOptions type, Vec3 pos, Vec3 vel, boolean force) {
    pod
      .level()
      .addParticle(type, force, pos.x, pos.y, pos.z, vel.x, vel.y, vel.z);
  }
}
