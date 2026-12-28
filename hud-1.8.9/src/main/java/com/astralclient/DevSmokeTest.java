package com.astralclient;

import com.astralclient.config.AstralConfig;
import com.astralclient.config.Profiles;
import com.astralclient.cosmetics.Cosmetics;
import com.astralclient.cosmetics.Emotes;
import com.astralclient.module.Modules;
import com.astralclient.screen.AstralMenuScreen;
import com.astralclient.screen.EmoteWheelScreen;
import com.google.gson.JsonPrimitive;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.world.level.LevelGeneratorType;
import net.minecraft.world.level.LevelInfo;
import net.minecraft.world.level.LevelInfo.GameMode;
import org.lwjgl.input.Mouse;

final class DevSmokeTest {
    static final boolean ON = Boolean.getBoolean("astral.smoketest189");
    private static int t;
    private static int w;
    private static boolean started;
    private static boolean keyMenu;
    private static boolean keyWheel;
    private static Screen titleScreen;
    private static int titleAt;

    private DevSmokeTest() {
    }

    static void tick(MinecraftClient mc) {
        t++;
        if (Boolean.getBoolean("astral.homeshots189")) {
            // v1.1 home redesign screenshots (title screen, no world): an external script grabs the X display on each marker
            if (titleAt == 0 && t > 10 && (mc.currentScreen instanceof TitleScreen || mc.currentScreen instanceof com.astralclient.screen.AstralTitleScreen)) {
                titleAt = t;
                com.astralclient.config.ClientSettings.menuBackground.setIndex(0);
            }

            if (titleAt == 0) {
                return;
            }

            int k = t - titleAt;
            if (k == 20) {
                mc.setScreen(new com.astralclient.screen.HomeScreen(null));
            } else if (k == 70) {
                System.out.println("ASTRAL-SHOT: home");
            } else if (k == 80) {
                Mouse.setCursorPosition(mc.width / 2 - mc.width / 10, mc.height / 2 + mc.height / 20);
            } else if (k == 120) {
                System.out.println("ASTRAL-SHOT: home_hover");
            } else if (k == 130) {
                Mouse.setCursorPosition(1, 1);
                mc.setScreen(new AstralMenuScreen(null, AstralMenuScreen.Tab.MODS));
            } else if (k == 180) {
                System.out.println("ASTRAL-SHOT: mods");
            } else if (k == 190) {
                mc.setScreen(new AstralMenuScreen(null, AstralMenuScreen.Tab.SETTINGS));
            } else if (k == 240) {
                System.out.println("ASTRAL-SHOT: settings");
            } else if (k == 250) {
                mc.setScreen(new AstralMenuScreen(null, AstralMenuScreen.Tab.COSMETICS));
            } else if (k == 300) {
                System.out.println("ASTRAL-SHOT: cosmetics");
            } else if (k == 310) {
                mc.setScreen(new AstralMenuScreen(null, com.astralclient.module.Modules.MEMORY));
            } else if (k == 360) {
                System.out.println("ASTRAL-SHOT: memory_module");
            } else if (k == 370) {
                mc.setScreen(new AstralMenuScreen(null, AstralMenuScreen.Tab.MODS));
            } else if (k == 380) {
                Mouse.setCursorPosition((int)(mc.width * 0.43), (int)(mc.height * 0.73));
            } else if (k == 420) {
                System.out.println("ASTRAL-SHOT: mods_hover");
            } else if (k == 430) {
                mc.setScreen(null);
            } else if (k == 450) {
                System.out.println("ASTRAL-SHOT: title");
            } else if (k == 460) {
                // v1.5 main menu, background picker, mods list
                Mouse.setCursorPosition(1, 1);
                mc.setScreen(new com.astralclient.screen.AstralTitleScreen());
            } else if (k == 510) {
                System.out.println("ASTRAL-SHOT: mainmenu");
            } else if (k == 515) {
                if (mc.currentScreen instanceof com.astralclient.screen.AstralTitleScreen) {
                    ((com.astralclient.screen.AstralTitleScreen)mc.currentScreen).openPickerForShot();
                }
            } else if (k == 555) {
                System.out.println("ASTRAL-SHOT: bgpicker");
            } else if (k == 560) {
                mc.setScreen(new com.astralclient.screen.AstralModListScreen(null));
            } else if (k == 610) {
                System.out.println("ASTRAL-SHOT: modlist");
            } else if (k == 630) {
                System.out.println("ASTRAL-SHOT: done");
                mc.scheduleStop();
            }

            return;
        }

        if (Boolean.getBoolean("astral.smokeshots")) {
            if (titleAt == 0 && t > 10 && (mc.currentScreen instanceof TitleScreen || mc.currentScreen instanceof com.astralclient.screen.AstralTitleScreen)) {
                titleAt = t;
                titleScreen = mc.currentScreen;
                AstralMenuScreen.devStartTab(1);
                mc.setScreen(new AstralMenuScreen(mc.currentScreen));
            }

            if (titleAt > 0 && t == titleAt + 30) {
                System.out.println("ASTRAL-SMOKE: shot title");
            }

            if (titleAt > 0 && t == titleAt + 40) {
                mc.setScreen(titleScreen);
            }

            if (titleAt == 0 || t < titleAt + 45) {
                return;
            }
        }

        if (!started && (mc.currentScreen instanceof TitleScreen || mc.currentScreen instanceof com.astralclient.screen.AstralTitleScreen) && t > 60) {
            started = true;
            LevelInfo info = new LevelInfo(12345L, GameMode.CREATIVE, false, false, LevelGeneratorType.FLAT);
            info.enableCommands();
            System.out.println("ASTRAL-SMOKE: creating world");
            mc.startIntegratedServer("astral-smoke", "astral-smoke", info);
        } else if (mc.player != null && mc.world != null) {
            w++;
            if (w == 40) {
                String[] cmds = new String[]{
                    "/time set 6000",
                    "/weather clear",
                    "/give @p diamond_sword",
                    "/effect @p 1 1000 1",
                    "/effect @p 5 9 0",
                    "/give @p ender_pearl 16",
                    "/give @p golden_apple 8",
                    "/give @p arrow 64",
                    "/replaceitem entity @p slot.armor.head diamond_helmet",
                    "/replaceitem entity @p slot.armor.chest diamond_chestplate",
                    "/replaceitem entity @p slot.armor.legs iron_leggings",
                    "/replaceitem entity @p slot.armor.feet diamond_boots",
                    "/achievement give achievement.openInventory"
                };

                for (String c : cmds) {
                    mc.player.sendChatMessage(c);
                }

                Modules.COORDS.enabled.set(true);
                Modules.PING.enabled.set(true);
                Modules.CLOCK.enabled.set(true);
                Modules.ITEMS.enabled.set(true);
                Modules.COMPASS.enabled.set(true);
                Modules.REACH.enabled.set(true);
                Modules.COMBO.enabled.set(true);
                Modules.TOGGLE_SPRINT.enabled.set(true);
                Modules.CHAT.enabled.set(true);
                Modules.CROSSHAIR.enabled.set(true);
                Modules.MEMORY.enabled.set(true);
            }

            if (w == 60) {
                mc.player.inventory.selectedSlot = 0;
            }

            if (w == 160) {
                System.out.println("ASTRAL-SMOKE: hud-ready");
            }

            if (Boolean.getBoolean("astral.smokeshots")) {
                if (Boolean.getBoolean("astral.smokemenu")) {
                    if (w == 170) {
                        AstralMenuScreen.devStartTab(0);
                        mc.setScreen(new AstralMenuScreen(null));
                    }

                    if (w == 175) {
                        Mouse.setCursorPosition(325, mc.height - 190);
                    }

                    if (w == 220) {
                        System.out.println("ASTRAL-SMOKE: shot menu");
                    }

                    if (w == 230) {
                        boolean before = Modules.TOGGLE_SPRINT.isEnabled();
                        Profiles.switchTo(1);
                        System.out
                            .println(
                                "ASTRAL-SMOKE4: profile "
                                    + Profiles.LIST.get(Profiles.active()).name
                                    + " togglesprint "
                                    + before
                                    + " -> "
                                    + Modules.TOGGLE_SPRINT.isEnabled()
                                    + " hitcolor "
                                    + Modules.HIT_COLOR.isEnabled()
                            );
                    }

                    if (w == 240) {
                        Mouse.setCursorPosition(60, mc.height - 120);
                    }

                    if (w == 280) {
                        Profiles.switchTo(0);
                        System.out
                            .println("ASTRAL-SMOKE4: back to " + Profiles.LIST.get(Profiles.active()).name + " hitcolor " + Modules.HIT_COLOR.isEnabled());
                    }

                    if (w == 270) {
                        System.out.println("ASTRAL-SMOKE: shot menuside");
                    }

                    if (w == 290) {
                        mc.setScreen(null);
                        System.out.println("ASTRAL-SMOKE: done");
                    }
                } else {
                    if (w == 170) {
                        Cosmetics.cape.load(new JsonPrimitive("logo"));
                        Cosmetics.halo.set(true);
                        Cosmetics.wings.set(false);
                        Modules.DIRECTION.enabled.set(true);
                        Modules.COOLDOWNS.enabled.set(true);
                        Modules.NAMETAG.enabled.set(true);
                        Modules.NAMETAG.showOwn.set(true);
                    }

                    if (w == 200) {
                        AstralMenuScreen.devStartTab(0);
                        mc.setScreen(new AstralMenuScreen(null));
                    }

                    if (w == 250) {
                        System.out.println("ASTRAL-SMOKE: shot menu");
                    }

                    if (w == 290) {
                        mc.setScreen(null);
                        AstralMenuScreen.devStartTab(1);
                        mc.setScreen(new AstralMenuScreen(null));
                    }

                    if (w == 340) {
                        System.out.println("ASTRAL-SMOKE: shot cosmetics");
                    }

                    if (w == 380) {
                        mc.setScreen(null);
                        mc.options.perspective = 1;
                        mc.player.yaw = 30.0F;
                        mc.player.prevYaw = 30.0F;
                        mc.player.pitch = 12.0F;
                        mc.player.prevPitch = 12.0F;
                    }

                    if (w == 430) {
                        System.out.println("ASTRAL-SMOKE: shot f5");
                    }

                    if (w == 450) {
                        mc.setScreen(new EmoteWheelScreen(false));
                    }

                    if (w == 480) {
                        System.out.println("ASTRAL-SMOKE: shot wheel");
                    }

                    if (w == 500) {
                        mc.setScreen(null);
                        Cosmetics.wings.set(true);
                        mc.options.perspective = 0;
                        Emotes.play(Emotes.Emote.DAB);
                    }

                    if (w == 520) {
                        System.out.println("ASTRAL-SMOKE: shot emote");
                    }

                    if (w == 560) {
                        AstralMenuScreen.devStartTab(2);
                        mc.setScreen(new AstralMenuScreen(null));
                    }

                    if (w == 610) {
                        System.out.println("ASTRAL-SMOKE: shot settings");
                    }

                    if (w == 640) {
                        mc.setScreen(null);
                        mc.options.perspective = 1;
                        mc.player.yaw = 210.0F;
                        mc.player.prevYaw = 210.0F;
                    }

                    if (w == 680) {
                        System.out.println("ASTRAL-SMOKE: shot wings");
                    }

                    if (w == 700) {
                        mc.setScreen(null);
                        mc.options.perspective = 0;
                        System.out.println("ASTRAL-SMOKE: press rshift");
                    }

                    if (w > 700 && w < 800 && mc.currentScreen instanceof AstralMenuScreen && !keyMenu) {
                        keyMenu = true;
                        System.out.println("ASTRAL-SMOKE: key-menu=ok");
                    }

                    if (w == 800) {
                        if (!keyMenu) {
                            System.out.println("ASTRAL-SMOKE: key-menu=missed");
                        }

                        mc.setScreen(null);
                        System.out.println("ASTRAL-SMOKE: press b");
                    }

                    if (w > 800 && w < 900 && mc.currentScreen instanceof EmoteWheelScreen && !keyWheel) {
                        keyWheel = true;
                        System.out.println("ASTRAL-SMOKE: key-wheel=ok");
                    }

                    if (w == 900) {
                        if (!keyWheel) {
                            System.out.println("ASTRAL-SMOKE: key-wheel=missed");
                        }

                        mc.setScreen(null);
                        Modules.OLD_ANIMATIONS.enabled.set(true);
                        Modules.ITEM_PHYSICS.enabled.set(true);
                        Modules.HITBOX.enabled.set(true);
                        Modules.HITBOX.alwaysShow.set(true);
                        Modules.CHUNK_BORDERS.enabled.set(true);
                        Modules.TAB_EDITOR.enabled.set(true);
                        Modules.TITLES.enabled.set(true);
                        Modules.FOV.enabled.set(true);
                        Modules.PERFORMANCE.enabled.set(true);
                        Modules.PERFORMANCE.noFog.set(true);
                        Modules.PERFORMANCE.chunkBudget.set(4.0);
                        Modules.SHINY_POTS.enabled.set(true);
                        Modules.ITEM_TRACKER.enabled.set(true);
                        Modules.POTION_COUNTER.enabled.set(true);
                        Modules.STOPWATCH.enabled.set(true);
                        Modules.STOPWATCH.toggleRun();
                        Modules.BOSS_BAR.enabled.set(true);
                        Modules.DIRECTION.enabled.set(true);
                        Modules.COMPASS.enabled.set(false);
                        mc.options.perspective = 1;
                        mc.player.yaw = 30.0F;
                        mc.player.prevYaw = 30.0F;
                        mc.player.pitch = 25.0F;
                        mc.player.prevPitch = 25.0F;
                        String[] cmds = new String[]{
                            "/summon Item ~2 ~1 ~3 {Item:{id:diamond_sword,Count:1}}",
                            "/summon Item ~-1 ~1 ~3 {Item:{id:golden_apple,Count:3}}",
                            "/summon Item ~0 ~1 ~4 {Item:{id:stone,Count:5}}",
                            "/summon Pig ~3 ~ ~5",
                            "/give @p potion 3 16421",
                            "/title @p title {\"text\":\"Astral 0.3.0\",\"color\":\"light_purple\"}"
                        };

                        for (String c : cmds) {
                            mc.player.sendChatMessage(c);
                        }
                    }

                    if (w == 960) {
                        System.out.println("ASTRAL-SMOKE: shot mods");
                    }

                    if (w == 980) {
                        AstralConfig.save();
                        System.out.println("ASTRAL-SMOKE: done");
                    }
                }
            }
        }
    }
}
