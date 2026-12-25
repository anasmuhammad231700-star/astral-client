package com.astralclient.util;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import net.minecraft.client.option.KeyBinding;

/**
 * 1.8.9 KeyBinding registers itself in a static list and a single-valued key -> binding map, so a second binding on a
 * key already used by vanilla would steal it. Astral's per-module toggle keys are polled directly (KeySetting.isDown),
 * so they are taken out of that list again. Found by type, which works under any mapping names; on failure nothing changes.
 */
public final class KeyDetach {
    private KeyDetach() {
    }

    public static void detach(KeyBinding kb) {
        try {
            for (Field f : KeyBinding.class.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) && List.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    Object v = f.get(null);
                    if (v instanceof List) {
                        ((List<?>)v).remove(kb);
                    }
                }
            }

            KeyBinding.updateKeysByCode();
        } catch (Throwable ignored) {
        }
    }
}
