package dev.henry.legacycontroller;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import java.util.Locale;

/**
 * SDL3 Gamepad backend. SDL converts raw device-specific axes/buttons into
 * a consistent logical gamepad layout using its gamecontroller mapping database.
 */
public final class SDLGamepad {
   private static final int SDL_INIT_EVENTS = 0x00004000;
   private static final int SDL_INIT_GAMEPAD = 0x00002000;
   private static final int SDL_CONTROLLER_AXIS_LEFTX = 0;
   private static final int SDL_CONTROLLER_AXIS_LEFTY = 1;
   private static final int SDL_CONTROLLER_AXIS_RIGHTX = 2;
   private static final int SDL_CONTROLLER_AXIS_RIGHTY = 3;
   private static final int SDL_CONTROLLER_BUTTON_A = 0;
   private static final int SDL_CONTROLLER_BUTTON_B = 1;
   private static final int SDL_CONTROLLER_BUTTON_X = 2;
   private static final int SDL_CONTROLLER_BUTTON_Y = 3;
   private static final int SDL_CONTROLLER_BUTTON_BACK = 4;
   private static final int SDL_CONTROLLER_BUTTON_GUIDE = 5;
   private static final int SDL_CONTROLLER_BUTTON_START = 6;
   private static final int SDL_CONTROLLER_BUTTON_LEFTSTICK = 7;
   private static final int SDL_CONTROLLER_BUTTON_RIGHTSTICK = 8;
   private static final int SDL_CONTROLLER_BUTTON_LEFTSHOULDER = 9;
   private static final int SDL_CONTROLLER_BUTTON_RIGHTSHOULDER = 10;
   private static final int SDL_CONTROLLER_BUTTON_DPAD_UP = 11;
   private static final int SDL_CONTROLLER_BUTTON_DPAD_DOWN = 12;
   private static final int SDL_CONTROLLER_BUTTON_DPAD_LEFT = 13;
   private static final int SDL_CONTROLLER_BUTTON_DPAD_RIGHT = 14;

   private static final String[] AXIS_NAMES = {
      "Left X", "Left Y", "Right X", "Right Y", "Left Trigger", "Right Trigger"
   };
   private static final String[] BUTTON_NAMES = {
      "A / Cross", "B / Circle", "X / Square", "Y / Triangle", "Back / Share",
      "Guide / PS", "Start / Options", "Left Stick Click", "Right Stick Click",
      "Left Shoulder / L1", "Right Shoulder / R1", "D-pad Up", "D-pad Down",
      "D-pad Left", "D-pad Right", "L2 / Left Trigger", "R2 / Right Trigger"
   };

   private static final SDL SDL;
   private static boolean initialized;
   private static String loadError;
   private static Controller active;

   static {
      SDL library = null;
      String error = null;
      try {
         String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
         String libraryName;
         if (os.contains("win")) libraryName = "SDL3";
         else if (os.contains("mac")) libraryName = "SDL3";
         else libraryName = "SDL3";
         library = Native.load(libraryName, SDL.class);
      } catch (Throwable t) {
         error = t.toString();
      }
      SDL = library;
      loadError = error;
   }

   private SDLGamepad() { }

   public static synchronized boolean initialize() {
      if (initialized) return true;
      if (SDL == null) {
         System.err.println("[Legacy Controller] SDL3 could not be loaded: " + loadError);
         return false;
      }
      try {
         byte result = SDL.SDL_InitSubSystem(SDL_INIT_EVENTS | SDL_INIT_GAMEPAD);
         if (result == 0) {
            System.err.println("[Legacy Controller] SDL3 initialization failed: " + SDL.SDL_GetError());
            return false;
         }
         initialized = true;
         System.out.println("[Legacy Controller] SDL3 Gamepad backend initialized.");
         findController();
         return true;
      } catch (Throwable t) {
         System.err.println("[Legacy Controller] SDL3 initialization failed: " + t);
         return false;
      }
   }

   public static synchronized void poll() {
      if (!initialized || SDL == null) return;
      SDL.SDL_PumpEvents();
      SDL.SDL_UpdateGamepads();
      if (active != null && !active.isAttached()) {
         active.close();
         active = null;
      }
      if (active == null) findController();
   }

   private static void findController() {
      if (!initialized || SDL == null || active != null) return;
      com.sun.jna.Memory countRef = new com.sun.jna.Memory(4);
      countRef.setInt(0, 0);
      Pointer ids = SDL.SDL_GetGamepads(countRef);
      int count = Math.max(0, countRef.getInt(0));
      if (ids == null || count == 0) {
         if (ids != null) SDL.SDL_free(ids);
         return;
      }
      int[] instanceIds = ids.getIntArray(0, count);
      SDL.SDL_free(ids);
      for (int i = 0; i < count; i++) {
         int instanceId = instanceIds[i];
         Pointer handle = SDL.SDL_OpenGamepad(instanceId);
         if (handle == null) continue;
         String name = SDL.SDL_GetGamepadName(handle);
         if (name == null || name.trim().isEmpty()) name = "SDL Gamepad " + i;
         active = new Controller(handle, i, name);
         System.out.println("[Legacy Controller] SDL3 gamepad detected: " + name
            + " | SDL mapping: standardized gamepad axes/buttons");
         if (ControllerConfig.autoMapping && !ControllerConfig.mappingsInitialized) {
            // Standard PS4/Xbox-style gameplay: Cross jump, R2 attack, L2 use/place,
            // R3 crouch toggle, L3 sprint, Options opens inventory. Trigger axes are
            // exposed as logical buttons 15/16 by this backend.
            ControllerConfig.jumpButton = SDL_CONTROLLER_BUTTON_A;
            ControllerConfig.attackButton = 16;
            ControllerConfig.useButton = 15;
            ControllerConfig.sneakButton = SDL_CONTROLLER_BUTTON_RIGHTSTICK;
            ControllerConfig.sprintButton = SDL_CONTROLLER_BUTTON_LEFTSTICK;
            ControllerConfig.inventoryButton = SDL_CONTROLLER_BUTTON_START;
            ControllerConfig.mappingsInitialized = true;
            ControllerConfig.save();
         }
         return;
      }
   }

   public static synchronized Controller getController() {
      return active;
   }

   public static synchronized boolean isAvailable() {
      return initialized;
   }

   public static synchronized String error() {
      return loadError;
   }

   public static final class Controller {
      private Pointer handle;
      private final int deviceIndex;
      private final String name;

      private Controller(Pointer handle, int deviceIndex, String name) {
         this.handle = handle;
         this.deviceIndex = deviceIndex;
         this.name = name;
      }

      public String getName() { return name; }
      public int getAxisCount() { return 6; }
      public int getButtonCount() { return 17; }

      public float getAxisValue(int axis) {
         if (handle == null || axis < 0 || axis > 5) return 0.0F;
         short value;
         switch (axis) {
            case SDL_CONTROLLER_AXIS_LEFTX: value = SDL.SDL_GetGamepadAxis(handle, SDL_CONTROLLER_AXIS_LEFTX); break;
            case SDL_CONTROLLER_AXIS_LEFTY: value = SDL.SDL_GetGamepadAxis(handle, SDL_CONTROLLER_AXIS_LEFTY); break;
            case SDL_CONTROLLER_AXIS_RIGHTX: value = SDL.SDL_GetGamepadAxis(handle, SDL_CONTROLLER_AXIS_RIGHTX); break;
            case SDL_CONTROLLER_AXIS_RIGHTY: value = SDL.SDL_GetGamepadAxis(handle, SDL_CONTROLLER_AXIS_RIGHTY); break;
            case 4: value = SDL.SDL_GetGamepadAxis(handle, 4); break;
            case 5: value = SDL.SDL_GetGamepadAxis(handle, 5); break;
            default: return 0.0F;
         }
         if (axis >= 4) return Math.max(0.0F, Math.min(1.0F, value / 32767.0F));
         return Math.max(-1.0F, Math.min(1.0F, value / 32767.0F));
      }

      public boolean isButtonPressed(int button) {
         if (handle == null || button < 0 || button >= 17) return false;
         if (button == 15) return getAxisValue(4) >= 0.5F;
         if (button == 16) return getAxisValue(5) >= 0.5F;
         return SDL.SDL_GetGamepadButton(handle, button) != 0;
      }

      public String getAxisName(int axis) {
         return axis >= 0 && axis < AXIS_NAMES.length ? AXIS_NAMES[axis] : null;
      }

      public String getButtonName(int button) {
         return button >= 0 && button < BUTTON_NAMES.length ? BUTTON_NAMES[button] : null;
      }

      public boolean isAttached() {
         return handle != null && SDL.SDL_GamepadConnected(handle) != 0;
      }

      public int getDeviceIndex() { return deviceIndex; }

      public void close() {
         if (handle != null) {
            SDL.SDL_CloseGamepad(handle);
            handle = null;
         }
      }
   }

   private interface SDL extends Library {
      byte SDL_InitSubSystem(int flags);
      Pointer SDL_GetGamepads(Pointer count);
      Pointer SDL_OpenGamepad(int instanceId);
      void SDL_CloseGamepad(Pointer gamepad);
      byte SDL_GamepadConnected(Pointer gamepad);
      String SDL_GetGamepadName(Pointer gamepad);
      short SDL_GetGamepadAxis(Pointer gamepad, int axis);
      byte SDL_GetGamepadButton(Pointer gamepad, int button);
      void SDL_UpdateGamepads();
      void SDL_PumpEvents();
      void SDL_free(Pointer memory);
      String SDL_GetError();
   }
}
