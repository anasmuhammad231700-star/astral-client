package com.astralclient.network;

import com.astralclient.cosmetics.Cosmetics;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.PlayerEntity;

public final class AstralNetwork {
    private AstralNetwork() {
    }

    public static Set<UUID> astralUsers() {
        return Collections.emptySet();
    }

    public static boolean isAstralUser(UUID id) {
        return id != null && CosmeticsSync.isAstral(id);
    }

    public static AstralNetwork.RemoteCosmetics cosmeticsOf(UUID id) {
        CosmeticsSync.Remote r = CosmeticsSync.get(id);
        if (r == null) {
            return null;
        }
        AstralNetwork.RemoteCosmetics rc = new AstralNetwork.RemoteCosmetics();
        rc.cape = r.cape;
        rc.wings = r.wings;
        rc.halo = r.halo;
        rc.wingsColor = r.wingsColor;
        rc.haloColor = r.haloColor;
        rc.hat = r.hat;
        rc.body = r.body;
        rc.pet = r.pet;
        rc.aura = r.aura;
        return rc;
    }

    /** Game thread, every tick: cheap checks only; all I/O is queued to the sync thread. */
    public static void tick(MinecraftClient mc) {
        try {
            if (mc.getSession() != null && mc.getSession().getProfile() != null) {
                if (AccountState.verified(mc.getSession().getAccessToken())) CosmeticsSync.tickPublish(mc.getSession().getAccessToken(), mc.getSession().getProfile().getId(), mc.getSession().getUsername(),
                    Cosmetics.cape.get(), Cosmetics.wings.get(), Cosmetics.wingsColor.get(), Cosmetics.halo.get(), Cosmetics.haloColor.get(),
                    Cosmetics.hat.get(), Cosmetics.body.get(), Cosmetics.pet.get(), Cosmetics.aura.get());
            }
            if (mc.world != null && CosmeticsSync.fetchDue()) {
                List<UUID> ids = new ArrayList<UUID>();
                UUID own = mc.player != null ? mc.player.getUuid() : null;
                ClientPlayNetworkHandler nh = mc.getNetworkHandler();
                if (nh != null) {
                    Collection<PlayerListEntry> list = nh.getPlayerList();
                    for (PlayerListEntry e : list) {
                        UUID id = e.getProfile() != null ? e.getProfile().getId() : null;
                        if (id != null && !id.equals(own)) {
                            ids.add(id);
                        }
                        if (ids.size() >= 200) {
                            break;
                        }
                    }
                }
                if (ids.size() < 200) {
                    for (Object o : mc.world.playerEntities) {
                        if (o instanceof PlayerEntity) {
                            UUID id = ((PlayerEntity) o).getUuid();
                            if (id != null && !id.equals(own) && !ids.contains(id)) {
                                ids.add(id);
                            }
                        }
                    }
                }
                CosmeticsSync.fetch(ids);
            }
        } catch (Throwable ignored) {
        }
    }

    public static final class RemoteCosmetics {
        public String cape;
        public boolean wings;
        public boolean halo;
        public int wingsColor = -7639809;
        public int haloColor = -7558;
        public int hat;
        public int body;
        public boolean pet;
        public int aura;
    }
}
