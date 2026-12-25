package com.astralclient.modules.visual;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import com.astralclient.setting.NumberSetting;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

/**
 * Wavy Capes: il mantello è disegnato in 16 strisce orizzontali che si piegano come stoffa
 * (onda che scende verso il fondo, più forte quando corri). Sostituisce solo il disegno
 * del mantello vanilla dopo le sue rotazioni, quindi lo swing normale resta.
 */
public class WavyCapesModule extends Module {
    public final NumberSetting intensity = this.add(new NumberSetting("intensity", 1.0, 0.2, 2.5, 0.1));
    public final NumberSetting speed = this.add(new NumberSetting("waveSpeed", 1.0, 0.3, 3.0, 0.1));

    /** segmenti disegnati (mesh liscia) e punti della simulazione fisica */
    private static final int SEG = 192, PTS = 40;
    // mantello vanilla: box (-5,0,-1) 10x16x1, texture 64x32 (vale anche per mantelli HD)
    private static final float W = 10, H = 16, D = 1, TW = 64, TH = 32;
    private static final float LEN = H / (PTS - 1), STEP = 1.0F / 120.0F;

    /**
     * Fisica tipo stoffa (Verlet): una catena di punti nel piano del mantello (y in giu, z indietro).
     * Gravita' + vento dato dal tuo movimento + inerzia: quando corri si alza e ondeggia,
     * quando ti fermi ricade e oscilla, quando salti sbatte. Il primo punto e' fissato alle spalle.
     */
    private static final class State {
        final float[] y = new float[PTS], z = new float[PTS], py = new float[PTS], pz = new float[PTS];
        long last; float acc; double lx, ly, lz; boolean init;
    }
    private final java.util.Map<Integer, State> states = new java.util.HashMap<>();
    private final float[] zs = new float[SEG + 1], ys = new float[SEG + 1];

    public WavyCapesModule() {
        super("wavycapes", Category.VISUAL, false);
    }

    private void simulate(State st, float fwd, float up, float side, float t) {
        float k = this.intensity.getF();
        for (int i = 1; i < PTS; i++) {
            float f = (float) i / (PTS - 1);
            float vy = (st.y[i] - st.py[i]) * 0.985F, vz = (st.z[i] - st.pz[i]) * 0.985F;
            st.py[i] = st.y[i]; st.pz[i] = st.z[i];
            // vento: il movimento in avanti spinge il mantello indietro, salto/caduta su e giu'
            float flutter = (MathHelper.sin(t * 9.0F * this.speed.getF() - i * 0.45F) + 0.4F * MathHelper.sin(t * 15.0F - i * 0.9F)) * Math.abs(fwd) * 0.9F;
            float az = (fwd * 16.0F * k + flutter * k + Math.abs(side) * 2.0F) * f;
            float ay = 22.0F - up * 14.0F * k * f;
            st.y[i] += vy + ay * STEP * STEP * 60.0F;
            st.z[i] += vz + az * STEP * STEP * 60.0F;
        }
        for (int it = 0; it < 12; it++) {
            st.y[0] = 0; st.z[0] = 0;
            for (int i = 1; i < PTS; i++) {
                float dy = st.y[i] - st.y[i - 1], dz = st.z[i] - st.z[i - 1];
                float d = (float) Math.sqrt(dy * dy + dz * dz);
                if (d < 1.0E-4F) { dy = LEN; dz = 0; d = LEN; }
                float c = (d - LEN) / d;
                if (i == 1) { st.y[i] -= dy * c; st.z[i] -= dz * c; }
                else { st.y[i - 1] += dy * c * 0.5F; st.z[i - 1] += dz * c * 0.5F; st.y[i] -= dy * c * 0.5F; st.z[i] -= dz * c * 0.5F; }
            }
        }
        // passata finale: lunghezza esatta (il mantello non si allunga) senza aggiungere energia
        for (int i = 1; i < PTS; i++) {
            float dy = st.y[i] - st.y[i - 1], dz = st.z[i] - st.z[i - 1];
            float d = (float) Math.sqrt(dy * dy + dz * dz);
            if (d < 1.0E-4F) { dy = LEN; dz = 0; d = LEN; }
            float ny = st.y[i - 1] + dy / d * LEN, nz = Math.max(st.z[i - 1] + dz / d * LEN, -0.6F);
            st.py[i] += ny - st.y[i]; st.pz[i] += nz - st.z[i];
            st.y[i] = ny; st.z[i] = nz;
        }
    }

    public void render(AbstractClientPlayerEntity p, float scale) {
        long now = System.nanoTime();
        if (this.states.size() > 128) this.states.clear();
        State st = this.states.get(p.getEntityId());
        if (st == null) {
            st = new State();
            for (int i = 0; i < PTS; i++) { st.y[i] = st.py[i] = i * LEN; }
            st.last = now; st.lx = p.x; st.ly = p.y; st.lz = p.z;
            this.states.put(p.getEntityId(), st);
        }
        float dt = Math.min(0.1F, Math.max(0.0F, (now - st.last) / 1.0E9F));
        st.last = now;
        // velocita' in blocchi/secondo nel sistema del corpo
        double vx = (p.x - st.lx) / Math.max(dt, 1.0E-3F), vyw = (p.y - st.ly) / Math.max(dt, 1.0E-3F), vz = (p.z - st.lz) / Math.max(dt, 1.0E-3F);
        st.lx = p.x; st.ly = p.y; st.lz = p.z;
        if (Math.abs(vx) > 40 || Math.abs(vz) > 40 || Math.abs(vyw) > 40) { vx = 0; vyw = 0; vz = 0; } // teletrasporto
        float yaw = p.bodyYaw * 0.017453292F;
        float fwd = (float) (-vx * MathHelper.sin(yaw) + vz * MathHelper.cos(yaw)) / 5.6F;
        float side = (float) (vx * MathHelper.cos(yaw) + vz * MathHelper.sin(yaw)) / 5.6F;
        fwd = MathHelper.clamp(fwd, -1.5F, 1.5F);
        float up = MathHelper.clamp((float) vyw / 8.0F, -1.0F, 1.0F);
        st.acc += dt;
        float t = (now % 1_000_000_000_000L) / 1.0E9F;
        int steps = 0;
        while (st.acc >= STEP && steps < 12) { this.simulate(st, Math.max(fwd, 0.0F), up, side, t); st.acc -= STEP; steps++; }
        if (steps == 12) st.acc = 0;

        // lontani: meno strisce (risparmia FPS nelle lobby piene), vicini: 192 strisce lisce
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        double dist2 = mc.player == null || mc.player == p ? 0 : mc.player.squaredDistanceTo(p);
        int seg = dist2 < 100 ? SEG : dist2 < 600 ? 64 : 24;
        // mesh liscia: seg strisce interpolate dalla catena fisica (z = scostamento dalla verticale)
        float[] z = this.zs;
        for (int i = 0; i <= seg; i++) {
            float yy = H * i / seg;
            float fi = yy / LEN;
            int a = Math.min(PTS - 2, (int) fi);
            float u = fi - a;
            z[i] = st.z[a] + (st.z[a + 1] - st.z[a]) * u;
            this.ys[i] = st.y[a] + (st.y[a + 1] - st.y[a]) * u;
        }
        float[] ys = this.ys;

        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        GlStateManager.disableCull();
        GL11.glBegin(GL11.GL_QUADS);
        for (int i = 0; i < seg; i++) {
            float y0 = H * i / seg, y1 = H * (i + 1) / seg;
            float za = z[i], zb = z[i + 1], Y0 = ys[i], Y1 = ys[i + 1];
            float v0 = (D + y0) / TH, v1 = (D + y1) / TH;
            // faccia -Z (texture "front"): u = d + (x - x0)
            GL11.glNormal3f(0, 0, -1);
            v(scale, -5, Y0, -1 + za, D / TW, v0);
            v(scale, 5, Y0, -1 + za, (D + W) / TW, v0);
            v(scale, 5, Y1, -1 + zb, (D + W) / TW, v1);
            v(scale, -5, Y1, -1 + zb, D / TW, v1);
            // faccia +Z (texture "back"): u = 2d+2w - (x - x0)
            GL11.glNormal3f(0, 0, 1);
            v(scale, -5, Y0, za, (2 * D + 2 * W) / TW, v0);
            v(scale, 5, Y0, za, (2 * D + W) / TW, v0);
            v(scale, 5, Y1, zb, (2 * D + W) / TW, v1);
            v(scale, -5, Y1, zb, (2 * D + 2 * W) / TW, v1);
            // bordi laterali
            GL11.glNormal3f(-1, 0, 0);
            v(scale, -5, Y0, -1 + za, D / TW, v0);
            v(scale, -5, Y0, za, 0, v0);
            v(scale, -5, Y1, zb, 0, v1);
            v(scale, -5, Y1, -1 + zb, D / TW, v1);
            GL11.glNormal3f(1, 0, 0);
            v(scale, 5, Y0, -1 + za, (D + W) / TW, v0);
            v(scale, 5, Y0, za, (2 * D + W) / TW, v0);
            v(scale, 5, Y1, zb, (2 * D + W) / TW, v1);
            v(scale, 5, Y1, -1 + zb, (D + W) / TW, v1);
        }
        // fondo e cima
        float zl = z[seg], z0 = z[0];
        GL11.glNormal3f(0, 1, 0);
        v(scale, -5, ys[seg], -1 + zl, (D + W) / TW, 0);
        v(scale, 5, ys[seg], -1 + zl, (D + 2 * W) / TW, 0);
        v(scale, 5, ys[seg], zl, (D + 2 * W) / TW, D / TH);
        v(scale, -5, ys[seg], zl, (D + W) / TW, D / TH);
        GL11.glNormal3f(0, -1, 0);
        v(scale, -5, 0, -1 + z0, D / TW, 0);
        v(scale, 5, 0, -1 + z0, (D + W) / TW, 0);
        v(scale, 5, 0, z0, (D + W) / TW, D / TH);
        v(scale, -5, 0, z0, D / TW, D / TH);
        GL11.glEnd();
        if (cull) GlStateManager.enableCull();
    }

    private static void v(float s, float x, float y, float z, float u, float vv) {
        GL11.glTexCoord2f(u, vv);
        GL11.glVertex3f(x * s, y * s, z * s);
    }
}
