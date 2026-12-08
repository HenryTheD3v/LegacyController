package dev.henry.legacycontroller.mixin;

import net.minecraft.client.input.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Input.class)
public interface InputAccessor {
   @Accessor("movementSideways")
   float legacyController$getMovementSideways();

   @Accessor("movementSideways")
   void legacyController$setMovementSideways(float value);

   @Accessor("movementForward")
   float legacyController$getMovementForward();

   @Accessor("movementForward")
   void legacyController$setMovementForward(float value);
}
