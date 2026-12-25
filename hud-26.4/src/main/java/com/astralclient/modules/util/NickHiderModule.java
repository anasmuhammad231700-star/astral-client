package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.StringSetting;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class NickHiderModule extends Module {
   public final StringSetting nick = this.add(new StringSetting("nick", "You", 32));

   public NickHiderModule() {
      super("nickhider", Category.UTILITY, false);
   }

   public Component apply(Component in) {
      if (in != null && this.isEnabled()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.getUser() == null) {
            return in;
         } else {
            String name = mc.getUser().getName();
            if (name != null && !name.isEmpty() && in.getString().contains(name)) {
               String replacement = this.nick.get();
               MutableComponent out = Component.empty();
               in.visitUnbounded((net.minecraft.network.chat.FormattedText.StyledContentConsumer<Object>)(style, str) -> {
                  out.append(Component.literal(str.replace(name, replacement)).setStyle(style));
                  return Optional.empty();
               }, in.getStyle());
               return out;
            } else {
               return in;
            }
         }
      } else {
         return in;
      }
   }
}
