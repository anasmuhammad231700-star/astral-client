package com.astralclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class KeySetting extends Setting {
   public final KeyMapping binding;
   private final String defKey;
   private String pending;
   private boolean wasDown;

   public KeySetting(String id, KeyMapping binding) {
      super(id);
      this.binding = binding;
      this.defKey = binding.getDefaultKey().getName();
   }

   public void bind(Key key) {
      this.binding.setKey(key);
      KeyMapping.resetMapping();
      Minecraft mc = Minecraft.getInstance();
      if (mc.options != null) {
         mc.options.save();
      }

      this.changed();
   }

   public void applyPending() {
      if (this.pending != null) {
         try {
            Key k = InputConstants.getKey(this.pending);
            // v1.5: astral.json from older builds can hold "key.keyboard.-1" (GLFW-style unbound); 26.x unbound is 0
            if (k.getType() == Type.KEYBOARD && k.getValue() < 0) {
               k = InputConstants.UNKNOWN;
            }
            if (!k.getName().equals(this.binding.saveString())) {
               this.binding.setKey(k);
               KeyMapping.resetMapping();
            }
         } catch (Exception var2) {
         }

         this.pending = null;
      }
   }

   public boolean isDown() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getWindow() == null) {
         return false;
      } else {
         Key k = KeyMappingHelper.getBoundKeyOf(this.binding);
         if (k != null && k.getValue() >= 0 && k != InputConstants.UNKNOWN) {
            com.mojang.blaze3d.platform.Window h = mc.getWindow();
            if (k.getType() == Type.MOUSE) {
               return this.binding.isDown();
            } else {
               return k.getType() == Type.KEYBOARD ? InputConstants.isKeyDown(k.getValue()) : this.binding.isDown();
            }
         } else {
            return false;
         }
      }
   }

   public boolean consumePress() {
      boolean d = this.isDown();
      boolean pressed = d && !this.wasDown;
      this.wasDown = d;
      return pressed;
   }

   public boolean isBound() {
      Key k = KeyMappingHelper.getBoundKeyOf(this.binding);
      return k != null && k != InputConstants.UNKNOWN && k.getValue() >= 0;
   }

   @Override
   public JsonElement save() {
      return new JsonPrimitive(this.binding.saveString());
   }

   @Override
   public void load(JsonElement e) {
      if (e != null && e.isJsonPrimitive()) {
         this.pending = e.getAsString();
      }
   }

   @Override
   public void reset() {
      this.bind(InputConstants.getKey(this.defKey));
   }
}
