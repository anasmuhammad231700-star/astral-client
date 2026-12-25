import sys; sys.path.insert(0,'polish2')
from rep import *
p='hud-1.21.11/src/main/java/com/astralclient/screen/AstralMenuScreen.java'
s=open(p).read()
s=ed(s,'''      // segmented control: one rounded track, accent-soft pill slides to the active section
      int n = COS_SECTIONS.length;
      int h = 18;''','''      // segmented control: one rounded track, a raised neutral pill slides to the active section
      int n = COS_SECTIONS.length;
      int h = 20;''')
s=ed(s,'''      Ui.rrect(ctx, this.secIndX, top + 2, this.secIndX + this.secIndW, top + h - 2, Ui.R_SMALL, accentA(0.16F));
      Ui.rborder(ctx, this.secIndX, top + 2, this.secIndX + this.secIndW, top + h - 2, Ui.R_SMALL, 1.0F, accentA(0.45F));''','''      Ui.rrect(ctx, this.secIndX, top + 2, this.secIndX + this.secIndW, top + h - 2, Ui.R_SMALL, 0xFF2A2E39);
      Ui.rborder(ctx, this.secIndX, top + 2, this.secIndX + this.secIndW, top + h - 2, Ui.R_SMALL, 1.0F, Ui.DS_BORDER_STRONG);''')
s=ed(s,'''         float hv = this.cosHover.get(this.cosSecActions[i], Ui.inside(mx, my, x, top, this.cosW[i], h) ? 1.0F : 0.0F, SPEED, this.dt);''','''         boolean sh = Ui.inside(mx, my, x, top, this.cosW[i], h);
         float hv = this.cosHover.get(this.cosSecActions[i], sh ? 1.0F : 0.0F, SPEED, this.dt);
         if (i != this.cosSection && (hv > 0.01F || this.mouseDown && sh)) {
            Ui.rrect(ctx, x, top + 2, x + this.cosW[i], top + h - 2, Ui.R_SMALL, Ui.lerp(Ui.withAlpha(SURF_HI, hv), Ui.DS_PRESS, this.pressed(sh)));
         }
''')
s=ed(s,'''         Ui.text(ctx, this.font, label, x + (this.cosW[i] - this.font.width(label)) / 2, top + 6, i == this.cosSection ? INK : Ui.lerp(INK_MUTED, INK, hv), false);''','''         Ui.text(ctx, this.font, label, x + (this.cosW[i] - this.font.width(label)) / 2, top + 7, i == this.cosSection ? INK : Ui.lerp(INK_MUTED, INK, hv), false);''')
s=ed(s,'''      int cy = top + h + 8;
      int ch = this.cBottom - cy;
      this.viewHeight = ch;''','''      int cy = top + h + 10;
      int ch = this.cBottom - cy;
      this.viewHeight = ch;''')
# item cards: well with hairline, equipped chip
s=ed(s,'''         Ui.rrect(ctx, bx - 2, by - 2, bx + box + 2, by + box + 2, Ui.R_SMALL, 0xFF111217);
         this.cardIcon(ctx, id, kind, bx, by, box, now);
         this.fitText(ctx, this.itemName(id, kind), x + cellW / 2.0F, yy + cellH - 26.0F, cellW - 6, chosen ? INK : Ui.lerp(INK_MUTED, INK, c));
         Ui.centered(ctx, this.font, chosen ? this.equippedWord : this.freeWord, x + cellW / 2, iy + cellH - 13, chosen ? accent() : INK_DIM, false);''','''         this.well(ctx, bx - 2, by - 2, bx + box + 2, by + box + 2);
         this.cardIcon(ctx, id, kind, bx, by, box, now);
         this.fitText(ctx, this.itemName(id, kind), x + cellW / 2.0F, yy + cellH - 27.0F, cellW - 8, chosen ? INK : Ui.lerp(INK_MUTED, INK, c));
         this.stateChip(ctx, chosen, x + cellW / 2, iy + cellH - 14, cellW - 8);''')
s=ed(s,'''               Ui.rrect(ctx, pxx - 2, pyy - 2, pxx + pwid + 2, pyy + phei + 2, 3.0F, 0xFF111217);''','''               this.well(ctx, pxx - 2, pyy - 2, pxx + pwid + 2, pyy + phei + 2);''')
s=ed(s,'''               Ui.centered(ctx, this.font, chosen ? this.equippedWord : this.freeWord, x + cellW / 2, Math.round(yy) + cellH - 11, chosen ? accent() : INK_DIM, false);''','''               this.stateChip(ctx, chosen, x + cellW / 2, Math.round(yy) + cellH - 13, cellW - 8);''')
s=ed(s,'''               this.fitText(ctx, this.itemName(id, CARD_WEAR), x + cellW / 2.0F, yy + cellH - 22.0F, cellW - 6, chosen ? INK : Ui.lerp(INK_MUTED, INK, c));''','''               this.fitText(ctx, this.itemName(id, CARD_WEAR), x + cellW / 2.0F, yy + cellH - 25.0F, cellW - 8, chosen ? INK : Ui.lerp(INK_MUTED, INK, c));''')
s=ed(s,'''   /** Small accent check in the top-right corner of an equipped card. */
   private void checkBadge(GuiGraphics ctx, int x, float y, int w, float c) {
      if (c > 0.01F) {
         float oa = Ui.alpha;
         Ui.alpha = oa * c;
         int acc = accent();
         Ui.circle(ctx, x + w - 8, y + 8.0F, 5.0F, acc);
         Ui.text(ctx, this.font, "\\u2714", x + w - 11, Math.round(y) + 4, Ui.onColor(acc), false);
         Ui.alpha = oa;
      }
   }''','''   /** Small accent check in the top-right corner of an equipped card. */
   private void checkBadge(GuiGraphics ctx, int x, float y, int w, float c) {
      if (c > 0.01F) {
         float oa = Ui.alpha;
         Ui.alpha = oa * c;
         int acc = accent();
         Ui.circle(ctx, x + w - 9, y + 9.0F, 5.5F, acc);
         Ui.icon(ctx, Ui.I_CHECK, x + w - 13, y + 5.0F, 8.0F, Ui.onColor(acc));
         Ui.alpha = oa;
      }
   }

   /** Recessed well behind a cosmetic icon: darker than the card, hairline edge. */
   private void well(GuiGraphics ctx, int x1, int y1, int x2, int y2) {
      Ui.rrect(ctx, x1, y1, x2, y2, Ui.R_SMALL, 0xFF111217);
      Ui.rborder(ctx, x1, y1, x2, y2, Ui.R_SMALL, 1.0F, 0x0DFFFFFF);
   }

   /** "Equipped" as an accent-soft chip, "Free" as faint text; centred on cx with its top at y. */
   private void stateChip(GuiGraphics ctx, boolean chosen, int cx, int y, int maxW) {
      if (chosen && this.equippedW + 10 <= maxW) {
         int w = this.equippedW + 10;
         Ui.rrect(ctx, cx - w / 2, y - 2, cx - w / 2 + w, y + 9, 5.5F, accentA(0.16F));
         Ui.text(ctx, this.font, this.equippedWord, cx - w / 2 + 5, y, accent(), false);
      } else {
         Ui.centered(ctx, this.font, chosen ? this.equippedWord : this.freeWord, cx, y, chosen ? accent() : INK_DIM, false);
      }
   }''')
# preview: hairline + slightly lighter top
s=ed(s,'''      Ui.rrect(ctx, x, y, x + w, y + h, Ui.R_CARD, 0xFF14151B, 0xFF0F1015);
      Ui.rborder(ctx, x, y, x + w, y + h, Ui.R_CARD, 1.0F, Ui.DS_BORDER);''','''      Ui.rrect(ctx, x, y, x + w, y + h, Ui.R_CARD, 0xFF16181F, 0xFF0F1015);
      Ui.rborder(ctx, x, y, x + w, y + h, Ui.R_CARD, 1.0F, Ui.DS_BORDER_STRONG);''')
open(p,'w').write(s)
