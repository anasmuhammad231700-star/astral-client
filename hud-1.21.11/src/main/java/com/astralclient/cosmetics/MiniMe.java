package com.astralclient.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/** Mini-Me pet (COSMETICS_SPEC.md 5): a 0.35 scale copy of the wearer, own skin, seated on the left shoulder. */
public final class MiniMe {
   private static final float PX = 1.0F / 16.0F;
   private static final Pose[] POOL = new Pose[128];
   private static int poolIdx;
   private static Mini wide;
   private static Mini slim;
   private static boolean failed;

   static {
      for (int i = 0; i < POOL.length; i++) {
         POOL[i] = new Pose();
      }
   }

   private MiniMe() {
   }

   /** Per-submit pose, read at render time by {@link Mini#setupAnim}; pooled so nothing is allocated per frame. */
   static final class Pose {
      float headX;
      float headY;
      float arms;
      boolean hat;
      boolean jacket;
      boolean leftSleeve;
      boolean rightSleeve;
      boolean leftPants;
      boolean rightPants;
   }

   static final class Mini extends Model<Pose> {
      final PlayerModel pm;

      Mini(PlayerModel pm) {
         super(pm.root(), RenderTypes::entityTranslucent);
         this.pm = pm;
      }

      @Override
      public void setupAnim(Pose s) {
         PlayerModel m = this.pm;
         m.resetPose();
         m.rightLeg.xRot = -1.4F;
         m.leftLeg.xRot = -1.4F;
         m.rightLeg.yRot = 0.1F;
         m.leftLeg.yRot = -0.1F;
         m.rightArm.xRot = s.arms;
         m.leftArm.xRot = s.arms;
         m.head.xRot = s.headX;
         m.head.yRot = s.headY;
         m.hat.visible = s.hat;
         m.jacket.visible = s.jacket;
         m.leftSleeve.visible = s.leftSleeve;
         m.rightSleeve.visible = s.rightSleeve;
         m.leftPants.visible = s.leftPants;
         m.rightPants.visible = s.rightPants;
      }
   }

   private static Mini model(boolean isSlim) {
      if (failed) {
         return null;
      }

      try {
         if (isSlim) {
            if (slim == null) {
               slim = new Mini(new PlayerModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true));
            }

            return slim;
         } else {
            if (wide == null) {
               wide = new Mini(new PlayerModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER), false));
            }

            return wide;
         }
      } catch (Throwable t) {
         failed = true;
         return null;
      }
   }

   /** Pose stack at the wearer's model root; parent = the wearer's posed model. */
   static void render(PoseStack ms, SubmitNodeCollector out, int light, AvatarRenderState st, PlayerModel parent) {
      PlayerSkin skin = st.skin;
      if (skin == null || skin.body() == null || st.isFallFlying) {
         return;
      }

      Identifier tex = skin.body().texturePath();
      Mini mini = model(skin.model() == PlayerModelType.SLIM);
      if (tex == null || mini == null) {
         return;
      }

      float age = st.ageInTicks;
      Pose p = POOL[poolIdx];
      poolIdx = (poolIdx + 1) % POOL.length;
      p.headX = parent.head.xRot * 0.6F;
      p.headY = parent.head.yRot * 0.6F;
      p.arms = -0.3F + 0.05F * (float)Math.sin(age * 0.067F);
      p.hat = st.showHat;
      p.jacket = st.showJacket;
      p.leftSleeve = st.showLeftSleeve;
      p.rightSleeve = st.showRightSleeve;
      p.leftPants = st.showLeftPants;
      p.rightPants = st.showRightPants;
      float bob = st.isCrouching ? 0.0F : -0.6F * Math.abs((float)Math.sin(age * 0.1F));
      ms.pushPose();
      parent.body.translateAndRotate(ms);
      ms.translate(6.0F * PX, (-0.2F + bob) * PX, 0.0F);
      ms.scale(0.35F, 0.35F, 0.35F);
      ms.translate(0.0F, -12.0F * PX, 0.0F);
      CosRender.model(out, mini, p, ms, CosRender.skin(tex), light, LivingEntityRenderer.getOverlayCoords(st, 0.0F));
      ms.popPose();
   }
}
