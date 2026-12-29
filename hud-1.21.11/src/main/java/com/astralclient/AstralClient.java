package com.astralclient;

import com.astralclient.config.AstralConfig;
import com.astralclient.config.ClientSettings;
import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.cosmetics.CosmeticsFeatureRenderer;
import com.astralclient.cosmetics.EmoteManager;
import com.astralclient.mixin.AbstractContainerScreenAccessor;
import com.astralclient.module.Module;
import com.astralclient.module.Modules;
import com.astralclient.modules.hud.PlaytimeModule;
import com.astralclient.render.HudRenderer;
import com.astralclient.render.WorldOverlay;
import com.astralclient.screen.AstralMenuScreen;
import com.astralclient.screen.EmoteWheelScreen;
import com.astralclient.setting.KeySetting;
import com.astralclient.setting.Setting;
import com.astralclient.util.Ui;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.Game;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.renderer.RenderPipelines;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterRender;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseScroll;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AstralClient implements ClientModInitializer {
   public static final String MOD_ID = "astralclient";
   public static final Logger LOGGER = LoggerFactory.getLogger("Astral Client");
   /** The in-game logo (menus, home screen, HUD editor). Swap this one path for a new mark (work/branding/v1.1/ingame/). */
   public static final String LOGO_PATH = "textures/gui/astral_mark.png";
   public static final Identifier LOGO = Identifier.fromNamespaceAndPath("astralclient", LOGO_PATH);
   public static final String VERSION = FabricLoader.getInstance()
      .getModContainer("astralclient")
      .map(c -> c.getMetadata().getVersion().getFriendlyString())
      .orElse("0.3.0")
      .replaceAll("-mc.*$", "");
   private static boolean keysApplied;
   private static String titleHint;
   private static String titleLang = "";

   public void onInitializeClient() {
      Set<KeyMapping> keys = new LinkedHashSet<>();
      List<Setting> all = new ArrayList<>(ClientSettings.SETTINGS);

      for (Module m : Modules.ALL) {
         all.addAll(m.settings);
      }

      all.addAll(Cosmetics.SETTINGS);

      for (Setting st : all) {
         if (st instanceof KeySetting k) {
            keys.add(k.binding);
         }
      }

      for (KeyMapping k : keys) {
         KeyBindingHelper.registerKeyBinding(k);
      }

      AstralConfig.load();
      com.astralclient.bench.Benchmark.initFromFlag();
      ClientTickEvents.END_CLIENT_TICK.register(AstralClient::tick);
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)c -> AstralConfig.save());
      ClientPlayConnectionEvents.JOIN.register((Join)(h, s, c) -> PlaytimeModule.sessionStart = System.currentTimeMillis());
      HudRenderer.register();
      WorldRenderEvents.BEFORE_ENTITIES.register(WorldOverlay::render);
      WorldRenderEvents.BEFORE_ENTITIES.register(ctx -> {
         try {
            net.minecraft.client.renderer.state.CameraRenderState cam = ctx.worldState().cameraRenderState;
            if (cam != null && ctx.matrices() != null) {
               com.astralclient.cosmetics.Auras.render(ctx.commandQueue(), ctx.matrices(), cam.pos, cam.orientation);
            }
         } catch (Throwable ignored) {
         }
      });
      LivingEntityFeatureRendererRegistrationCallback.EVENT.register((LivingEntityFeatureRendererRegistrationCallback)(type, renderer, helper, ctx) -> {
         if (renderer instanceof AvatarRenderer<?> per) {
            @SuppressWarnings("unchecked")
            RenderLayerParent<AvatarRenderState, PlayerModel> parent = (RenderLayerParent<AvatarRenderState, PlayerModel>)(Object)per;
            helper.register(new CosmeticsFeatureRenderer(parent));
         }
      });
      ClientReceiveMessageEvents.GAME.register((Game)(message, overlay) -> {
         if (!overlay && Modules.AUTO_GG.isEnabled()) {
            Modules.AUTO_GG.onGameMessage(message.getString());
         }
      });
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, w, h) -> {
         if (screen instanceof TitleScreen) {
            ScreenEvents.afterRender(screen).register((AfterRender)(s, ctx, mx, my, delta) -> {
               if (ClientSettings.titleBranding.get()) {
                  renderTitleBranding(ctx);
               }
            });
         }

         if (screen instanceof AbstractContainerScreen<?> hs) {
            ScreenMouseEvents.allowMouseScroll(screen).register((AllowMouseScroll)(s2, mx2, my2, ha, va) -> {
               if (!Modules.SCROLL_TOOLTIPS.isEnabled()) {
                  return true;
               } else {
                  Slot slot = ((AbstractContainerScreenAccessor)hs).astral$focusedSlot();
                  if (slot != null && slot.hasItem()) {
                     boolean horizontal = net.minecraft.client.Minecraft.getInstance().hasShiftDown() || ha != 0.0;
                     Modules.SCROLL_TOOLTIPS.scroll(ha != 0.0 ? ha : va, horizontal);
                     return false;
                  } else {
                     return true;
                  }
               }
            });
         }
      });
      com.astralclient.data.SessionFile.writeStartup();
      LOGGER.info("Astral Client {} caricato: {} moduli", VERSION, Modules.ALL.size());
   }

   private static void tick(Minecraft mc) {
      if (!keysApplied && mc.options != null) {
         keysApplied = true;
         AstralConfig.applyKeys();
      }

      while (ClientSettings.MENU_KEY.consumeClick()) {
         if (mc.screen == null) {
            // like Lunar: the home screen (Mods / Cosmetics / Settings / Profile) first; can be turned off in Settings
            mc.setScreen(ClientSettings.menuHub.get()
               ? new com.astralclient.screen.HomeScreen(null)
               : new AstralMenuScreen(null));
         }
      }

      // per-module toggle keys (unbound by default); edge-detected every tick, acted on only in game
      for (Module m : Modules.ALL) {
         KeySetting tk = m.toggleKey;
         if (tk != null && tk.isBound() && tk.consumePress() && mc.screen == null && mc.player != null) {
            m.toggle();
            AstralConfig.save();
            mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.literal(m.name() + ": ")
               .append(net.minecraft.network.chat.Component.translatable(m.isEnabled() ? "astralclient.menu.enabled" : "astralclient.menu.disabled")), false);
         }
      }

      boolean emote = Cosmetics.emoteKey.consumePress();
      if (emote && mc.screen == null && mc.player != null) {
         Key k = KeyBindingHelper.getBoundKeyOf(Cosmetics.EMOTE_KEY);
         mc.setScreen(new EmoteWheelScreen(k.getValue()));
      }

      EmoteManager.tick(mc);
      Cosmetics.tick(mc);
      com.astralclient.cosmetics.Auras.tick(mc);
      com.astralclient.util.MenuKeyGuard.tickTitle(mc);
      if (V16Test.ENABLED) {
         // the v1.6 test driver replaces the smoke test that runClient enables by default
         V16Test.tick(mc);
      } else if (SmokeTest.ENABLED) {
         SmokeTest.tick(mc);
      }
      // v1.6: Hypixel safe first (pauses modules before they tick), then the launcher files and the benchmark
      com.astralclient.hypixel.HypixelSafe.tick(mc);
      com.astralclient.data.StatusFile.tick(mc);
      com.astralclient.data.SessionFile.tick(mc);
      com.astralclient.bench.Benchmark.tick(mc);
      for (Module m : Modules.ALL) {
         if (m.isEnabled() || m.tickAlways()) {
            m.onTick(mc);
         }
      }
   }

   private static void renderTitleBranding(GuiGraphics ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (titleHint == null || !titleLang.equals(mc.options.languageCode)) {
         titleLang = mc.options.languageCode;
         titleHint = "v" + VERSION + " • " + I18n.get("astralclient.title.hint", new Object[0]);
      }

      int nameW = (int)(mc.font.width("Astral Client") * 1.25F);
      int w = 30 + Math.max(nameW, mc.font.width(titleHint)) + 6;
      ctx.fill(2, 2, 2 + w, 28, -1341716977);
      Ui.gradientBar(ctx, 2, 27, 2 + w, 28);
      ctx.blit(RenderPipelines.GUI_TEXTURED, LOGO, 5, 4, 0.0F, 0.0F, 20, 20, 20, 20);
      ctx.pose().pushMatrix();
      ctx.pose().translate(30.0F, 5.0F);
      ctx.pose().scale(1.25F, 1.25F);
      int x = Ui.gradientText(ctx, mc.font, "Astral", 0, 0, true);
      ctx.drawString(mc.font, " Client", x, 0, -1, true);
      ctx.pose().popMatrix();
      ctx.drawString(mc.font, titleHint, 30, 17, -4609793, false);
   }
}
