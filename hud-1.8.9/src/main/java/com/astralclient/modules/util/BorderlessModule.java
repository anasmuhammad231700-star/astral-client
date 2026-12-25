package com.astralclient.modules.util;

import com.astralclient.module.Category;
import com.astralclient.module.Module;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

/** Makes F11 switch to a borderless window covering the screen instead of exclusive fullscreen. */
public class BorderlessModule extends Module {
    public static boolean active;
    private static int prevW = 854, prevH = 480, prevX = -1, prevY = -1;

    public BorderlessModule() {
        super("borderless", Category.UTILITY, false);
    }

    @Override
    public void onDisable() {
        if (active) toggle(MinecraftClient.getInstance());
    }

    /** @return true when handled (vanilla toggle must be skipped) */
    public static boolean toggle(MinecraftClient mc) {
        try {
            if (!active) {
                prevW = Display.getWidth();
                prevH = Display.getHeight();
                prevX = Display.getX();
                prevY = Display.getY();
                System.setProperty("org.lwjgl.opengl.Window.undecorated", "true");
                Display.setFullscreen(false);
                DisplayMode dm = Display.getDesktopDisplayMode();
                Display.setDisplayMode(new DisplayMode(dm.getWidth(), dm.getHeight()));
                Display.setLocation(0, 0);
                Display.setResizable(false);
                active = true;
            } else {
                System.setProperty("org.lwjgl.opengl.Window.undecorated", "false");
                Display.setDisplayMode(new DisplayMode(Math.max(320, prevW), Math.max(240, prevH)));
                Display.setLocation(prevX, prevY);
                Display.setResizable(true);
                active = false;
            }
            Display.update();
            return true;
        } catch (Throwable t) {
            active = false;
            return false;
        }
    }
}
