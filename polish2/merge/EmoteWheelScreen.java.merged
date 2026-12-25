package com.astralclient.screen;

import org.joml.Matrix3x2fStack;
import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.cosmetics.Emote;
import com.astralclient.cosmetics.EmoteManager;
import com.astralclient.util.Anim;
import com.astralclient.util.Ui;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

public class EmoteWheelScreen extends AstralScreen {
   private static final Emote[] EMOTES = Emote.values();
   /** quick-select keys shown on the slices: 1-9 then 0 (matches keyPressed) */
   private static final String[] SLOT_KEYS = new String[]{"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"};
   private final long openedAt = System.currentTimeMillis();
   private int hovered = -2;
   private int forced = -2;
   private final Anim.Values anims = new Anim.Values();
   private final int keyCode;
   // cached strings (rebuilt in init, never per frame)
   private final String[] names = new String[EMOTES.length];
   private final String[] fitName = new String[EMOTES.length];
   private final float[] fitK = new float[EMOTES.length];
   private final int[] fitChord = new int[EMOTES.length];
   private String stopText = "";
   private String titleText = "";
   private Component hint;

   public EmoteWheelScreen(int keyCode) {
      super(Component.translatable("astralclient.emotes.title"));
      this.keyCode = keyCode;
   }

   public void forceHover(int i) {
      this.forced = i;
   }

   /** Wheel radius: grows with the number of emotes (12 slices need more room than 6) but always fits the screen. */
   private float radius() {
      float max = EMOTES.length > 8 ? 132.0F : 110.0F;
      return Math.min(Math.min(this.width, this.height) * (EMOTES.length > 8 ? 0.4F : 0.33F), max);
   }

   @Override
   protected void init() {
      for (int i = 0; i < EMOTES.length; i++) {
         this.names[i] = I18n.get(EMOTES[i].nameKey(), new Object[0]);
         this.fitChord[i] = Integer.MIN_VALUE;
      }

      this.stopText = I18n.get("astralclient.emotes.stop", new Object[0]);
      this.titleText = I18n.get("astralclient.emotes.title", new Object[0]);
      this.hint = Component.translatable("astralclient.emotes.hint", new Object[]{Cosmetics.EMOTE_KEY.getTranslatedKeyMessage()});
   }

   /** Slice label shrunk (then trimmed) to the chord so 11-12 names never overlap; cached per integer chord. */
   private String fitted(int i, float chord) {
      int ci = (int)chord;
      if (this.fitChord[i] != ci) {
         this.fitChord[i] = ci;
         String name = this.names[i];
         int tw = this.font.width(name);
         float k = tw <= chord ? 1.0F : Math.max(0.6F, chord / tw);
         if (tw * k > chord) {
            name = this.font.plainSubstrByWidth(name, Math.max(0, (int)(chord / k) - this.font.width("\u2026"))) + "\u2026";
         }

         this.fitName[i] = name;
         this.fitK[i] = k;
      }

      return this.fitName[i];
   }

   public void render(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
      if (!this.beginFrame()) {
         this.finishClose();
      } else {
         this.hits.clear();
         Ui.alpha = this.openEase;
         float a = this.openEase;
         int acc = Ui.accent();
         ctx.fillGradient(0, 0, this.width, this.height, Ui.withAlpha(0x800B0C10, a), Ui.withAlpha(0xA60B0C10, a));
         float cx = this.width / 2.0F;
         float cy = this.height / 2.0F;
         // ease-out scale-in, no overshoot
         float s = Anim.easeOutCubic(this.openEase) * 0.06F + 0.94F;
         float r2 = this.radius() * s;
         float r1 = r2 * (EMOTES.length > 8 ? 0.3F : 0.36F);
         double dx = mx - cx;
         double dy = my - cy;
         double d = Math.sqrt(dx * dx + dy * dy);
         int n = EMOTES.length;
         float seg = 360.0F / n;
         if (!this.isClosing()) {
            if (this.forced != -2) {
               this.hovered = this.forced;
            } else if (d < r1) {
               this.hovered = -1;
            } else if (d < r2 * 1.6F) {
               double ang = Math.toDegrees(Math.atan2(dy, dx)) + 90.0 + seg / 2.0F;
               this.hovered = (int)Math.floor((ang % 360.0 + 360.0) % 360.0 / seg);
            } else {
               this.hovered = -2;
            }
         }

         // one soft shadow under the wheel
         Ui.circle(ctx, cx, cy + 3.0F, r2 + 5.0F, 0x30000000);
         Ui.ring(ctx, cx, cy, r1 + 2.0F, r2 + 1.0F, 0.0F, 360.0F, 0x1FFFFFFF);

         for (int i = 0; i < n; i++) {
            float a0 = -90.0F - seg / 2.0F + i * seg + 0.8F;
            float a1 = a0 + seg - 1.6F;
            float h = this.anims.get(i, this.hovered == i ? 1.0F : 0.0F, Ui.SPEED, this.dt);
            float out = r2 + h * 3.0F;
            boolean playing = EmoteManager.current() == EMOTES[i];
            Ui.ring(ctx, cx, cy, r1 + 3.0F, out, a0, a1, Ui.lerp(0xF0121318, 0xF51A1D26, h), Ui.lerp(0xF0181A21, 0xF520232C, h));
            if (h > 0.01F) {
               // accent-soft wash on the hovered slice
               Ui.ring(ctx, cx, cy, r1 + 3.0F, out, a0, a1, Ui.withAlpha(acc, 0.05F * h), Ui.withAlpha(acc, 0.16F * h));
            }

            if (playing || h > 0.01F) {
               Ui.ring(ctx, cx, cy, out - 2.0F, out, a0, a1, playing ? acc : Ui.withAlpha(acc, h));
            }

            double mid = Math.toRadians(-90.0F + i * seg);
            boolean dense = n > 8;
            float rr = (dense ? r1 + (r2 - r1) * 0.42F : (r1 + r2) / 2.0F) + h * 2.0F;
            int tx = Math.round(cx + (float)Math.cos(mid) * rr);
            int ty = Math.round(cy + (float)Math.sin(mid) * rr);
            float rl = dense ? r1 + (r2 - r1) * 0.76F + h * 2.0F : rr;
            int lx = Math.round(cx + (float)Math.cos(mid) * rl);
            int ly = dense ? Math.round(cy + (float)Math.sin(mid) * rl) - 3 : ty + 6;
            Emote e = EMOTES[i];
            Matrix3x2fStack ms = ctx.pose();
            ms.pushMatrix();
            ms.translate(tx, dense ? ty : ty - 6);
            ms.scale(1.5F, 1.5F);
            Ui.centered(ctx, this.font, e.glyph, 0, -4, Ui.lerp(Ui.DS_MUTED, playing ? acc : Ui.DS_TEXT, Math.max(h, playing ? 1.0F : 0.0F)), false);
            ms.popMatrix();
            if (i < SLOT_KEYS.length) {
               float rk = r1 + 9.0F;
               Ui.centered(ctx, this.font, SLOT_KEYS[i], Math.round(cx + (float)Math.cos(mid) * rk), Math.round(cy + (float)Math.sin(mid) * rk) - 4, Ui.lerp(Ui.DS_FAINT, Ui.DS_MUTED, h), false);
            }

            float chord = 2.0F * rl * (float)Math.sin(Math.toRadians(seg / 2.0F)) - 6.0F;
            String name = this.fitted(i, chord);
            float k = this.fitK[i];
            ms.pushMatrix();
            ms.translate(lx, ly + (1.0F - k) * 3.0F);
            ms.scale(k, k);
            Ui.centered(ctx, this.font, name, 0, 0, Ui.lerp(Ui.DS_MUTED, Ui.DS_TEXT, h), false);
            ms.popMatrix();
         }

         float hc = this.anims.get("c", this.hovered == -1 ? 1.0F : 0.0F, Ui.SPEED, this.dt);
         Ui.circle(ctx, cx, cy, r1, Ui.lerp(0xF5121318, 0xF51A1D26, hc));
         Ui.ring(ctx, cx, cy, r1 - 1.0F, r1, 0.0F, 360.0F, Ui.lerp(0x1FFFFFFF, acc, hc));
         if (this.hovered == -1 && EmoteManager.isPlaying()) {
            Ui.icon(ctx, Ui.I_CLOSE, cx - 4.0F, cy - 15.0F, 8.0F, Ui.DS_DANGER);
         }
         String center = this.hovered >= 0 ? this.names[this.hovered] : (EmoteManager.isPlaying() ? this.stopText : this.titleText);
         Ui.centered(ctx, this.font, center, Math.round(cx), Math.round(cy) - 4, this.hovered >= 0 ? acc : Ui.DS_TEXT, false);
         if (this.hint != null) {
            int hw = this.font.width(this.hint);
            int hy = Math.round(cy + r2 + 12.0F);
            Ui.rrect(ctx, cx - hw / 2.0F - 7.0F, hy - 4, cx + hw / 2.0F + 7.0F, hy + 11, Ui.R_SMALL, 0xB3121318);
            Ui.centered(ctx, this.font, this.hint, Math.round(cx), hy, Ui.DS_MUTED, false);
         }

         Ui.alpha = 1.0F;
      }
   }

   private void choose() {
      if (this.hovered >= 0) {
         EmoteManager.play(EMOTES[this.hovered]);
      } else if (this.hovered == -1) {
         EmoteManager.stop();
      }

      this.startClose();
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (this.isClosing()) {
         return true;
      } else if (button == 1) {
         this.startClose();
         return true;
      } else {
         if (this.hovered != -2) {
            this.choose();
         } else {
            this.startClose();
         }

         return true;
      }
   }

   public boolean keyReleased(int key, int scanCode, int modifiers) {
      if (key == this.keyCode && !this.isClosing() && System.currentTimeMillis() - this.openedAt > 280L && this.hovered != -2) {
         this.choose();
         return true;
      } else {
         return super.keyReleased(key, scanCode, modifiers);
      }
   }

   public boolean keyPressed(int key, int scanCode, int modifiers) {
      if (key != 256 && (key != this.keyCode || System.currentTimeMillis() - this.openedAt <= 280L)) {
         int slot = key >= 49 && key <= 57 ? key - 49 : key == 48 ? 9 : -1;
         if (slot >= 0 && slot < EMOTES.length) {
            this.hovered = slot;
            this.choose();
            return true;
         } else {
            return super.keyPressed(key, scanCode, modifiers);
         }
      } else {
         this.startClose();
         return true;
      }
   }

   public void onClose() {
      this.startClose();
   }

   @Override
   protected void finishClose() {
      if (this.minecraft != null) {
         this.minecraft.gui.setScreen(null);
      }
   }
}
