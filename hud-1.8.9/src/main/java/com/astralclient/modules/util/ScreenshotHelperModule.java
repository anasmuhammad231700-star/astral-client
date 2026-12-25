package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import java.io.File;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.text.ClickEvent.Action;
import net.minecraft.util.Formatting;

public class ScreenshotHelperModule extends Module {
    public ScreenshotHelperModule() {
        super("screenshot", Category.UTILITY, true);
    }

    public Text apply(Text in) {
        if (this.isEnabled() && in instanceof TranslatableText) {
            TranslatableText tt = (TranslatableText)in;
            if (!"screenshot.success".equals(tt.getKey())) {
                return in;
            } else {
                Object[] args = tt.getArgs();
                if (args.length != 0 && args[0] instanceof Text) {
                    Text fileText = (Text)args[0];
                    ClickEvent ev = fileText.getStyle().getClickEvent();
                    if (ev == null) {
                        return in;
                    } else {
                        String path = ev.getValue();
                        File f = new File(path);
                        String parent = f.getParent() != null ? f.getParent() : path;
                        LiteralText out = new LiteralText("* ");
                        out.getStyle().setFormatting(Formatting.AQUA);
                        LiteralText name = new LiteralText(f.getName());
                        name.getStyle().setFormatting(Formatting.WHITE);
                        TranslatableText saved = new TranslatableText("astralclient.screenshot.saved", name);
                        saved.getStyle().setFormatting(Formatting.GRAY);
                        out.append(saved).append(" ");
                        out.append(button("astralclient.screenshot.open", Formatting.AQUA, new ClickEvent(Action.OPEN_FILE, path)));
                        out.append(" ");
                        out.append(button("astralclient.screenshot.folder", Formatting.LIGHT_PURPLE, new ClickEvent(Action.OPEN_FILE, parent)));
                        return out;
                    }
                } else {
                    return in;
                }
            }
        } else {
            return in;
        }
    }

    private static Text button(String key, Formatting color, ClickEvent ev) {
        LiteralText t = new LiteralText("[");
        t.append(new TranslatableText(key)).append("]");
        Style s = t.getStyle();
        s.setFormatting(color);
        s.setBold(true);
        s.setClickEvent(ev);
        s.setHoverEvent(new HoverEvent(net.minecraft.text.HoverEvent.Action.SHOW_TEXT, new TranslatableText(key + ".hover")));
        return t;
    }
}
