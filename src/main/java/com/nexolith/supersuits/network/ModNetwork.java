package com.nexolith.supersuits.network;

import com.nexolith.supersuits.client.ClientSuitData;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {
  public static void register(RegisterPayloadHandlersEvent event) {
    PayloadRegistrar r = event.registrar("1");
    r.playToServer(
      ToggleMaskPayload.TYPE,
      ToggleMaskPayload.STREAM_CODEC,
      ServerHandlers::toggleMask
    );
    r.playToServer(
      CallSuitPayload.TYPE,
      CallSuitPayload.STREAM_CODEC,
      ServerHandlers::callSuit
    );
    r.playToClient(
      SyncOwnedSuitsPayload.TYPE,
      SyncOwnedSuitsPayload.STREAM_CODEC,
      (payload, ctx) -> ClientSuitData.set(payload.suits())
    );
  }

  private ModNetwork() {}
}
