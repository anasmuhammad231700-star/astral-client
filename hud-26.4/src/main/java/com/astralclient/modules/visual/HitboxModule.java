package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.BoolSetting;
import com.astralclient.setting.ColorSetting;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public class HitboxModule extends Module {
   public final BoolSetting alwaysShow = this.add(new BoolSetting("alwaysShow", true));
   public final ColorSetting color = this.add(new ColorSetting("color", -1));
   public final BoolSetting players = this.add(new BoolSetting("players", true));
   public final BoolSetting mobs = this.add(new BoolSetting("mobs", true));
   public final BoolSetting items = this.add(new BoolSetting("items", false));
   public final BoolSetting others = this.add(new BoolSetting("others", false));
   public final BoolSetting eyeLine = this.add(new BoolSetting("eyeLine", true));
   public final BoolSetting lookVector = this.add(new BoolSetting("lookVector", false));

   public HitboxModule() {
      super("hitbox", Category.VISUAL, false);
   }

   public boolean shows(Entity e) {
      if (e instanceof Player) {
         return this.players.get();
      } else if (e instanceof Enemy || e instanceof AgeableMob || e instanceof Mob) {
         return this.mobs.get();
      } else {
         return e instanceof ItemEntity ? this.items.get() : this.others.get();
      }
   }
}
