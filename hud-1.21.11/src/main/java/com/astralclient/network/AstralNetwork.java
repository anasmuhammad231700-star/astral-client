package com.astralclient.network;

import com.astralclient.cosmetics.Cosmetics;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.player.Player;

public final class AstralNetwork {
   private AstralNetwork() {
   }

   public static Set<UUID> astralUsers() {
      return Collections.emptySet();
   }

   public static boolean isAstralUser(UUID uuid) {
      if (uuid == null) {
         return false;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && uuid.equals(mc.player.getUUID())) {
            return true;
         } else {
            return mc.getUser() != null && uuid.equals(mc.getUser().getProfileId()) ? true : CosmeticsSync.isAstral(uuid);
         }
      }
   }

   public static Optional<AstralNetwork.RemoteCosmetics> cosmeticsOf(UUID uuid) {
      CosmeticsSync.Remote r = CosmeticsSync.get(uuid);
      return r == null ? Optional.empty() : Optional.of(new AstralNetwork.RemoteCosmetics(r.cape, r.wings, r.wingsColor, r.halo, r.haloColor, r.hat, r.body, r.pet, r.aura));
   }

   /** Game thread, every tick: cheap checks only; all I/O is queued to the sync thread. */
   public static void tick(Minecraft mc) {
      try {
         if (mc.getUser() != null) {
            if (AccountState.verified(mc.getUser().getAccessToken())) CosmeticsSync.tickPublish(mc.getUser().getAccessToken(), mc.getUser().getProfileId(), mc.getUser().getName(),
               Cosmetics.cape.get(), Cosmetics.wings.get(), Cosmetics.wingsColor.get(), Cosmetics.halo.get(), Cosmetics.haloColor.get(),
               Cosmetics.hat.get(), Cosmetics.body.get(), Cosmetics.pet.get(), Cosmetics.aura.get());
         }
         if (mc.level != null && CosmeticsSync.fetchDue()) {
            List<UUID> ids = new ArrayList<>();
            UUID own = mc.player != null ? mc.player.getUUID() : null;
            ClientPacketListener conn = mc.getConnection();
            if (conn != null) {
               for (UUID id : conn.getOnlinePlayerIds()) {
                  if (id != null && !id.equals(own)) {
                     ids.add(id);
                  }
                  if (ids.size() >= 200) break;
               }
            }
            if (ids.size() < 200) {
               for (Player p : mc.level.players()) {
                  UUID id = p.getUUID();
                  if (!id.equals(own) && !ids.contains(id)) {
                     ids.add(id);
                  }
               }
            }
            CosmeticsSync.fetch(ids);
         }
      } catch (Throwable ignored) {
      }
   }

   public record RemoteCosmetics(String cape, boolean wings, int wingsColor, boolean halo, int haloColor, String hat, String body, boolean pet, String aura) {
   }
}
