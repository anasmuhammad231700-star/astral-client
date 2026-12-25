import sys; sys.path.insert(0,'polish2')
from rep import *
base='hud-1.21.11/src/main/java/com/astralclient/screen/'
p=base+'HudEditorScreen.java'
s=open(p).read()
s=ed(s,'''   private String clientWord = "";''','''   private String clientWord = "";
   private Ui.Spaced clientWordS;
   private int hintW;''')
s=ed(s,'''      int bw = this.font.width(this.brandLabel) + 4 + this.font.width(this.clientWord);
      int bx = (this.width - bw - 18) / 2;
      ctx.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, com.astralclient.AstralClient.LOGO, bx, py + 9, 0.0F, 0.0F, 12, 12, 12, 12);
      int tx = Ui.text(ctx, this.font, this.brandLabel, bx + 18, py + 11, Ui.DS_TEXT, false);
      Ui.text(ctx, this.font, this.clientWord, tx + 4, py + 11, Ui.DS_FAINT, false);
      Ui.divider(ctx, px + 1, px + pw - 1, py + 28);
      this.button(ctx, px + 12, py + 38, pw - 24, 24, this.modsLabel, true, mx, my, this.openModsAction);
      this.button(ctx, px + 12, py + 68, pw - 24, 16, this.bugLabel, false, mx, my, this.openBugAction);''','''      int bw = this.font.width(this.brandLabel) + 6 + this.clientWordS.width;
      int bx = (this.width - bw - 20) / 2;
      int alphaC = Math.round(Math.min(1.0F, Ui.alpha) * 255.0F) << 24 | 0xFFFFFF;
      ctx.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, com.astralclient.AstralClient.LOGO, bx, py + 9, 0.0F, 0.0F, 14, 14, 14, 14, alphaC);
      int tx = Ui.text(ctx, this.font, this.brandLabel, bx + 20, py + 12, Ui.DS_TEXT, false);
      this.clientWordS.draw(ctx, this.font, tx + 6, py + 12, Ui.DS_FAINT);
      Ui.divider(ctx, px + 1, px + pw - 1, py + 30);
      this.button(ctx, px + 12, py + 40, pw - 24, 24, this.modsLabel, true, mx, my, this.openModsAction);
      this.button(ctx, px + 12, py + 70, pw - 24, 18, this.bugLabel, false, mx, my, this.openBugAction);''')
s=ed(s,'''      int pw = 184;
      int ph = 96;''','''      int pw = 188;
      int ph = 100;''')
s=ed(s,'''      this.clientWord = net.minecraft.client.resources.language.I18n.get("astralclient.menu.brand").toUpperCase(java.util.Locale.ROOT);''','''      this.clientWord = net.minecraft.client.resources.language.I18n.get("astralclient.menu.brand").toUpperCase(java.util.Locale.ROOT);
      this.clientWordS = new Ui.Spaced(this.font, this.clientWord, 1);''')
s=ed(s,'''      this.hintLabel = Component.translatable("astralclient.editor.hint");''','''      this.hintLabel = Component.translatable("astralclient.editor.hint");
      this.hintW = this.font.width(this.hintLabel);''')
s=between(s,'''         // bottom toolbar: hint on top, then Reset / Mod menu / Done (labels decide the width; IT strings are longer)''','''         com.astralclient.util.Notice.render(ctx, this.font, this.width / 2, 8);''','''         // bottom toolbar. Wide screens: one row [hint | Reset  Mod menu  Done]; narrow ones: hint above the buttons.
         if (this.barBw < 0) {
            int lw = Math.max(this.font.width(this.resetLabel), Math.max(this.font.width(this.menuLabel), this.font.width(this.doneLabel)));
            this.barBw = Math.max(72, lw + 24);
         }

         int hw = this.hintW;
         int oneRow = 12 + hw + 13 + this.barBw * 3 + 12 + 6;
         if (oneRow <= this.width - 16) {
            int barW = oneRow;
            int x0 = (this.width - barW) / 2;
            int bh = 18;
            int y0 = this.height - 38;
            Ui.panel(ctx, x0, y0, x0 + barW, y0 + bh + 12, Ui.R_PANEL);
            Ui.text(ctx, this.font, this.hintLabel, x0 + 12, y0 + 6 + (bh - 8) / 2 + 1, Ui.DS_MUTED, false);
            int sep = x0 + 12 + hw + 6;
            ctx.fill(sep, y0 + 9, sep + 1, y0 + bh + 3, Ui.a(Ui.DS_BORDER_STRONG));
            int bx = sep + 7;
            int by = y0 + 6;
            this.button(ctx, bx, by, this.barBw, bh, this.resetLabel, false, mx, my, this.resetAction);
            this.button(ctx, bx + this.barBw + 6, by, this.barBw, bh, this.menuLabel, false, mx, my, this.hub ? this.openModsAction : this.closeAction);
            this.button(ctx, bx + (this.barBw + 6) * 2, by, this.barBw, bh, this.doneLabel, true, mx, my, this.doneAction);
         } else {
            int bw = Math.min(this.barBw, (this.width - 40) / 3);
            int total = bw * 3 + 12;
            int bx = (this.width - total) / 2;
            int by = this.height - 30;
            int panelW = Math.min(this.width - 8, Math.max(total, hw) + 20);
            float hs = Math.min(1.0F, (float)(panelW - 20) / Math.max(1, hw));
            int pxl = (this.width - panelW) / 2;
            Ui.panel(ctx, pxl, by - 22, pxl + panelW, by + 24, Ui.R_PANEL);
            ctx.pose().pushMatrix();
            ctx.pose().translate(this.width / 2.0F, by - 14);
            ctx.pose().scale(hs, hs);
            Ui.text(ctx, this.font, this.hintLabel, -hw / 2, 0, Ui.DS_MUTED, false);
            ctx.pose().popMatrix();
            this.button(ctx, bx, by, bw, 18, this.resetLabel, false, mx, my, this.resetAction);
            this.button(ctx, bx + bw + 6, by, bw, 18, this.menuLabel, false, mx, my, this.hub ? this.openModsAction : this.closeAction);
            this.button(ctx, bx + (bw + 6) * 2, by, bw, 18, this.doneLabel, true, mx, my, this.doneAction);
         }

''')
# hover tag polish: rounded chip with accent dot
s=ed(s,'''                  int iw = this.font.width(info) + 8;
                  int ty = y - 14 < 0 ? y + h + 3 : y - 14;
                  Ui.rrect(ctx, x - 1, ty, x - 1 + iw, ty + 12, 3.0F, 0xE6121318);
                  Ui.rborder(ctx, x - 1, ty, x - 1 + iw, ty + 12, 3.0F, 1.0F, Ui.withAlpha(acc, 0.6F));
                  Ui.text(ctx, this.font, info, x + 3, ty + 2, Ui.DS_TEXT, false);''','''                  int iw = this.font.width(info) + 16;
                  int ty = y - 16 < 0 ? y + h + 4 : y - 16;
                  int tx0 = Math.max(2, Math.min(this.width - 2 - iw, x - 1));
                  Ui.rrect(ctx, tx0, ty, tx0 + iw, ty + 13, Ui.R_SMALL, 0xF0121318);
                  Ui.rborder(ctx, tx0, ty, tx0 + iw, ty + 13, Ui.R_SMALL, 1.0F, Ui.withAlpha(acc, 0.55F));
                  Ui.circle(ctx, tx0 + 6, ty + 6.5F, 2.0F, acc);
                  Ui.text(ctx, this.font, info, tx0 + 11, ty + 3, Ui.DS_TEXT, false);''')
open(p,'w').write(s)

# ---------------- Emote wheel
p=base+'EmoteWheelScreen.java'
s=open(p).read()
s=ed(s,'''   private static final Emote[] EMOTES = Emote.values();''','''   private static final Emote[] EMOTES = Emote.values();
   /** quick-select keys shown on the slices: 1-9 then 0 (matches keyPressed) */
   private static final String[] SLOT_KEYS = new String[]{"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"};''')
s=ed(s,'''            Ui.ring(ctx, cx, cy, r1 + 3.0F, out, a0, a1, Ui.lerp(0xF0121318, 0xF51A1D26, h), Ui.lerp(0xF0181A21, 0xF520232C, h));
            if (playing || h > 0.01F) {
               Ui.ring(ctx, cx, cy, out - 2.0F, out, a0, a1, playing ? acc : Ui.withAlpha(acc, h));
            }
''','''            Ui.ring(ctx, cx, cy, r1 + 3.0F, out, a0, a1, Ui.lerp(0xF0121318, 0xF51A1D26, h), Ui.lerp(0xF0181A21, 0xF520232C, h));
            if (h > 0.01F) {
               // accent-soft wash on the hovered slice
               Ui.ring(ctx, cx, cy, r1 + 3.0F, out, a0, a1, Ui.withAlpha(acc, 0.05F * h), Ui.withAlpha(acc, 0.16F * h));
            }

            if (playing || h > 0.01F) {
               Ui.ring(ctx, cx, cy, out - 2.0F, out, a0, a1, playing ? acc : Ui.withAlpha(acc, h));
            }
''')
s=ed(s,'''            float chord = 2.0F * rl * (float)Math.sin(Math.toRadians(seg / 2.0F)) - 6.0F;''','''            if (i < SLOT_KEYS.length) {
               float rk = r1 + 9.0F;
               Ui.centered(ctx, this.font, SLOT_KEYS[i], Math.round(cx + (float)Math.cos(mid) * rk), Math.round(cy + (float)Math.sin(mid) * rk) - 4, Ui.lerp(Ui.DS_FAINT, Ui.DS_MUTED, h), false);
            }

            float chord = 2.0F * rl * (float)Math.sin(Math.toRadians(seg / 2.0F)) - 6.0F;''')
s=ed(s,'''         Ui.circle(ctx, cx, cy, r1, Ui.lerp(0xF5121318, 0xF51A1D26, hc));
         Ui.ring(ctx, cx, cy, r1 - 1.0F, r1, 0.0F, 360.0F, Ui.lerp(0x1FFFFFFF, acc, hc));''','''         Ui.circle(ctx, cx, cy, r1, Ui.lerp(0xF5121318, 0xF51A1D26, hc));
         Ui.ring(ctx, cx, cy, r1 - 1.0F, r1, 0.0F, 360.0F, Ui.lerp(0x1FFFFFFF, acc, hc));
         if (this.hovered == -1 && EmoteManager.isPlaying()) {
            Ui.icon(ctx, Ui.I_CLOSE, cx - 4.0F, cy - 15.0F, 8.0F, Ui.DS_DANGER);
         }''')
open(p,'w').write(s)
