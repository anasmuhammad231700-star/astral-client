package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;
import java.util.Locale;

public class TntTimerModule extends Module {
    public final NumberSetting range = this.add(new NumberSetting("range", 48.0, 8.0, 128.0, 8.0).suffix("m"));
    private static final String[] CACHE = new String[201];

    public TntTimerModule() {
        super("tnttimer", Category.VISUAL, false);
    }

    public static String label(int fuse) {
        int f = Math.max(0, Math.min(200, fuse));
        String s = CACHE[f];
        if (s == null) {
            s = String.format(Locale.ROOT, "%.1fs", f / 20.0);
            CACHE[f] = s;
        }

        return s;
    }

    public static int color(int fuse) {
        return fuse > 40 ? -11870592 : (fuse > 20 ? -340971 : -1096636);
    }
}
