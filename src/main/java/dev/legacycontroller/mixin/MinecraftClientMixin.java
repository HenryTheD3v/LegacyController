package dev.henry.legacycontroller.mixin;

import dev.henry.legacycontroller.ControllerManager;
import dev.henry.legacycontroller.ControllerScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
   @Shadow
   @Final
   public GameOptions options;
   private boolean legacyController$menuWasDown;

   @Shadow
   public abstract void setScreen(Screen var1);

   @Inject(method = "tick()V", at = @At("TAIL"))
   private void legacyController$cameraTick(CallbackInfo ci) {
      ControllerManager.tickCamera((MinecraftClient)(Object)this);
   }

   @Inject(method = "tick()V", at = @At("HEAD"))
   private void legacyController$tick(CallbackInfo ci) {
      boolean down = Keyboard.isKeyDown(66);
      if (down && !this.legacyController$menuWasDown) {
         this.setScreen(new ControllerScreen());
      }

      this.legacyController$menuWasDown = down;
      ControllerManager.tick((MinecraftClient)(Object)this);
   }
}
