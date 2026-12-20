package com.nexolith.supersuits.client.renderer;

import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.item.SuitArmorItem;
import com.nexolith.supersuits.suit.SuitType;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Reads geo/item/armor/<suit>.geo.json, animations/item/armor/<suit>..., textures/item/armor/<suit>.png */
public class SuitArmorRenderer extends GeoArmorRenderer<SuitArmorItem> {
  public SuitArmorRenderer(SuitType suit) {
    super(
      new DefaultedItemGeoModel<>(SuperSuits.id("armor/" + suit.id().getPath()))
    );
    addRenderLayer(new AutoGlowingGeoLayer<>(this));
  }
}
