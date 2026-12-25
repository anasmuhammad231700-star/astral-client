package com.astralclient.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Version shim (26.4): the only render calls that differ between 1.21.11 and 26.4. */
final class CosRender {
   private CosRender() {
   }

   /** Double-sided alpha cutout (26.4: entityCutout no longer culls; the culled variant is entityCutoutCull). */
   static RenderType cutoutNoCull(Identifier tex) {
      return RenderTypes.entityCutout(tex);
   }

   /** Back-face culled alpha cutout: for size-0 planes each face then shows its own art from its own side. */
   static RenderType cutoutCull(Identifier tex) {
      return RenderTypes.entityCutoutCull(tex);
   }

   static RenderType skin(Identifier tex) {
      return RenderTypes.entityTranslucent(tex);
   }

   /** Translucent, full-bright, depth test on, depth write off. */
   static RenderType glow(Identifier tex) {
      return RenderTypes.entityTranslucentEmissive(tex);
   }

   static <S> void model(SubmitNodeCollector out, Model<? super S> model, S state, PoseStack ms, RenderType rt, int light, int overlay) {
      out.submitModel(model, state, ms, rt, light, overlay, 0);
   }

   static void part(SubmitNodeCollector out, ModelPart part, PoseStack ms, RenderType rt, int light, int overlay) {
      out.submitModelPart(part, ms, rt, light, overlay, null);
   }
}
