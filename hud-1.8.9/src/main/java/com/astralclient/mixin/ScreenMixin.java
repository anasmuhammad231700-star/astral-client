package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.util.ScrollTooltipsModule;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Screen.class})
public class ScreenMixin {
    @Inject(
        method = {"renderTooltip(Lnet/minecraft/item/ItemStack;II)V"},
        at = {@At("HEAD")}
    )
    private void astral$trackStack(ItemStack stack, int x, int y, CallbackInfo ci) {
        ScrollTooltipsModule m = Modules.SCROLL_TOOLTIPS;
        if (m.lastStack != stack) {
            m.lastStack = stack;
            m.offset = 0;
        }

        m.shownLastFrame = true;
    }

    @ModifyVariable(
        method = {"renderTooltip(Ljava/util/List;II)V"},
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 1
    )
    private int astral$scrollY(int y) {
        ScrollTooltipsModule m = Modules.SCROLL_TOOLTIPS;
        return m.isEnabled() ? y + m.offset : y;
    }

    @Inject(
        method = {"handleMouse"},
        at = {@At("HEAD")}
    )
    private void astral$wheel(CallbackInfo ci) {
        ScrollTooltipsModule m = Modules.SCROLL_TOOLTIPS;
        if (m.isEnabled() && (Object)this instanceof HandledScreen) {
            int d = Mouse.getEventDWheel();
            if (d != 0 && m.shownLastFrame) {
                if (!((Object)this instanceof CreativeInventoryScreen) || Keyboard.isKeyDown(42) || Keyboard.isKeyDown(54)) {
                    m.offset = m.offset + (d > 0 ? 1 : -1) * m.speed.getI();
                }
            }
        }
    }

    @Inject(
        method = {"render"},
        at = {@At("HEAD")}
    )
    private void astral$frame(int mx, int my, float delta, CallbackInfo ci) {
        if ((Object)this instanceof HandledScreen) {
            ScrollTooltipsModule m = Modules.SCROLL_TOOLTIPS;
            if (!m.shownLastFrame) {
                m.lastStack = null;
                m.offset = 0;
            }

            m.shownLastFrame = false;
        }
    }
}
