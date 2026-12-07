package dev.henry.legacycontroller.mixin;

import dev.henry.legacycontroller.ControllerManager;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
   @Shadow protected TextRenderer textRenderer;

   @Inject(method = "render(IIF)V", at = @At("TAIL"))
   private void legacyController$virtualMouseCursor(int mouseX, int mouseY, float tickDelta, CallbackInfo ci) {
      if (ControllerManager.isVirtualMouseActive() && this.textRenderer != null) {
         int x = ControllerManager.getVirtualMouseX();
         int y = ControllerManager.getVirtualMouseY();
         this.textRenderer.draw("+", x - 3, y - 4, 16776960);
      }
   }
}
