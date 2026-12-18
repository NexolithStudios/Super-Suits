package com.nexolith.supersuits.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nexolith.supersuits.ModTags;
import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.item.ModComponents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class SuitHud {
  private static final ResourceLocation FRAME = SuperSuits.id(
    "textures/gui/hud/frame.png"
  );
  private static final String[] DIRS = {
    "S",
    "SW",
    "W",
    "NW",
    "N",
    "NE",
    "E",
    "SE",
  };
  private static final int CYAN = 0xFF55E0FF;
  private static final int BOOT_TICKS = 20;

  private static int boot;

  private static boolean active(Minecraft mc) {
    if (
      mc.player == null || !mc.options.getCameraType().isFirstPerson()
    ) return false;
    ItemStack helmet = mc.player.getItemBySlot(EquipmentSlot.HEAD);
    return (
      helmet.is(ModTags.SUIT_HELMETS) &&
      !helmet.getOrDefault(ModComponents.MASK_OPEN.get(), false)
    );
  }

  public static void tick(Minecraft mc) {
    boot = active(mc) ? Math.min(boot + 1, BOOT_TICKS) : 0;
  }

  public static void render(GuiGraphics g, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.options.hideGui || !active(mc)) return;

    float pt = delta.getGameTimeDeltaPartialTick(false);
    float progress = Mth.clamp((boot + pt) / BOOT_TICKS, 0f, 1f);
    int w = g.guiWidth();
    int h = g.guiHeight();

    RenderSystem.enableBlend();
    g.setColor(1f, 1f, 1f, progress * 0.85f);
    g.blit(FRAME, 0, 0, 0f, 0f, w, h, w, h);
    g.setColor(1f, 1f, 1f, 1f);
    RenderSystem.disableBlend();

    if (progress < 1f) return;

    Font font = mc.font;
    Player p = mc.player;
    int dir = Math.floorMod(Math.round(p.getYRot() / 45f), 8);
    int heading = (int) Mth.positiveModulo(p.getYRot() + 180f, 360f);
    double speed = p.getDeltaMovement().length() * 20.0;

    g.drawCenteredString(
      font,
      DIRS[dir] + "  " + heading + "°",
      w / 2,
      8,
      CYAN
    );
    g.drawString(
      font,
      "HP  " + (int) p.getHealth() + "/" + (int) p.getMaxHealth(),
      12,
      h - 48,
      CYAN,
      false
    );
    g.drawString(font, "ALT " + (int) p.getY(), 12, h - 38, CYAN, false);
    g.drawString(
      font,
      String.format("SPD %.1f m/s", speed),
      12,
      h - 28,
      CYAN,
      false
    );
  }

  private SuitHud() {}
}
