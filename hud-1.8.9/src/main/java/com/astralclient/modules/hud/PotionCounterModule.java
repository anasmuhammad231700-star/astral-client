package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.BoolSetting;
import com.astralclient.util.Gfx;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PotionItem;

public class PotionCounterModule extends HudModule {
    private final BoolSetting onlyHealing = this.add(new BoolSetting("onlyHealing", true));
    private final BoolSetting hideZero = this.add(new BoolSetting("hideZero", false));
    private ItemStack icon;
    private int count;
    private String label = "0";

    public PotionCounterModule() {
        super("potioncounter", Category.HUD, false, 2, 2, 104, 0, true);
        this.updateInterval = 250;
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        if (this.icon == null) {
            this.icon = new ItemStack(Items.POTION, 1, 16421);
        }

        int c = 0;
        if (mc.player != null) {
            for (ItemStack st : mc.player.inventory.main) {
                if (st != null && st.getItem() == Items.POTION && (!this.onlyHealing.get() || isHealingSplash(st))) {
                    c += st.count;
                }
            }
        }

        if (HudRenderer.editing && c == 0) {
            c = 12;
        }

        if (c != this.count || this.label == null) {
            this.count = c;
            this.label = c + " pot";
        }

        this.width = 22 + mc.textRenderer.getStringWidth(this.label) + 4;
        this.height = 18;
    }

    private static boolean isHealingSplash(ItemStack st) {
        if (!PotionItem.isThrowable(st.getData())) {
            return false;
        } else {
            List<StatusEffectInstance> fx = Items.POTION.getCustomPotionEffects(st);
            if (fx == null) {
                return false;
            } else {
                for (StatusEffectInstance e : fx) {
                    if (e.getEffectId() == 6) {
                        return true;
                    }
                }

                return false;
            }
        }
    }

    @Override
    public boolean shouldRender(MinecraftClient mc) {
        return !this.hideZero.get() || this.count != 0;
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        Gfx.item(this.icon, 2, 1);
        this.text(tr, this.label, 22, 5, this.color.get());
    }
}
