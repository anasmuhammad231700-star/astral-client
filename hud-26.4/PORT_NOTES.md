# Astral HUD 26.4 port (Dec 17 2026)
Source: copy of hud-1.21.11 (state ~17:35 CET), ported to Minecraft 26.4 (unobfuscated, Java 25, SDL3 input).
Build: `tools/g.sh -p hud-26.4 build -x test` -> build/libs/astral-hud-0.5.0-mc26.4.jar (copied to out/).
Loom plugin `net.fabricmc.fabric-loom` 1.20.2 (no mappings), fabric-api 0.169.4+26.4, accesswidener namespace `official`.
Audit: `./audit264.sh 500` (MixinAudit now also checks @Inject handler signatures).

Main API changes handled:
- GuiGraphics -> GuiGraphicsExtractor (drawString->text, renderItem->item, blit uses GuiPipeline.TEXTURED/DEFAULT).
- Screen.render/renderBackground -> extractRenderState/extractBackground: bridged in AstralScreen.
- mc.screen/setScreen -> mc.gui.screen()/mc.gui.setScreen; HUD is mc.gui.hud (Hud class).
- SDL3 keys/mouse: util/Keys.toLegacy/mouseToLegacy translate to GLFW codes in AstralScreen bridge; default binds use InputConstants.KEY_*.
- Fabric: KeyMappingHelper, LevelRenderEvents.COLLECT_SUBMITS (WorldOverlay), LivingEntityRenderLayerRegistrationCallback, ScreenEvents.afterExtract, HudElement.extractRenderState (HudRenderer.wrap keeps update()).
- Mixins retargeted: FirstPersonHandsAndItemsRenderer (old animations/low shield), FirstPersonHandsAndItems (equip dip), LightmapRenderStateExtractor (fullbright), SubmitNodeCollection (nametag bg), Hud (vignette/pumpkin/scoreboard), Camera.alignWithEntity/calculateFov (freelook/zoom/FOV), Screen.extractBlurredBackground (blur), LevelRenderer.submitBlockOutline.
Disabled on 26.4 (Modules.UNSUPPORTED, hidden from menu): Hit Color (overlay texture is GPU-only), Motion Blur (main render target not exposed), Time Changer (world clocks replaced getDayTime).
SmokeTest: screenshots and world creation stubbed.
Not tested in game.

## Dec 18 2026 additions (same code as 1.21.11, see work/FEATURES_2026-12-18.md)
Right-Shift hub, bug report, physics cape (CapeLayerMixin), share codes, Match Stats, Bedwars Stats.
26.4 differences: Math.clamp instead of Mth.clamp, PoseStack.rotate instead of mulPose, gui.setScreen,
HudEditor hub closes on the menu key via currentKeyEvent().
