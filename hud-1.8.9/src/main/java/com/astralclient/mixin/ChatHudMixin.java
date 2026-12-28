package com.astralclient.mixin;

import com.astralclient.module.Modules;
import com.astralclient.modules.util.ChatTweaksModule;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ChatHud.class})
public abstract class ChatHudMixin {
    @Unique
    private static final int ASTRAL_ID_BASE = 1095958528;
    @Unique
    private static final SimpleDateFormat H24 = new SimpleDateFormat("HH:mm", Locale.ROOT);
    @Unique
    private static final SimpleDateFormat H24S = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);
    @Unique
    private static final SimpleDateFormat H12 = new SimpleDateFormat("h:mm a", Locale.ENGLISH);
    @Unique
    private static final SimpleDateFormat H12S = new SimpleDateFormat("h:mm:ss a", Locale.ENGLISH);
    @Unique
    private boolean astral$reentry;
    @Unique
    private String astral$last;
    @Unique
    private int astral$count;
    @Unique
    private int astral$lastId;
    @Unique
    private int astral$nextId;

    @Shadow
    public abstract void addMessage(Text var1, int var2);

    @Inject(
        method = {"addMessage(Lnet/minecraft/text/Text;I)V"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void astral$message(Text message, int messageId, CallbackInfo ci) {
        if (!this.astral$reentry && message != null) {
            if (Modules.AUTO_GG.isEnabled()) {
                Modules.AUTO_GG.onGameMessage(message.asUnformattedString());
            }

            Text out = Modules.SCREENSHOT.apply(message);
            int id = messageId;
            ChatTweaksModule chat = Modules.CHAT;
            if (chat.isEnabled()) {
                boolean compacted = false;
                if (chat.compact.get() && messageId == 0) {
                    String raw = out.asUnformattedString();
                    if (raw.equals(this.astral$last) && !raw.trim().isEmpty()) {
                        this.astral$count++;
                        id = this.astral$lastId;
                        LiteralText t = new LiteralText("");
                        t.append(out);
                        LiteralText cnt = new LiteralText(" (x" + this.astral$count + ")");
                        cnt.getStyle().setFormatting(Formatting.GRAY);
                        t.append(cnt);
                        out = t;
                        compacted = true;
                    } else {
                        this.astral$last = raw;
                        this.astral$count = 1;
                        this.astral$nextId = this.astral$nextId + 1 & 65535;
                        this.astral$lastId = 1095958528 | this.astral$nextId;
                        id = this.astral$lastId;
                    }
                }

                // v1.5 Better Chat: search/copy log, own-name highlight + ping (display only)
                out = com.astralclient.chat.BetterChat.onMessage(out, compacted);
                if (chat.timestamps.get()) {
                    boolean s = chat.seconds.get();
                    SimpleDateFormat f = chat.timeFormat.is("h12") ? (s ? H12S : H12) : (s ? H24S : H24);
                    LiteralText ts = new LiteralText("[" + f.format(new Date()) + "] ");
                    ts.getStyle().setFormatting(Formatting.DARK_GRAY);
                    LiteralText t = new LiteralText("");
                    t.append(ts);
                    t.append(out);
                    out = t;
                }
            }

            if (out != message || id != messageId) {
                this.astral$reentry = true;

                try {
                    this.addMessage(out, id);
                } finally {
                    this.astral$reentry = false;
                }

                ci.cancel();
            }
        }
    }

    /** v1.5 Better Chat: configurable history length (vanilla keeps 100 messages / lines). */
    @org.spongepowered.asm.mixin.injection.ModifyConstant(
        method = "addMessage(Lnet/minecraft/text/Text;IIZ)V",
        constant = @org.spongepowered.asm.mixin.injection.Constant(intValue = 100),
        require = 0
    )
    private int astral$history(int max) {
        return Modules.CHAT.historyLimit();
    }

    @ModifyArg(
        method = {"render"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/hud/ChatHud;fill(IIIII)V",
            ordinal = 0
        ),
        index = 4
    )
    private int astral$chatBackground(int color) {
        return Modules.CHAT.isEnabled() && Modules.CHAT.noBackground.get() ? 0 : color;
    }
}
