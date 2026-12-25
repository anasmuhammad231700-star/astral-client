package com.astralclient.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

/** Wings, halo and the Astral Collection head / body wear and Mini-Me pet, rendered as a player feature layer (1.21.9+ submit pipeline). */
public class CosmeticsFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
   public CosmeticsFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> ctx) {
      super(ctx);
   }

   @Override
   public void submit(PoseStack ms, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
      if (state.isInvisible) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return;
      }
      Entity ent = mc.level.getEntity(state.id);
      if (!(ent instanceof Player player)) {
         return;
      }
      Cosmetics.State st = Cosmetics.stateFor(player);
      if (st == null) {
         return;
      }
      float age = state.ageInTicks;
      PlayerModel model = this.getParentModel();
      if (st.wings() && (state.chestEquipment == null || !state.chestEquipment.is(Items.ELYTRA))) {
         ms.pushPose();
         try {
            model.body.translateAndRotate(ms);
            WingRenderer.renderWings(ms, out, light, state.id, age, st.wingsColor(), state.isCrouching,
               WingRenderer.intensity(player, state.walkAnimationSpeed), Cosmetics.isBackpack(st.body()), Cosmetics.capeFor(player) != null);
         } catch (Throwable ignored) {
         } finally {
            ms.popPose();
         }
      }

      if (st.halo()) {
         ms.pushPose();
         try {
            model.head.translateAndRotate(ms);
            WingRenderer.renderHalo(ms, out, age, st.haloColor());
         } catch (Throwable ignored) {
         } finally {
            ms.popPose();
         }
      }

      // Astral Collection: headwear (hidden under any helmet / skull / pumpkin), bodywear, Mini-Me
      if (st.hasHat() && (state.headEquipment == null || state.headEquipment.isEmpty())) {
         ms.pushPose();
         try {
            model.head.translateAndRotate(ms);
            WearRenderer.renderHat(ms, out, light, state, st.hat());
         } catch (Throwable ignored) {
         } finally {
            ms.popPose();
         }
      }

      if (st.hasBody()) {
         ms.pushPose();
         try {
            model.body.translateAndRotate(ms);
            WearRenderer.renderBody(ms, out, light, state, st.body());
         } catch (Throwable ignored) {
         } finally {
            ms.popPose();
         }
      }

      if (st.pet()) {
         ms.pushPose();
         try {
            MiniMe.render(ms, out, light, state, model);
         } catch (Throwable ignored) {
         } finally {
            ms.popPose();
         }
      }
   }

}
