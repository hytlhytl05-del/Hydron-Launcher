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

## 0.6 engine work
- Download/install pinned OpenJDK 25 for arm64 and x86_64 with SHA-256, archive validation and native JNI_CreateJavaVM probe in separate process.
- Android OpenGL ES 3 live rendering and measured test FPS, not game FPS.
- Added NDK/CMake CI. JVM probe not yet validated on devices; it may fail with Android linker or HotSpot constraints. SDL3/LWJGL game integration, native client graphics, sound, licensing and launch remain outstanding. No playable APK.
