package dev.henry.legacycontroller;

import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;

public final class ControllerScreen extends Screen {
   private static final int MODE = 1;
   private static final int SENS_DOWN = 2;
   private static final int SENS_UP = 3;
   private static final int DEAD_DOWN = 4;
   private static final int DEAD_UP = 5;
   private static final int CURVE = 6;
   private static final int JUMP = 10;
   private static final int ATTACK = 11;
   private static final int USE = 12;
   private static final int SNEAK = 13;
   private static final int INVENTORY = 14;
   private static final int CHANGE_SLOT = 15;
   private static final int PREVIOUS_SLOT = 16;
   private static final int SMOOTH_DOWN = 20;
   private static final int SMOOTH_UP = 21;
   private static final int DONE = 99;
   private static int captureTarget = -1;
   private static String captureLabel = "";
   private int focusedIndex;

   public void init() {
      this.buttons.clear();
      int x = this.width / 2 - 100;
      int y = this.height / 6;
      this.buttons.add(new ButtonWidget(1, x, y, 200, 20, modeLabel()));
      this.buttons.add(new ButtonWidget(2, x, y + 24, 98, 20, "Sensitivity -"));
      this.buttons.add(new ButtonWidget(3, x + 102, y + 24, 98, 20, "Sensitivity +"));
      this.buttons.add(new ButtonWidget(4, x, y + 48, 98, 20, "Deadzone -"));
      this.buttons.add(new ButtonWidget(5, x + 102, y + 48, 98, 20, "Deadzone +"));
      this.buttons.add(new ButtonWidget(CURVE, x, y + 72, 200, 20, "Look curve: " + ControllerManager.curveName()));
      this.buttons.add(new ButtonWidget(10, x, y + 100, 200, 20, mappingLabel("Jump / select", ControllerConfig.jumpButton, JUMP)));
      this.buttons.add(new ButtonWidget(11, x, y + 124, 200, 20, mappingLabel("Attack / break", ControllerConfig.attackButton, ATTACK)));
      this.buttons.add(new ButtonWidget(12, x, y + 148, 200, 20, mappingLabel("Use / place", ControllerConfig.useButton, USE)));
      this.buttons.add(new ButtonWidget(13, x, y + 172, 200, 20, mappingLabel("Sneak / crouch toggle", ControllerConfig.sneakButton, SNEAK)));
      this.buttons.add(new ButtonWidget(14, x, y + 196, 200, 20, mappingLabel("Inventory (Y / Triangle)", ControllerConfig.inventoryButton, INVENTORY)));
      this.buttons.add(new ButtonWidget(CHANGE_SLOT, x, y + 220, 98, 20, mappingLabel("Next slot (RB / R1)", ControllerConfig.changeSlotButton, CHANGE_SLOT)));
      this.buttons.add(new ButtonWidget(PREVIOUS_SLOT, x + 102, y + 220, 98, 20, mappingLabel("Previous slot (LB / L1)", ControllerConfig.previousSlotButton, PREVIOUS_SLOT)));
      this.buttons.add(new ButtonWidget(SMOOTH_DOWN, x, y + 244, 98, 20, "Smoothing -"));
      this.buttons.add(new ButtonWidget(SMOOTH_UP, x + 102, y + 244, 98, 20, "Smoothing +"));
      this.buttons.add(new ButtonWidget(99, x, y + 268, 200, 20, "Done"));
   }

   private static String modeLabel() {
      return "Movement: " + (ControllerConfig.analogMovement ? "360 degree" : "Keyboard-like");
   }

   public void controllerNavigate(int direction) {
      if (this.buttons.isEmpty()) return;
      this.focusedIndex = (this.focusedIndex + direction + this.buttons.size()) % this.buttons.size();
   }

   public void controllerActivate() {
      if (captureTarget >= 0 || this.buttons.isEmpty()) return;
      if (this.focusedIndex < 0 || this.focusedIndex >= this.buttons.size()) this.focusedIndex = 0;
      this.buttonClicked((ButtonWidget)this.buttons.get(this.focusedIndex));
   }

   public void controllerBack() {
      if (captureTarget >= 0) {
         captureTarget = -1;
         this.init();
      } else {
         ControllerConfig.save();
         MinecraftClient.getInstance().setScreen(null);
      }
   }

   private static String mappingLabel(String name, int value, int action) {
      String buttonName = ControllerManager.buttonName(value);
      if (captureTarget == action && captureTarget >= 0) return name + ": press a controller button...";
      return name + ": " + (buttonName == null ? "Not set" : buttonName) + " (click to bind)";
   }

   public static boolean isCapturing() {
      return captureTarget >= 0;
   }

   public static void captureButton(int index) {
      if (captureTarget < 0) return;
      switch (captureTarget) {
         case JUMP: ControllerConfig.jumpButton = index; break;
         case ATTACK: ControllerConfig.attackButton = index; break;
         case USE: ControllerConfig.useButton = index; break;
         case SNEAK: ControllerConfig.sneakButton = index; break;
         case INVENTORY: ControllerConfig.inventoryButton = index; break;
         case CHANGE_SLOT: ControllerConfig.changeSlotButton = index; break;
         case PREVIOUS_SLOT: ControllerConfig.previousSlotButton = index; break;
         default: break;
      }
      captureTarget = -1;
      captureLabel = "";
      ControllerConfig.mappingsInitialized = true;
      ControllerConfig.save();
      MinecraftClient client = MinecraftClient.getInstance();
      if (client != null && client.currentScreen instanceof ControllerScreen) {
         ((ControllerScreen)client.currentScreen).init();
      }
   }

   protected void buttonClicked(ButtonWidget button) {
      switch (button.id) {
         case 1:
            ControllerConfig.analogMovement = !ControllerConfig.analogMovement;
            break;
         case 2:
            ControllerConfig.sensitivity = Math.max(0.1F, ControllerConfig.sensitivity - 0.1F);
            break;
         case 3:
            ControllerConfig.sensitivity = Math.min(3.0F, ControllerConfig.sensitivity + 0.1F);
            break;
         case 4:
            ControllerConfig.deadzone = Math.max(0.05F, ControllerConfig.deadzone - 0.02F);
            break;
         case 5:
            ControllerConfig.deadzone = Math.min(0.8F, ControllerConfig.deadzone + 0.02F);
            break;
         case SMOOTH_DOWN:
            ControllerConfig.cameraSmoothing = Math.max(0.05F, ControllerConfig.cameraSmoothing - 0.05F);
            break;
         case SMOOTH_UP:
            ControllerConfig.cameraSmoothing = Math.min(1.0F, ControllerConfig.cameraSmoothing + 0.05F);
            break;
         case CURVE:
            ControllerConfig.inputCurve = (ControllerConfig.inputCurve + 1) % 6;
            break;
         case 10: case 11: case 12: case 13: case 14: case CHANGE_SLOT: case PREVIOUS_SLOT:
            captureTarget = button.id;
            captureLabel = "";
            break;
         case 99:
            captureTarget = -1;
            ControllerConfig.save();
            MinecraftClient.getInstance().setScreen(null);
            return;
         default:
            return;
      }

      ControllerConfig.save();
      this.init();
   }

   public void render(int mouseX, int mouseY, float tickDelta) {
      this.renderBackground();
      super.render(mouseX, mouseY, tickDelta);
      this.textRenderer.draw("Legacy Controller", this.width / 2 - 55, 12, 16777215);
      this.textRenderer.draw(
         "Sensitivity: " + String.format(Locale.ROOT, "%.1f", ControllerConfig.sensitivity)
            + "    Deadzone: " + String.format(Locale.ROOT, "%.2f", ControllerConfig.deadzone),
         this.width / 2 - 115, 28, 14540253);
      this.textRenderer.draw("Controller type: " + ControllerManager.controllerTypeName()
         + "    Look: " + ControllerManager.curveName(), this.width / 2 - 115, 43, 14540253);
      this.textRenderer.draw("Bedrock-style: A select/click | B back | RT attack / LT use | L3 sprint | R3 crouch toggle", this.width / 2 - 115, 69, 14540253);
      this.textRenderer.draw("Auto-mapping: " + (ControllerConfig.autoMapping ? "ON" : "OFF"),
         this.width / 2 - 115, 56, 14540253);
      if (!this.buttons.isEmpty() && this.focusedIndex >= 0 && this.focusedIndex < this.buttons.size()) {
         ButtonWidget selected = (ButtonWidget)this.buttons.get(this.focusedIndex);
         this.textRenderer.draw(">", selected.x - 10, selected.y + 6, 16776960);
      }
      this.textRenderer.draw(ControllerManager.status(), this.width / 2 - 115, this.height - 18, 11184810);
      if (ControllerManager.isVirtualMouseActive()) {
         this.textRenderer.draw("+", ControllerManager.getVirtualMouseX(), ControllerManager.getVirtualMouseY(), 16776960);
      }
      if (captureTarget >= 0) {
         this.textRenderer.draw("Press the controller button you want to assign", this.width / 2 - 115, this.height - 34, 16776960);
      }
   }

   public boolean shouldPauseGame() {
      return false;
   }
}
