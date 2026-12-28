package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ModeSetting;
import com.astralclient.setting.NumberSetting;

/**
 * Better Chat (v1.5; id "chat" kept so old configs load): timestamps and duplicate compacting (v1.x), plus chat search
 * (Ctrl+F in chat), copy (click a search result / Enter, or Ctrl+Shift+C for the newest message), a longer history,
 * own-name highlight with an optional ping, a rounded input bar and a short open animation. Display-side only: outgoing
 * messages and chat signing are never touched.
 */
public class ChatTweaksModule extends Module {
   public final BoolSetting timestamps = this.add(new BoolSetting("timestamps", true));
   public final ModeSetting timeFormat = this.add(new ModeSetting("timeFormat", 0, "h24", "h12"));
   public final BoolSetting seconds = this.add(new BoolSetting("seconds", false));
   public final BoolSetting compact = this.add(new BoolSetting("compact", true));
   public final BoolSetting noBackground = this.add(new BoolSetting("noBackground", false));
   public final BoolSetting search = this.add(new BoolSetting("chatSearch", true));
   public final BoolSetting copy = this.add(new BoolSetting("copyMessages", true));
   public final NumberSetting history = this.add(new NumberSetting("historyLength", 500.0, 100.0, 2000.0, 100.0));
   public final BoolSetting highlightName = this.add(new BoolSetting("highlightName", true));
   public final BoolSetting mentionSound = this.add(new BoolSetting("mentionSound", false));
   public final BoolSetting roundedInput = this.add(new BoolSetting("roundedInput", true));
   public final BoolSetting openAnimation = this.add(new BoolSetting("openAnimation", true));

   public ChatTweaksModule() {
      super("chat", Category.UTILITY, false);
   }

   /** chat history kept (vanilla 100) while the module is on */
   public int historyLimit() {
      return this.isEnabled() ? (int)Math.round(this.history.get()) : 100;
   }
}
