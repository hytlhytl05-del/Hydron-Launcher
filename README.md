# Hydron Launcher — 0.5 development preview

Independent Android project; no external launcher or Minecraft binaries included. Not playable. This source preview implements a control editor, official release metadata lookup and resource-pack file management. Touch routing and verified file storage are foundations, not connected to a running game.

Run pure Java tests with `bash tests/run.sh`. Android SDK 35, Gradle 8.9 and JDK 17 are required for the Android build. No real game launch or FPS tests have been performed.

Landscape mode and Ely.by authentication added. The Ely.by endpoint is documented at https://docs.ely.by/en/minecraft-auth.html; the service recommends OAuth2 for production (requires app setup). This preview uses the direct documented endpoint and does not retain passwords or tokens on disk. Game launch remains disabled.

0.5 includes an interactive input-test surface (not the game), WASD joystick, mouse buttons, and fixed crosshair. The game remains unavailable. No external launcher is started.
