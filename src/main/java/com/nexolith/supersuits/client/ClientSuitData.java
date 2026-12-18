package com.nexolith.supersuits.client;

import com.nexolith.supersuits.data.OwnedSuit;
import java.util.List;

public final class ClientSuitData {
  private static List<OwnedSuit> suits = List.of();

  public static void set(List<OwnedSuit> list) {
    suits = List.copyOf(list);
  }

  public static List<OwnedSuit> get() {
    return suits;
  }

  private ClientSuitData() {}
}
