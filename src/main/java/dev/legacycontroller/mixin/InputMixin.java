package dev.henry.legacycontroller.mixin;

import dev.henry.legacycontroller.ControllerConfig;
import dev.henry.legacycontroller.ControllerManager;
import dev.henry.legacycontroller.InputProcessor;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class InputMixin {

   @Inject(method = "tick()V", at = @At("TAIL"))
   private void legacyController$analogMovement(CallbackInfo ci) {
      if (!ControllerManager.hasController()) return;

      MinecraftClient client = MinecraftClient.getInstance();
      boolean singleplayer = client != null && client.isInSingleplayer();
      float x = -ControllerManager.getAnalogX();
      float y = -ControllerManager.getAnalogY();

      // Match Controlify's two distinct movement models: keyboard-like input is
      // digital (the manager only presses keys past the activation threshold), while
      // 360-degree input preserves the stick vector. Optional variable speed remains
      // singleplayer-only; otherwise the analog vector is normalized for full-speed movement.
      if (ControllerConfig.analogMovement) {
         // Dual-input behavior: combine controller and keyboard vectors even when one
         // source is idle. Limit, do not normalize, so partial stick deflection remains
         // a real walking-speed input just like Controlify's analogue movement.
         InputAccessor input = (InputAccessor)(Object)this;
         x += input.legacyController$getMovementSideways();
         y += input.legacyController$getMovementForward();
         float[] limited = InputProcessor.limitVector(x, y);
         x = limited[0];
         y = limited[1];
         float magnitude = (float)Math.sqrt(x * x + y * y);
         if (!(ControllerConfig.variableSpeedMovement && singleplayer) && magnitude > 0.0001F) {
            x /= magnitude;
            y /= magnitude;
         }
         input.legacyController$setMovementSideways(x);
         input.legacyController$setMovementForward(y);
      }
   }
}
