#!/usr/bin/env python3
"""Hydron integration patch for the exact upstream revision documented in engine/README.md."""
from pathlib import Path
import re
import sys

root = Path(sys.argv[1])
app = root / "app_pojavlauncher"
def edit(path, changes):
    text = path.read_text(encoding="utf-8")
    for old, new in changes:
        if old not in text:
            raise RuntimeError(f"Expected upstream value missing in {path}: {old}")
        text = text.replace(old, new)
    path.write_text(text, encoding="utf-8")

edit(app / "build.gradle", [
    ('applicationId "org.angelauramc.amethyst"', 'applicationId "com.hydron.launcher.engine"'),
    ("org.angelauramc.amethyst.scoped.", "com.hydron.launcher.engine.scoped."),
    ("'org.angelauramc.amethyst.debug'", "'com.hydron.launcher.engine.debug'"),
    ("'org.angelauramc.amethyst'", "'com.hydron.launcher.engine'"),
    ('"Amethyst (Debug)"', '"Hydron (Engine Test)"'),
    ('"Amethyst"', '"Hydron Launcher"'),
    ("signingConfig signingConfigs.customDebug", "signingConfig signingConfigs.debug"),
])
manifest = app / "src/main/AndroidManifest.xml"
edit(manifest, [
    ('android:name=".LauncherActivity"', 'android:name=".LauncherActivity" android:screenOrientation="sensorLandscape"'),
    ('android:name=".TestStorageActivity"', 'android:name=".TestStorageActivity" android:screenOrientation="sensorLandscape"'),
    ('android:allowBackup="true"', 'android:allowBackup="false"'),
    ('android:icon="@mipmap/ic_launcher"', 'android:icon="@drawable/hydron_icon"'),
    ('android:roundIcon="@mipmap/ic_launcher_round"', 'android:roundIcon="@drawable/hydron_icon"'),
])
drawable = app / "src/main/res/drawable/hydron_icon.xml"
drawable.parent.mkdir(parents=True, exist_ok=True)
drawable.write_text("""<vector xmlns:android="http://schemas.android.com/apk/res/android"
 android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
 <path android:fillColor="#101D2C" android:pathData="M0,0H108V108H0Z"/>
 <path android:fillColor="#29DBE5" android:pathData="M22,22H39V45H69V22H86V86H69V62H39V86H22Z"/>
</vector>
""", encoding="utf-8")
java = app / "src/main/java/net/kdt/pojavlaunch"
edit(java / "Tools.java", [
    ('APP_NAME = "Amethyst"', 'APP_NAME = "Hydron"'),
    ('/games/Amethyst', '/games/Hydron'),
    ('"games/Amethyst"', '"games/Hydron"'),
])
# Avoid logging credentials or tokens. Do not change the upstream authentication or entitlement logic.
auth = java / "authenticator/microsoft/MicrosoftBackgroundLogin.java"
s = auth.read_text(encoding="utf-8")
s, count = re.subn(r'(?m)^[ \t]*Log\.[a-z]+\([^\n]*\);\s*$', '', s)
if count < 10:
    raise RuntimeError("Expected authentication log statements were not found")
auth.write_text(s, encoding="utf-8")
# Keep upstream's native joystick and touch system. Customize its existing default
# button presentation without changing special event codes or screen expressions.
import json
controls = app / "src/main/assets/default.json"
layout = json.loads(controls.read_text(encoding="utf-8"))
buttons = layout["mControlDataList"]
for button in buttons:
    button["cornerRadius"] = 0
    button["bgColor"] = 0x99616F65 - (1 << 32)
    button["strokeColor"] = -2039584
    button["strokeWidth"] = 2
    name = button.get("name", "").lower()
    if name in ("attack", "left mouse", "lmb", "left click", "mouse left"):
        button["name"] = "⚔"
controls.write_text(json.dumps(layout, ensure_ascii=False), encoding="utf-8")
# Keep all upstream license/credit material and provide additional attribution.
credit = app / "src/main/assets/HYDRON_ENGINE_NOTICE.txt"
credit.write_text("Hydron engine integration is derived from Amethyst Android / PojavLauncher. "
 "Upstream revision 9423d6054115767b56de7ed0b83ed18fc1eba3c2. "
 "GNU LGPL v3, with third-party components under their respective licenses. "
 "Source: https://github.com/AngelAuraMC/Amethyst-Android\\n"
 "Integration patches: https://github.com/hytlhytl05-del/Hydron-Launcher/tree/main/engine\\n"
 "Unofficial Minecraft launcher; Minecraft is not included.\\n", encoding="utf-8")
