package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import java.io.File;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.CopyToClipboard;
import net.minecraft.network.chat.ClickEvent.OpenFile;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.contents.TranslatableContents;

public class ScreenshotHelperModule extends Module {
   public ScreenshotHelperModule() {
      super("screenshot", Category.UTILITY, true);
   }

   public Component apply(Component in) {
      if (this.isEnabled() && in != null && in.getContents() instanceof TranslatableContents tc && "screenshot.success".equals(tc.getKey())) {
         Object[] args = tc.getArgs();
         if (!(args.length != 0 && args[0] instanceof Component fileText)) {
            return in;
         } else if (fileText.getStyle().getClickEvent() instanceof OpenFile ev) {
            File f = ev.file();
            String path = f.getAbsolutePath();
            File parentFile = f.getAbsoluteFile().getParentFile();
            String parent = parentFile != null ? parentFile.getAbsolutePath() : path;
            MutableComponent out = Component.literal("✦ ")
               .withStyle(ChatFormatting.AQUA)
               .append(
                  Component.translatable("astralclient.screenshot.saved", new Object[]{Component.literal(f.getName()).withStyle(ChatFormatting.WHITE)})
                     .withStyle(ChatFormatting.GRAY)
               )
               .append(" ");
            out.append(button("astralclient.screenshot.open", ChatFormatting.AQUA, new OpenFile(path)));
            out.append(" ");
            out.append(button("astralclient.screenshot.folder", ChatFormatting.LIGHT_PURPLE, new OpenFile(parent)));
            out.append(" ");
            out.append(button("astralclient.screenshot.copy", ChatFormatting.GOLD, new CopyToClipboard(path)));
            return out;
         } else {
            return in;
         }
      } else {
         return in;
      }
   }

   private static MutableComponent button(String key, ChatFormatting color, ClickEvent ev) {
      return Component.literal("[")
         .append(Component.translatable(key))
         .append("]")
         .withStyle(s -> s.withColor(color).withBold(true).withClickEvent(ev).withHoverEvent(new ShowText(Component.translatable(key + ".hover"))));
   }
}
