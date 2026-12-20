package com.nexolith.supersuits.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.block.SuitGantryBlock;
import com.nexolith.supersuits.block.entity.SuitGantryBlockEntity;
import com.nexolith.supersuits.suit.SuitPieces;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Rotations;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Renders the gantry, then the stored suit on an invisible armor stand so it uses the real armor renderer. */
public class SuitGantryRenderer
  extends GeoBlockRenderer<SuitGantryBlockEntity>
{
  public SuitGantryRenderer(BlockEntityRendererProvider.Context context) {
    super(new DefaultedBlockGeoModel<>(SuperSuits.id("suit_gantry")));
    addRenderLayer(new AutoGlowingGeoLayer<>(this));
  }

  @Override
  public void render(
    SuitGantryBlockEntity gantry,
    float partialTick,
    PoseStack poseStack,
    MultiBufferSource bufferSource,
    int packedLight,
    int packedOverlay
  ) {
    super.render(
      gantry,
      partialTick,
      poseStack,
      bufferSource,
      packedLight,
      packedOverlay
    );
    if (gantry.isEmpty() || gantry.getLevel() == null) return;

    ArmorStand stand = displayStand(gantry);
    float yaw = gantry
      .getBlockState()
      .getValue(SuitGantryBlock.FACING)
      .toYRot();
    stand.setYRot(yaw);
    stand.yRotO = yaw;
    stand.yBodyRot = yaw;
    stand.yBodyRotO = yaw;
    stand.yHeadRot = yaw;
    stand.yHeadRotO = yaw;
    for (int i = 0; i < 4; i++) {
      ItemStack piece = gantry.piece(i);
      if (!ItemStack.matches(stand.getItemBySlot(SuitPieces.SLOTS[i]), piece)) {
        stand.setItemSlot(SuitPieces.SLOTS[i], piece.copy());
      }
    }

    poseStack.pushPose();
    poseStack.translate(0.5, 3 / 16.0, 0.5);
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

  private static ArmorStand displayStand(SuitGantryBlockEntity gantry) {
    if (gantry.display == null) {
      ArmorStand stand = new ArmorStand(gantry.getLevel(), 0, 0, 0);
      stand.setInvisible(true);
      stand.setRightArmPose(new Rotations(0, 0, 8));
      stand.setLeftArmPose(new Rotations(0, 0, -8));
      gantry.display = stand;
    }
    return gantry.display;
  }

  @Override
  public AABB getRenderBoundingBox(SuitGantryBlockEntity gantry) {
    return new AABB(gantry.getBlockPos())
      .inflate(1.5, 0, 1.5)
      .expandTowards(0, 2, 0);
  }
}
