package com.astralclient.module;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Identifier;

public final class ModuleIconTextures {
    private static final Map<String, Identifier> CACHE = new HashMap<>();

    private ModuleIconTextures() {
    }

    public static Identifier of(Module m) {
        Identifier id = CACHE.get(m.id);
        if (id == null) {
            id = new Identifier("astralclient", "textures/gui/modicons/" + m.id + ".png");
            CACHE.put(m.id, id);
        }

        return id;
    }
}
