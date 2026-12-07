package dev.henry.legacycontroller;

import java.util.Locale;

/** Describes SDL-mapped controllers. SDL performs actual device identification and mapping. */
public final class ControllerProfile {
   private ControllerProfile() { }

   public static String identify(String controllerName, int axisCount, int buttonCount) {
      if (controllerName == null) return "No controller";
      String name = controllerName.toLowerCase(Locale.ROOT);
      if (name.contains("dualsense") || name.contains("dual sense") || name.contains("ps5")) return "DualSense / PS5 (SDL)";
      if (name.contains("dualshock 4") || name.contains("ps4") || name.contains("playstation 4")
            || name.contains("wireless controller")) return "DualShock / PlayStation (SDL)";
      if (name.contains("dualshock 3") || name.contains("ps3")) return "DualShock 3 / PS3 (SDL)";
      if (name.contains("xbox one") || name.contains("xbox series")) return "Xbox One / Series (SDL)";
      if (name.contains("xbox 360")) return "Xbox 360 (SDL)";
      if (name.contains("xbox")) return "Xbox-compatible (SDL)";
      if (name.contains("switch") || name.contains("pro controller") || name.contains("joy-con")) return "Nintendo Switch-compatible (SDL)";
      if (name.contains("steam deck")) return "Steam Deck (SDL)";
      return "SDL gamepad (" + axisCount + " axes, " + buttonCount + " buttons)";
   }
}
