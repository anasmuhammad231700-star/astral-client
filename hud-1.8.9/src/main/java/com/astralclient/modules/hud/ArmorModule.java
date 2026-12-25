package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.util.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class ArmorModule extends HudModule {
    private final ModeSetting display = this.add(new ModeSetting("durability", 0, "value", "percent", "none"));
    private final BoolSetting showHand = this.add(new BoolSetting("showHand", true));
    private final BoolSetting colorLow = this.add(new BoolSetting("colorLow", true));
    private final ItemStack[] stacks = new ItemStack[5];
    private final String[] texts = new String[5];
    private final int[] colors = new int[5];
    private final int[] lastVal = new int[5];
    private int count;
    private ItemStack[] sample;

    public ArmorModule() {
        super("armor", Category.HUD, true, 2, 2, 0, 0, false);
        this.updateInterval = 250;
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        this.count = 0;
        int tw = 0;
        boolean editor = HudRenderer.editing;
        if (editor && this.sample == null) {
            this.sample = new ItemStack[]{
                new ItemStack(Items.DIAMOND_HELMET),
                new ItemStack(Items.DIAMOND_CHESTPLATE),
                new ItemStack(Items.DIAMOND_LEGGINGS),
                new ItemStack(Items.DIAMOND_BOOTS),
                new ItemStack(Items.DIAMOND_SWORD)
            };
        }

        for (int i = 0; i < 5 && (i != 4 || this.showHand.get()); i++) {
            ItemStack st = null;
            if (mc.player != null) {
                st = i < 4 ? mc.player.inventory.armor[3 - i] : mc.player.inventory.getMainHandStack();
            }

            if (st == null && editor) {
                st = this.sample[i];
            }

            if (st != null) {
                this.stacks[this.count] = st;
                int c = this.color.get();
                boolean dmg = st.isDamageable() && !this.display.is("none");
                if (dmg) {
                    int max = st.getMaxDamage();
                    int left = max - st.getDamage();
                    float f = (float)left / Math.max(1, max);
                    int val = this.display.is("percent") ? Math.round(f * 100.0F) : left;
                    if (this.colorLow.get()) {
                        c = f > 0.5F ? -11870592 : (f > 0.25F ? -340971 : -1096636);
                    }

                    if (this.texts[this.count] == null || this.lastVal[this.count] != val + (this.display.is("percent") ? 100000 : 0)) {
                        this.lastVal[this.count] = val + (this.display.is("percent") ? 100000 : 0);
                        this.texts[this.count] = this.display.is("percent") ? val + "%" : String.valueOf(val);
                    }
                } else if (st.count > 1) {
                    if (this.texts[this.count] == null || this.lastVal[this.count] != -st.count) {
                        this.lastVal[this.count] = -st.count;
                        this.texts[this.count] = String.valueOf(st.count);
                    }
                } else {
                    this.texts[this.count] = "";
                    this.lastVal[this.count] = Integer.MIN_VALUE;
                }

                this.colors[this.count] = c;
                tw = Math.max(tw, mc.textRenderer.getStringWidth(this.texts[this.count]));
                this.count++;
            }
        }

        this.width = 18 + (tw > 0 ? tw + 4 : 0);
        this.height = Math.max(16, this.count * 16);
    }

    @Override
    public boolean shouldRender(MinecraftClient mc) {
        return this.count > 0;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        for (int i = 0; i < this.count; i++) {
            int y = i * 16;
            Gfx.item(this.stacks[i], 1, y);
            if (!this.texts[i].isEmpty()) {
                this.text(tr, this.texts[i], 19, y + 4, this.colors[i]);
            }
        }
    }
}
