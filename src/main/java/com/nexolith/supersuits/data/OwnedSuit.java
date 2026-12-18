package com.nexolith.supersuits.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record OwnedSuit(ResourceLocation suitId, GlobalPos gantry) {
  public static final Codec<OwnedSuit> CODEC = RecordCodecBuilder.create(i ->
    i
      .group(
        ResourceLocation.CODEC.fieldOf("suit").forGetter(OwnedSuit::suitId),
        GlobalPos.CODEC.fieldOf("gantry").forGetter(OwnedSuit::gantry)
      )
      .apply(i, OwnedSuit::new)
  );

  public static final StreamCodec<ByteBuf, OwnedSuit> STREAM_CODEC =
    StreamCodec.composite(
      ResourceLocation.STREAM_CODEC,
      OwnedSuit::suitId,
      GlobalPos.STREAM_CODEC,
      OwnedSuit::gantry,
      OwnedSuit::new
    );
}
