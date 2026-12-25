from rep import *
f='EmoteWheelScreen.java'; s=load(f)
s=sub(s,'import com.astralclient.util.Icons;\n','import com.astralclient.util.Icons;\nimport com.astralclient.util.Theme;\n')
s=sub(s,'''    private float labelFor = -1.0F;
''','''    private float labelFor = -1.0F;
    private String hintText;
    private final Runnable[] picks = new Runnable[EMOTES.length];
''')
s=sub(s,'''        float open = Anim.easeOut((float)(System.currentTimeMillis() - this.opened) / 180.0F);
        Gfx.alpha = open;
        Gfx.vGradient(0, 0, this.width, this.height, -2147089134, -1609298896);''','''        float open = Anim.easeOut((float)(System.currentTimeMillis() - this.opened) / Theme.ENTER_MS);
        Gfx.alpha = open;
        Gfx.vGradient(0, 0, this.width, this.height, 0x800B0C10, 0xA6050608);''')
s=sub(s,'float sc = 0.85F + 0.15F * open;','float sc = 0.94F + 0.06F * open;')
s=method(s,'            float h = this.anim.approach(EMOTES[i], i == this.hovered ? 1.0F : 0.0F, 16.0F);','        Gfx.ringSegment(cx, cy, 0.0F, r1 - 3.0F','''            float h = this.anim.approach(EMOTES[i], i == this.hovered ? 1.0F : 0.0F, Theme.MOTION);
            float ro = r2 + h * 3.0F;
            int fill = Ui.lerp(0xE6181A21, 0xF2232842, h);
            Gfx.ringSegment(cx, cy, r1, ro, a0, a1, fill, fill);
            Gfx.ringSegment(cx, cy, ro - 1.0F, ro, a0, a1, Ui.lerp(0x1FFFFFFF, Theme.ACCENT, h), Ui.lerp(0x1FFFFFFF, Theme.ACCENT, h));
            double mid = (a0 + a1) / 2.0;
            float lr = (r1 + ro) / 2.0F;
            int ix = Math.round(cx + (float)Math.cos(mid) * lr);
            int iy = Math.round(cy + (float)Math.sin(mid) * lr);
            Icons.draw(EMOTES[i].icon, ix - 8, iy - 11, 2, Ui.lerp(Theme.MUTED, Theme.ACCENT_HOVER, h));
            Gfx.push();
            Gfx.translate(ix, iy + 7);
            Gfx.scale(0.75F);
            Gfx.centered(this.textRenderer, this.labels[i], 0, 0, Ui.lerp(Theme.MUTED, Theme.TEXT, h), false);
            Gfx.pop();
            if (this.picks[i] == null) {
                this.picks[i] = new Runnable() {
                    @Override
                    public void run() {
                        EmoteWheelScreen.this.pick(fi);
                    }
                };
            }
            this.hit(ix - 14, iy - 12, 28, 26, this.picks[i]);
        }

''')
s=sub(s,'''        Gfx.ringSegment(cx, cy, 0.0F, r1 - 3.0F, 0.0, Math.PI * 2, -267711969, -266989002);
        Gfx.star(cx, cy - 6.0F, 6.0F, -10558721, -10570497);
        String title = this.hovered >= 0 ? this.titles[this.hovered] : this.titles[n];
        Gfx.centered(this.textRenderer, title, (int)cx, (int)cy + 4, -855305, false);
        GlStateManager.popMatrix();
        String hint = I18n.translate(this.holdMode ? "astralclient.emote.hintHold" : "astralclient.emote.hintClick");
        Gfx.centered(this.textRenderer, hint, this.width / 2, this.height - 14, -7500644, true);''','''        Gfx.ringSegment(cx, cy, 0.0F, r1 - 3.0F, 0.0, Math.PI * 2, 0xF2121318, 0xF2121318);
        Gfx.ringSegment(cx, cy, r1 - 4.0F, r1 - 3.0F, 0.0, Math.PI * 2, 0x1FFFFFFF, 0x1FFFFFFF);
        Gfx.star(cx, cy - 6.0F, 5.0F, Theme.ACCENT, Theme.ACCENT_HOVER);
        String title = this.hovered >= 0 ? this.titles[this.hovered] : this.titles[n];
        Gfx.centered(this.textRenderer, title, (int)cx, (int)cy + 4, Theme.TEXT, false);
        GlStateManager.popMatrix();
        if (this.hintText == null) {
            this.hintText = I18n.translate(this.holdMode ? "astralclient.emote.hintHold" : "astralclient.emote.hintClick");
        }
        int hw = this.textRenderer.getStringWidth(this.hintText);
        Theme.rect(this.width / 2 - hw / 2 - 6, this.height - 18, this.width / 2 + hw / 2 + 6, this.height - 4, 4, 0xC0121318);
        Gfx.centered(this.textRenderer, this.hintText, this.width / 2, this.height - 15, Theme.MUTED, false);''')
save(f,s); print('p8 ok')
