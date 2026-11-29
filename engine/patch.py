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
    ('compileSdk = 37', 'compileSdk { version = release(36) { minorApiLevel = 1 } }'),
    ('versionCode 10000000', 'versionCode 101'),
    ('versionName getVersionName()', 'versionName "1.0.1"'),
    ('applicationId "org.angelauramc.amethyst"', 'applicationId "com.hydron.launcher.engine"'),
    ("org.angelauramc.amethyst.scoped.", "com.hydron.launcher.engine.scoped."),
    ("'org.angelauramc.amethyst.debug'", "'com.hydron.launcher.engine.debug'"),
    ("'org.angelauramc.amethyst'", "'com.hydron.launcher.engine'"),
    ('"Amethyst (Debug)"', '"Hydron Launcher"'),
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
 <path android:fillColor="#12364B" android:pathData="M12,12H96V96H12Z"/>
 <path android:fillColor="#0DB6CB" android:pathData="M23,23L39,14L49,23V44H62V23L78,14L87,23V84L71,94L62,84V62H49V84L33,94L23,84Z"/>
 <path android:fillColor="#93FFF5" android:pathData="M23,23L39,14L49,23L33,34ZM62,23L78,14L87,23L71,34ZM33,44H49L62,44L71,52L55,61L33,52Z"/>
 <path android:fillColor="#067E9F" android:pathData="M33,34L49,23V44H33ZM71,34L87,23V84L71,94ZM33,62L49,62V84L33,94Z"/>
 <path android:fillColor="#28E5E6" android:pathData="M23,23L33,34V52L55,61L71,52V34L62,23V44H49V23L33,34V44L23,50ZM23,84L33,94V62L23,55Z"/>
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

# Replace the actual launcher layouts, keeping its original resource IDs and launch handlers.
from shutil import copyfile
assets_dir = Path(__file__).resolve().parent / "ui"
for name in ("activity_pojav_launcher.xml", "fragment_launcher.xml"):
    res = app / "src/main/res"
    # Replace every resource-qualified variant; landscape uses layout-land.
    destinations = [res / "layout" / name]
    destinations.extend(d / name for d in res.glob("layout-*") if (d / name).is_file())
    for destination in destinations:
        copyfile(assets_dir / name, destination)
        if destination.read_bytes() != (assets_dir / name).read_bytes():
            raise RuntimeError("UI replacement failed: " + str(destination))
    print("Hydron UI installed:", ", ".join(str(d.relative_to(res)) for d in destinations))
for name in ("hydron_landscape.xml", "hydron_panel.xml", "hydron_button.xml", "hydron_play.xml"):
    copyfile(assets_dir / name, app / "src/main/res/drawable" / name)
menu = java / "fragments/MainMenuFragment.java"
edit(menu, [
    ('public MainMenuFragment(){', '''private String hydronFolder = "resourcepacks";
    private final androidx.activity.result.ActivityResultLauncher<String[]> hydronImport =
        registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.OpenDocument(), uri -> {
            if (uri == null || !isAdded() || !hasOnlineProfile()) return;
            final android.content.Context context = requireContext().getApplicationContext();
            final java.io.File destination = new java.io.File(getCurrentProfileDirectory(), hydronFolder);
            final boolean pack = hydronFolder.equals("resourcepacks");
            net.kdt.pojavlaunch.PojavApplication.sExecutorService.execute(() -> {
                String result;
                try {
                    net.kdt.pojavlaunch.HydronPackImport.install(context, uri, destination, pack);
                    result = "Imported to " + destination.getName();
                } catch (Exception e) { result = "Import failed: " + e.getMessage(); }
                final String message = result;
                Tools.runOnUiThread(() -> Toast.makeText(context, message, Toast.LENGTH_LONG).show());
            });
        });
    private void hydronImportFolder(String folder) {
        if (!hasOnlineProfile() || Tools.isDemoProfile(requireContext())) {
            hasNoOnlineProfileDialog(requireActivity()); return;
        }
        hydronFolder = folder;
        new AlertDialog.Builder(requireContext()).setTitle(folder)
            .setItems(new String[]{"Import ZIP", "Open folder"}, (dialog, which) -> {
                if (which == 0) hydronImport.launch(new String[]{"application/zip", "application/octet-stream", "*/*"});
                else {
                    java.io.File dir = new java.io.File(getCurrentProfileDirectory(), folder);
                    if (dir.isDirectory() || dir.mkdirs()) openPath(requireContext(), dir, false);
                    else Toast.makeText(requireContext(), "Cannot create folder", Toast.LENGTH_LONG).show();
                }
            }).setNegativeButton(android.R.string.cancel, null).show();
    }

    public MainMenuFragment(){'''),
    ('mNewsButton.setOnClickListener', '''view.findViewById(R.id.hydron_packs).setOnClickListener(v -> hydronImportFolder("resourcepacks"));
        view.findViewById(R.id.hydron_shaders).setOnClickListener(v -> hydronImportFolder("shaderpacks"));
        view.findViewById(R.id.hydron_performance).setOnClickListener(v -> requireActivity().findViewById(R.id.setting_button).performClick());
        mNewsButton.setOnClickListener'''),
])
copyfile(assets_dir / "HydronPackImport.java", java / "HydronPackImport.java")
# Reuse the engine's actual mouse events, not keyboard placeholders.
layout = json.loads(controls.read_text(encoding="utf-8"))
for button in layout["mControlDataList"]:
    code = button.get("keycodes", [0])[0]
    if code == -3: button["name"] = "⚔"
    elif code == -4: button["name"] = "+"
    elif button.get("name") == "Sprint": button["name"] = ">>"
    elif button.get("name") == "Jump": button["name"] = "↑"
    elif button.get("name") == "Crouch": button["name"] = "↓"
for stick in layout.get("mJoystickDataList", []):
    stick["cornerRadius"] = 0
    stick["bgColor"] = 0x99616F65 - (1 << 32)
    stick["strokeColor"] = -2039584
    stick["strokeWidth"] = 2
controls.write_text(json.dumps(layout, ensure_ascii=False), encoding="utf-8")
