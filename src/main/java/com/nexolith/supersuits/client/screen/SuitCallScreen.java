package com.nexolith.supersuits.client.screen;

import com.nexolith.supersuits.client.ClientSuitData;
import com.nexolith.supersuits.data.OwnedSuit;
import com.nexolith.supersuits.network.CallSuitPayload;
import com.nexolith.supersuits.suit.ModSuits;
import com.nexolith.supersuits.suit.SuitType;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public class SuitCallScreen extends Screen {
  public SuitCallScreen() {
    super(Component.translatable("screen.supersuits.call"));
  }

  @Override
  protected void init() {
    List<OwnedSuit> suits = ClientSuitData.get();
    int top = height / 2 - suits.size() * 12;

    for (int i = 0; i < suits.size(); i++) {
      OwnedSuit suit = suits.get(i);
      SuitType type = ModSuits.get(suit.suitId());
      Component label =
        type != null
          ? type.displayName()
          : Component.literal(suit.suitId().toString());

      addRenderableWidget(
        Button.builder(label, b -> {
          PacketDistributor.sendToServer(new CallSuitPayload(suit.gantry()));
          onClose();
        })
          .bounds(width / 2 - 80, top + i * 24, 160, 20)
          .build()
      );
    }
  }

  @Override
  public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    super.render(g, mouseX, mouseY, partialTick);
    g.drawCenteredString(font, title, width / 2, 20, 0x55E0FF);
    if (ClientSuitData.get().isEmpty()) {
      g.drawCenteredString(
        font,
        Component.translatable("screen.supersuits.no_suits"),
        width / 2,
        height / 2,
        0xAAAAAA
      );
    }
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }
}
