package com.nexolith.supersuits.suit;

import com.nexolith.supersuits.SuperSuits;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class ModSuits {
  private static final Map<ResourceLocation, SuitType> SUITS =
    new LinkedHashMap<>();

  public static final SuitType MARK_I = register(
    "mark_i",
    DeliveryMethod.FLY_TO,
    0x5AB4FF
  );
  public static final SuitType VANGUARD = register(
    "vanguard",
    DeliveryMethod.DROP_POD,
    0xFFB347
  );

  private static SuitType register(
    String path,
    DeliveryMethod delivery,
    int hudColor
  ) {
    SuitType type = new SuitType(SuperSuits.id(path), delivery, hudColor);
    SUITS.put(type.id(), type);
    return type;
  }

  public static @Nullable SuitType get(ResourceLocation id) {
    return SUITS.get(id);
  }

  public static Collection<SuitType> all() {
    return SUITS.values();
  }

  private ModSuits() {}
}
