package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import com.astralclient.util.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class ItemCounterModule extends HudModule {
    private final BoolSetting arrows = this.add(new BoolSetting("arrows", true));
    private final BoolSetting pearls = this.add(new BoolSetting("pearls", true));
    private final BoolSetting gapples = this.add(new BoolSetting("gapples", true));
    private final BoolSetting hideZero = this.add(new BoolSetting("hideZero", true));
    private ItemStack[] icons;
    private final int[] counts = new int[3];
    private final String[] labels = new String[3];
    private final int[] visible = new int[3];
    private final boolean[] on = new boolean[3];
    private int shown;

    public ItemCounterModule() {
        super("itemcounter", Category.HUD, false, 2, 2, 56, 0, true);
        this.updateInterval = 250;
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        if (this.icons == null) {
            this.icons = new ItemStack[]{new ItemStack(Items.ARROW), new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.GOLDEN_APPLE)};
        }

        int a = 0;
        int p = 0;
        int g = 0;
        if (mc.player != null) {
            ItemStack[] main = mc.player.inventory.main;

            for (ItemStack st : main) {
                if (st != null) {
                    Item it = st.getItem();
                    if (it == Items.ARROW) {
                        a += st.count;
                    } else if (it == Items.ENDER_PEARL) {
                        p += st.count;
                    } else if (it == Items.GOLDEN_APPLE) {
                        g += st.count;
                    }
                }
            }
        }

        if (HudRenderer.editing && a + p + g == 0) {
            a = 64;
            p = 16;
            g = 8;
        }

        this.set(0, a);
        this.set(1, p);
        this.set(2, g);
        this.shown = 0;
        this.on[0] = this.arrows.get();
        this.on[1] = this.pearls.get();
        this.on[2] = this.gapples.get();
        int w = 0;

        for (int i = 0; i < 3; i++) {
            if (this.on[i] && (!this.hideZero.get() || this.counts[i] != 0)) {
                this.visible[this.shown++] = i;
                w = Math.max(w, mc.textRenderer.getStringWidth(this.labels[i]));
            }
        }

        this.width = 20 + w + 4;
        this.height = Math.max(16, this.shown * 16);
    }

    private void set(int i, int v) {
        if (this.counts[i] != v || this.labels[i] == null) {
            this.counts[i] = v;
            this.labels[i] = String.valueOf(v);
        }
    }

    @Override
    public boolean shouldRender(MinecraftClient mc) {
        return this.shown > 0;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        for (int k = 0; k < this.shown; k++) {
            int i = this.visible[k];
            Gfx.item(this.icons[i], 2, k * 16);
            this.text(tr, this.labels[i], 20, k * 16 + 4, this.color.get());
        }
    }
}
