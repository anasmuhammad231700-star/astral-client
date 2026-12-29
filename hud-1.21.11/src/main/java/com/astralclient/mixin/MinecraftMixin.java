package com.astralclient.mixin;

import com.astralclient.AstralClient;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {
   @Inject(method = "createTitle", at = @At("RETURN"), cancellable = true, require = 0)
   private void astral$title(CallbackInfoReturnable<String> cir) {
      cir.setReturnValue("Astral Client " + AstralClient.VERSION + " (" + SharedConstants.getCurrentVersion().name() + ")");
   }

   /** v1.6 benchmark: one call per game-loop frame (frame time = time between two calls). */
   @Inject(method = "runTick", at = @At("HEAD"), require = 0)
   private void astral$frame(boolean renderLevel, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
      com.astralclient.bench.Benchmark.onFrame();
   }

   /** v1.5: a third-party menu (OneConfig/OneClient...) opened by the Astral menu key is replaced by the Astral menu. */
   @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, require = 0)
   private net.minecraft.client.gui.screens.Screen astral$ownMenuKey(net.minecraft.client.gui.screens.Screen next) {
      return com.astralclient.util.MenuKeyGuard.filter((Minecraft)(Object)this, next);
   }
}
