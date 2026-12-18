package com.nexolith.supersuits.network;

import com.nexolith.supersuits.SuperSuits;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ToggleMaskPayload() implements CustomPacketPayload {
  public static final ToggleMaskPayload INSTANCE = new ToggleMaskPayload();
  public static final Type<ToggleMaskPayload> TYPE = new Type<>(
    SuperSuits.id("toggle_mask")
  );
  public static final StreamCodec<ByteBuf, ToggleMaskPayload> STREAM_CODEC =
    StreamCodec.unit(INSTANCE);

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}
