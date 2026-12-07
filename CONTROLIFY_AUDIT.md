# Controlify Feature-by-Feature Audit

Purpose: use the local Controlify source at `/home/henry/Workspace/Controlify` as a behavioral/algorithmic reference while adapting compatible ideas to Minecraft 1.6.4, Legacy Fabric, and LWJGL 2. Do not copy newer-Minecraft APIs blindly. Use Mixin `@Inject` (and accessors where needed); do not use `@Overwrite`.

## Audit rules
For every feature, record:
1. Controlify's implementation and the reason for its design.
2. Current LegacyController implementation.
3. 1.6.4/LWJGL2 compatibility constraints.
4. Port decision, tests, and in-game verification status.

## Feature inventory and status

### Phase A — input correctness (highest priority)
- [x] Input processing architecture reviewed: Controlify uses staged physical -> mapping -> deadzone/domain expansion -> logical gesture/action processing. LegacyController currently polls raw LWJGL axes/buttons directly in one tick method.
- [x] Radial deadzone math reviewed: magnitude is computed across both dimensions, output magnitude is remapped from [deadzone, 1] to [0, 1], and direction is preserved. Controlify also recomputes all axes in a stick group when any axis changes and emits zeroes for all affected outputs when the stick returns inside the deadzone.
- [x] Look curve math reviewed: linear, signed power curves (1.5, 2.0, 2.5), cubic blend, and S-curve. Controlify applies the curve to the 2D vector's magnitude, preserving circularity; current LegacyController applies a curve to X/Y independently. This is a meaningful behavioral difference to fix after mapping is verified.
- [x] Camera look reviewed: Controlify expresses stick input as a rate (degrees per second), scales by frame delta, supports independent horizontal/vertical sensitivity and inversion, and optional reduced sensitivity while aiming. LegacyController currently applies a fixed per-tick yaw/pitch increment with one sensitivity and no invert/aim scaling.
- [x] Movement mode reviewed: Controlify's keyboard-like mode thresholds forward and strafe impulses independently; analog mode preserves magnitude. It caps the combined movement vector at length 1 rather than normalizing it to length 1. LegacyController has thresholding and vector limiting in separate code paths, but its current movement and raw-axis sign conventions need validation.
- [ ] Fix controller axis identification/calibration. Do not infer LWJGL axis indexes from SDL logical axis IDs; those are different APIs. Use F8 diagnostics or a calibration flow that observes one control at a time.
- [ ] Fix button identification/mapping. Controlify's SDL database contains device/OS-specific mappings; LegacyController currently guesses button indexes from controller names and can mis-map Options/face buttons.
- [ ] Add tests for vector deadzones, curve circularity, axis sign conventions, and vector limiting where practical.
- [ ] Verify on the user's physical controller in-game.

### Phase B — controller lifecycle and input architecture
- [ ] Controller discovery, stable device identity, multiple controllers, hot-plug/disconnect recovery, and selected controller.
- [ ] Physical input mapping (raw button/axis -> logical gamepad input) and user remapping/calibration.
- [ ] Button state transitions, held/released/tap/long-press, repeat timing, and GUI press cancellation when leaving screens.
- [ ] Input mode switching and preserving keyboard input while controller input is active.
- [ ] Configuration persistence, defaults, per-controller profiles, and settings migration.

### Phase C — gameplay features
- [ ] Movement and keyboard-like mode; diagonal vector cap; variable speed; sprint/sneak/jump behavior.
- [ ] Camera stick look, sensitivity, independent invert options, input curves, aiming multiplier, frame-time handling.
- [ ] Attack/use/item hold behavior, inventory, hotbar selection, drop, pause, perspective, and other bindings.
- [ ] Vehicle/boat movement, flight, swimming, and context-sensitive controls.
- [ ] Optional flick-stick look (only if compatible and wanted).

### Phase D — GUI and usability
- [ ] Controller navigation across all supported screens (not only the custom settings screen), correct left/right/up/down semantics, focus/repeat behavior.
- [ ] Virtual mouse movement, click/hold, scroll, snapping, and screen-bound clamping.
- [ ] Inventory/container/creative screen-specific behavior and recipe/book UI interactions.
- [ ] Controller settings UI, input capture/remapping, prompts/button glyphs, controller identification UI.
- [ ] Chat/typing/keyboard overlay (assess feasibility for 1.6.4).

### Phase E — optional hardware / advanced features
- [ ] Rumble/haptics and event sources (damage, block break, item use, fishing, etc.).
- [ ] Gyroscope/motion input and calibration.
- [ ] Touchpad/capacitive sensors, adaptive triggers, controller LEDs, battery reporting.
- [ ] Steam Deck-specific integration, platform-specific warnings, and third-party compatibility.
- [ ] Sound/feedback/accessibility extras and contextual button guides.

## First-pass findings from source review
- Controlify files inspected: `StickLook.java`, `LookPipeline.java`, `InputCurve.java`, `InputCurves.java`, `ControllerUtils.applyEasingToLength`, `DeadzoneStage.java`, `DeadzoneGroup.java`, `PhysicalToLogicalStage.java`, `MappingStage.java`, `ControllerMapping.java`, `GamepadInputs.java`, `ControllerPlayerMovement.java`, `SDLToPhysicalStage.java`, `CursorMovementBehaviour.java`, and `ControllerMappingManager.java`.
- Controlify has SDL2/SDL3 game-controller databases and controller-identification data. They cannot be used as direct LWJGL2 raw-axis indexes; the mapping formats describe SDL's logical controls.
- The current LegacyController PS4 axis choice `{0,1,3,4}` is only a hypothesis. The user's reported left-stick movement affecting camera look strongly suggests the raw-axis selection/sign conventions must be measured before more mapping guesses.
- Controlify's radial deadzone grouping and vector-based look easing are the best first math changes after raw input mapping is reliable.
- No implementation changes are made by this audit document itself.


### Additional review — controller lifecycle and mappings
- [x] Controller lifecycle reviewed: Controlify separates backend discovery/polling from the controller manager and coordinator. It supports multiple devices, stable unique IDs, selection, hot-plug events, active controller switching, per-device settings, and cleanup.
- [x] Hardware identification reviewed: Controlify identifies known devices by USB vendor/product IDs (HID) and uses SDL's game-controller database for logical mappings. LegacyController's LWJGL2 API does not expose the same stable HID/GUID mapping path, so its current name heuristic is a fallback, not equivalent identification.
- [x] Mapping architecture reviewed: Controlify maps physical inputs to named logical inputs, then action bindings. Its mapping files validate unique source inputs and non-overlapping deadzone groups. This is a useful design to adapt, even if a smaller static Java config is used initially.
- [ ] Add a raw input diagnostic/capture screen that displays axis names, raw values, button indexes/names, and which physical input changes when a control is moved. This should come before further PS4 mapping guesses.
- [ ] Add per-controller mapping profile and explicit axis/button assignments; do not let auto-mapping overwrite user choices after every detection.

### Additional review — gameplay movement and camera
- [x] Controlify movement reviewed in ControllerPlayerMovement.java: it computes signed forward/strafe impulses from logical actions, optionally thresholds each component for keyboard-like movement, limits vector length to 1 without forcing a submaximal vector to full speed, and keeps jump/sneak/sprint semantics separate.
- [x] Controlify look reviewed in StickLook.java: look direction is assembled from logical directional actions, optional horizontal/vertical inversion is applied, the curve is applied to vector magnitude for circular response, sensitivity is independent per axis, and output is a rate applied by the look pipeline using frame time.
- [ ] Adapt the look pipeline's rate/frame-time idea to the 1.6.4 tick/render hooks using supported @Inject points, without assuming modern Minecraft or LocalPlayer class names.
- [ ] Review legacy keybinding integration for stuck-key states and preserving simultaneous physical keyboard input.


### Additional review — interface and optional features inventory
- [x] Screen-operation architecture inventoried: Controlify uses reusable screen/element behavior chains and dedicated behaviors for widgets, focus, tabs, containers, chat, world selection, pause/title screens, recipes, signs, and virtual mouse. LegacyController currently only handles navigation inside its own settings screen.
- [x] Virtual mouse architecture inventoried: separate behaviors cover cursor movement, click/hold, scroll, mode toggling, rendering, and snap-point navigation. Cursor movement uses radial/vector easing rather than independent axis curves.
- [x] Advanced feature areas inventoried: action system, radial menus, contextual button guides, on-screen keyboard, rumble/feedback events, gyro calibration/look, controller lights, touchpad/capacitive input, battery state, DualSense adaptive triggers, Steam Deck integration, and compatibility behaviors.
- [ ] Read each screen behavior and advanced hardware component in detail before deciding whether/how to port it. Many are version-specific and may be infeasible with LWJGL 2 alone.
- [ ] Add a feature-by-feature disposition table after detailed review: port now, adapt later, optional, or unsupported by current APIs.


## SDL backend implementation update
- [x] Replaced LWJGL2 raw controller polling with an SDL3 Gamepad backend using JNA (Java 8 compatible).
- [x] SDL3 now supplies standardized logical axes/buttons via its gamepad mapping database; the PS4 device was detected as "PS4 Controller" in a native smoke test.
- [x] Movement/look axes are read from SDL logical Left X/Y and Right X/Y, so trigger axes no longer get mistaken for right-stick axes.
- [x] Button defaults now use SDL logical button IDs: A/Cross jump, X/Square attack, B/Circle use, right shoulder/R1 sneak, Start/Options inventory.
- [x] Bundled JNA 5.17.0 as a nested mod dependency. The mod still requires the SDL3 runtime library to be installed on the operating system; the current Arch Linux machine has it installed.
- [x] Clean build and JAR integrity check passed; installed JAR hash matched the built JAR.
- [ ] Test in Minecraft with the physical controller: movement, camera, Options/inventory, and GUI navigation.
- [ ] Decide packaging strategy for Windows/macOS SDL3 native libraries before claiming a portable cross-platform release.
- [ ] The backend now uses SDL3, matching Controlify’s current input backend more closely while keeping the Java-side binding Java 8 compatible. SDL3-specific capabilities still need to be audited individually.

### Implementation update — camera, sprint/crouch, triggers, virtual mouse
- [x] Camera look now curves the 2D stick vector by magnitude (preserving direction/circularity) and smooths the target look vector per tick. Added a configurable smoothing value to the F8 settings screen.
- [x] L3/left-stick click is the held sprint modifier; it calls the 1.6.4 player sprint state because this version's GameOptions has no sprintKey binding.
- [x] R3/right-stick click toggles crouch on press edges; the selected crouch state remains active until R3 is pressed again.
- [x] SDL trigger axes are now normalized as 0..1 and exposed as virtual bindable inputs L2/R2. They can be selected by the settings screen's button-capture workflow.
- [x] Added a virtual mouse for non-controller GUI screens: right stick moves a clamped cursor, R2 primary-clicks, L2 secondary-clicks, and a Screen render injection draws the cursor. Mouse events are dispatched through the screen's 1.6.4 mouse handlers.
- [x] Updated automatic SDL logical mapping defaults to L3 sprint and R3 crouch-toggle, avoiding the prior R1-as-sneak default.
- [x] Build passed and the installed BTW JAR matches the built JAR (SHA-256 `7dc08c4254b50ec20f53f4aa99c9376a48d831294eb8ad709451d85892cfb810`). JAR integrity check passed.
- [ ] In-game verification still needed for camera feel, sprint/crouch state synchronization, trigger capture, and virtual mouse behavior across different screens. Scroll support and specialized container-screen behavior are not implemented yet.

### Follow-up — virtual mouse click, hotbar slot action, combat press queue
- [x] Virtual mouse primary click now uses the configured A/Cross jump button; L2 remains secondary click.
- [x] Added a configurable `Change inv slot` mapping in the controller settings. Its default is D-pad Right and each press advances the selected hotbar slot with wraparound.
- [x] Fixed controller combat input: Minecraft 1.6.4 consumes discrete attack/use actions from `KeyBinding.timesPressed` (the press queue), not only the held `pressed` flag. Controller attack/use press edges now enqueue the same key press event, while held attack remains available for continuous block breaking.
- [x] Gradle build passed and installed JAR copied into the BTW instance.
- [ ] In-game test needed for entity attacks, block breaking, item use, A virtual mouse clicks, and hotbar cycling.

### Follow-up — previous hotbar slot
- [x] Added a separate `Previous slot` bind in the controller settings, defaulting to D-pad Left.
- [x] Pressing it moves the selected hotbar slot backwards with wraparound (slot 1 -> slot 9).
- [x] Both next and previous slot bindings are configurable independently.
- [x] Build succeeded; copied updated JAR to the BTW instance.

### Follow-up — Bedrock-style default controller layout
- [x] Replaced the invented D-pad hotbar controls with Controlify's Bedrock-familiar shoulder defaults: RB/R1 next slot and LB/L1 previous slot.
- [x] Defaulted attack to RT/R2 (SDL trigger 16), use/place to LT/L2 (SDL trigger 15), inventory to Y/Triangle (SDL button 3), jump to A/Cross, and sprint to L3.
- [x] Kept the previously requested R3 crouch toggle, while using the Bedrock-style button location for crouch.
- [x] Updated existing local properties so the installed instance immediately uses the new defaults instead of retaining older custom mappings. All relevant actions remain rebindable.
- [x] Gradle build succeeded and the updated JAR was copied to the BTW instance.
- [ ] In-game verification is still needed for actual Minecraft behavior.
