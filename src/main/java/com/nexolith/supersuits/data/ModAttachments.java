package com.nexolith.supersuits.data;

import com.nexolith.supersuits.SuperSuits;
import java.util.List;
import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.ATTACHMENT_TYPES,
      SuperSuits.MOD_ID
    );

  public static final Supplier<AttachmentType<List<OwnedSuit>>> OWNED_SUITS =
    ATTACHMENTS.register("owned_suits", () ->
      AttachmentType.<List<OwnedSuit>>builder(() -> List.of())
        .serialize(OwnedSuit.CODEC.listOf())
        .copyOnDeath()
        .build()
    );

  private ModAttachments() {}
}
