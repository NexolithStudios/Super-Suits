package com.nexolith.supersuits.network;

import com.nexolith.supersuits.SuperSuits;
import com.nexolith.supersuits.data.OwnedSuit;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncOwnedSuitsPayload(
  List<OwnedSuit> suits
) implements CustomPacketPayload {
  public static final Type<SyncOwnedSuitsPayload> TYPE = new Type<>(
    SuperSuits.id("sync_owned_suits")
  );
  public static final StreamCodec<ByteBuf, SyncOwnedSuitsPayload> STREAM_CODEC =
    OwnedSuit.STREAM_CODEC.apply(ByteBufCodecs.list()).map(
      SyncOwnedSuitsPayload::new,
      SyncOwnedSuitsPayload::suits
    );

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}
