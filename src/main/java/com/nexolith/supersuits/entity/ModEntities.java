package com.nexolith.supersuits.entity;

import com.nexolith.supersuits.SuperSuits;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
  public static final DeferredRegister<EntityType<?>> ENTITIES =
    DeferredRegister.create(Registries.ENTITY_TYPE, SuperSuits.MOD_ID);

  public static final DeferredHolder<
    EntityType<?>,
    EntityType<DropPodEntity>
  > DROP_POD = ENTITIES.register("drop_pod", () ->
    EntityType.Builder.<DropPodEntity>of(DropPodEntity::new, MobCategory.MISC)
      .sized(3.0f, 4.9f)
      .clientTrackingRange(10)
      .updateInterval(2)
      .fireImmune()
      .build("drop_pod")
  );

  public static final DeferredHolder<
    EntityType<?>,
    EntityType<FlyingSuitEntity>
  > FLYING_SUIT = ENTITIES.register("flying_suit", () ->
    EntityType.Builder.<FlyingSuitEntity>of(
      FlyingSuitEntity::new,
      MobCategory.MISC
    )
      .sized(0.6f, 1.8f)
      .clientTrackingRange(10)
      .updateInterval(1)
      .fireImmune()
      .build("flying_suit")
  );

  private ModEntities() {}
}
