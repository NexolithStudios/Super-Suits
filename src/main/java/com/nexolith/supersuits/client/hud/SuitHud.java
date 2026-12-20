package com.nexolith.supersuits.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.item.ModComponents;
import com.nexolith.supersuits.item.SuitArmorItem;
import com.nexolith.supersuits.suit.SuitType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The first-person visor HUD, shown while wearing a suit helmet with the mask closed. It boots up
 * when the mask closes and powers down when it opens, tinted with the suit's {@link SuitType#hudColor()}.
 */
public final class SuitHud {
  private static final ResourceLocation VISOR = SuperSuits.id(
    "textures/gui/hud/visor.png"
  );
  private static final String[] CARDINALS = {
    "N",
    "NE",
    "E",
    "SE",
    "S",
    "SW",
    "W",
    "NW",
  };
  private static final String[] BOOT_LINES = {
    "init",
    "power",
    "armor",
    "sensors",
    "targeting",
    "ready",
  };
  private static final EquipmentSlot[] ARMOR = {
    EquipmentSlot.HEAD,
    EquipmentSlot.CHEST,
    EquipmentSlot.LEGS,
    EquipmentSlot.FEET,
  };
  private static final int RED = 0xFF4646;
  private static final int AMBER = 0xFFC040;
  private static final int WHITE = 0xFFFFFF;

  // Boot timeline, in ticks after the mask closes
  private static final int POWER_UP = 10;
  private static final int LINES_START = 8;
  private static final int LINE_EVERY = 4;
  private static final int SLIDE_IN = 24;
  private static final int SLIDE_TICKS = 12;
  private static final int BOOT_DONE = 46;
  private static final int SHUTDOWN_TICKS = 8;

  private static final double TARGET_RANGE = 64;
  private static final double GROUND_RANGE = 64;

  private static final List<Gauge> GAUGES = new ArrayList<>();

  private static int boot = -1; // ticks since the mask closed, -1 while the HUD is off
  private static int shutdown; // ticks left of the power-down
  private static int ticks;
  private static int color = 0x5AB4FF;
  private static Component suitName = Component.empty();
  private static @Nullable Entity target;
  private static int lock; // ticks the current target has been held
  private static double ground = -1; // blocks to the ground below, -1 if out of range

  /** A bar in the status panel, for later systems like suit power or ability cooldowns. */
  public record Gauge(Component label, ToDoubleFunction<Player> value) {}

  /** Adds a status bar. {@code value} returns 0..1 to fill it, or a negative number to hide it. */
  public static void addGauge(Component label, ToDoubleFunction<Player> value) {
    GAUGES.add(new Gauge(label, value));
  }

  private static @Nullable SuitType activeSuit(Player player) {
    ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
    if (!(helmet.getItem() instanceof SuitArmorItem armor)) return null;
    return helmet.getOrDefault(ModComponents.MASK_OPEN.get(), false)
      ? null
      : armor.suit();
  }

  public static void reset() {
    boot = -1;
    shutdown = 0;
    target = null;
  }

  // ---------- ticking ----------

  public static void tick(Minecraft mc) {
    ticks++;
    Player player = mc.player;
    SuitType suit =
      player == null || player.isSpectator() ? null : activeSuit(player);

    if (suit != null) {
      if (boot < 0) {
        boot = 0;
        shutdown = 0;
        color = suit.hudColor();
        suitName = suit.displayName();
        mc
          .getSoundManager()
          .play(
            SimpleSoundInstance.forUI(SoundEvents.BEACON_ACTIVATE, 1.8f, 0.3f)
          );
      } else if (boot < 100_000) {
        boot++;
      }
      scan(mc, player);
      return;
    }

    if (boot >= 0) {
      shutdown = SHUTDOWN_TICKS;
      mc
        .getSoundManager()
        .play(
          SimpleSoundInstance.forUI(SoundEvents.BEACON_DEACTIVATE, 1.8f, 0.3f)
        );
    } else if (shutdown > 0) {
      shutdown--;
    }
    boot = -1;
    target = null;
  }

  /** Finds what the visor is looking at (well past normal reach) and the height above the ground. */
  private static void scan(Minecraft mc, Player player) {
    Vec3 eye = player.getEyePosition();
    Vec3 end = eye.add(player.getViewVector(1f).scale(TARGET_RANGE));
    BlockHitResult wall = mc.level.clip(
      new ClipContext(
        eye,
        end,
        ClipContext.Block.COLLIDER,
        ClipContext.Fluid.NONE,
        player
      )
    );
    if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();

    AABB sweep = player
      .getBoundingBox()
      .expandTowards(end.subtract(eye))
      .inflate(1);
    EntityHitResult hit = ProjectileUtil.getEntityHitResult(
      player,
      eye,
      end,
      sweep,
      e -> !e.isSpectator() && e.isPickable() && !e.isInvisibleTo(player),
      eye.distanceToSqr(end)
    );
    Entity found = hit == null ? null : hit.getEntity();
    if (found != target) {
      target = found;
      lock = 0;
    } else if (found != null) {
      lock++;
    }

    Vec3 feet = player.position().add(0, 0.01, 0);
    BlockHitResult below = mc.level.clip(
      new ClipContext(
        feet,
        feet.subtract(0, GROUND_RANGE, 0),
        ClipContext.Block.COLLIDER,
        ClipContext.Fluid.ANY,
        player
      )
    );
    ground =
      below.getType() == HitResult.Type.MISS
        ? -1
        : Math.max(0, player.getY() - below.getLocation().y);
  }

  // ---------- rendering ----------

  public static void render(GuiGraphics g, DeltaTracker delta) {
    Minecraft mc = Minecraft.getInstance();
    Player player = mc.player;
    if (
      player == null ||
      mc.options.hideGui ||
      !mc.options.getCameraType().isFirstPerson()
    ) return;

    float pt = delta.getGameTimeDeltaPartialTick(false);
    int w = g.guiWidth();
    int h = g.guiHeight();
    if (boot < 0) {
      if (shutdown > 0) powerDown(g, w, h, (shutdown - pt) / SHUTDOWN_TICKS);
      return;
    }

    float t = boot + pt;
    float power = flicker(t);
    float slide = ease((t - SLIDE_IN) / SLIDE_TICKS);
    float hurt = player.hurtTime > 0 ? player.hurtTime / 10f : 0f;
    boolean critical = player.getHealth() <= player.getMaxHealth() * 0.3f;

    visor(g, w, h, power, hurt, critical);
    if (t < POWER_UP) powerUp(g, w, h, t / POWER_UP);

    Font font = mc.font;
    int jitter = hurt > 0.4f ? ((ticks * 37) % 5) - 2 : 0;
    g.pose().pushPose();
    g.pose().translate(jitter, 0f, 0f);
    if (slide > 0) {
      float a = slide * power;
      compass(g, font, player, pt, w / 2, Math.round(-36 * (1 - slide)), a);
      if (!mc.getDebugOverlay().showDebugScreen()) status(
        g,
        font,
        player,
        16 - Math.round(140 * (1 - slide)),
        30,
        a
      );
      flight(
        g,
        font,
        player,
        w - 16 + Math.round(120 * (1 - slide)),
        h / 2 - 24,
        a
      );
      reticle(g, font, player, pt, w / 2, h / 2, a);
      warnings(g, font, player, w / 2, 44, a, critical);
    }
    if (t < BOOT_DONE + 8) bootText(g, font, player, w / 2, h / 2 + 20, t);
    g.pose().popPose();
  }

  /** Visor edges, scanlines and corner brackets. The edges go red when hurt or on low health. */
  private static void visor(
    GuiGraphics g,
    int w,
    int h,
    float power,
    float hurt,
    boolean critical
  ) {
    float r = (((color >> 16) & 255) / 255f) * 0.25f;
    float gr = (((color >> 8) & 255) / 255f) * 0.25f;
    float b = ((color & 255) / 255f) * 0.25f;
    float danger = Math.max(
      hurt * 0.8f,
      critical ? 0.35f + 0.25f * Mth.sin(ticks * 0.25f) : 0f
    );
    RenderSystem.enableBlend();
    g.setColor(
      Mth.lerp(danger, r, 0.6f),
      Mth.lerp(danger, gr, 0.05f),
      Mth.lerp(danger, b, 0.05f),
      0.9f * power
    );
    g.blit(VISOR, 0, 0, w, h, 0f, 0f, 256, 144, 256, 144);
    g.setColor(1f, 1f, 1f, 1f);
    RenderSystem.disableBlend();

    int line = argb(color, 0.035f * power);
    for (int y = 0; y < h; y += 3) g.fill(0, y, w, y + 1, line);

    int c = argb(color, 0.7f * power);
    int m = 10;
    int len = 22;
    bracket(g, m, m, len, 1, 1, c);
    bracket(g, w - m - 1, m, len, -1, 1, c);
    bracket(g, m, h - m - 1, len, 1, -1, c);
    bracket(g, w - m - 1, h - m - 1, len, -1, -1, c);
  }

  /** Visor flickers on over the first few ticks. */
  private static float flicker(float t) {
    if (t >= 8) return 1f;
    int step = (int) t;
    return step == 1 || step == 4 || step == 6
      ? 0.25f
      : Math.min(1f, t / 8f + 0.3f);
  }

  /** A band of light opening from the middle of the screen as the visor powers up. */
  private static void powerUp(GuiGraphics g, int w, int h, float f) {
    int half = Math.round((h / 2f) * ease(f));
    int edge = argb(color, 0.6f * (1 - f));
    g.fill(0, h / 2 - half, w, h / 2 + half + 1, argb(color, 0.08f * (1 - f)));
    g.fill(0, h / 2 - half, w, h / 2 - half + 1, edge);
    g.fill(0, h / 2 + half, w, h / 2 + half + 1, edge);
  }

  /** The visor collapses to a line and goes out. {@code f} runs from 1 to 0. */
  private static void powerDown(GuiGraphics g, int w, int h, float f) {
    int half = Math.round((h / 2f) * f * f);
    int span = Math.round((w / 2f) * f);
    g.fill(0, h / 2 - half, w, h / 2 + half + 1, argb(color, 0.10f * f));
    g.fill(w / 2 - span, h / 2, w / 2 + span, h / 2 + 1, argb(color, 0.8f * f));
  }

  /** Heading tape across the top, with the exact heading in a box under the pointer. */
  private static void compass(
    GuiGraphics g,
    Font font,
    Player player,
    float pt,
    int cx,
    int y,
    float a
  ) {
    float heading = Mth.positiveModulo(
      Mth.rotLerp(pt, player.yRotO, player.getYRot()) + 180f,
      360f
    );
    int half = 100;
    float perDegree = half / 70f;
    int base = y + 20;

    g.fill(cx - half, base, cx + half + 1, base + 1, argb(color, 0.3f * a));
    for (
      int deg = (int) Math.floor((heading - 70) / 5f) * 5;
      deg <= heading + 70;
      deg += 5
    ) {
      float dx = (deg - heading) * perDegree;
      if (Math.abs(dx) > half) continue;
      float fade = a * (1f - Math.abs(dx) / half);
      int x = cx + Math.round(dx);
      int d = Math.floorMod(deg, 360);
      int len = d % 45 == 0 ? 5 : d % 15 == 0 ? 3 : 1;
      g.fill(x, base - len, x + 1, base, argb(color, fade));
      if (d % 45 == 0) {
        String label = CARDINALS[d / 45];
        text(
          g,
          font,
          label,
          x - font.width(label) / 2 + 1,
          base - 15,
          d == 0 ? WHITE : color,
          fade
        );
      }
    }

    g.fill(cx, base + 1, cx + 1, base + 5, argb(color, a));
    String readout = String.format(
      Locale.ROOT,
      "%03d",
      Math.round(heading) % 360
    );
    int width = font.width(readout);
    box(g, cx - width / 2 - 3, base + 5, width + 6, 12, a);
    text(g, font, readout, cx - width / 2, base + 7, color, a);
  }

  /** Suit name, hull, each armor piece's condition, then any extra gauges. */
  private static void status(
    GuiGraphics g,
    Font font,
    Player player,
    int x,
    int y,
    float a
  ) {
    double[] values = new double[GAUGES.size()];
    int rows = 2;
    for (int i = 0; i < values.length; i++) {
      values[i] = GAUGES.get(i).value().applyAsDouble(player);
      if (values[i] >= 0) rows++;
    }
    panel(g, x - 5, y - 5, 130, 21 + rows * 12, a);
    text(
      g,
      font,
      suitName.getString().toUpperCase(Locale.ROOT),
      x,
      y,
      color,
      a
    );
    g.fill(x, y + 10, x + 112, y + 11, argb(color, 0.4f * a));
    y += 15;

    float hp = player.getHealth() / player.getMaxHealth();
    int hull = hp <= 0.3f ? RED : hp <= 0.6f ? AMBER : color;
    label(g, font, "hud.supersuits.hull", x, y, a);
    bar(
      g,
      x + 36,
      y + 2,
      64,
      hp,
      player.getAbsorptionAmount() / player.getMaxHealth(),
      hull,
      a
    );
    text(
      g,
      font,
      String.valueOf(Mth.ceil(player.getHealth())),
      x + 104,
      y,
      hull,
      a
    );
    y += 12;

    label(g, font, "hud.supersuits.armor", x, y, a);
    for (int i = 0; i < ARMOR.length; i++) {
      ItemStack piece = player.getItemBySlot(ARMOR[i]);
      int bx = x + 36 + i * 16;
      if (piece.isEmpty()) {
        g.fill(bx, y + 2, bx + 14, y + 6, argb(RED, 0.3f * a));
        continue;
      }
      float left = condition(piece);
      bar(
        g,
        bx,
        y + 2,
        14,
        left,
        0f,
        left < 0.2f ? RED : left < 0.5f ? AMBER : color,
        a
      );
    }
    text(
      g,
      font,
      Math.round(integrity(player) * 100) + "%",
      x + 104,
      y,
      color,
      a
    );
    y += 12;

    for (int i = 0; i < values.length; i++) {
      if (values[i] < 0) continue;
      text(
        g,
        font,
        GAUGES.get(i).label().getString().toUpperCase(Locale.ROOT),
        x,
        y,
        color,
        0.75f * a
      );
      bar(g, x + 36, y + 2, 64, (float) values[i], 0f, color, a);
      y += 12;
    }
  }

  /** Altitude, height above ground, speed and climb rate, right-aligned to {@code xr}. */
  private static void flight(
    GuiGraphics g,
    Font font,
    Player player,
    int xr,
    int y,
    float a
  ) {
    double dx = player.getX() - player.xo;
    double dy = player.getY() - player.yo;
    double dz = player.getZ() - player.zo;
    double speed = Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
    double climb = dy * 20.0;
    int climbColor = climb < -20 ? RED : color;

    panel(g, xr - 87, y - 5, 92, 51, a);
    row(
      g,
      font,
      "hud.supersuits.alt",
      String.valueOf(Mth.floor(player.getY())),
      xr,
      y,
      color,
      a
    );
    row(
      g,
      font,
      "hud.supersuits.agl",
      ground < 0 ? "---" : String.format(Locale.ROOT, "%.1f", ground),
      xr,
      y + 11,
      color,
      a
    );
    row(
      g,
      font,
      "hud.supersuits.spd",
      String.format(Locale.ROOT, "%.1f", speed),
      xr,
      y + 22,
      color,
      a
    );
    row(
      g,
      font,
      "hud.supersuits.vs",
      String.format(Locale.ROOT, "%+.1f", climb),
      xr,
      y + 33,
      climbColor,
      a
    );

    // Climb needle: centre is level, top and bottom are +/-20 blocks a second
    int tx = xr - 80;
    int mid = y + 20;
    int track = argb(color, 0.3f * a);
    g.fill(tx, y, tx + 1, y + 41, track);
    for (int k = -2; k <= 2; k++) g.fill(
      tx - 2,
      mid + k * 10,
      tx,
      mid + k * 10 + 1,
      track
    );
    int needle =
      mid - Math.round(Mth.clamp((float) climb / 20f, -1f, 1f) * 20f);
    g.fill(tx - 3, needle, tx + 4, needle + 1, argb(climbColor, a));
  }

  /** Corner brackets round the crosshair that close in on a target, with its name, health and range. */
  private static void reticle(
    GuiGraphics g,
    Font font,
    Player player,
    float pt,
    int cx,
    int cy,
    float a
  ) {
    Entity locked = target != null && target.isAlive() ? target : null;
    float k = locked == null ? 0f : ease((lock + pt) / 6f);
    boolean hostile = locked instanceof Enemy;
    int tint = hostile ? RED : color;
    int r = Math.round(Mth.lerp(k, 13f, 8f));
    int c = argb(tint, (0.55f + 0.4f * k) * a);
    for (int sx = -1; sx <= 1; sx += 2) {
      for (int sy = -1; sy <= 1; sy += 2) {
        int x = cx + sx * r;
        int y = cy + sy * r;
        hline(g, x, x - sx * 3, y, c);
        vline(g, x, y, y - sy * 3, c);
      }
    }
    if (locked == null) return;

    float ta = a * k;
    int x = cx + 20;
    int y = cy - 14;
    String name = locked.getDisplayName().getString().toUpperCase(Locale.ROOT);
    boolean hasHealth = locked instanceof LivingEntity;
    panel(
      g,
      x - 4,
      y - 4,
      Math.max(font.width(name), 66) + 8,
      hasHealth ? 33 : 23,
      ta
    );
    text(g, font, name, x, y, tint, ta);
    y += 11;
    if (locked instanceof LivingEntity living) {
      bar(
        g,
        x,
        y + 1,
        50,
        living.getHealth() / living.getMaxHealth(),
        0f,
        tint,
        ta
      );
      text(
        g,
        font,
        String.valueOf(Mth.ceil(living.getHealth())),
        x + 54,
        y - 1,
        tint,
        ta
      );
      y += 10;
    }
    double range = player
      .getEyePosition()
      .distanceTo(locked.getBoundingBox().getCenter());
    text(
      g,
      font,
      String.format(Locale.ROOT, "%.1f m", range),
      x,
      y,
      color,
      0.75f * ta
    );
  }

  /** Flashing warnings under the compass, most urgent first, two at a time. */
  private static void warnings(
    GuiGraphics g,
    Font font,
    Player player,
    int cx,
    int y,
    float a,
    boolean critical
  ) {
    if ((ticks / 6) % 2 == 1) return;
    List<String> list = new ArrayList<>(2);
    if (critical) list.add("hull");
    if (
      !player.getAbilities().flying &&
      player.fallDistance > 4 &&
      player.getDeltaMovement().y < -0.6 &&
      ground >= 0 &&
      ground < 12
    ) list.add("pull_up");
    if (player.isOnFire() || player.isInLava()) list.add("thermal");
    if (player.getAirSupply() < player.getMaxAirSupply() * 0.3f) list.add(
      "oxygen"
    );
    if (player.getPercentFrozen() > 0.3f) list.add("cryo");
    for (EquipmentSlot slot : ARMOR) {
      ItemStack piece = player.getItemBySlot(slot);
      if (!piece.isEmpty() && condition(piece) < 0.2f) {
        list.add("armor");
        break;
      }
    }

    for (int i = 0; i < Math.min(2, list.size()); i++) {
      String s = Component.translatable(
        "hud.supersuits.warn." + list.get(i)
      ).getString();
      int width = font.width(s);
      int yy = y + i * 14;
      g.fill(
        cx - width / 2 - 4,
        yy - 2,
        cx + width / 2 + 4,
        yy + 10,
        argb(0, 0.4f * a)
      );
      g.fill(
        cx - width / 2 - 4,
        yy - 2,
        cx + width / 2 + 4,
        yy - 1,
        argb(RED, 0.8f * a)
      );
      g.fill(
        cx - width / 2 - 4,
        yy + 9,
        cx + width / 2 + 4,
        yy + 10,
        argb(RED, 0.8f * a)
      );
      text(g, font, s, cx - width / 2, yy, RED, a);
    }
  }

  /** System checks typing out under the crosshair while the HUD boots, then fading. */
  private static void bootText(
    GuiGraphics g,
    Font font,
    Player player,
    int cx,
    int y,
    float t
  ) {
    float fade = t < BOOT_DONE ? 1f : 1f - (t - BOOT_DONE) / 8f;
    String[] lines = new String[BOOT_LINES.length];
    int widest = 0;
    for (int i = 0; i < lines.length; i++) {
      String key = "hud.supersuits.boot." + BOOT_LINES[i];
      lines[i] = switch (i) {
        case 0 -> Component.translatable(
          key,
          suitName.getString().toUpperCase(Locale.ROOT)
        ).getString();
        case 2 -> Component.translatable(
          key,
          Math.round(integrity(player) * 100)
        ).getString();
        default -> Component.translatable(key).getString();
      };
      widest = Math.max(widest, font.width(lines[i]));
    }
    int x = cx - widest / 2;
    int started = Mth.clamp(
      Mth.floor((t - LINES_START) / LINE_EVERY) + 1,
      0,
      lines.length
    );
    if (started > 0) panel(
      g,
      x - 6,
      y - 5,
      widest + 12,
      started * 10 + 8,
      fade
    );
    for (int i = 0; i < started; i++) {
      float start = LINES_START + i * LINE_EVERY;
      int shown = Mth.clamp((int) ((t - start) * 3), 0, lines[i].length());
      text(
        g,
        font,
        lines[i].substring(0, shown),
        x,
        y + i * 10,
        i == lines.length - 1 ? WHITE : color,
        fade
      );
    }
  }

  // ---------- helpers ----------

  /** Remaining durability, 0..1. Unbreakable pieces count as full. */
  private static float condition(ItemStack piece) {
    return piece.isDamageableItem()
      ? 1f - (float) piece.getDamageValue() / piece.getMaxDamage()
      : 1f;
  }

  /** Average condition of the four pieces; a missing piece counts as 0. */
  private static float integrity(Player player) {
    float total = 0;
    for (EquipmentSlot slot : ARMOR) {
      ItemStack piece = player.getItemBySlot(slot);
      if (!piece.isEmpty()) total += condition(piece);
    }
    return total / ARMOR.length;
  }

  private static void label(
    GuiGraphics g,
    Font font,
    String key,
    int x,
    int y,
    float a
  ) {
    text(
      g,
      font,
      Component.translatable(key).getString(),
      x,
      y,
      color,
      0.75f * a
    );
  }

  private static void row(
    GuiGraphics g,
    Font font,
    String key,
    String value,
    int xr,
    int y,
    int rgb,
    float a
  ) {
    text(
      g,
      font,
      Component.translatable(key).getString(),
      xr - 70,
      y,
      color,
      0.75f * a
    );
    text(g, font, value, xr - font.width(value), y, rgb, a);
  }

  /** A segmented 4px bar; {@code extra} is drawn in white after the fill (absorption). */
  private static void bar(
    GuiGraphics g,
    int x,
    int y,
    int width,
    float fill,
    float extra,
    int rgb,
    float a
  ) {
    g.fill(x, y, x + width, y + 4, argb(rgb, 0.15f * a));
    int filled = Math.round(width * Mth.clamp(fill, 0f, 1f));
    g.fill(x, y, x + filled, y + 4, argb(rgb, 0.9f * a));
    int more = Math.min(
      width - filled,
      Math.round(width * Mth.clamp(extra, 0f, 1f))
    );
    if (more > 0) g.fill(
      x + filled,
      y,
      x + filled + more,
      y + 4,
      argb(WHITE, 0.7f * a)
    );
    for (int sx = x + 4; sx < x + width; sx += 5) g.fill(
      sx,
      y,
      sx + 1,
      y + 4,
      argb(0, 0.35f * a)
    );
  }

  /** Dark glass behind a block of readouts, so they stay legible against bright skies. */
  private static void panel(
    GuiGraphics g,
    int x,
    int y,
    int w,
    int h,
    float a
  ) {
    g.fill(x, y, x + w, y + h, argb(0, 0.28f * a));
    g.fill(x, y, x + 1, y + h, argb(color, 0.6f * a));
  }

  private static void box(GuiGraphics g, int x, int y, int w, int h, float a) {
    g.fill(x, y, x + w, y + h, argb(0, 0.35f * a));
    int c = argb(color, 0.6f * a);
    g.fill(x, y, x + w, y + 1, c);
    g.fill(x, y + h - 1, x + w, y + h, c);
    g.fill(x, y, x + 1, y + h, c);
    g.fill(x + w - 1, y, x + w, y + h, c);
  }

  /** An L from (x, y): {@code len} pixels along x then along y, in the given directions. */
  private static void bracket(
    GuiGraphics g,
    int x,
    int y,
    int len,
    int dx,
    int dy,
    int argb
  ) {
    hline(g, x, x + dx * len, y, argb);
    vline(g, x, y, y + dy * len, argb);
  }

  private static void hline(GuiGraphics g, int x1, int x2, int y, int argb) {
    g.fill(Math.min(x1, x2), y, Math.max(x1, x2) + 1, y + 1, argb);
  }

  private static void vline(GuiGraphics g, int x, int y1, int y2, int argb) {
    g.fill(x, Math.min(y1, y2), x + 1, Math.max(y1, y2) + 1, argb);
  }

  /** Draws nothing when nearly transparent: the font treats alpha under 4 as fully opaque. */
  private static void text(
    GuiGraphics g,
    Font font,
    String s,
    int x,
    int y,
    int rgb,
    float a
  ) {
    if (a >= 0.03f) g.drawString(font, s, x, y, argb(rgb, a), false);
  }

  private static int argb(int rgb, float a) {
    return (Mth.clamp(Math.round(a * 255), 0, 255) << 24) | (rgb & 0xFFFFFF);
  }

  private static float ease(float x) {
    float f = 1f - Mth.clamp(x, 0f, 1f);
    return 1f - f * f * f;
  }

  private SuitHud() {}
}
