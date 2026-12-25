package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.TextHudModule;
import com.astralclient.setting.BoolSetting;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Session stats: kills (targets you hit that die within 4 s), deaths, K/D and session time. */
public class StatsModule extends TextHudModule {
   public final BoolSetting countMobs = this.add(new BoolSetting("countMobs", false));
   public final BoolSetting showTime = this.add(new BoolSetting("showTime", true));
   private static final Map<Integer, Long> RECENT = new LinkedHashMap<>();
   private int kills;
   private int deaths;
   private boolean wasDead;
   private long sessionStart = System.currentTimeMillis();

   public StatsModule() {
      super("stats", Category.HUD, false, 0, 0, 2, 120);
      this.updateInterval = 250;
   }

   public static void onAttack(Entity target) {
      if (target instanceof LivingEntity) {
         synchronized (RECENT) {
            RECENT.put(target.getId(), System.currentTimeMillis());
         }
      }
   }

   public void reset() {
      this.kills = 0;
      this.deaths = 0;
      this.sessionStart = System.currentTimeMillis();
   }

   @Override
   public void onEnable() {
      this.reset();
   }

   @Override
   public void onTick(Minecraft mc) {
      if (mc.player == null || mc.level == null) {
         return;
      }
      boolean dead = mc.player.isDeadOrDying();
      if (dead && !this.wasDead) {
         this.deaths++;
      }
      this.wasDead = dead;
      long now = System.currentTimeMillis();
      synchronized (RECENT) {
         Iterator<Map.Entry<Integer, Long>> it = RECENT.entrySet().iterator();
         while (it.hasNext()) {
            Map.Entry<Integer, Long> e = it.next();
            Entity ent = mc.level.getEntity(e.getKey());
            if (now - e.getValue() > 4000L) {
               it.remove();
            } else if (ent instanceof LivingEntity le && le.isDeadOrDying()) {
               if (ent instanceof Player || this.countMobs.get()) {
                  this.kills++;
               }
               it.remove();
            }
         }
      }
   }

   @Override
   protected String compute(Minecraft mc) {
      String kd = this.deaths == 0 ? String.format("%.2f", (double)this.kills) : String.format("%.2f", (double)this.kills / this.deaths);
      String s = I18n.get("astralclient.hud.kills") + " " + this.kills + "  " + I18n.get("astralclient.hud.deaths") + " " + this.deaths + "  K/D " + kd;
      if (this.showTime.get()) {
         long sec = (System.currentTimeMillis() - this.sessionStart) / 1000L;
         s = s + "  " + String.format("%d:%02d:%02d", sec / 3600L, sec / 60L % 60L, sec % 60L);
      }
      return s;
   }
}
