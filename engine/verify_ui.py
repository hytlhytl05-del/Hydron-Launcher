#!/usr/bin/env python3
"""Verify both default and landscape resources inside the actual compiled APK."""
from pathlib import Path
import sys, subprocess, zipfile
apk, aapt = sys.argv[1:3]
expected = {"activity_pojav_launcher.xml": "HYDRON", "fragment_launcher.xml": "Resource Packs"}
with zipfile.ZipFile(apk) as z:
    names=z.namelist()
for filename, marker in expected.items():
    variants=[n for n in names if n.startswith("res/layout") and n.endswith("/"+filename)]
    if not variants:
        raise RuntimeError("No compiled layouts for "+filename)
    if not any("/layout-land" in n for n in variants):
        raise RuntimeError("Landscape layout absent: "+filename)
    for variant in variants:
        data=subprocess.check_output([aapt,"dump","xmltree",apk,variant], text=True)
        if marker not in data:
            raise RuntimeError("Old UI detected in "+variant)
        print("Verified compiled Hydron UI:",variant)
