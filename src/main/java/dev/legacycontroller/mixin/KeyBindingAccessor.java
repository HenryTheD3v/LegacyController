package dev.henry.legacycontroller.mixin;

import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyBinding.class)
public interface KeyBindingAccessor {
   @Accessor("pressed")
   void legacyController$setPressed(boolean var1);

   @Accessor("code")
   int legacyController$getCode();
}
