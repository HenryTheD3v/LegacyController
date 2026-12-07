package dev.henry.legacycontroller;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;

public final class ControllerScreen extends Screen {
   private static final int MODE = 1, SENS_DOWN = 2, SENS_UP = 3, DEAD_DOWN = 4, DEAD_UP = 5,
      CURVE = 6, ADVANCED = 7, JUMP = 10, ATTACK = 11, USE = 12, SNEAK = 13, INVENTORY = 14,
      CHANGE_SLOT = 15, PREVIOUS_SLOT = 16, SMOOTH_DOWN = 20, SMOOTH_UP = 21, DONE = 99;
   private static int captureTarget = -1;
   private int focusedIndex;
   private int scrollOffset;
   private static final int VISIBLE_ROWS = 7;

   private static final class Entry {
      final int id;
      final String label;
      Entry(int id, String label) { this.id = id; this.label = label; }
   }

   private List<Entry> entries() {
      List<Entry> rows = new ArrayList<Entry>();
      rows.add(new Entry(MODE, modeLabel()));
      rows.add(new Entry(SENS_DOWN, "Sensitivity -   (" + String.format(Locale.ROOT, "%.1f", ControllerConfig.sensitivity) + ")"));
      rows.add(new Entry(SENS_UP, "Sensitivity +"));
      rows.add(new Entry(DEAD_DOWN, "Deadzone -   (" + String.format(Locale.ROOT, "%.2f", ControllerConfig.deadzone) + ")"));
      rows.add(new Entry(DEAD_UP, "Deadzone +"));
      rows.add(new Entry(CURVE, "Look curve: " + ControllerManager.curveName()));
      rows.add(new Entry(ADVANCED, "Advanced Menu >"));
      rows.add(new Entry(JUMP, mappingLabel("Jump / select (Cross)", ControllerConfig.jumpButton, JUMP)));
      rows.add(new Entry(ATTACK, mappingLabel("Attack / break (R2)", ControllerConfig.attackButton, ATTACK)));
      rows.add(new Entry(USE, mappingLabel("Use / place (L2)", ControllerConfig.useButton, USE)));
      rows.add(new Entry(SNEAK, mappingLabel("Sneak / crouch toggle (R3)", ControllerConfig.sneakButton, SNEAK)));
      rows.add(new Entry(INVENTORY, mappingLabel("Inventory (Triangle)", ControllerConfig.inventoryButton, INVENTORY)));
      rows.add(new Entry(CHANGE_SLOT, mappingLabel("Next hotbar slot (R1)", ControllerConfig.changeSlotButton, CHANGE_SLOT)));
      rows.add(new Entry(PREVIOUS_SLOT, mappingLabel("Previous hotbar slot (L1)", ControllerConfig.previousSlotButton, PREVIOUS_SLOT)));
      rows.add(new Entry(SMOOTH_DOWN, "Camera smoothing -"));
      rows.add(new Entry(SMOOTH_UP, "Camera smoothing +"));
      rows.add(new Entry(DONE, "Done"));
      return rows;
   }

   public void init() {
      this.buttons.clear();
      List<Entry> rows = entries();
      if (focusedIndex >= rows.size()) focusedIndex = rows.size() - 1;
      scrollOffset = Math.max(0, Math.min(scrollOffset, rows.size() - VISIBLE_ROWS));
      if (focusedIndex < scrollOffset) scrollOffset = focusedIndex;
      if (focusedIndex >= scrollOffset + VISIBLE_ROWS) scrollOffset = focusedIndex - VISIBLE_ROWS + 1;
      int x = this.width / 2 - 110;
      int y = 82;
      int rowHeight = Math.min(22, Math.max(18, (this.height - 128) / VISIBLE_ROWS));
      for (int i = scrollOffset; i < Math.min(rows.size(), scrollOffset + VISIBLE_ROWS); i++) {
         Entry row = rows.get(i);
         this.buttons.add(new ButtonWidget(row.id, x, y + (i - scrollOffset) * rowHeight, 220, 20, row.label));
      }
   }

   private static String modeLabel() {
      return "Movement: " + (ControllerConfig.analogMovement ? "360 degree" : "Keyboard-like");
   }

   public void controllerNavigate(int direction) {
      List<Entry> rows = entries();
      if (rows.isEmpty()) return;
      focusedIndex = (focusedIndex + direction + rows.size()) % rows.size();
      keepFocusedRowVisible(rows.size());
      init();
   }

   private void keepFocusedRowVisible(int rowCount) {
      int maxOffset = Math.max(0, rowCount - VISIBLE_ROWS);
      if (focusedIndex < scrollOffset) scrollOffset = focusedIndex;
      if (focusedIndex >= scrollOffset + VISIBLE_ROWS) scrollOffset = focusedIndex - VISIBLE_ROWS + 1;
      scrollOffset = Math.max(0, Math.min(scrollOffset, maxOffset));
   }

   // Mouse-wheel scrolling shares the same offset as controller navigation.
   public boolean mouseScrolled(int mouseX, int mouseY, int amount) {
      if (amount == 0) return false;
      List<Entry> rows = entries();
      scrollOffset = Math.max(0, Math.min(rows.size() - VISIBLE_ROWS,
         scrollOffset - (amount > 0 ? 1 : -1)));
      focusedIndex = Math.max(scrollOffset, Math.min(focusedIndex, scrollOffset + VISIBLE_ROWS - 1));
      init();
      return true;
   }

   public void controllerActivate() {
      if (captureTarget >= 0 || this.buttons.isEmpty()) return;
      int local = focusedIndex - scrollOffset;
      if (local < 0 || local >= this.buttons.size()) return;
      this.buttonClicked((ButtonWidget)this.buttons.get(local));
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
      if (captureTarget == action) return name + ": press button...";
      return name + ": " + (buttonName == null ? "Not set" : buttonName) + " (bind)";
   }

   public static boolean isCapturing() { return captureTarget >= 0; }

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
      ControllerConfig.mappingsInitialized = true;
      ControllerConfig.save();
      MinecraftClient client = MinecraftClient.getInstance();
      if (client != null && client.currentScreen instanceof ControllerScreen) ((ControllerScreen)client.currentScreen).init();
   }

   protected void buttonClicked(ButtonWidget button) {
      switch (button.id) {
         case MODE: ControllerConfig.analogMovement = !ControllerConfig.analogMovement; break;
         case SENS_DOWN: ControllerConfig.sensitivity = Math.max(0.1F, ControllerConfig.sensitivity - 0.1F); break;
         case SENS_UP: ControllerConfig.sensitivity = Math.min(3.0F, ControllerConfig.sensitivity + 0.1F); break;
         case DEAD_DOWN: ControllerConfig.deadzone = Math.max(0.05F, ControllerConfig.deadzone - 0.02F); break;
         case DEAD_UP: ControllerConfig.deadzone = Math.min(0.8F, ControllerConfig.deadzone + 0.02F); break;
         case SMOOTH_DOWN: ControllerConfig.cameraSmoothing = Math.max(0.05F, ControllerConfig.cameraSmoothing - 0.05F); break;
         case SMOOTH_UP: ControllerConfig.cameraSmoothing = Math.min(1.0F, ControllerConfig.cameraSmoothing + 0.05F); break;
         case CURVE: ControllerConfig.inputCurve = (ControllerConfig.inputCurve + 1) % 6; break;
         case ADVANCED:
            MinecraftClient.getInstance().setScreen(new AdvancedControllerScreen(this));
            return;
         case JUMP: case ATTACK: case USE: case SNEAK: case INVENTORY: case CHANGE_SLOT: case PREVIOUS_SLOT:
            captureTarget = button.id;
            break;
         case DONE:
            captureTarget = -1;
            ControllerConfig.save();
            MinecraftClient.getInstance().setScreen(null);
            return;
         default: return;
      }
      ControllerConfig.save();
      this.init();
   }

   public void render(int mouseX, int mouseY, float tickDelta) {
      this.renderBackground();
      super.render(mouseX, mouseY, tickDelta);
      int selectedLocal = focusedIndex - scrollOffset;
      if (selectedLocal >= 0 && selectedLocal < this.buttons.size()) {
         ButtonWidget selected = (ButtonWidget)this.buttons.get(selectedLocal);
         this.textRenderer.draw(">", selected.x - 10, selected.y + 6, 16776960);
      }
      this.textRenderer.draw("Controller Controls", this.width / 2 - 62, 12, 16777215);
      this.textRenderer.draw("Sensitivity: " + String.format(Locale.ROOT, "%.1f", ControllerConfig.sensitivity)
            + "   Deadzone: " + String.format(Locale.ROOT, "%.2f", ControllerConfig.deadzone),
         this.width / 2 - 110, 29, 14540253);
      this.textRenderer.draw("Controller: " + ControllerManager.controllerTypeName()
            + "   Look: " + ControllerManager.curveName(),
         this.width / 2 - 110, 43, 14540253);
      this.textRenderer.draw("Stick / D-pad: move selection   Cross: select   Circle: back",
         this.width / 2 - 110, 57, 14540253);
      this.textRenderer.draw("Auto-mapping: " + (ControllerConfig.autoMapping ? "ON" : "OFF")
            + "   Items " + (scrollOffset + 1) + "-" + Math.min(entries().size(), scrollOffset + VISIBLE_ROWS)
            + "/" + entries().size(),
         this.width / 2 - 110, 70, 14540253);
      if (ControllerManager.isVirtualMouseActive()) {
         this.textRenderer.draw("+", ControllerManager.getVirtualMouseX(), ControllerManager.getVirtualMouseY(), 16776960);
      }
      this.textRenderer.draw(ControllerManager.status(), this.width / 2 - 110, this.height - 18, 11184810);
      if (captureTarget >= 0) {
         this.textRenderer.draw("Press the controller button to bind, or Circle to cancel",
            this.width / 2 - 110, this.height - 34, 16776960);
      }
   }

   public boolean shouldPauseGame() { return false; }
}
