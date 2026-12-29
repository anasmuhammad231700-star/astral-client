package com.astralclient.bench;

import com.astralclient.util.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;

/** Compact "benchmark running" pill (top right) with a progress bar; warm-up and measuring phases. */
public final class BenchmarkHud {
   private static String warm = "";
   private static String run = "";
   private static String lang = "";

   private BenchmarkHud() {
   }

   public static void render(GuiGraphicsExtractor ctx, Minecraft mc) {
      Benchmark.Phase p = Benchmark.phase();
      if (p != Benchmark.Phase.WARMUP && p != Benchmark.Phase.RUNNING) {
         return;
      }
      if (!lang.equals(mc.options.languageCode)) {
         lang = mc.options.languageCode;
         warm = I18n.get("astralclient.bench.warmup");
         run = I18n.get("astralclient.bench.running");
      }
      Font font = mc.font;
      boolean warmup = p == Benchmark.Phase.WARMUP;
      float total = warmup ? Benchmark.WARMUP_SECONDS : Benchmark.seconds();
      float el = Math.min(total, Benchmark.elapsed());
      String label = warmup ? warm : run;
      String time = Math.round(el) + " / " + Math.round(total) + " s";
      int w = Math.max(110, font.width(label) + font.width(time) + 34);
      int h = 24;
      // top centre (vanilla toasts use the top-right corner); below the Astral toast while one is showing
      int x1 = ctx.guiWidth() / 2 - w / 2;
      int x2 = x1 + w;
      int y1 = com.astralclient.util.HudToast.active() ? 46 : 6;
      int accent = warmup ? Ui.DS_WARNING : Ui.accent();
      Ui.rrect(ctx, x1, y1, x2, y1 + h, 8.0F, 0xE6121318);
      Ui.rborder(ctx, x1, y1, x2, y1 + h, 8.0F, 1.0F, Ui.DS_BORDER_STRONG);
      float pulse = 0.55F + 0.45F * (float)Math.abs(Math.sin(System.nanoTime() / 2.5E8));
      Ui.circle(ctx, x1 + 10, y1 + 9, 2.5F, Ui.withAlpha(accent, pulse));
      Ui.text(ctx, font, label, x1 + 17, y1 + 5, Ui.DS_TEXT, false);
      Ui.text(ctx, font, time, x2 - 8 - font.width(time), y1 + 5, Ui.DS_MUTED, false);
      int bx1 = x1 + 8;
      int bx2 = x2 - 8;
      Ui.rrect(ctx, bx1, y1 + 17, bx2, y1 + 19, 1.0F, Ui.DS_TRACK);
      Ui.rrect(ctx, bx1, y1 + 17, bx1 + Math.max(2, Math.round((bx2 - bx1) * el / total)), y1 + 19, 1.0F, accent);
   }
}
