# 1.21.11 new-modules status (2026-12-16)
Added (all off by default, EN+IT, 64x64 white icon like existing ones, mixins require=0):
motionblur (Visual, post chain astralclient:motion_blur_1..9 + shaders/post/motion_blur.fsh, persistent target),
wavycapes (Visual, flutter on AvatarRenderState capeFlap/capeLean - not segmented geometry),
clearwater, nofog (FogRendererMixin wraps updateBuffer; never touches Blindness/Darkness),
novignette, nopumpkin (GuiMixin), notoasts (ToastManagerMixin), lowhealth (HudRenderer overlay),
stats (kills = targets you hit that die within 4s; deaths; K/D; session time),
totemcounter, arrowcounter, shieldstatus, biome, lightlevel, vanillahud (HudElementRegistry wrappers),
fpsboost (Category.PERFORMANCE: EntityRenderDispatcherMixin, ParticleEngineMixin, FramerateLimitTrackerMixin).
Menu: Category.PERFORMANCE, "FPS" filter tab relabelled Performance/Prestazioni; favourites star per card (ClientSettings.favorites, favourites sorted first); accent colour (ClientSettings.accentColor replaces the cyan accent in AstralMenuScreen).
Skipped: Menu Blur (already ClientSettings.menuBlur), Own Nametag F5 (Nametag show own), Hit Particles (Particles), 1.8.9-only fixes.
Tools: work/audit121.sh (mixin audit), work/reg121.py (module registration), work/icons121.py (icon generator).
