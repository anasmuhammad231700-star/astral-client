package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;

public class TabEditorModule extends Module {
   public final BoolSetting pingNumbers = this.add(new BoolSetting("pingNumbers", true));
   public final BoolSetting hideHeader = this.add(new BoolSetting("hideHeader", false));
   public final BoolSetting hideFooter = this.add(new BoolSetting("hideFooter", false));

   public TabEditorModule() {
      super("tabeditor", Category.UTILITY, false);
   }

   public static int pingColor(int ms) {
      if (ms <= 0) {
         return -6975296;
      } else if (ms < 80) {
         return -11870592;
      } else if (ms < 150) {
         return -6035915;
      } else if (ms < 250) {
         return -340971;
      } else {
         return ms < 400 ? -290244 : -1096636;
      }
   }
}
