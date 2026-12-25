package com.astralclient.network;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Separate entrypoint: cosmetics sync tick (cheap; all network I/O runs on the sync thread). */
public final class AstralSyncInit implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      ClientTickEvents.END_CLIENT_TICK.register(AstralNetwork::tick);
   }
}
