package com.astralclient.modules.pvp;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.util.Gfx;
import com.astralclient.util.Res;
import net.minecraft.client.MinecraftClient;

public class CrosshairModule extends Module {
    private static final double[] COS = new double[36];
    private static final double[] SIN = new double[36];
    private final ModeSetting style = this.add(new ModeSetting("style", 0, "cross", "circle", "dot", "tshape", "xshape"));
    private final ColorSetting color = this.add(new ColorSetting("color", -1));
    private final NumberSetting size = this.add(new NumberSetting("size", 5.0, 1.0, 15.0, 1.0).suffix("px"));
    private final NumberSetting gap = this.add(new NumberSetting("gap", 2.0, 0.0, 8.0, 1.0).suffix("px"));
    private final NumberSetting thickness = this.add(new NumberSetting("thickness", 1.0, 1.0, 4.0, 1.0).suffix("px"));
    private final BoolSetting dot = this.add(new BoolSetting("dot", false));
    private final BoolSetting outline = this.add(new BoolSetting("outline", true));

    public CrosshairModule() {
        super("crosshair", Category.PVP, false);
    }

    public void render(MinecraftClient mc) {
        if (mc.options.perspective == 0 && !mc.options.debugEnabled) {
            int cx = Res.width / 2;
            int cy = Res.height / 2;
            int s = this.size.getI();
            int g = this.gap.getI();
            int t = this.thickness.getI();
            int c = this.color.get();
            int lo = t / 2;
            int hi = t - lo;
            String st = this.style.get();
            if (st.equals("circle")) {
                int r = s + g;

                for (int i = 0; i < 36; i++) {
                    int x = cx + (int)Math.round(COS[i] * r);
                    int y = cy + (int)Math.round(SIN[i] * r);
                    this.rect(x - lo, y - lo, x + hi, y + hi, c);
                }
            } else if (st.equals("dot")) {
                this.rect(cx - lo - 1, cy - lo - 1, cx + hi + 1, cy + hi + 1, c);
            } else if (st.equals("xshape")) {
                for (int i = g; i < g + s; i++) {
                    this.rect(cx + i - lo, cy + i - lo, cx + i + hi, cy + i + hi, c);
                    this.rect(cx - i - lo, cy + i - lo, cx - i + hi, cy + i + hi, c);
                    this.rect(cx + i - lo, cy - i - lo, cx + i + hi, cy - i + hi, c);
                    this.rect(cx - i - lo, cy - i - lo, cx - i + hi, cy - i + hi, c);
                }
            } else {
                boolean top = !this.style.is("tshape");
                if (top) {
                    this.rect(cx - lo, cy - g - s, cx + hi, cy - g, c);
                }

                this.rect(cx - lo, cy + g + hi, cx + hi, cy + g + hi + s, c);
                this.rect(cx - g - s, cy - lo, cx - g, cy + hi, c);
                this.rect(cx + g + hi, cy - lo, cx + g + hi + s, cy + hi, c);
            }

            if (this.dot.get() && !this.style.is("dot")) {
                this.rect(cx - lo, cy - lo, cx + hi, cy + hi, c);
            }
        }
    }

    private void rect(int x1, int y1, int x2, int y2, int c) {
        if (this.outline.get()) {
            Gfx.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, -1073741824);
        }

        Gfx.fill(x1, y1, x2, y2, c);
    }

    static {
        for (int i = 0; i < 36; i++) {
            COS[i] = Math.cos(Math.toRadians(i * 10));
            SIN[i] = Math.sin(Math.toRadians(i * 10));
        }
    }
}
