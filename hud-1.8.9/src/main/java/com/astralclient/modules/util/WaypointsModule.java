package com.astralclient.modules.util;

import com.astralclient.config.Waypoint;
import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.util.math.MathHelper;

public class WaypointsModule extends Module {
    public static final List<Waypoint> WAYPOINTS = new ArrayList<>();
    public final BoolSetting showBeam = this.add(new BoolSetting("showBeam", true));
    public final BoolSetting showDistance = this.add(new BoolSetting("showDistance", true));
    public final NumberSetting maxDistance = this.add(new NumberSetting("maxDistance", 2000.0, 100.0, 10000.0, 100.0).suffix("m"));
    public final NumberSetting labelScale = this.add(new NumberSetting("labelScale", 1.0, 0.5, 2.5, 0.1).suffix("x"));

    public WaypointsModule() {
        super("waypoints", Category.UTILITY, true);
    }

    public static String worldKey(MinecraftClient mc) {
        ServerInfo s = mc.getCurrentServerEntry();
        if (s != null && s.address != null) {
            return "server:" + s.address.toLowerCase(Locale.ROOT);
        } else {
            return mc.getServer() != null ? "sp:" + mc.getServer().getLevelName() : "unknown";
        }
    }

    public static String dimension(MinecraftClient mc) {
        if (mc.world == null) {
            return "";
        } else {
            int t = mc.world.dimension.getType();
            return t == -1 ? "minecraft:the_nether" : (t == 1 ? "minecraft:the_end" : "minecraft:overworld");
        }
    }

    public Waypoint addHere(MinecraftClient mc) {
        if (mc.player != null && mc.world != null) {
            Waypoint w = new Waypoint();
            w.name = "Waypoint " + (WAYPOINTS.size() + 1);
            w.x = MathHelper.floor(mc.player.x);
            w.y = MathHelper.floor(mc.player.y);
            w.z = MathHelper.floor(mc.player.z);
            w.world = worldKey(mc);
            w.dimension = dimension(mc);
            w.color = ColorSetting.PRESETS[1 + WAYPOINTS.size() % (ColorSetting.LEGACY_PRESETS - 2)];
            WAYPOINTS.add(w);
            return w;
        } else {
            return null;
        }
    }
}
