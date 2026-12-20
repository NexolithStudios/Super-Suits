package com.nexolith.supersuits.client.advancement.screen;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSeenAdvancementsPacket;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public class ModAdvancementScreen
  extends Screen
  implements ClientAdvancements.Listener
{
  private static final int SIDEBAR_W = 130;
  private static final int DETAILS_W = 160;
  private static final int HEADER_H = 26;
  private static final int TABS_Y = 28;
  private static final int TAB_H = 24;
  private static final int NODE = 24;
  private static final int GAP_X = 34;
  private static final int GAP_Y = 30;

  private static final int BG = 0xFF0C0E12;
  private static final int PANEL = 0xFF12151B;
  private static final int EDGE = 0xFF232833;
  private static final int LOCKED = 0xFF4A505C;
  private static final int LOCKED_FILL = 0xFF1A1D23;
  private static final int TEXT = 0xFFFFFFFF;
  private static final int TEXT_DIM = 0xFF8A93A3;
  private static final int DONE_GREEN = 0xFF55FF88;
  private static final int CYAN = 0xFF00E5FF;

  private final ClientAdvancements advancements;
  private final @Nullable Screen parent;
  private final Map<AdvancementHolder, AdvTab> tabs = new LinkedHashMap<>();
  private final Map<AdvancementHolder, AdvancementProgress> progress =
    new HashMap<>();

  private @Nullable AdvTab selected;
  private @Nullable AdvancementNode focused;
  private @Nullable AdvancementNode hovered;
  private EditBox search;
  private String query = "";
  private boolean listening;
  private boolean dirty = true;
  private boolean pressed;
  private double dragDistance;
  private double sidebarScroll;

  public ModAdvancementScreen(
    ClientAdvancements advancements,
    @Nullable Screen parent
  ) {
    super(Component.translatable("gui.advancements"));
    this.advancements = advancements;
    this.parent = parent;
  }

  // ---------- lifecycle ----------

  @Override
  protected void init() {
    if (!listening) {
      listening = true;
      advancements.setListener(this);
    }

    Component hint = Component.translatable(
      "screen.supersuits.advancements.search"
    );
    search = new EditBox(font, 8, 7, SIDEBAR_W - 16, 14, hint);
    search.setHint(hint.copy().withStyle(ChatFormatting.DARK_GRAY));
    search.setValue(query);
    search.setResponder(s -> query = s.toLowerCase(Locale.ROOT));
    addRenderableWidget(search);

    tabs.values().forEach(t -> t.centered = false);
    if (selected == null && !tabs.isEmpty()) select(
      tabs.values().iterator().next()
    );
  }

  @Override
  public void removed() {
    advancements.setListener(null);
    listening = false;
    ClientPacketListener connection = minecraft.getConnection();
    if (connection != null) connection.send(
      ServerboundSeenAdvancementsPacket.closedScreen()
    );
  }

  @Override
  public void onClose() {
    minecraft.setScreen(parent);
  }

  private void select(AdvTab tab) {
    selected = tab;
    focused = null;
    hovered = null;
    advancements.setSelectedTab(tab.root.holder(), true);
  }

  // ---------- ClientAdvancements.Listener ----------

  @Override
  public void onAddAdvancementRoot(AdvancementNode node) {
    if (node.holder().value().display().isEmpty()) return;
    tabs.put(node.holder(), new AdvTab(node));
    dirty = true;
  }

  @Override
  public void onRemoveAdvancementRoot(AdvancementNode node) {
    AdvTab removed = tabs.remove(node.holder());
    if (removed == selected) {
      selected = tabs.isEmpty() ? null : tabs.values().iterator().next();
      focused = null;
    }
  }

  @Override
  public void onAddAdvancementTask(AdvancementNode node) {
    dirty = true;
  }

  @Override
  public void onRemoveAdvancementTask(AdvancementNode node) {
    dirty = true;
    if (node == focused) focused = null;
  }

  @Override
  public void onAdvancementsCleared() {
    tabs.clear();
    progress.clear();
    selected = null;
    focused = null;
    hovered = null;
  }

  @Override
  public void onUpdateAdvancementProgress(
    AdvancementNode node,
    AdvancementProgress p
  ) {
    progress.put(node.holder(), p);
  }

  @Override
  public void onSelectedTabChanged(@Nullable AdvancementHolder holder) {
    AdvTab tab = holder == null ? null : tabs.get(holder);
    if (tab != selected) {
      selected = tab;
      focused = null;
    }
  }

  // ---------- helpers ----------

  private int canvasX0() {
    return SIDEBAR_W;
  }

  private int canvasX1() {
    return focused != null ? width - DETAILS_W : width;
  }

  private int canvasY0() {
    return HEADER_H;
  }

  private boolean inCanvas(double mx, double my) {
    return (
      mx >= canvasX0() && mx < canvasX1() && my >= canvasY0() && my < height
    );
  }

  private static DisplayInfo display(AdvancementNode node) {
    return node.holder().value().display().orElseThrow();
  }

  private static int nx(DisplayInfo d) {
    return Math.round(d.getX() * GAP_X);
  }

  private static int ny(DisplayInfo d) {
    return Math.round(d.getY() * GAP_Y);
  }

  private boolean done(AdvancementNode node) {
    AdvancementProgress p = progress.get(node.holder());
    return p != null && p.isDone();
  }

  private boolean matches(AdvancementNode node) {
    if (query.isEmpty()) return true;
    DisplayInfo d = display(node);
    return (
      d.getTitle().getString().toLowerCase(Locale.ROOT).contains(query) ||
      d.getDescription().getString().toLowerCase(Locale.ROOT).contains(query)
    );
  }

  static int accent(AdvancementType type) {
    return switch (type) {
      case TASK -> 0xFF00E5FF;
      case GOAL -> 0xFFFF8A00;
      case CHALLENGE -> 0xFFB066FF;
    };
  }

  private static int darkTint(int color) {
    int r = ((color >> 16) & 0xFF) / 4,
      g = ((color >> 8) & 0xFF) / 4,
      b = (color & 0xFF) / 4;
    return 0xFF000000 | (r << 16) | (g << 8) | b;
  }

  private FormattedCharSequence trim(Component text, int width) {
    return Language.getInstance().getVisualOrder(
      font.substrByWidth(text, width)
    );
  }

  private static String pretty(String criterion) {
    String s = criterion.contains(":")
      ? criterion.substring(criterion.indexOf(':') + 1)
      : criterion;
    s = s.replace('/', ' ').replace('_', ' ');
    return s.isEmpty()
      ? s
      : Character.toUpperCase(s.charAt(0)) + s.substring(1);
  }

  private void center(AdvTab tab) {
    tab.centered = true;
    if (tab.nodes.isEmpty()) return;

    int minX = Integer.MAX_VALUE,
      minY = Integer.MAX_VALUE,
      maxX = Integer.MIN_VALUE,
      maxY = Integer.MIN_VALUE;
    for (AdvancementNode n : tab.nodes) {
      DisplayInfo d = display(n);
      minX = Math.min(minX, nx(d));
      maxX = Math.max(maxX, nx(d));
      minY = Math.min(minY, ny(d));
      maxY = Math.max(maxY, ny(d));
    }
    int w = canvasX1() - canvasX0(),
      h = height - canvasY0();
    int treeW = maxX - minX + NODE,
      treeH = maxY - minY + NODE;

    tab.zoom = 1f;
    tab.panX = treeW > w ? 20 - minX : (w - treeW) / 2.0 - minX;
    tab.panY = treeH > h ? 20 - minY : (h - treeH) / 2.0 - minY;
  }

  // ---------- rendering ----------

  @Override
  public void renderBackground(
    GuiGraphics g,
    int mx,
    int my,
    float partialTick
  ) {
    g.fill(0, 0, width, height, BG);
    g.fill(0, 0, SIDEBAR_W, height, PANEL);
    g.fill(SIDEBAR_W - 1, 0, SIDEBAR_W, height, EDGE);
  }

  @Override
  public void render(GuiGraphics g, int mx, int my, float partialTick) {
    if (dirty) {
      tabs.values().forEach(AdvTab::rebuild);
      dirty = false;
    }

    super.render(g, mx, my, partialTick);
    renderSidebar(g, mx, my);

    if (selected == null) {
      hovered = null;
      g.drawCenteredString(
        font,
        Component.translatable("advancements.empty"),
        (SIDEBAR_W + width) / 2,
        height / 2,
        TEXT_DIM
      );
      return;
    }

    if (!selected.centered) center(selected);
    renderCanvas(g, mx, my);
    renderHeader(g);
    if (focused != null) renderDetails(g);
    if (hovered != null && !pressed) renderNodeTooltip(g, hovered, mx, my);
  }

  private void renderSidebar(GuiGraphics g, int mx, int my) {
    g.enableScissor(0, TABS_Y, SIDEBAR_W - 1, height);
    int y = TABS_Y - (int) sidebarScroll;

    for (AdvTab tab : tabs.values()) {
      boolean isSelected = tab == selected;
      boolean isHovered =
        mx < SIDEBAR_W && my >= Math.max(y, TABS_Y) && my < y + TAB_H;

      if (isSelected) {
        g.fill(0, y, SIDEBAR_W - 1, y + TAB_H, 0x3300E5FF);
        g.fill(0, y, 2, y + TAB_H, CYAN);
      } else if (isHovered) {
        g.fill(0, y, SIDEBAR_W - 1, y + TAB_H, 0x18FFFFFF);
      }

      DisplayInfo d = display(tab.root);
      g.renderFakeItem(d.getIcon(), 6, y + 4);
      g.drawString(
        font,
        trim(d.getTitle(), SIDEBAR_W - 34),
        26,
        y + 4,
        isSelected ? TEXT : TEXT_DIM,
        false
      );

      int barW = SIDEBAR_W - 34;
      g.fill(26, y + 16, 26 + barW, y + 18, EDGE);
      g.fill(
        26,
        y + 16,
        26 + Math.round(barW * tab.percent(this::done)),
        y + 18,
        CYAN
      );
      y += TAB_H;
    }
    g.disableScissor();
  }

  private void renderHeader(GuiGraphics g) {
    int x0 = canvasX0(),
      x1 = canvasX1();
    g.fill(x0, 0, x1, HEADER_H, PANEL);
    g.fill(x0, HEADER_H - 1, x1, HEADER_H, EDGE);
    g.drawString(
      font,
      trim(display(selected.root).getTitle(), x1 - x0 - 120),
      x0 + 10,
      9,
      TEXT,
      false
    );

    long doneCount = selected.nodes.stream().filter(this::done).count();
    int total = Math.max(1, selected.nodes.size());
    String stats =
      doneCount +
      " / " +
      selected.nodes.size() +
      "   " +
      Math.round((100f * doneCount) / total) +
      "%";
    g.drawString(font, stats, x1 - 10 - font.width(stats), 9, CYAN, false);
  }

  private void renderCanvas(GuiGraphics g, int mx, int my) {
    AdvTab tab = selected;
    int x0 = canvasX0(),
      y0 = canvasY0(),
      x1 = canvasX1(),
      y1 = height;
    PoseStack pose = g.pose();

    g.enableScissor(x0, y0, x1, y1);

    // Tiled tab background (vanilla's), darkened
    display(tab.root)
      .getBackground()
      .ifPresent(texture -> {
        pose.pushPose();
        pose.translate(x0 + tab.panX, y0 + tab.panY, 0);
        pose.scale(tab.zoom, tab.zoom, 1f);
        int sx = (int) Math.floor(-tab.panX / tab.zoom / 16) * 16;
        int sy = (int) Math.floor(-tab.panY / tab.zoom / 16) * 16;
        int ex = (int) Math.ceil((x1 - x0 - tab.panX) / tab.zoom);
        int ey = (int) Math.ceil((y1 - y0 - tab.panY) / tab.zoom);
        for (int ty = sy; ty < ey; ty += 16) {
          for (int tx = sx; tx < ex; tx += 16) {
            g.blit(texture, tx, ty, 0, 0, 16, 16, 16, 16);
          }
        }
        pose.popPose();
      });
    g.fill(x0, y0, x1, y1, 0xB8080A0E);

    pose.pushPose();
    pose.translate(x0 + tab.panX, y0 + tab.panY, 0);
    pose.scale(tab.zoom, tab.zoom, 1f);

    for (AdvancementNode node : tab.nodes) {
      AdvancementNode parentNode = node.parent();
      if (
        parentNode == null || parentNode.holder().value().display().isEmpty()
      ) continue;
      DisplayInfo d = display(node);
      int color = done(node)
        ? (accent(d.getType()) & 0x00FFFFFF) | 0xC0000000
        : LOCKED;
      drawConnector(g, display(parentNode), d, color);
    }

    hovered = null;
    boolean mouseIn = inCanvas(mx, my);
    double cmx = (mx - x0 - tab.panX) / tab.zoom;
    double cmy = (my - y0 - tab.panY) / tab.zoom;

    for (AdvancementNode node : tab.nodes) {
      DisplayInfo d = display(node);
      int x = nx(d),
        y = ny(d);
      drawNode(g, node, d, x, y);
      if (
        mouseIn && cmx >= x && cmx < x + NODE && cmy >= y && cmy < y + NODE
      ) hovered = node;
    }

    pose.popPose();
    g.disableScissor();
  }

  private static void drawConnector(
    GuiGraphics g,
    DisplayInfo from,
    DisplayInfo to,
    int color
  ) {
    int px = nx(from) + NODE / 2,
      py = ny(from) + NODE / 2;
    int cx = nx(to) + NODE / 2,
      cy = ny(to) + NODE / 2;
    int mid = nx(to) - (GAP_X - NODE) / 2;

    g.fill(Math.min(px, mid), py - 1, Math.max(px, mid) + 1, py + 1, color);
    g.fill(mid - 1, Math.min(py, cy), mid + 1, Math.max(py, cy) + 1, color);
    g.fill(Math.min(mid, cx), cy - 1, Math.max(mid, cx) + 1, cy + 1, color);
  }

  private void drawNode(
    GuiGraphics g,
    AdvancementNode node,
    DisplayInfo d,
    int x,
    int y
  ) {
    boolean isDone = done(node);
    int accent = accent(d.getType());
    int border = isDone ? accent : LOCKED;
    int fill = isDone ? darkTint(accent) : LOCKED_FILL;

    switch (d.getType()) {
      case TASK -> {
        g.fill(x, y, x + NODE, y + NODE, border);
        g.fill(x + 2, y + 2, x + NODE - 2, y + NODE - 2, fill);
      }
      case GOAL -> {
        chamfered(g, x, y, NODE, 6, border);
        chamfered(g, x + 2, y + 2, NODE - 4, 5, fill);
      }
      case CHALLENGE -> {
        g.fill(x - 2, y - 2, x + 3, y + 3, border);
        g.fill(x + NODE - 3, y - 2, x + NODE + 2, y + 3, border);
        g.fill(x - 2, y + NODE - 3, x + 3, y + NODE + 2, border);
        g.fill(x + NODE - 3, y + NODE - 3, x + NODE + 2, y + NODE + 2, border);
        g.fill(x, y, x + NODE, y + NODE, border);
        g.fill(x + 2, y + 2, x + NODE - 2, y + NODE - 2, fill);
        g.renderOutline(
          x + 3,
          y + 3,
          NODE - 6,
          NODE - 6,
          (border & 0x00FFFFFF) | 0x80000000
        );
      }
    }

    g.renderFakeItem(d.getIcon(), x + 4, y + 4);
    if (node == focused) g.renderOutline(
      x - 4,
      y - 4,
      NODE + 8,
      NODE + 8,
      TEXT
    );

    if (!matches(node)) {
      g.pose().pushPose();
      g.pose().translate(0, 0, 250);
      g.fill(x - 3, y - 3, x + NODE + 3, y + NODE + 3, 0xC00C0E12);
      g.pose().popPose();
    }
  }

  private static void chamfered(
    GuiGraphics g,
    int x,
    int y,
    int size,
    int cut,
    int color
  ) {
    g.fill(x + cut, y, x + size - cut, y + size, color);
    g.fill(x, y + cut, x + size, y + size - cut, color);
    g.fill(
      x + cut / 2,
      y + cut / 2,
      x + size - cut / 2,
      y + size - cut / 2,
      color
    );
  }

  private void renderNodeTooltip(
    GuiGraphics g,
    AdvancementNode node,
    int mx,
    int my
  ) {
    DisplayInfo d = display(node);
    List<FormattedCharSequence> lines = new ArrayList<>();
    lines.add(
      d
        .getTitle()
        .copy()
        .withColor(accent(d.getType()) & 0x00FFFFFF)
        .getVisualOrderText()
    );
    lines.addAll(font.split(d.getDescription(), 180));

    AdvancementProgress p = progress.get(node.holder());
    if (p != null && !p.isDone()) {
      Component text = p.getProgressText();
      if (text != null) lines.add(
        text.copy().withStyle(ChatFormatting.GRAY).getVisualOrderText()
      );
    }
    g.renderTooltip(font, lines, mx, my);
  }

  private void renderDetails(GuiGraphics g) {
    AdvancementNode node = focused;
    DisplayInfo d = display(node);
    int x0 = width - DETAILS_W,
      x = x0 + 10,
      w = DETAILS_W - 20;
    int accent = accent(d.getType());
    boolean isDone = done(node);

    g.fill(x0, 0, width, height, PANEL);
    g.fill(x0, 0, x0 + 1, height, EDGE);

    g.pose().pushPose();
    g.pose().translate(x, 10, 0);
    g.pose().scale(2f, 2f, 1f);
    g.renderFakeItem(d.getIcon(), 0, 0);
    g.pose().popPose();

    g.drawString(
      font,
      Component.translatable(
        "advancement.supersuits.type." + d.getType().getSerializedName()
      ),
      x + 40,
      13,
      accent,
      false
    );
    g.drawString(
      font,
      Component.translatable(
        isDone
          ? "advancement.supersuits.complete"
          : "advancement.supersuits.incomplete"
      ),
      x + 40,
      25,
      isDone ? DONE_GREEN : TEXT_DIM,
      false
    );

    int y = 52;
    for (FormattedCharSequence line : font.split(d.getTitle(), w)) {
      g.drawString(font, line, x, y, TEXT, false);
      y += 10;
    }
    y += 4;
    for (FormattedCharSequence line : font.split(d.getDescription(), w)) {
      g.drawString(font, line, x, y, TEXT_DIM, false);
      y += 10;
    }
    y += 8;

    AdvancementProgress p = progress.get(node.holder());
    float pct = p == null ? 0f : p.getPercent();
    g.fill(x, y, x + w, y + 3, EDGE);
    g.fill(x, y, x + Math.round(w * pct), y + 3, accent);
    y += 12;
    if (p == null) return;

    g.drawString(
      font,
      Component.translatable("advancement.supersuits.criteria"),
      x,
      y,
      TEXT,
      false
    );
    y += 12;

    List<String> completed = new ArrayList<>();
    p.getCompletedCriteria().forEach(completed::add);
    List<String> remaining = new ArrayList<>();
    p.getRemainingCriteria().forEach(remaining::add);

    int total = completed.size() + remaining.size();
    int shown = 0;
    for (int i = 0; i < total; i++) {
      if (y > height - 22 && i < total - 1) {
        g.drawString(
          font,
          "+" + (total - shown) + " more",
          x,
          y,
          TEXT_DIM,
          false
        );
        break;
      }
      boolean c = i < completed.size();
      String name = pretty(
        c ? completed.get(i) : remaining.get(i - completed.size())
      );
      g.drawString(
        font,
        (c ? "✔ " : "✘ ") + font.plainSubstrByWidth(name, w - 12),
        x,
        y,
        c ? DONE_GREEN : TEXT_DIM,
        false
      );
      y += 10;
      shown++;
    }
  }

  // ---------- input ----------

  @Override
  public boolean mouseClicked(double mx, double my, int button) {
    if (super.mouseClicked(mx, my, button)) return true;

    if (mx < SIDEBAR_W && my >= TABS_Y) {
      int index = (int) ((my - TABS_Y + sidebarScroll) / TAB_H);
      List<AdvTab> list = List.copyOf(tabs.values());
      if (index >= 0 && index < list.size()) {
        select(list.get(index));
        return true;
      }
      return false;
    }

    if (button == 0 && selected != null && inCanvas(mx, my)) {
      pressed = true;
      dragDistance = 0;
      return true;
    }
    return false;
  }

  @Override
  public boolean mouseDragged(
    double mx,
    double my,
    int button,
    double dx,
    double dy
  ) {
    if (pressed && selected != null) {
      selected.panX += dx;
      selected.panY += dy;
      dragDistance += Math.abs(dx) + Math.abs(dy);
      return true;
    }
    return super.mouseDragged(mx, my, button, dx, dy);
  }

  @Override
  public boolean mouseReleased(double mx, double my, int button) {
    if (pressed && button == 0) {
      pressed = false;
      if (dragDistance < 3) focused = hovered == focused ? null : hovered;
      return true;
    }
    return super.mouseReleased(mx, my, button);
  }

  @Override
  public boolean mouseScrolled(
    double mx,
    double my,
    double scrollX,
    double scrollY
  ) {
    if (mx < SIDEBAR_W) {
      double max = Math.max(0, tabs.size() * TAB_H - (height - TABS_Y));
      sidebarScroll = Mth.clamp(sidebarScroll - scrollY * 12, 0, max);
      return true;
    }
    if (selected != null && inCanvas(mx, my)) {
      float old = selected.zoom;
      float zoom = Mth.clamp(
        old * (scrollY > 0 ? 1.15f : 1f / 1.15f),
        0.4f,
        2.5f
      );
      double cx = mx - canvasX0(),
        cy = my - canvasY0();
      selected.panX = cx - ((cx - selected.panX) * zoom) / old;
      selected.panY = cy - ((cy - selected.panY) * zoom) / old;
      selected.zoom = zoom;
      return true;
    }
    return false;
  }

  @Override
  public boolean keyPressed(int key, int scan, int modifiers) {
    if (
      !search.isFocused() &&
      minecraft.options.keyAdvancements.matches(key, scan)
    ) {
      onClose();
      return true;
    }
    return super.keyPressed(key, scan, modifiers);
  }
}
