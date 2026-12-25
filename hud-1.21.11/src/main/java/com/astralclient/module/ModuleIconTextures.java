package com.astralclient.module;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;

public final class ModuleIconTextures {
   private static final Map<String, Identifier> CACHE = new HashMap<>();

   private ModuleIconTextures() {
   }

   public static Identifier of(Module m) {
      return CACHE.computeIfAbsent(m.id, id -> Identifier.fromNamespaceAndPath("astralclient", "textures/gui/modicons/" + id + ".png"));
   }
}
