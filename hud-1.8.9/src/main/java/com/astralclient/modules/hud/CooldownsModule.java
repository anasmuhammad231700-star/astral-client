package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import com.astralclient.util.Gfx;
import com.astralclient.util.Ui;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class CooldownsModule extends HudModule {
    private final BoolSetting pearls = this.add(new BoolSetting("pearls", true));
    private final NumberSetting pearlTime = this.add(new NumberSetting("pearlTime", 15.0, 1.0, 60.0, 1.0).suffix("s"));
    private final BoolSetting gapples = this.add(new BoolSetting("gapples", true));
    private final NumberSetting gappleTime = this.add(new NumberSetting("gappleTime", 8.0, 1.0, 60.0, 1.0).suffix("s"));
    private ItemStack[] icons;
    private final long[] usedAt = new long[2];
    private final int[] lastCount = new int[]{-1, -1};
    private boolean wasEatingGapple;
    private boolean heldPearl;
    private final int[] shownIdx = new int[2];
    private final float[] frac = new float[2];
    private final String[] labels = new String[2];
    private int shown;

    public CooldownsModule() {
        super("cooldowns", Category.HUD, false, 2, 1, 0, 30, true);
        this.updateInterval = 50;
    }

    @Override
    public boolean tickAlways() {
        return false;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) {
            this.lastCount[0] = this.lastCount[1] = -1;
        } else {
            int p = 0;
            int g = 0;

            for (ItemStack st : mc.player.inventory.main) {
                if (st != null) {
                    Item it = st.getItem();
                    if (it == Items.ENDER_PEARL) {
                        p += st.count;
                    } else if (it == Items.GOLDEN_APPLE) {
                        g += st.count;
                    }
                }
            }

            long now = System.currentTimeMillis();
            if (this.lastCount[0] >= 0 && p < this.lastCount[0] && this.heldPearl) {
                this.usedAt[0] = now;
            }

            if (this.lastCount[1] >= 0 && g < this.lastCount[1] && this.wasEatingGapple) {
                this.usedAt[1] = now;
            }

            this.lastCount[0] = p;
            this.lastCount[1] = g;
            ItemStack hand = mc.player.getMainHandStack();
            this.heldPearl = hand != null && hand.getItem() == Items.ENDER_PEARL;
            this.wasEatingGapple = hand != null
                && hand.getItem() == Items.GOLDEN_APPLE
                && (mc.player.isUsingItem() || this.wasEatingGapple && mc.player.getItemUseTicks() >= 0);
            if (hand == null || hand.getItem() != Items.GOLDEN_APPLE) {
                this.wasEatingGapple = false;
            }
        }
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        if (this.icons == null) {
            this.icons = new ItemStack[]{new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.GOLDEN_APPLE)};
        }

        long now = System.currentTimeMillis();
        this.shown = 0;
        double[] dur = new double[]{this.pearlTime.get() * 1000.0, this.gappleTime.get() * 1000.0};
        boolean[] on = new boolean[]{this.pearls.get(), this.gapples.get()};

        for (int i = 0; i < 2; i++) {
            if (on[i]) {
                double left = this.usedAt[i] + dur[i] - now;
                if (HudRenderer.editing && left <= 0.0) {
                    left = dur[i] * (i == 0 ? 0.6 : 0.3);
                }

                if (!(left <= 0.0)) {
                    this.shownIdx[this.shown] = i;
                    this.frac[this.shown] = (float)(left / dur[i]);
                    this.labels[this.shown] = String.format(Locale.ROOT, "%.1fs", left / 1000.0);
                    this.shown++;
                }
            }
        }

        this.width = 78;
        this.height = Math.max(18, this.shown * 18);
    }

    @Override
    public boolean shouldRender(MinecraftClient mc) {
        return this.shown > 0;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        for (int k = 0; k < this.shown; k++) {
            int y = k * 18;
            Gfx.item(this.icons[this.shownIdx[k]], 1, y + 1);
            this.text(tr, this.labels[k], 20, y + 2, this.color.get());
            int bw = this.width - 22;
            Gfx.fill(20, y + 12, 20 + bw, y + 14, 1711276032);
            int fw = Math.round(bw * this.frac[k]);
            Gfx.hGradient(20, y + 12, 20 + fw, y + 14, -10558721, Ui.lerp(-10558721, -10570497, 1.0F - this.frac[k]));
        }
    }
}
