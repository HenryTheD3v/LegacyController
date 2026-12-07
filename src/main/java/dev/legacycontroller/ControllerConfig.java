package dev.henry.legacycontroller;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

public final class ControllerConfig {
   private static final File FILE = new File("config/legacy-controller.properties");
   public static boolean analogMovement = false;
   public static boolean variableSpeedMovement = true;
   public static float sensitivity = 1.0F;
   public static float deadzone = 0.22F;
   // Controlify-style signed input curve: 0=linear, 1=gentle, 2=standard, 3=strong, 4=precision cubic, 5=S-curve.
   public static int inputCurve = 2;
   public static float keyboardThreshold = 0.5F;
   public static int jumpButton = 0;
   public static int attackButton = 16;
   public static int useButton = 15;
   public static int sneakButton = 8;
   public static int sprintButton = 7;
   public static float cameraSmoothing = 0.35F;
   public static int inventoryButton = 3;
   public static int changeSlotButton = 10;
   public static int previousSlotButton = 9;
   public static boolean autoMapping = true;
   public static boolean mappingsInitialized = false;
   // -1 disables an advanced mapping; otherwise this is an index into GameOptions.allKeys.
   public static int[] advancedButtonActions = new int[17];

   private ControllerConfig() {
   }

   public static void load() {
      Properties p = new Properties();
      if (FILE.isFile()) {
         try {
            InputStream in = new FileInputStream(FILE);

            try {
               p.load(in);
            } catch (Throwable var5) {
               try {
                  in.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }

               throw var5;
            }

            in.close();
         } catch (IOException e) {
            System.err.println("[Legacy Controller] Config read failed: " + e);
         }
      }

      analogMovement = Boolean.parseBoolean(p.getProperty("analogMovement", "false"));
      variableSpeedMovement = Boolean.parseBoolean(p.getProperty("variableSpeedMovement", "true"));
      sensitivity = clamp(parseFloat(p, "sensitivity", 1.0F), 0.1F, 3.0F);
      deadzone = clamp(parseFloat(p, "deadzone", 0.22F), 0.05F, 0.8F);
      inputCurve = Math.max(0, Math.min(5, parseInt(p, "inputCurve", 2)));
      keyboardThreshold = clamp(parseFloat(p, "keyboardThreshold", 0.5F), 0.1F, 0.95F);
      jumpButton = parseInt(p, "jumpButton", 0);
      attackButton = parseInt(p, "attackButton", 16);
      useButton = parseInt(p, "useButton", 15);
      sneakButton = parseInt(p, "sneakButton", 8);
      sprintButton = parseInt(p, "sprintButton", 7);
      cameraSmoothing = clamp(parseFloat(p, "cameraSmoothing", 0.35F), 0.05F, 1.0F);
      inventoryButton = parseInt(p, "inventoryButton", 3);
      changeSlotButton = parseInt(p, "changeSlotButton", 10);
      previousSlotButton = parseInt(p, "previousSlotButton", 9);
      autoMapping = Boolean.parseBoolean(p.getProperty("autoMapping", "true"));
      mappingsInitialized = Boolean.parseBoolean(p.getProperty("mappingsInitialized", "false"));
      advancedButtonActions = new int[17];
      for (int i = 0; i < advancedButtonActions.length; i++) {
         advancedButtonActions[i] = parseInt(p, "advancedButton" + i, -1);
      }
   }

   public static void save() {
      File parent = FILE.getParentFile();
      if (parent != null && !parent.exists()) {
         parent.mkdirs();
      }

      Properties p = new Properties();
      p.setProperty("analogMovement", Boolean.toString(analogMovement));
      p.setProperty("variableSpeedMovement", Boolean.toString(variableSpeedMovement));
      p.setProperty("sensitivity", Float.toString(sensitivity));
      p.setProperty("deadzone", Float.toString(deadzone));
      p.setProperty("inputCurve", Integer.toString(inputCurve));
      p.setProperty("keyboardThreshold", Float.toString(keyboardThreshold));
      p.setProperty("jumpButton", Integer.toString(jumpButton));
      p.setProperty("attackButton", Integer.toString(attackButton));
      p.setProperty("useButton", Integer.toString(useButton));
      p.setProperty("sneakButton", Integer.toString(sneakButton));
      p.setProperty("sprintButton", Integer.toString(sprintButton));
      p.setProperty("cameraSmoothing", Float.toString(cameraSmoothing));
      p.setProperty("inventoryButton", Integer.toString(inventoryButton));
      p.setProperty("changeSlotButton", Integer.toString(changeSlotButton));
      p.setProperty("previousSlotButton", Integer.toString(previousSlotButton));
      p.setProperty("autoMapping", Boolean.toString(autoMapping));
      p.setProperty("mappingsInitialized", Boolean.toString(mappingsInitialized));
      for (int i = 0; i < advancedButtonActions.length; i++) {
         p.setProperty("advancedButton" + i, Integer.toString(advancedButtonActions[i]));
      }

      try {
         OutputStream out = new FileOutputStream(FILE);

         try {
            p.store(out, "Legacy Controller settings");
         } catch (Throwable var6) {
            try {
               out.close();
            } catch (Throwable var5) {
               var6.addSuppressed(var5);
            }

            throw var6;
         }

         out.close();
      } catch (IOException e) {
         System.err.println("[Legacy Controller] Config save failed: " + e);
      }
   }

   private static float parseFloat(Properties p, String k, float d) {
      try {
         return Float.parseFloat(p.getProperty(k, Float.toString(d)));
      } catch (NumberFormatException e) {
         return d;
      }
   }

   private static int parseInt(Properties p, String k, int d) {
      try {
         return Integer.parseInt(p.getProperty(k, Integer.toString(d)));
      } catch (NumberFormatException e) {
         return d;
      }
   }

   private static float clamp(float v, float lo, float hi) {
      return Math.max(lo, Math.min(hi, v));
   }
}
