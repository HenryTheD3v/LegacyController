package dev.henry.legacycontroller;

import dev.henry.legacycontroller.mixin.KeyBindingAccessor;
import dev.henry.legacycontroller.mixin.ScreenInvoker;
import dev.henry.legacycontroller.mixin.MinecraftClientInvoker;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.GameOptions;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.lwjgl.input.Keyboard;

public final class ControllerManager {
   private static boolean initialized;
   private static SDLGamepad.Controller controller;
   private static boolean warned;
   private static float lastX;
   private static float lastY;
   private static float rightX;
   private static float rightY;
   private static boolean lastInventoryDown;
   private static boolean lastPauseDown;
   private static boolean lastDropDown;
   private static boolean lastPerspectiveDown;
   private static boolean lastAttackDown;
   private static boolean lastUseDown;
   private static boolean lastChangeSlotDown;
   private static boolean lastPreviousSlotDown;
   private static boolean lastGuiActivate;
   private static boolean lastGuiBack;
   private static int lastGuiVertical;
   private static int lastGuiHorizontal;
   private static int guiRepeatTicks;
   private static boolean[] lastButtons = new boolean[0];
   private static boolean[] lastAdvancedButtons = new boolean[17];
   private static boolean crouchToggled;
   private static boolean lastCrouchButton;
   private static boolean lastMouseLeft;
   private static boolean lastMouseRight;
   private static float smoothLookX;
   private static float smoothLookY;
   private static float virtualMouseX = -1.0F;
   private static float virtualMouseY = -1.0F;
   private static long virtualMousePressTime;

   private ControllerManager() {}

   public static void initialize() {
      initialized = SDLGamepad.initialize();
      controller = SDLGamepad.getController();
      if (!initialized) {
         System.err.println("[Legacy Controller] SDL3 GameController input is unavailable. "
            + "Install the SDL2 runtime library for your operating system.");
      }
   }

   public static void tick(MinecraftClient client) {
      if (!initialized) return;
      try {
         SDLGamepad.poll();
         controller = SDLGamepad.getController();
         if (controller == null) {
            lastButtons = new boolean[0];
            smoothLookX = smoothLookY = 0.0F;
            return;
         }
         if (lastButtons.length != controller.getButtonCount()) {
            boolean[] previous = lastButtons;
            lastButtons = new boolean[controller.getButtonCount()];
            System.arraycopy(previous, 0, lastButtons, 0, Math.min(previous.length, lastButtons.length));
         }

         for (int i = 0; i < controller.getButtonCount(); i++) {
            boolean down = controller.isButtonPressed(i);
            if (down && (i >= lastButtons.length || !lastButtons[i])) {
               if (ControllerScreen.isCapturing()) {
                  ControllerScreen.captureButton(i);
                  if (i < lastButtons.length) lastButtons[i] = down;
                  return;
               }
            }
            if (i < lastButtons.length) lastButtons[i] = down;
         }

         // Read and process stick vectors even while a GUI is open. This mirrors
         // Controlify's separation of physical input processing from gameplay input.
         // Keep raw polling separate from processing, like Controlify's input pipeline.
         // Axis indices remain configurable-by-calibration in a later step; these defaults
         // preserve the mapping that was previously being tested on this controller.
         // SDL GameController axes are logical, standardized controls, not raw HID axes.
         float[] leftStick = InputProcessor.radialDeadzone(axis(0), axis(1), ControllerConfig.deadzone);
         float[] rightStick = InputProcessor.radialDeadzone(axis(2), axis(3), ControllerConfig.deadzone);
         lastX = leftStick[0];
         lastY = leftStick[1];
         rightX = rightStick[0];
         rightY = rightStick[1];

         if (client.currentScreen != null) {
            if (!(client.currentScreen instanceof ControllerScreen)) {
               tickVirtualMouse(client);
            } else {
               virtualMouseX = virtualMouseY = -1.0F;
               lastMouseLeft = lastMouseRight = false;
            }
            if (client.currentScreen instanceof AdvancedControllerScreen) {
               int vertical = lastY <= -ControllerConfig.keyboardThreshold ? -1
                  : lastY >= ControllerConfig.keyboardThreshold ? 1 : 0;
               boolean navigationChanged = vertical != 0 && vertical != lastGuiVertical;
               if (navigationChanged) {
                  ((AdvancedControllerScreen)client.currentScreen).controllerNavigate(vertical);
                  guiRepeatTicks = 0;
               } else if (vertical != 0 && ++guiRepeatTicks >= 10) {
                  ((AdvancedControllerScreen)client.currentScreen).controllerNavigate(vertical);
                  guiRepeatTicks = 7;
               } else if (vertical == 0) guiRepeatTicks = 0;
               lastGuiVertical = vertical;
               lastGuiHorizontal = 0;
               boolean activate = button(ControllerConfig.jumpButton);
               if (activate && !lastGuiActivate) ((AdvancedControllerScreen)client.currentScreen).controllerActivate();
               lastGuiActivate = activate;
            }
            if (client.currentScreen instanceof ControllerScreen) {
               int vertical = lastY <= -ControllerConfig.keyboardThreshold ? -1
                  : lastY >= ControllerConfig.keyboardThreshold ? 1 : 0;
               int horizontal = lastX <= -ControllerConfig.keyboardThreshold ? -1
                  : lastX >= ControllerConfig.keyboardThreshold ? 1 : 0;
               boolean navigationChanged = (vertical != 0 && vertical != lastGuiVertical)
                  || (horizontal != 0 && horizontal != lastGuiHorizontal);
               if (navigationChanged) {
                  ((ControllerScreen)client.currentScreen).controllerNavigate(vertical != 0 && vertical != lastGuiVertical ? vertical : -horizontal);
                  guiRepeatTicks = 0;
               } else if ((vertical != 0 || horizontal != 0) && ++guiRepeatTicks >= 10) {
                  ((ControllerScreen)client.currentScreen).controllerNavigate(vertical != 0 ? vertical : -horizontal);
                  guiRepeatTicks = 7;
               } else if (vertical == 0 && horizontal == 0) {
                  guiRepeatTicks = 0;
               }
               lastGuiVertical = vertical;
               lastGuiHorizontal = horizontal;
               boolean activate = button(ControllerConfig.jumpButton);
               if (activate && !lastGuiActivate) ((ControllerScreen)client.currentScreen).controllerActivate();
               lastGuiActivate = activate;
            }
            // Bedrock-style B / Circle backs out of inventory and other screens.
            // Keep the controller settings screen's own back behavior as well.
            boolean back = button(1);
            if (back && !lastGuiBack) {
               if (client.currentScreen instanceof ControllerScreen) {
                  ((ControllerScreen)client.currentScreen).controllerBack();
               } else if (client.currentScreen instanceof AdvancedControllerScreen) {
                  ((AdvancedControllerScreen)client.currentScreen).controllerBack();
               } else {
                  // Invoke the active screen's actual Escape handler. Individual menus
                  // can override this to save/discard/confirm rather than simply closing.
                  ((ScreenInvoker)client.currentScreen).legacyController$keyPressed((char)0, 1);
               }
            }
            lastGuiBack = back;
            return;
         }
         // Options/Start opens the pause menu only from gameplay. Inventory remains
         // bound to the separate inventory action (Triangle) below; never route one
         // action through the other screen.
         boolean pauseDown = button(6);
         if (pauseDown && !lastPauseDown) {
            lastPauseDown = pauseDown;
            client.setScreen(new GameMenuScreen());
            return;
         }
         lastPauseDown = pauseDown;

         if (client.options == null) return;
         GameOptions options = client.options;

         // Controlify's keyboard-like mode quantizes each movement component at an
         // activation threshold; analog mode preserves the full vector magnitude.
         boolean left = false, right = false, forward = false, back = false;
         if (!ControllerConfig.analogMovement) {
            left = InputProcessor.keyboardLike(lastX, ControllerConfig.keyboardThreshold) < 0.0F;
            right = InputProcessor.keyboardLike(lastX, ControllerConfig.keyboardThreshold) > 0.0F;
            forward = InputProcessor.keyboardLike(lastY, ControllerConfig.keyboardThreshold) < 0.0F;
            back = InputProcessor.keyboardLike(lastY, ControllerConfig.keyboardThreshold) > 0.0F;
         }

         apply(options.forwardKey, forward);
         apply(options.backKey, back);
         apply(options.leftKey, left);
         apply(options.rightKey, right);
         apply(options.jumpKey, button(ControllerConfig.jumpButton));
         boolean attackDown = button(ControllerConfig.attackButton);
         boolean useDown = button(ControllerConfig.useButton);
         apply(options.attackKey, attackDown);
         apply(options.useKey, useDown);
         // In 1.6.4, attackEntity and block interaction are triggered by the
         // KeyBinding press queue, not merely by setting its held state. Synthesize
         // the same edge event a mouse/key press produces so controller attacks land.
         if (attackDown && !lastAttackDown) {
            KeyBindingAccessor attack = (KeyBindingAccessor)options.attackKey;
            KeyBinding.onKeyPressed(attack.legacyController$getCode());
         }
         if (useDown && !lastUseDown) {
            // Call Minecraft's actual right-click interaction routine on the press edge.
            // Some BTW interaction paths don't honor a synthetic mouse-button queue event,
            // even though the held use binding still supports eating and continuous use.
            ((MinecraftClientInvoker)client).legacyController$useAction(1);
         }
         lastAttackDown = attackDown;
         lastUseDown = useDown;
         boolean crouchButtonDown = button(ControllerConfig.sneakButton);
         if (crouchButtonDown && !lastCrouchButton) crouchToggled = !crouchToggled;
         lastCrouchButton = crouchButtonDown;
         apply(options.sneakKey, crouchToggled);

         // Bedrock-style utility actions: D-pad Down drops the held stack; D-pad Up
         // cycles first-person, third-person rear, and third-person front.
         boolean dropDown = button(12);
         if (dropDown && !lastDropDown && client.field_3805 != null) {
            KeyBinding.onKeyPressed(((KeyBindingAccessor)options.dropKey).legacyController$getCode());
         }
         lastDropDown = dropDown;
         boolean perspectiveDown = button(11);
         if (perspectiveDown && !lastPerspectiveDown) {
            options.perspective = (options.perspective + 1) % 3;
         }
         lastPerspectiveDown = perspectiveDown;

         // Optional advanced mappings: each physical SDL button may invoke any
         // vanilla GameOptions key binding. Held state and press edges are both sent.
         for (int i = 0; i < ControllerConfig.advancedButtonActions.length; i++) {
            int action = ControllerConfig.advancedButtonActions[i];
            if (action < 0 || action >= options.allKeys.length) continue;
            KeyBinding mapped = options.allKeys[action];
            boolean down = button(i);
            apply(mapped, down);
            if (down && !lastAdvancedButtons[i]) {
               KeyBinding.onKeyPressed(((KeyBindingAccessor)mapped).legacyController$getCode());
            }
            lastAdvancedButtons[i] = down;
         }

         boolean inventoryDown = button(ControllerConfig.inventoryButton);
         if (inventoryDown && !lastInventoryDown) {
            KeyBindingAccessor inventory = (KeyBindingAccessor)options.inventoryKey;
            KeyBinding.onKeyPressed(inventory.legacyController$getCode());
         }
         lastInventoryDown = inventoryDown;
         boolean changeSlotDown = button(ControllerConfig.changeSlotButton);
         if (changeSlotDown && !lastChangeSlotDown && client.field_3805 != null) {
            client.field_3805.inventory.selectedSlot = (client.field_3805.inventory.selectedSlot + 1) % 9;
         }
         lastChangeSlotDown = changeSlotDown;
         boolean previousSlotDown = button(ControllerConfig.previousSlotButton);
         if (previousSlotDown && !lastPreviousSlotDown && client.field_3805 != null) {
            client.field_3805.inventory.selectedSlot = (client.field_3805.inventory.selectedSlot + 8) % 9;
         }
         lastPreviousSlotDown = previousSlotDown;

         // Keep held sprint in the normal input tick. Camera rotation is applied in a
         // separate TAIL injection after the player tick, so Minecraft's prevYaw/prevPitch
         // remain the prior frame's angles and rendering can interpolate smoothly.
         if (client.world != null) {
            for (Object entity : client.world.playerEntities) {
               if (entity instanceof ClientPlayerEntity) {
                  ((PlayerEntity)entity).setSprinting(button(ControllerConfig.sprintButton));
                  break;
               }
            }
         }
      } catch (Throwable t) {
         if (!warned) {
            warned = true;
            System.err.println("[Legacy Controller] Controller polling failed; will retry detection: " + t);
         }
         // SDL's backend rechecks attachment and re-enumerates devices on later ticks.
         controller = null;
         lastButtons = new boolean[0];
         lastX = lastY = rightX = rightY = 0.0F;
         smoothLookX = smoothLookY = 0.0F;
         lastCrouchButton = false;
         lastAttackDown = lastUseDown = lastChangeSlotDown = lastPreviousSlotDown = false;
         lastGuiVertical = lastGuiHorizontal = 0;
         guiRepeatTicks = 0;
         warned = false;
      }
   }

   public static void tickCamera(MinecraftClient client) {
      if (!initialized || controller == null || client == null || client.currentScreen != null || client.world == null) return;
      PlayerEntity localPlayer = null;
      for (Object entity : client.world.playerEntities) {
         if (entity instanceof ClientPlayerEntity) {
            localPlayer = (PlayerEntity)entity;
            break;
         }
      }
      if (localPlayer == null) return;
      // radialDeadzone() returns exact zero inside the configured deadzone. Apply
      // the current stick sample directly: no spring/lerp, so motion stops immediately.
      float[] look = InputProcessor.curveVector(rightX, rightY, ControllerConfig.inputCurve);
      float turnSpeed = 4.0F * ControllerConfig.sensitivity;
      if (look[0] != 0.0F) localPlayer.yaw += look[0] * turnSpeed;
      if (look[1] != 0.0F) localPlayer.pitch = Math.max(-90.0F, Math.min(90.0F,
         localPlayer.pitch + look[1] * turnSpeed));
   }

   private static void tickVirtualMouse(MinecraftClient client) {
      if (client.currentScreen == null) return;
      if (virtualMouseX < 0.0F || virtualMouseY < 0.0F) {
         virtualMouseX = client.currentScreen.width / 2.0F;
         virtualMouseY = client.currentScreen.height / 2.0F;
      }
      float mx = rightX;
      float my = rightY;
      if (Math.abs(mx) > 0.04F) virtualMouseX += mx * 12.0F;
      if (Math.abs(my) > 0.04F) virtualMouseY += my * 12.0F;
      virtualMouseX = InputProcessor.clamp(virtualMouseX, 0.0F, Math.max(0.0F, client.currentScreen.width - 1.0F));
      virtualMouseY = InputProcessor.clamp(virtualMouseY, 0.0F, Math.max(0.0F, client.currentScreen.height - 1.0F));
      boolean left = button(0); // A/Cross = primary virtual-mouse click, independent of jump remapping
      boolean right = button(15); // L2 = secondary click
      if (left && !lastMouseLeft) {
         virtualMousePressTime = System.currentTimeMillis();
         invokeMouse(client.currentScreen, "mouseClicked", 0);
      } else if (left) {
         invokeMouseDragged(client.currentScreen, 0);
      }
      if (!left && lastMouseLeft) invokeMouse(client.currentScreen, "mouseReleased", 0);
      if (right && !lastMouseRight) {
         virtualMousePressTime = System.currentTimeMillis();
         invokeMouse(client.currentScreen, "mouseClicked", 1);
      } else if (right) {
         invokeMouseDragged(client.currentScreen, 1);
      }
      if (!right && lastMouseRight) invokeMouse(client.currentScreen, "mouseReleased", 1);
      lastMouseLeft = left;
      lastMouseRight = right;
   }

   private static void invokeMouse(Object screen, String methodName, int button) {
      if (!(screen instanceof ScreenInvoker)) return;
      ScreenInvoker invoker = (ScreenInvoker)screen;
      int x = Math.round(virtualMouseX);
      int y = Math.round(virtualMouseY);
      try {
         if ("mouseClicked".equals(methodName)) invoker.legacyController$mouseClicked(x, y, button);
         else if ("mouseReleased".equals(methodName)) invoker.legacyController$mouseReleased(x, y, button);
      } catch (Throwable t) {
         if (!warned) System.err.println("[Legacy Controller] Virtual mouse event failed: " + t);
      }
   }

   private static void invokeMouseDragged(Object screen, int button) {
      if (!(screen instanceof ScreenInvoker)) return;
      try {
         ((ScreenInvoker)screen).legacyController$mouseDragged(Math.round(virtualMouseX),
            Math.round(virtualMouseY), button, Math.max(0L, System.currentTimeMillis() - virtualMousePressTime));
      } catch (Throwable t) {
         if (!warned) System.err.println("[Legacy Controller] Virtual mouse drag failed: " + t);
      }
   }

   public static boolean isVirtualMouseActive() {
      return virtualMouseX >= 0.0F && virtualMouseY >= 0.0F;
   }
   public static int getVirtualMouseX() { return Math.round(virtualMouseX); }
   public static int getVirtualMouseY() { return Math.round(virtualMouseY); }

   private static float axis(int index) {
      return controller != null && controller.getAxisCount() > index ? controller.getAxisValue(index) : 0.0F;
   }

   private static boolean button(int index) {
      return controller != null && index >= 0 && index < controller.getButtonCount() && controller.isButtonPressed(index);
   }

   public static String buttonName(int index) {
      if (controller == null || index < 0 || index >= controller.getButtonCount()) return null;
      try {
         return controller.getButtonName(index);
      } catch (Throwable ignored) {
         return "Button " + (index + 1);
      }
   }

   // Stick math and curves live in InputProcessor so movement and camera input use
   // the same tested transformations instead of duplicating algorithms here.

   public static String curveName() {
      switch (ControllerConfig.inputCurve) {
         case 0: return "Linear";
         case 1: return "Gentle";
         case 2: return "Standard";
         case 3: return "Strong";
         case 4: return "Precision cubic";
         case 5: return "S-curve";
         default: return "Linear";
      }
   }

   public static String controllerTypeName() {
      return controller == null ? "No controller" : ControllerProfile.identify(
         controller.getName(), controller.getAxisCount(), controller.getButtonCount());
   }

   private static void apply(KeyBinding key, boolean controllerPressed) {
      KeyBindingAccessor access = (KeyBindingAccessor)key;
      boolean physicalKey = access.legacyController$getCode() >= 0 && Keyboard.isKeyDown(access.legacyController$getCode());
      access.legacyController$setPressed(physicalKey || controllerPressed);
   }

   public static boolean hasController() { return initialized && controller != null; }
   public static float getAnalogX() { return lastX; }
   public static float getAnalogY() { return lastY; }

   public static String status() {
      if (!initialized) return "SDL3 unavailable: " + (SDLGamepad.error() == null ? "initialization failed" : SDLGamepad.error());
      if (controller == null) return "No controller detected";
      StringBuilder status = new StringBuilder(controller.getName()).append(" | SDL GameController | axes:");
      for (int i = 0; i < controller.getAxisCount(); i++) {
         status.append(' ').append(i).append('=').append(format(axis(i)));
         String name = controller.getAxisName(i);
         if (name != null && !name.trim().isEmpty()) status.append('[').append(name).append(']');
      }
      return status.toString();
   }

   private static String format(float value) {
      return String.format(Locale.ROOT, "%.2f", value);
   }
}
