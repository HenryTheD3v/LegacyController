package dev.henry.legacycontroller;

import net.fabricmc.api.ClientModInitializer;

public final class LegacyController implements ClientModInitializer {
   public void onInitializeClient() {
      ControllerConfig.load();
      ControllerManager.initialize();
      System.out.println("[Legacy Controller] Ready. Press F8 in-game for controller settings.");
   }
}
