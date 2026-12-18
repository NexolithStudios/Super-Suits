package com.nexolith.supersuits.network;

import com.nexolith.supersuits.SuperSuits;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CallSuitPayload(GlobalPos gantry) implements CustomPacketPayload {
  public static final Type<CallSuitPayload> TYPE = new Type<>(
    SuperSuits.id("call_suit")
  );
  public static final StreamCodec<ByteBuf, CallSuitPayload> STREAM_CODEC =
    GlobalPos.STREAM_CODEC.map(CallSuitPayload::new, CallSuitPayload::gantry);

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}
