package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public class OldAnimationsModule extends Module {
   public final BoolSetting blockHit = this.add(new BoolSetting("blockHit", true));
   public final BoolSetting thirdPersonBlock = this.add(new BoolSetting("thirdPersonBlock", true));
   public final BoolSetting noEquipDip = this.add(new BoolSetting("noEquipDip", true));
   public final BoolSetting oldPositions = this.add(new BoolSetting("oldPositions", true));
   public final NumberSetting itemScale = this.add(new NumberSetting("itemScale", 1.0, 0.5, 1.5, 0.05).suffix("x"));

   public OldAnimationsModule() {
      super("oldanimations", Category.VISUAL, false);
   }

   public boolean isSwordBlocking(Minecraft mc) {
      return this.isEnabled() && this.blockHit.get() && mc.player != null && mc.gui.screen() == null
         ? mc.player.getMainHandItem().is(net.minecraft.tags.ItemTags.SWORDS) && mc.options.keyUse.isDown() && !mc.player.isUsingItem()
         : false;
   }
}
