package com.nexolith.supersuits.client.renderer;

import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.entity.FlyingSuitEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/** Reuses each suit's armor model and texture, with shared fly/wrap animations. */
public class FlyingSuitModel extends GeoModel<FlyingSuitEntity> {
  private static final ResourceLocation ANIMATIONS = SuperSuits.id(
    "animations/entity/flying_suit.animation.json"
  );

  @Override
  public ResourceLocation getModelResource(FlyingSuitEntity suit) {
    ResourceLocation id = suit.suitId();
    return ResourceLocation.fromNamespaceAndPath(
      id.getNamespace(),
      "geo/item/armor/" + id.getPath() + ".geo.json"
    );
  }

  @Override
  public ResourceLocation getTextureResource(FlyingSuitEntity suit) {
    ResourceLocation id = suit.suitId();
    return ResourceLocation.fromNamespaceAndPath(
      id.getNamespace(),
      "textures/item/armor/" + id.getPath() + ".png"
    );
  }

  @Override
  public ResourceLocation getAnimationResource(FlyingSuitEntity suit) {
    return ANIMATIONS;
  }
}
