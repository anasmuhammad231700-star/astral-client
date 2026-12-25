package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.setting.NumberSetting;
import com.astralclient.util.Gfx;
import com.astralclient.util.Ui;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class ItemTrackerModule extends HudModule {
    private final NumberSetting duration = this.add(new NumberSetting("duration", 4.0, 1.0, 10.0, 1.0).suffix("s"));
    private final List<ItemTrackerModule.Entry> entries = new ArrayList<>();
    private Map<String, Integer> last;
    private final Map<String, ItemStack> iconOf = new HashMap<>();
    private int ticks;

    public ItemTrackerModule() {
        super("itemtracker", Category.HUD, false, 1, 2, 0, 66, true);
        this.updateInterval = 100;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) {
            this.last = null;
        } else if (++this.ticks % 4 == 0) {
            Map<String, Integer> now = new HashMap<>();

            for (ItemStack st : mc.player.inventory.main) {
                if (st != null) {
                    String k = Item.REGISTRY.getIdentifier(st.getItem()) + ":" + st.getData();
                    Integer v = now.get(k);
                    now.put(k, (v == null ? 0 : v) + st.count);
                    if (!this.iconOf.containsKey(k)) {
                        this.iconOf.put(k, st.copy());
                    }
                }
            }

            if (this.last != null && mc.currentScreen == null) {
                for (Map.Entry<String, Integer> e : now.entrySet()) {
                    this.diff(e.getKey(), e.getValue() - (this.last.containsKey(e.getKey()) ? this.last.get(e.getKey()) : 0));
                }

                for (Map.Entry<String, Integer> e : this.last.entrySet()) {
                    if (!now.containsKey(e.getKey())) {
                        this.diff(e.getKey(), -e.getValue());
                    }
                }
            }

            this.last = now;
        }
    }

    private void diff(String key, int d) {
        if (d != 0) {
            long t = System.currentTimeMillis();

            for (ItemTrackerModule.Entry e : this.entries) {
                if (e.key.equals(key) && Integer.signum(e.delta) == Integer.signum(d)) {
                    e.delta += d;
                    e.time = t;
                    e.label = null;
                    return;
                }
            }

            ItemTrackerModule.Entry ex = new ItemTrackerModule.Entry();
            ex.key = key;
            ex.delta = d;
            ex.time = t;
            ex.icon = this.iconOf.get(key);
            this.entries.add(0, ex);

            while (this.entries.size() > 6) {
                this.entries.remove(this.entries.size() - 1);
            }
        }
    }

    @Override
    protected void refresh(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        long dur = (long)(this.duration.get() * 1000.0);
        Iterator<ItemTrackerModule.Entry> it = this.entries.iterator();

        while (it.hasNext()) {
            if (now - it.next().time > dur) {
                it.remove();
            }
        }

        if (HudRenderer.editing && this.entries.isEmpty()) {
            ItemTrackerModule.Entry e = new ItemTrackerModule.Entry();
            e.key = "s";
            e.delta = 12;
            e.time = now;
            e.icon = new ItemStack(Items.ARROW);
            this.entries.add(e);
        }

        int w = 40;

        for (ItemTrackerModule.Entry e : this.entries) {
            if (e.label == null) {
                e.label = (e.delta > 0 ? "+" : "") + e.delta + " " + (e.icon != null ? e.icon.getCustomName() : "?");
            }

            w = Math.max(w, 20 + mc.textRenderer.getStringWidth(e.label) + 4);
        }

        this.width = w;
        this.height = Math.max(16, this.entries.size() * 16);
    }

    @Override
    public boolean shouldRender(MinecraftClient mc) {
        return !this.entries.isEmpty();
    }

    @Override
    public void render(TextRenderer tr, MinecraftClient mc) {
        long now = System.currentTimeMillis();
        long dur = (long)(this.duration.get() * 1000.0);

        for (int i = 0; i < this.entries.size(); i++) {
            ItemTrackerModule.Entry e = this.entries.get(i);
            float fade = HudRenderer.editing ? 1.0F : Math.min(1.0F, (float)(dur - (now - e.time)) / 500.0F);
            if (e.icon != null) {
                Gfx.item(e.icon, 1, i * 16);
            }

            this.text(tr, e.label, 20, i * 16 + 4, Ui.alpha(e.delta > 0 ? -8585318 : -38037, Math.max(0.05F, fade)));
        }
    }

    private static final class Entry {
        ItemStack icon;
        String key;
        int delta;
        long time;
        String label;

        private Entry() {
        }
    }
}
