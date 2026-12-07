package dev.henry.legacycontroller.mixin;

import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Accesses the active screen's real input handlers so subclass-specific GUI behavior is preserved. */
@Mixin(Screen.class)
public interface ScreenInvoker {
   @Invoker("mouseClicked")
   void legacyController$mouseClicked(int mouseX, int mouseY, int button);

   @Invoker("mouseReleased")
   void legacyController$mouseReleased(int mouseX, int mouseY, int button);

   @Invoker("mouseDragged")
   void legacyController$mouseDragged(int mouseX, int mouseY, int button, long heldTime);

   @Invoker("keyPressed")
   void legacyController$keyPressed(char character, int keyCode);
}
