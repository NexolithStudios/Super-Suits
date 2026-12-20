package com.nexolith.supersuits.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.nexolith.supersuits.entity.FlyingSuitEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class FlyingSuitRenderer extends GeoEntityRenderer<FlyingSuitEntity> {
  public FlyingSuitRenderer(EntityRendererProvider.Context context) {
    super(context, new FlyingSuitModel());
    addRenderLayer(new AutoGlowingGeoLayer<>(this));
    shadowRadius = 0.4f;
  }

  /** Leans the whole suit forward into its flight direction, pivoting at chest height. */
  @Override
  public void render(
    FlyingSuitEntity suit,
    float entityYaw,
    float partialTick,
    PoseStack poseStack,
    MultiBufferSource bufferSource,
    int packedLight
  ) {
    float lean = suit.lean(partialTick);
    if (lean < 0.5f) {
      super.render(
        suit,
        entityYaw,
        partialTick,
        poseStack,
        bufferSource,
        packedLight
      );
      return;
    }
    float yaw =
      Mth.rotLerp(partialTick, suit.yRotO, suit.getYRot()) * Mth.DEG_TO_RAD;
    poseStack.pushPose();
    poseStack.translate(0, 1.0, 0);
    poseStack.mulPose(
      new Quaternionf().rotateAxis(
        lean * Mth.DEG_TO_RAD,
        Mth.cos(yaw),
        0,
        Mth.sin(yaw)
      )
    );
    poseStack.translate(0, -1.0, 0);
    super.render(
      suit,
      entityYaw,
      partialTick,
      poseStack,
      bufferSource,
      packedLight
    );
    poseStack.popPose();
  }
}
