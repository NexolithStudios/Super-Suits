package com.nexolith.supersuits.data;

import com.nexolith.supersuits.network.SyncOwnedSuitsPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

public final class SuitOwnership {
  public static List<OwnedSuit> get(Player player) {
    return player.getData(ModAttachments.OWNED_SUITS);
  }

  public static void bind(ServerPlayer player, OwnedSuit suit) {
    List<OwnedSuit> list = new ArrayList<>(get(player));
    list.removeIf(s -> s.gantry().equals(suit.gantry()));
    list.add(suit);
    set(player, list);
  }

  public static void unbind(ServerPlayer player, GlobalPos gantry) {
    List<OwnedSuit> list = new ArrayList<>(get(player));
    if (list.removeIf(s -> s.gantry().equals(gantry))) set(player, list);
  }

  private static void set(ServerPlayer player, List<OwnedSuit> list) {
    player.setData(ModAttachments.OWNED_SUITS, List.copyOf(list));
    sync(player);
  }

  public static void sync(ServerPlayer player) {
    PacketDistributor.sendToPlayer(
      player,
      new SyncOwnedSuitsPayload(get(player))
    );
  }

  private SuitOwnership() {}
}
