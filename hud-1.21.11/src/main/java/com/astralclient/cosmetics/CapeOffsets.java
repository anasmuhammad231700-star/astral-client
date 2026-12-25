package com.astralclient.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Cape interaction rules (COSMETICS_SPEC.md 2.2). */
public final class CapeOffsets {
   /** With a backpack the cape hangs 3.5 px further back (body +z). */
   public static final float BACKPACK_PX = 3.5F;

   private CapeOffsets() {
   }

   /** True when this player wears a backpack that is actually drawn (not hidden by an elytra). */
   public static boolean backpack(AvatarRenderState st) {
      if (st == null || st.isInvisible || WearRenderer.isGlider(st.chestEquipment)) {
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return false;
      }

      Entity e = mc.level.getEntity(st.id);
      if (!(e instanceof Player p)) {
         return false;
      }

      Cosmetics.State s = Cosmetics.stateFor(p);
      return s != null && Cosmetics.isBackpack(s.body());
   }

   /** Translates by px along the body's +z axis (the body's current Z*Y*X rotation), from the model root frame. */
   public static void translateAlongBody(PoseStack ms, PlayerModel parent, float px) {
      float d = px / 16.0F;
      float rx = parent.body.xRot;
      float ry = parent.body.yRot;
      float rz = parent.body.zRot;
      // R = Rz * Ry * Rx applied to (0, 0, d)
      float y1 = -d * Mth.sin(rx);
      float z1 = d * Mth.cos(rx);
      float x2 = z1 * Mth.sin(ry);
      float z2 = z1 * Mth.cos(ry);
      float x3 = x2 * Mth.cos(rz) - y1 * Mth.sin(rz);
      float y3 = x2 * Mth.sin(rz) + y1 * Mth.cos(rz);
      ms.translate(x3, y3, z2);
   }
}
