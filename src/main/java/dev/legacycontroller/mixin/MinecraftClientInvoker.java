package dev.henry.legacycontroller.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Calls the same vanilla interaction routine used for a real right-click. */
@Mixin(MinecraftClient.class)
public interface MinecraftClientInvoker {
   @Invoker("method_2941")
   void legacyController$useAction(int button);
}
