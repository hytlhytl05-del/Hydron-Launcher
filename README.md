# Hydron Launcher — 0.6 engine development preview

Independent Android project; no external launcher or Minecraft binaries included. Not playable. This source preview implements a control editor, official release metadata lookup and resource-pack file management. Touch routing and verified file storage are foundations, not connected to a running game.

Run pure Java tests with `bash tests/run.sh`. Android SDK 35, Gradle 8.9 and JDK 17 are required for the Android build. No real game launch or FPS tests have been performed.

Landscape mode and Ely.by authentication added. The Ely.by endpoint is documented at https://docs.ely.by/en/minecraft-auth.html; the service recommends OAuth2 for production (requires app setup). This preview uses the direct documented endpoint and does not retain passwords or tokens on disk. Game launch remains disabled.

0.5 includes an interactive input-test surface (not the game), WASD joystick, mouse buttons, and fixed crosshair. The game remains unavailable. No external launcher is started.

0.6 adds a separate-process, native JNI invocation probe for a pinned OpenJDK 25 Android runtime and a live GLES3 rendering/FPS diagnostic. Runtime is downloaded on demand from https://github.com/Project-crafting/openjdk-android-hostcraft/releases/tag/openjdk-2026.11.01-0456 and verified against release SHA-256; no third-party binaries are checked into this repository. Upstream corresponding source and licenses are maintained by the runtime project (https://github.com/Project-crafting/openjdk-android-hostcraft). Java 25 probe is headless; no Minecraft is started. Actual game requires SDL3/LWJGL Android bridge (26.3), graphics translation, audio, entitlement and client assets. Do not claim compatibility before device tests.

## Independent Microsoft authentication and client preparation
The preview now implements Microsoft device authorization, Xbox Live and XSTS, Minecraft token exchange, Java entitlement and profile verification, with tokens held in memory only. Configure Hydron's own public client application ID (personal Microsoft accounts, public client flows enabled) and obtain Minecraft Services approval before using this flow. No borrowed launcher ID, no password entry in Hydron, no entitlement or family restriction bypass. See https://learn.microsoft.com/en-us/entra/identity-platform/v2-oauth2-device-code and https://aka.ms/mce-reviewappid. End-to-end sign-in remains untested; approval and an entitled account are required. The optional client preparation downloads the selected official release's client JAR with SHA-1 and size verification; not the full game (assets, libraries, native bridge, graphics and game launch are still missing). The play button remains disabled rather than simulating gameplay.
