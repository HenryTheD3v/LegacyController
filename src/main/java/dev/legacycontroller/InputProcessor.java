package dev.henry.legacycontroller;

/** Input mathematics adapted from Controlify's physical-input pipeline. */
public final class InputProcessor {
   private InputProcessor() { }

   public static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }

   /** Applies a radial deadzone to a two-axis stick while preserving its direction. */
   public static float[] radialDeadzone(float x, float y, float deadzone) {
      deadzone = clamp(deadzone, 0.0F, 0.99F);
      float magnitude = (float)Math.sqrt(x * x + y * y);
      if (magnitude <= deadzone || magnitude <= 0.000001F) {
         return new float[] { 0.0F, 0.0F };
      }
      float outputMagnitude = Math.min(1.0F, (magnitude - deadzone) / (1.0F - deadzone));
      float scale = outputMagnitude / magnitude;
      return new float[] { clamp(x * scale, -1.0F, 1.0F), clamp(y * scale, -1.0F, 1.0F) };
   }

   /** Controlify-style signed curves: negative input stays negative. */
   public static float curve(float value, int curve) {
      float magnitude = Math.min(1.0F, Math.abs(value));
      float curved;
      switch (curve) {
         case 1: curved = (float)Math.pow(magnitude, 1.5D); break;
         case 2: curved = magnitude * magnitude; break;
         case 3: curved = (float)Math.pow(magnitude, 2.5D); break;
         case 4: curved = 0.5F * magnitude + 0.5F * magnitude * magnitude * magnitude; break;
         case 5: curved = magnitude * magnitude * (3.0F - 2.0F * magnitude); break;
         default: curved = magnitude;
      }
      return Math.signum(value) * curved;
   }

   /** Applies a response curve to stick magnitude, preserving the vector direction. */
   public static float[] curveVector(float x, float y, int curve) {
      float magnitude = (float)Math.sqrt(x * x + y * y);
      if (magnitude < 0.000001F) return new float[] { 0.0F, 0.0F };
      float curvedMagnitude = Math.min(1.0F, Math.abs(curve(magnitude, curve)));
      float scale = curvedMagnitude / magnitude;
      return new float[] { x * scale, y * scale };
   }

   /** Quantizes a component independently, matching Controlify keyboard-like movement. */
   public static float keyboardLike(float value, float threshold) {
      return Math.abs(value) >= threshold ? Math.signum(value) : 0.0F;
   }

   /** Limits a movement vector to unit length without normalizing smaller inputs. */
   public static float[] limitVector(float x, float y) {
      float length = (float)Math.sqrt(x * x + y * y);
      if (length > 1.0F) {
         x /= length;
         y /= length;
      }
      return new float[] { x, y };
   }
}
