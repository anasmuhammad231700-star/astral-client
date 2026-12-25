package com.astralclient.modules.hud;

import com.astralclient.module.Category;
import com.astralclient.module.HudModule;
import com.astralclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

public class CoordinatesModule extends HudModule {
   private final BoolSetting showBiome = this.add(new BoolSetting("showBiome", true));
   private final BoolSetting showDirection = this.add(new BoolSetting("showDirection", true));
   private final String[] lines = new String[5];
   private int count;
   private int lx = Integer.MIN_VALUE;
   private int ly;
   private int lz;
   private Direction lastDir;
   private String lastBiome = "";

   public CoordinatesModule() {
      super("coords", Category.HUD, false, 0, 0, 0, 62, true);
      this.updateInterval = 100;
   }

   @Override
   protected void refresh(Minecraft mc) {
      if (mc.player != null && mc.level != null) {
         BlockPos p = mc.player.blockPosition();
         if (p.getX() != this.lx || p.getY() != this.ly || p.getZ() != this.lz || this.count == 0) {
            this.lx = p.getX();
            this.ly = p.getY();
            this.lz = p.getZ();
            this.lines[0] = "X: " + this.lx;
            this.lines[1] = "Y: " + this.ly;
            this.lines[2] = "Z: " + this.lz;
            if (this.showBiome.get()) {
               this.lastBiome = mc.level.getBiome(p).unwrapKey().map(k -> {
                  Identifier id = k.identifier();
                  return I18n.get("biome." + id.getNamespace() + "." + id.getPath(), new Object[0]);
               }).orElse("?");
            }
         }

         this.count = 3;
         if (this.showBiome.get()) {
            this.lines[this.count++] = I18n.get("astralclient.hud.biome", new Object[0]) + ": " + this.lastBiome;
         }

         if (this.showDirection.get()) {
            Direction d = mc.player.getDirection();
            if (d != this.lastDir || this.lines[4] == null) {
               this.lastDir = d;

               String axis = switch (d) {
                  case NORTH -> "-Z";
                  case SOUTH -> "+Z";
                  case WEST -> "-X";
                  default -> "+X";
               };

               String abbr = switch (d) {
                  case NORTH -> "N";
                  case SOUTH -> "S";
                  case WEST -> "W";
                  default -> "E";
               };
               this.lines[4] = I18n.get("astralclient.hud.facing", new Object[0])
                  + ": "
                  + I18n.get("astralclient.dir." + d.getSerializedName(), new Object[0])
                  + " ("
                  + abbr
                  + ", "
                  + axis
                  + ")";
            }

            this.lines[this.count++] = this.lines[4];
         }

         int w = 0;

         for (int i = 0; i < this.count; i++) {
            w = Math.max(w, mc.font.width(this.lines[i]));
         }

         this.width = w + 8;
         this.height = this.count * 10 + 3;
      }
   }

   @Override
   public void render(GuiGraphicsExtractor ctx, Font tr, Minecraft mc) {
      for (int i = 0; i < this.count; i++) {
         this.text(ctx, tr, this.lines[i], 4, 2 + i * 10, this.color.get());
      }
   }
}
