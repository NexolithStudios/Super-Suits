package com.nexolith.supersuits.client.renderer;

import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.entity.DropPodEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class DropPodRenderer extends GeoEntityRenderer<DropPodEntity> {
  public DropPodRenderer(EntityRendererProvider.Context context) {
    super(context, new DefaultedEntityGeoModel<>(SuperSuits.id("drop_pod")));
    addRenderLayer(new AutoGlowingGeoLayer<>(this));
    shadowRadius = 1.5f;
  }
}
