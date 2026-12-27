package com.astralclient.mixin.v5;

import com.astralclient.modules.hypixel.HypixelStatsModule;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Astral rank badge space + Hypixel Stats: appends cached Bedwars star/FKDR to tab-list names (both the width pass and the draw pass of render). */
@Mixin(PlayerListHud.class)
public class V5PlayerListHudMixin {
    @Redirect(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/hud/PlayerListHud;getPlayerName(Lnet/minecraft/client/network/PlayerListEntry;)Ljava/lang/String;"),
        require = 0
    )
    private String astral$hypixelStats(PlayerListHud self, PlayerListEntry entry) {
        return com.astralclient.module.Modules.NAMETAG.tabName(entry, HypixelStatsModule.decorate(entry, self.getPlayerName(entry)));
    }
}
