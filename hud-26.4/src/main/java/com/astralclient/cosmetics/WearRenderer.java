package com.astralclient.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/**
 * Astral Collection headwear and bodywear (COSMETICS_SPEC.md 3-4). Each cuboid is baked once as its own part with a zero
 * pose; its pivot / rotation (and the animation) go on the pose stack at submit time, so the shared parts are never
 * mutated and every player's submit keeps its own pose.
 */
public final class WearRenderer {
   private static final float PX = 1.0F / 16.0F;
   private static final float DEG = (float)Math.PI / 180.0F;
   private static final Quaternionf Q = new Quaternionf();
   private static final Map<String, Item> ITEMS = new HashMap<>();
   private static ModelPart[] bandana;
   private static ModelPart[] snapback;
   private static ModelPart[] backpack;
   private static ModelPart[] necklace;
   private static boolean bakeFailed;

   static {
      for (String id : Cosmetics.HATS) {
         if (!id.equals("none")) {
            ITEMS.put(id, new Item(id, id.startsWith("bandana_") ? Kind.BANDANA : Kind.SNAPBACK, "textures/cosmetic/hat/" + id + ".png"));
         }
      }

      for (String id : Cosmetics.BODIES) {
         if (!id.equals("none")) {
            ITEMS.put(id, new Item(id, id.startsWith("backpack_") ? Kind.BACKPACK : Kind.NECKLACE, "textures/cosmetic/body/" + id + ".png"));
         }
      }
   }

   private WearRenderer() {
   }

   enum Kind {
      BANDANA,
      SNAPBACK,
      BACKPACK,
      NECKLACE
   }

   static final class Item {
      final String id;
      final Kind kind;
      final Identifier tex;
      final RenderType noCull;
      final RenderType cull;

      Item(String id, Kind kind, String path) {
         this.id = id;
         this.kind = kind;
         this.tex = Identifier.fromNamespaceAndPath("astralclient", path);
         this.noCull = CosRender.cutoutNoCull(this.tex);
         this.cull = CosRender.cutoutCull(this.tex);
      }
   }

   private static ModelPart[] bake(WearGeometry.Cube[] cubes, int texW, int texH) {
      MeshDefinition mesh = new MeshDefinition();
      PartDefinition root = mesh.getRoot();
      for (int i = 0; i < cubes.length; i++) {
         WearGeometry.Cube c = cubes[i];
         root.addOrReplaceChild(
            "c" + i,
            CubeListBuilder.create().texOffs(c.u(), c.v()).addBox(c.ox(), c.oy(), c.oz(), c.w(), c.h(), c.d(), new CubeDeformation(c.inflate())),
            PartPose.ZERO
         );
      }

      ModelPart baked = LayerDefinition.create(mesh, texW, texH).bakeRoot();
      ModelPart[] out = new ModelPart[cubes.length];
      for (int i = 0; i < cubes.length; i++) {
         out[i] = baked.getChild("c" + i);
      }

      return out;
   }

   private static boolean ensureBaked() {
      if (bandana != null) {
         return true;
      } else if (bakeFailed) {
         return false;
      } else {
         try {
            ModelPart[] a = bake(WearGeometry.BANDANA, WearGeometry.BANDANA_TEX_W, WearGeometry.BANDANA_TEX_H);
            ModelPart[] b = bake(WearGeometry.SNAPBACK, WearGeometry.SNAPBACK_TEX_W, WearGeometry.SNAPBACK_TEX_H);
            ModelPart[] c = bake(WearGeometry.BACKPACK, WearGeometry.BACKPACK_TEX_W, WearGeometry.BACKPACK_TEX_H);
            ModelPart[] d = bake(WearGeometry.NECKLACE, WearGeometry.NECKLACE_TEX_W, WearGeometry.NECKLACE_TEX_H);
            snapback = b;
            backpack = c;
            necklace = d;
            bandana = a;
            return true;
         } catch (Throwable t) {
            bakeFailed = true;
            return false;
         }
      }
   }

   static Item item(String id) {
      return id == null ? null : ITEMS.get(id);
   }

   static boolean isGlider(ItemStack s) {
      return s != null && !s.isEmpty() && s.has(DataComponents.GLIDER);
   }

   static boolean hasChestplate(ItemStack s) {
      return s != null && !s.isEmpty() && !s.has(DataComponents.GLIDER);
   }

   /** Pose stack must be at the head pivot (after head.translateAndRotate). */
   static void renderHat(PoseStack ms, SubmitNodeCollector out, int light, AvatarRenderState st, String id) {
      Item it = item(id);
      if (it == null || !ensureBaked()) {
         return;
      }

      if (it.kind == Kind.BANDANA) {
         float age = st.ageInTicks;
         float swing = Math.min(40.0F * DEG, st.walkAnimationSpeed * 60.0F * DEG);
         float sneak = st.isCrouching ? 10.0F * DEG : 0.0F;
         WearGeometry.Cube[] g = WearGeometry.BANDANA;
         for (int i = 0; i < g.length; i++) {
            WearGeometry.Cube c = g[i];
            float rx = c.rx() * DEG;
            if (c.name().startsWith("tail_")) {
               float phase = c.name().equals("tail_left") ? 1.3F : 0.0F;
               rx = (18.0F + 4.0F * (float)Math.sin(age * 0.09F + phase)) * DEG + swing + sneak;
            }

            cube(ms, out, light, it, bandana[i], c, rx, 0.0F);
         }
      } else {
         WearGeometry.Cube[] g = WearGeometry.SNAPBACK;
         for (int i = 0; i < g.length; i++) {
            cube(ms, out, light, it, snapback[i], g[i], g[i].rx() * DEG, 0.0F);
         }
      }
   }

   /** Pose stack must be at the body pivot (after body.translateAndRotate). */
   static void renderBody(PoseStack ms, SubmitNodeCollector out, int light, AvatarRenderState st, String id) {
      Item it = item(id);
      if (it == null || !ensureBaked()) {
         return;
      }

      ItemStack chest = st.chestEquipment;
      if (it.kind == Kind.BACKPACK) {
         if (isGlider(chest)) {
            return; // hidden while an elytra is worn
         }

         boolean plate = hasChestplate(chest);
         WearGeometry.Cube[] g = WearGeometry.BACKPACK;
         for (int i = 0; i < g.length; i++) {
            WearGeometry.Cube c = g[i];
            float dz = 0.0F;
            if (plate) {
               dz = c.name().endsWith("_front") ? -0.6F : 1.0F;
            }

            cube(ms, out, light, it, backpack[i], c, c.rx() * DEG, dz);
         }
      } else {
         if (hasChestplate(chest)) {
            return; // hidden under a chestplate
         }

         float sway = -Math.min(25.0F * DEG, st.walkAnimationSpeed * 30.0F * DEG);
         WearGeometry.Cube[] g = WearGeometry.NECKLACE;
         for (int i = 0; i < g.length; i++) {
            WearGeometry.Cube c = g[i];
            float rx = c.name().equals("pendant") ? sway : c.rx() * DEG;
            cube(ms, out, light, it, necklace[i], c, rx, 0.0F);
         }
      }
   }

   private static void cube(PoseStack ms, SubmitNodeCollector out, int light, Item it, ModelPart part, WearGeometry.Cube c, float rx, float dzPx) {
      ms.pushPose();
      ms.translate(c.px() * PX, c.py() * PX, (c.pz() + dzPx) * PX);
      float ry = c.ry() * DEG;
      float rz = c.rz() * DEG;
      if (rx != 0.0F || ry != 0.0F || rz != 0.0F) {
         ms.rotateAround(Q.rotationZYX(rz, ry, rx), 0.0F, 0.0F, 0.0F);
      }

      CosRender.part(out, part, ms, c.plane() ? it.cull : it.noCull, light, OverlayTexture.NO_OVERLAY);
      ms.popPose();
   }
}
