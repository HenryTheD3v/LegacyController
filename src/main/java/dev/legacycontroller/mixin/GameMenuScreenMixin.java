package dev.henry.legacycontroller.mixin;

import dev.henry.legacycontroller.ControllerScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameMenuScreen.class)
public abstract class GameMenuScreenMixin extends Screen {
   protected GameMenuScreenMixin() { super(); }

   @Shadow protected abstract void buttonClicked(ButtonWidget button);

   @Inject(method = "init()V", at = @At("TAIL"))
   private void legacyController$addControlsButton(CallbackInfo ci) {
      this.buttons.add(new ButtonWidget(18764, this.width / 2 - 100, this.height - 28, 200, 20, "Controller Controls"));
   }

   @Inject(method = "buttonClicked(Lnet/minecraft/client/gui/widget/ButtonWidget;)V", at = @At("HEAD"), cancellable = true)
   private void legacyController$openControls(ButtonWidget button, CallbackInfo ci) {
      if (button.id == 18764) {
         this.client.setScreen(new ControllerScreen());
         ci.cancel();
      }
   }
}
