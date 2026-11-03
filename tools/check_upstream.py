#!/usr/bin/env python3
"""Read-only cloud drift detection; native porting runs in the Codex scheduled task."""
import json
import os
import subprocess
from pathlib import Path

root = Path(__file__).resolve().parents[1]
applied = json.loads((root / "sync/applied.json").read_text(encoding="utf-8"))["ios_commit"]
latest = subprocess.check_output(["git", "ls-remote", "https://github.com/myunlee133-beep/charg_a_joe_app.git", "refs/heads/main"], text=True).split()[0]
message = f"iOS main: {latest}\nAndroid applied: {applied}\n"
if latest == applied:
    message += "Android's applied revision is current.\n"
else:
    message += "Native Android synchronization is pending. The local Codex hourly task must port and test the source diff before advancing applied.json.\n"
print(message)
summary = os.environ.get("GITHUB_STEP_SUMMARY")
if summary:
    with open(summary, "a", encoding="utf-8") as stream:
        stream.write(message)
