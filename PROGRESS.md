# Status
- Control layout editor: add/delete/move/resize/opacity, GLFW keyboard map, local persistence.
- ZIP resource pack import/list/delete; not active in a game.
- Official version metadata reader; verified file transfer and joystick/camera routing helpers.
- Remaining: Android-compatible JVM, native GLFW/LWJGL, renderer/audio/surface bridge, authorized authentication and game provisioning, connect live input, shaders, real FPS, on-device testing.
- APK preview is not a playable Minecraft launcher. No simulated FPS or game screen.

## 0.4
Landscape activity, fullscreen launcher, local named profile, direct Ely.by HTTPS authentication with optional 2FA. Password is not persisted; session stays in memory. Not tested with a real Ely.by account. No game entitlement validation, Java runtime, rendering or game session integration yet. Offline profile is only local configuration, not authorization. No game launch button is enabled.

## 0.5
Added real multi-touch input test surface (not Minecraft), configurable joystick, keyboard and mouse event routing, sword icon mapped to left mouse, plus use button mapped to right mouse, fixed central crosshair. New control layout uses separate preferences; old layout remains stored but is not migrated. Android game runtime/rendering/entitlement remain unimplemented.
