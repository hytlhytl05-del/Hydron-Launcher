# Hydron engine integration — development build

This is a source-based integration of Amethyst Android (PojavLauncher-derived), not the earlier Hydron preview and not a clean-room engine. No separate launcher application is required by the integration. The upstream source is licensed LGPL-3.0 and retains its third-party notices. No Minecraft binaries are included. A licensed copy of Minecraft is required; this patch does not change any authentication/entitlement checks.

Pinned upstream source: https://github.com/AngelAuraMC/Amethyst-Android/tree/9423d6054115767b56de7ed0b83ed18fc1eba3c2
Upstream successful build: https://github.com/AngelAuraMC/Amethyst-Android/actions/runs/45313983844
Java 8 source/build: https://github.com/AngelAuraMC/angelauramc-openjdk-build/tree/f03a5a05d76394bc3e91317e9ff4b8c21e5cb802
Pinned runtime CI: https://github.com/AngelAuraMC/angelauramc-openjdk-build/actions/runs/41266229539

The build downloads the pinned source and recursive submodules, applies patch.py, and builds from source. Reproduction: use the pinned checkout, download the JRE artifact described in the workflow, install the required Android SDK/NDK, run patch.py, then use the same Gradle task as the workflow. All modifications are in this repository; the artifact also includes the diff, source pointers, license, and submodule revisions.

Application ID: com.hydron.launcher.engine.debug (separate from the original prototype). The game engine, launcher, controls editor and runtime manager are from upstream; changes include app identity, landscape entry activities, separate fallback game folder, square button styling and removal of Microsoft authentication debug log lines. The exact earlier Hydron UI and Ely.by account integration are not yet ported. Debug signing is for testing only; a stable release signing key will be required for upgrade compatibility. Upstream advertises versions through 26.3-snapshot-1; final 26.3, Java 25 runtime availability, login, and actual on-device play are not verified. This is not a finished release. Do not distribute a final product until all applicable third-party source and licensing obligations are reviewed and satisfied.

## Hydron 1.0.1
Application versionName 1.0.1, versionCode 101. Compile SDK 36.1, target SDK 34; custom cyan H Android vector icon. CI checks the compiled APK identity and version. This remains an unverified engine build. Future application version increments require matching versionCode increments; debug signing across CI runners is not guaranteed to permit in-place updates.

Build fix: match androidnsbypass's required compile API 36.1. Keep app version and minimum/target API unchanged.
