package com.nexolith.supersuits.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class ModKeys {
  private static final String CATEGORY = "key.categories.supersuits";

  public static final KeyMapping TOGGLE_MASK = new KeyMapping(
    "key.supersuits.toggle_mask",
    KeyConflictContext.IN_GAME,
    InputConstants.Type.KEYSYM,
    GLFW.GLFW_KEY_V,
    CATEGORY
  );
  public static final KeyMapping SUIT_MENU = new KeyMapping(
    "key.supersuits.suit_menu",
    KeyConflictContext.IN_GAME,
    InputConstants.Type.KEYSYM,
    GLFW.GLFW_KEY_G,
    CATEGORY
  );

  private ModKeys() {}
}
