#!/usr/bin/env python3
"""Reject class files that are not in the CLDC-era Java 1.1 class format."""
import pathlib
import sys

root = pathlib.Path(sys.argv[1])
classes = list(root.rglob("*.class"))
if not classes:
    raise SystemExit("No .class files were produced")
bad = []
for path in classes:
    data = path.read_bytes()
    if len(data) < 8 or data[:4] != b"\xca\xfe\xba\xbe":
        bad.append((path, "invalid class header"))
        continue
    minor = int.from_bytes(data[4:6], "big")
    major = int.from_bytes(data[6:8], "big")
    if (major, minor) != (45, 3):
        bad.append((path, f"class version {major}.{minor}, expected 45.3"))
if bad:
    for path, reason in bad:
        print(f"ERROR: {path}: {reason}", file=sys.stderr)
    raise SystemExit(1)
print(f"Verified {len(classes)} class files use class-file version 45.3")
