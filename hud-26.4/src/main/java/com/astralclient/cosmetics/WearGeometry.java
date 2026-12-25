package com.astralclient.cosmetics;

/** Generated from cosmetics/geometry.json (COSMETICS_SPEC.md sections 3-4). Do not edit by hand. */
final class WearGeometry {
   private WearGeometry() {
   }

   /** One vanilla box: pivot (px), rotation (deg, Z*Y*X), box origin/size (px), texOffs (UV units), inflate; plane = a size-0 axis. */
   record Cube(String name, boolean head, float px, float py, float pz, float rx, float ry, float rz, float ox, float oy, float oz, int w, int h, int d, int u, int v, float inflate) {
      boolean plane() {
         return this.w == 0 || this.h == 0 || this.d == 0;
      }
   }

   static final int BANDANA_TEX_W = 32;
   static final int BANDANA_TEX_H = 32;
   static final Cube[] BANDANA = {
      new Cube("band", true, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -4.0F, -7.6F, -4.0F, 8, 3, 8, 0, 0, 0.55F),
      new Cube("knot", true, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, -7.1F, 4.1F, 2, 2, 1, 0, 12, 0.45F),
      new Cube("tail_right", true, -0.6F, -5.4F, 5.3F, 18.0F, 0.0F, 16.0F, -1.5F, 0.0F, 0.0F, 3, 6, 0, 8, 12, 0.0F),
      new Cube("tail_left", true, 0.6F, -5.4F, 5.3F, 18.0F, 0.0F, -16.0F, -1.5F, 0.0F, 0.0F, 3, 6, 0, 14, 12, 0.0F)
   };

   static final int SNAPBACK_TEX_W = 32;
   static final int SNAPBACK_TEX_H = 32;
   static final Cube[] SNAPBACK = {
      new Cube("crown", true, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -4.0F, -9.0F, -4.0F, 8, 3, 8, 0, 0, 0.55F),
      new Cube("dome", true, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -3.0F, -10.0F, -3.0F, 6, 1, 6, 0, 11, 0.3F),
      new Cube("button", true, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, -11.0F, -1.0F, 2, 1, 2, 24, 11, -0.2F),
      new Cube("brim", true, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -4.5F, -6.0F, -9.5F, 9, 1, 5, 0, 18, 0.0F)
   };

   static final int BACKPACK_TEX_W = 64;
   static final int BACKPACK_TEX_H = 32;
   static final Cube[] BACKPACK = {
      new Cube("pack", false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -3.0F, 1.0F, 2.0F, 6, 8, 3, 0, 0, 0.25F),
      new Cube("lid", false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -3.0F, 0.8F, 2.0F, 6, 2, 3, 18, 0, 0.45F),
      new Cube("pocket", false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -2.0F, 5.0F, 5.0F, 4, 3, 1, 18, 6, 0.1F),
      new Cube("strap_right_front", false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -3.0F, 0.0F, -2.35F, 1, 8, 0, 36, 0, 0.0F),
      new Cube("strap_left_front", false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F, 0.0F, -2.35F, 1, 8, 0, 38, 0, 0.0F),
      new Cube("strap_right_top", false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -3.0F, -0.3F, -2.35F, 1, 0, 5, 40, 0, 0.0F),
      new Cube("strap_left_top", false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F, -0.3F, -2.35F, 1, 0, 5, 40, 6, 0.0F)
   };

   static final int NECKLACE_TEX_W = 32;
   static final int NECKLACE_TEX_H = 16;
   static final Cube[] NECKLACE = {
      new Cube("chain_right", false, -2.2F, 0.05F, -2.3F, 0.0F, 0.0F, -24.0F, -0.5F, 0.0F, 0.0F, 1, 4, 0, 0, 0, 0.0F),
      new Cube("chain_left", false, 2.2F, 0.05F, -2.3F, 0.0F, 0.0F, 24.0F, -0.5F, 0.0F, 0.0F, 1, 4, 0, 2, 0, 0.0F),
      new Cube("chain_top_right", false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -3.0F, -0.32F, -2.3F, 1, 0, 4, 4, 0, 0.0F),
      new Cube("chain_top_left", false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F, -0.32F, -2.3F, 1, 0, 4, 4, 5, 0.0F),
      new Cube("pendant", false, 0.0F, 3.2F, -2.45F, 0.0F, 0.0F, 0.0F, -2.0F, 0.0F, 0.0F, 4, 4, 0, 14, 0, 0.0F)
   };

}
