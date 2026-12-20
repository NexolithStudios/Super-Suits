package com.nexolith.supersuits.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.entity.DropPodEntity;
import com.nexolith.supersuits.suit.SuitPieces;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3d;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class DropPodRenderer extends GeoEntityRenderer<DropPodEntity> {

  public DropPodRenderer(EntityRendererProvider.Context context) {
    super(context, new DefaultedEntityGeoModel<>(SuperSuits.id("drop_pod")));
    addRenderLayer(new AutoGlowingGeoLayer<>(this));
    shadowRadius = 1.5f;
  }

  /** Renders the pod, then the carried suit standing on the cradle's suit_anchor bone. */
  @Override
  public void render(
    DropPodEntity pod,
    float entityYaw,
    float partialTick,
    PoseStack poseStack,
    MultiBufferSource bufferSource,
    int packedLight
  ) {
    super.render(
      pod,
      entityYaw,
      partialTick,
      poseStack,
      bufferSource,
      packedLight
    );
    if (!pod.hasSuit()) return;

    GeoBone anchor = getGeoModel().getBone("suit_anchor").orElse(null);
    if (anchor == null) return;
    if (!anchor.isTrackingMatrices()) {
      anchor.setTrackingMatrices(true); // positions are available from the next frame
      return;
    }

    ArmorStand stand = displayStand(pod);
    float yaw = Mth.rotLerp(partialTick, pod.yRotO, pod.getYRot());
    stand.setYRot(yaw);
    stand.yRotO = yaw;
    stand.yBodyRot = yaw;
    stand.yBodyRotO = yaw;
    stand.yHeadRot = yaw;
    stand.yHeadRotO = yaw;
    for (int i = 0; i < 4; i++) {
      ItemStack piece = pod.suitPiece(i);
      if (!ItemStack.matches(stand.getItemBySlot(SuitPieces.SLOTS[i]), piece)) {
        stand.setItemSlot(SuitPieces.SLOTS[i], piece.copy());
      }
    }

    Vector3d at = anchor.getLocalPosition();
    poseStack.pushPose();
    poseStack.translate(at.x, at.y, at.z);
    Minecraft.getInstance()
      .getEntityRenderDispatcher()
      .render(
        stand,
        0,
        0,
        0,
        yaw,
        partialTick,
        poseStack,
        bufferSource,
        packedLight
      );
    poseStack.popPose();
  }

  private static ArmorStand displayStand(DropPodEntity pod) {
    if (pod.display == null) {
      ArmorStand stand = new ArmorStand(pod.level(), 0, 0, 0);
      stand.setInvisible(true);
      pod.display = stand;
    }
    return pod.display;
  }
}
