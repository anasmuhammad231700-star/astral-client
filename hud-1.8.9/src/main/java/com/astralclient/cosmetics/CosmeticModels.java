package com.astralclient.cosmetics;

import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL11;

/**
 * Astral Collection model cosmetics for 1.8.9 (COSMETICS_SPEC.md sections 3 and 4, numbers = geometry.json).
 *
 * Each cube is a vanilla box-UV cuboid (same face layout and UV orientation as 1.8.9 ModelBox, mirror = false) compiled once
 * into a GL display list. Size-0 axes are planes: only their two real faces are emitted, each pushed 0.01 px out along its
 * own normal, so a plane is double-sided with the correct art on each side and no z-fighting whatever the cull state is.
 * Nothing here allocates after class init.
 */
public final class CosmeticModels {
    private static final float D2R = (float) Math.PI / 180.0F;
    private static final float PLANE_EPS = 0.01F;

    /** One cuboid with its own pose (pivot + rotation, rotation order Z·Y·X like ModelPart). */
    public static final class Cube {
        final float px, py, pz;
        final float brx, bry, brz;
        /** Current rotation in radians (base rotation unless animated). */
        public float rx, ry, rz;
        /** Extra translation in model px applied before the pivot (used for armour offsets). */
        public float tx, ty, tz;
        private final float[] quads;
        private final int quadCount;
        private int list = -1;

        Cube(int texW, int texH, float px, float py, float pz, float rxDeg, float ryDeg, float rzDeg,
             float ox, float oy, float oz, int w, int h, int d, int u, int v, float inflate) {
            this.px = px;
            this.py = py;
            this.pz = pz;
            this.brx = this.rx = rxDeg * D2R;
            this.bry = this.ry = ryDeg * D2R;
            this.brz = this.rz = rzDeg * D2R;
            float x0 = ox - inflate, y0 = oy - inflate, z0 = oz - inflate;
            float x1 = ox + w + inflate, y1 = oy + h + inflate, z1 = oz + d + inflate;
            if (w == 0) { x0 = ox - PLANE_EPS; x1 = ox + PLANE_EPS; }
            if (h == 0) { y0 = oy - PLANE_EPS; y1 = oy + PLANE_EPS; }
            if (d == 0) { z0 = oz - PLANE_EPS; z1 = oz + PLANE_EPS; }
            float[] q = new float[6 * 23];
            int n = 0;
            float tw = texW, th = texH;
            // vanilla 1.8.9 ModelBox corners
            // a=(x0,y0,z0) b=(x1,y0,z0) c=(x1,y1,z0) e=(x0,y1,z0) f=(x0,y0,z1) g=(x1,y0,z1) k=(x1,y1,z1) m=(x0,y1,z1)
            // east (+x): {g, b, c, k}  uv (u+d+w, v+d) - (u+d+w+d, v+d+h)
            if (h > 0 && d > 0) n = quad(q, n, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1,
                (u + d + w) / tw, (v + d) / th, (u + d + w + d) / tw, (v + d + h) / th, 1, 0, 0);
            // west (-x): {a, f, m, e}  uv (u, v+d) - (u+d, v+d+h)
            if (h > 0 && d > 0) n = quad(q, n, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0,
                u / tw, (v + d) / th, (u + d) / tw, (v + d + h) / th, -1, 0, 0);
            // up (y min): {g, f, a, b}  uv (u+d, v) - (u+d+w, v+d)
            if (w > 0 && d > 0) n = quad(q, n, x1, y0, z1, x0, y0, z1, x0, y0, z0, x1, y0, z0,
                (u + d) / tw, v / th, (u + d + w) / tw, (v + d) / th, 0, -1, 0);
            // down (y max): {c, e, m, k}  uv (u+d+w, v+d) - (u+d+w+w, v)
            if (w > 0 && d > 0) n = quad(q, n, x1, y1, z0, x0, y1, z0, x0, y1, z1, x1, y1, z1,
                (u + d + w) / tw, (v + d) / th, (u + d + w + w) / tw, v / th, 0, 1, 0);
            // north (z min, front): {b, a, e, c}  uv (u+d, v+d) - (u+d+w, v+d+h)
            if (w > 0 && h > 0) n = quad(q, n, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0,
                (u + d) / tw, (v + d) / th, (u + d + w) / tw, (v + d + h) / th, 0, 0, -1);
            // south (z max, back): {f, g, k, m}  uv (u+d+w+d, v+d) - (u+d+w+d+w, v+d+h)
            if (w > 0 && h > 0) n = quad(q, n, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1,
                (u + d + w + d) / tw, (v + d) / th, (u + d + w + d + w) / tw, (v + d + h) / th, 0, 0, 1);
            this.quads = q;
            this.quadCount = n;
        }

        /** TexturedQuad: vertex 0 -> (u2,v1), 1 -> (u1,v1), 2 -> (u1,v2), 3 -> (u2,v2). */
        private static int quad(float[] q, int n, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                                float dx, float dy, float dz, float u1, float v1, float u2, float v2, float nx, float ny, float nz) {
            int o = n * 23;
            q[o] = nx; q[o + 1] = ny; q[o + 2] = nz;
            q[o + 3] = ax; q[o + 4] = ay; q[o + 5] = az; q[o + 6] = u2; q[o + 7] = v1;
            q[o + 8] = bx; q[o + 9] = by; q[o + 10] = bz; q[o + 11] = u1; q[o + 12] = v1;
            q[o + 13] = cx; q[o + 14] = cy; q[o + 15] = cz; q[o + 16] = u1; q[o + 17] = v2;
            q[o + 18] = dx; q[o + 19] = dy; q[o + 20] = dz; q[o + 21] = u2; q[o + 22] = v2;
            return n + 1;
        }

        public void reset() {
            this.rx = this.brx;
            this.ry = this.bry;
            this.rz = this.brz;
            this.tx = this.ty = this.tz = 0.0F;
        }

        public void render() {
            if (this.list < 0) {
                this.compile();
                if (this.list < 0) {
                    return;
                }
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate((this.px + this.tx) * 0.0625F, (this.py + this.ty) * 0.0625F, (this.pz + this.tz) * 0.0625F);
            if (this.rz != 0.0F) GlStateManager.rotate(this.rz / D2R, 0.0F, 0.0F, 1.0F);
            if (this.ry != 0.0F) GlStateManager.rotate(this.ry / D2R, 0.0F, 1.0F, 0.0F);
            if (this.rx != 0.0F) GlStateManager.rotate(this.rx / D2R, 1.0F, 0.0F, 0.0F);
            GlStateManager.callList(this.list);
            GlStateManager.popMatrix();
        }

        private void compile() {
            int id = GL11.glGenLists(1);
            if (id <= 0) {
                return;
            }
            GL11.glNewList(id, GL11.GL_COMPILE);
            GL11.glBegin(GL11.GL_QUADS);
            float s = 0.0625F;
            for (int i = 0; i < this.quadCount; i++) {
                int o = i * 23;
                GL11.glNormal3f(this.quads[o], this.quads[o + 1], this.quads[o + 2]);
                for (int k = 0; k < 4; k++) {
                    int p = o + 3 + k * 5;
                    GL11.glTexCoord2f(this.quads[p + 3], this.quads[p + 4]);
                    GL11.glVertex3f(this.quads[p] * s, this.quads[p + 1] * s, this.quads[p + 2] * s);
                }
            }
            GL11.glEnd();
            GL11.glEndList();
            this.list = id;
        }
    }

    // ---------------------------------------------------------------- bandana (spec 3.1, declared 32x32)
    public static final Cube BANDANA_BAND = new Cube(32, 32, 0, 0, 0, 0, 0, 0, -4, -7.6F, -4, 8, 3, 8, 0, 0, 0.55F);
    public static final Cube BANDANA_KNOT = new Cube(32, 32, 0, 0, 0, 0, 0, 0, -1, -7.1F, 4.1F, 2, 2, 1, 0, 12, 0.45F);
    public static final Cube BANDANA_TAIL_R = new Cube(32, 32, -0.6F, -5.4F, 5.3F, 18, 0, 16, -1.5F, 0, 0, 3, 6, 0, 8, 12, 0.0F);
    public static final Cube BANDANA_TAIL_L = new Cube(32, 32, 0.6F, -5.4F, 5.3F, 18, 0, -16, -1.5F, 0, 0, 3, 6, 0, 14, 12, 0.0F);

    // ---------------------------------------------------------------- snapback (spec 3.2, declared 32x32)
    public static final Cube SNAP_CROWN = new Cube(32, 32, 0, 0, 0, 0, 0, 0, -4, -9, -4, 8, 3, 8, 0, 0, 0.55F);
    public static final Cube SNAP_DOME = new Cube(32, 32, 0, 0, 0, 0, 0, 0, -3, -10, -3, 6, 1, 6, 0, 11, 0.3F);
    public static final Cube SNAP_BUTTON = new Cube(32, 32, 0, 0, 0, 0, 0, 0, -1, -11, -1, 2, 1, 2, 24, 11, -0.2F);
    public static final Cube SNAP_BRIM = new Cube(32, 32, 0, 0, 0, 0, 0, 0, -4.5F, -6, -9.5F, 9, 1, 5, 0, 18, 0.0F);

    // ---------------------------------------------------------------- backpack (spec 4.1, declared 64x32)
    public static final Cube PACK = new Cube(64, 32, 0, 0, 0, 0, 0, 0, -3, 1, 2, 6, 8, 3, 0, 0, 0.25F);
    public static final Cube PACK_LID = new Cube(64, 32, 0, 0, 0, 0, 0, 0, -3, 0.8F, 2, 6, 2, 3, 18, 0, 0.45F);
    public static final Cube PACK_POCKET = new Cube(64, 32, 0, 0, 0, 0, 0, 0, -2, 5, 5, 4, 3, 1, 18, 6, 0.1F);
    public static final Cube STRAP_RF = new Cube(64, 32, 0, 0, 0, 0, 0, 0, -3, 0, -2.35F, 1, 8, 0, 36, 0, 0.0F);
    public static final Cube STRAP_LF = new Cube(64, 32, 0, 0, 0, 0, 0, 0, 2, 0, -2.35F, 1, 8, 0, 38, 0, 0.0F);
    public static final Cube STRAP_RT = new Cube(64, 32, 0, 0, 0, 0, 0, 0, -3, -0.3F, -2.35F, 1, 0, 5, 40, 0, 0.0F);
    public static final Cube STRAP_LT = new Cube(64, 32, 0, 0, 0, 0, 0, 0, 2, -0.3F, -2.35F, 1, 0, 5, 40, 6, 0.0F);

    // ---------------------------------------------------------------- star necklace (spec 4.2, declared 32x16)
    public static final Cube CHAIN_R = new Cube(32, 16, -2.2F, 0.05F, -2.3F, 0, 0, -24, -0.5F, 0, 0, 1, 4, 0, 0, 0, 0.0F);
    public static final Cube CHAIN_L = new Cube(32, 16, 2.2F, 0.05F, -2.3F, 0, 0, 24, -0.5F, 0, 0, 1, 4, 0, 2, 0, 0.0F);
    public static final Cube CHAIN_TR = new Cube(32, 16, 0, 0, 0, 0, 0, 0, -3, -0.32F, -2.3F, 1, 0, 4, 4, 0, 0.0F);
    public static final Cube CHAIN_TL = new Cube(32, 16, 0, 0, 0, 0, 0, 0, 2, -0.32F, -2.3F, 1, 0, 4, 4, 5, 0.0F);
    public static final Cube PENDANT = new Cube(32, 16, 0, 3.2F, -2.45F, 0, 0, 0, -2, 0, 0, 4, 4, 0, 14, 0, 0.0F);

    private CosmeticModels() {
    }

    /**
     * Bandana, in head space. age = ageInTicks + partialTick, limb = limbSwingAmount.
     * tail.xRot = rad(18 + 4 sin(age*0.09 + phi)) + min(rad 40, limb * rad 60), +10 deg sneaking; zRot stays +-16 deg.
     */
    public static void renderBandana(float age, float limb, boolean sneaking) {
        float swing = Math.min(40.0F * D2R, Math.max(0.0F, limb) * 60.0F * D2R);
        float sneak = sneaking ? 10.0F * D2R : 0.0F;
        BANDANA_TAIL_R.rx = (18.0F + 4.0F * (float) Math.sin(age * 0.09F)) * D2R + swing + sneak;
        BANDANA_TAIL_L.rx = (18.0F + 4.0F * (float) Math.sin(age * 0.09F + 1.3F)) * D2R + swing + sneak;
        BANDANA_BAND.render();
        BANDANA_KNOT.render();
        BANDANA_TAIL_R.render();
        BANDANA_TAIL_L.render();
    }

    public static void renderSnapback() {
        SNAP_CROWN.render();
        SNAP_DOME.render();
        SNAP_BUTTON.render();
        SNAP_BRIM.render();
    }

    /** Backpack in body space. With a chestplate: pack +1 px along +z, chest straps -0.6 px along z (spec 4.1). */
    public static void renderBackpack(boolean chestplate) {
        float dz = chestplate ? 1.0F : 0.0F;
        PACK.tz = dz;
        PACK_LID.tz = dz;
        PACK_POCKET.tz = dz;
        STRAP_RT.tz = 0.0F;
        STRAP_LT.tz = 0.0F;
        STRAP_RF.tz = chestplate ? -0.6F : 0.0F;
        STRAP_LF.tz = chestplate ? -0.6F : 0.0F;
        PACK.render();
        PACK_LID.render();
        PACK_POCKET.render();
        STRAP_RF.render();
        STRAP_LF.render();
        STRAP_RT.render();
        STRAP_LT.render();
    }

    /** Star necklace in body space; pendant.xRot = -min(rad 25, limb * rad 30). */
    public static void renderNecklace(float limb) {
        PENDANT.rx = -Math.min(25.0F * D2R, Math.max(0.0F, limb) * 30.0F * D2R);
        CHAIN_R.render();
        CHAIN_L.render();
        CHAIN_TR.render();
        CHAIN_TL.render();
        PENDANT.render();
    }
}
