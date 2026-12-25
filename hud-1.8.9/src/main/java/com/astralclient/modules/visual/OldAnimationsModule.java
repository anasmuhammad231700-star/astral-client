package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.BlockHitResult.Type;

public class OldAnimationsModule extends Module {
    public final BoolSetting blockHit = this.add(new BoolSetting("blockHit", true));
    public final BoolSetting useSwing = this.add(new BoolSetting("useSwing", true));
    public final BoolSetting rod = this.add(new BoolSetting("rod", true));
    public final BoolSetting armorTint = this.add(new BoolSetting("armorTint", true));
    public final BoolSetting punchWhileUsing = this.add(new BoolSetting("punchWhileUsing", true));

    public OldAnimationsModule() {
        super("oldanimations", Category.PVP, false);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (this.punchWhileUsing.get() && mc.player != null && mc.currentScreen == null) {
            if (mc.player.isUsingItem() && mc.options.attackKey.isPressed()) {
                BlockHitResult r = mc.result;
                if (r != null && r.type == Type.BLOCK) {
                    if (!mc.player.handSwinging || mc.player.handSwingTicks >= 3 || mc.player.handSwingTicks < 0) {
                        mc.player.handSwingTicks = -1;
                        mc.player.handSwinging = true;
                    }
                }
            }
        }
    }

    public boolean isRod(ItemStack st) {
        return st != null && st.getItem() == Items.FISHING_ROD;
    }
}
