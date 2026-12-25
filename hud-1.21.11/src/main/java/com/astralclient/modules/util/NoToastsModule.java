package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.TutorialToast;

public class NoToastsModule extends Module {
   public final BoolSetting keepTutorial = this.add(new BoolSetting("keepTutorial", false));

   public NoToastsModule() {
      super("notoasts", Category.UTILITY, false);
   }

   public boolean blocks(Toast t) {
      return this.isEnabled() && !(this.keepTutorial.get() && t instanceof TutorialToast);
   }
}
