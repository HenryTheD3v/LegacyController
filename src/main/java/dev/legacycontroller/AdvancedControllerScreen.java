package dev.henry.legacycontroller;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.GameOptions;

/** Scrollable editor mapping SDL controller buttons to vanilla key bindings. */
public final class AdvancedControllerScreen extends Screen {
   private static final int VISIBLE_ROWS = 9;
   private static final int BACK = 900;
   private final Screen parent;
   private int scrollOffset;
   private int focusedIndex;

   public AdvancedControllerScreen(Screen parent) { super(); this.parent = parent; }

   public void init() {
      this.buttons.clear();
      int count = ControllerConfig.advancedButtonActions.length;
      scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, count - VISIBLE_ROWS)));
      if (focusedIndex < scrollOffset) scrollOffset = focusedIndex;
      if (focusedIndex >= scrollOffset + VISIBLE_ROWS) scrollOffset = focusedIndex - VISIBLE_ROWS + 1;
      GameOptions options = MinecraftClient.getInstance().options;
      int y = 52;
      for (int i = scrollOffset; i < Math.min(count, scrollOffset + VISIBLE_ROWS); i++) {
         int action = ControllerConfig.advancedButtonActions[i];
         String label = action < 0 || action >= options.allKeys.length ? "Disabled" : options.allKeys[action].translationKey;
         String name = ControllerManager.buttonName(i);
         if (name == null) name = "Button " + (i + 1);
         this.buttons.add(new ButtonWidget(i, this.width / 2 - 145, y + (i - scrollOffset) * 22,
            290, 20, name + "  ->  " + label + "  [change]"));
      }
      this.buttons.add(new ButtonWidget(BACK, this.width / 2 - 100, this.height - 26, 200, 20, "Back"));
   }

   public void controllerNavigate(int direction) {
      focusedIndex = (focusedIndex + direction + ControllerConfig.advancedButtonActions.length)
         % ControllerConfig.advancedButtonActions.length;
      init();
   }

   public void controllerActivate() {
      int local = focusedIndex - scrollOffset;
      if (local >= 0 && local < this.buttons.size() - 1) buttonClicked((ButtonWidget)this.buttons.get(local));
   }

   public boolean mouseScrolled(int mouseX, int mouseY, int amount) {
      if (amount == 0) return false;
      scrollOffset = Math.max(0, Math.min(ControllerConfig.advancedButtonActions.length - VISIBLE_ROWS,
         scrollOffset - (amount > 0 ? 1 : -1)));
      focusedIndex = Math.max(scrollOffset, Math.min(focusedIndex, scrollOffset + VISIBLE_ROWS - 1));
      init();
      return true;
   }

   protected void buttonClicked(ButtonWidget button) {
      if (button.id == BACK) {
         ControllerConfig.save();
         MinecraftClient.getInstance().setScreen(parent);
         return;
      }
      if (button.id < 0 || button.id >= ControllerConfig.advancedButtonActions.length) return;
      GameOptions options = MinecraftClient.getInstance().options;
      if (options == null || options.allKeys.length == 0) return;
      int old = ControllerConfig.advancedButtonActions[button.id];
      ControllerConfig.advancedButtonActions[button.id] = old < 0 ? 0 : (old >= options.allKeys.length - 1 ? -1 : old + 1);
      ControllerConfig.save();
      this.init();
   }

   public void controllerBack() {
      ControllerConfig.save();
      MinecraftClient.getInstance().setScreen(parent);
   }

   public void render(int mouseX, int mouseY, float tickDelta) {
      this.renderBackground();
      super.render(mouseX, mouseY, tickDelta);
      this.textRenderer.draw("Advanced Menu - Controller Button Bindings", this.width / 2 - 135, 12, 16777215);
      this.textRenderer.draw("Select a row to cycle through vanilla keybinds.", this.width / 2 - 145, 30, 14540253);
      this.textRenderer.draw("D-pad / stick: navigate   Cross: change   Circle: back", this.width / 2 - 145, 42, 14540253);
      int local = focusedIndex - scrollOffset;
      if (local >= 0 && local < this.buttons.size() - 1) {
         ButtonWidget selected = (ButtonWidget)this.buttons.get(local);
         this.textRenderer.draw(">", selected.x - 10, selected.y + 6, 16776960);
      }
   }

   public boolean shouldPauseGame() { return false; }
}
