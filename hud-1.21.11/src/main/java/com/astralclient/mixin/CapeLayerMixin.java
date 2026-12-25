package com.astralclient.mixin;

import com.astralclient.cosmetics.CapeOffsets;
import com.astralclient.module.Modules;
import com.astralclient.modules.visual.WavyCapesModule;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wavy Capes: Astral capes are drawn by the cloth simulation instead of the rigid vanilla box. */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {
   @Shadow
   private boolean hasLayer(ItemStack stack, EquipmentClientInfo.LayerType type) {
      throw new AssertionError();
   }

   /** Astral Collection: a worn backpack pushes the (vanilla, rigid) cape 3.5 px back along the body's +z. */
   @Inject(
      method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER),
      require = 0
   )
   private void astral$backpackCape(PoseStack ms, SubmitNodeCollector out, int light, AvatarRenderState st, float yRot, float xRot, CallbackInfo ci) {
      try {
         if (st != null && CapeOffsets.backpack(st)) {
            @SuppressWarnings("unchecked")
            PlayerModel parent = ((RenderLayer<AvatarRenderState, PlayerModel>)(Object)this).getParentModel();
            CapeOffsets.translateAlongBody(ms, parent, CapeOffsets.BACKPACK_PX);
         }
      } catch (Throwable ignored) {
      }
   }

   @Inject(
      method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
      at = @At("HEAD"),
      cancellable = true,
      require = 0
   )
   private void astral$physicsCape(PoseStack ms, SubmitNodeCollector out, int light, AvatarRenderState st, float yRot, float xRot, CallbackInfo ci) {
      WavyCapesModule mod = Modules.WAVY_CAPES;
      if (!mod.isEnabled() || st == null || st.isInvisible || !st.showCape) {
         return;
      }

      PlayerSkin skin = st.skin;
      if (skin == null || skin.cape() == null) {
         return;
      }

      Identifier tex = skin.cape().texturePath();
      if (!WavyCapesModule.isAstral(tex)) {
         return;
      }

      try {
         ItemStack chest = st.chestEquipment;
         if (chest != null && this.hasLayer(chest, EquipmentClientInfo.LayerType.WINGS)) {
            ci.cancel(); // vanilla hides the cape under an elytra too
            return;
         }

         boolean chestplate = chest != null && this.hasLayer(chest, EquipmentClientInfo.LayerType.HUMANOID);
         @SuppressWarnings("unchecked")
         PlayerModel parent = ((RenderLayer<AvatarRenderState, PlayerModel>)(Object)this).getParentModel();
         if (mod.submit(ms, out, light, st, parent, chestplate, tex, CapeOffsets.backpack(st))) {
            ci.cancel();
         }
      } catch (Throwable t) {
         // never break player rendering: fall back to the vanilla cape
      }
   }
}
