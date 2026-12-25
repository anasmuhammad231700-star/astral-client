package com.astralclient.util;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class Keys {
   public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("astralclient", "main"));

   private Keys() {
   }
}
