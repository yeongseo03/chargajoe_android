#!/usr/bin/env python3
"""Check shared data/configuration and API coverage; UI review remains a separate check."""
import hashlib
import json
import plistlib
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def main():
    lock = json.loads((ROOT / "sync/upstream-lock.json").read_text(encoding="utf-8"))
    applied = json.loads((ROOT / "sync/applied.json").read_text(encoding="utf-8"))
    assert applied["ios_commit"] == lock["commit"], "Native port is pending; do not advance the applied revision after copying files only"
    for relative, digest in lock["files"].items():
        assert hashlib.sha256((ROOT / "upstream" / relative).read_bytes()).hexdigest() == digest, relative
    app = ROOT / "upstream/ios/Chajajwo"
    assets = ROOT / "app/src/main/assets"
    contract = json.loads((assets / "ios-contract.json").read_text(encoding="utf-8"))
    info = plistlib.loads((app / "Info.plist").read_bytes())
    assert contract["source_commit"] == lock["commit"]
    assert contract["supabase_url"] == info["COMMUNITY_SUPABASE_URL"]
    assert contract["supabase_publishable_key"] == info["COMMUNITY_SUPABASE_PUBLISHABLE_KEY"]
    defaults = dict(line.split("=", 1) for line in (ROOT / "ios-defaults.properties").read_text(encoding="utf-8").splitlines() if "=" in line and not line.startswith("#"))
    assert defaults["SUPABASE_URL"] == contract["supabase_url"]
    assert defaults["SUPABASE_PUBLISHABLE_KEY"] == contract["supabase_publishable_key"]
    assert defaults["MEALS_ENDPOINT"] == contract["meals_endpoint"]
    assert "KAKAO_NATIVE_KEY" not in defaults, "Android Kakao configuration must remain separate from iOS synchronization"
    for original, target in [("Resources/meals.json", "meals.json"), ("Resources/campus_buildings.json", "campus_buildings.json"), ("Core/Resources/circular_route.json", "circular_route.json")]:
        assert (app / original).read_bytes() == (assets / target).read_bytes(), target
    required = set()
    for name in ("CommunityAPI.swift", "LostFoundAPI.swift"):
        required |= set(re.findall(r'"((?:community|lf)_[a-z_]+)"', (app / name).read_text(encoding="utf-8")))
    native = "\n".join(p.read_text(encoding="utf-8") for p in (ROOT / "app/src/main/java").rglob("*.java"))
    missing = required - set(re.findall(r'"((?:community|lf)_[a-z_]+)"', native))
    assert not missing, f"Missing iOS RPCs: {sorted(missing)}"
    assert "/rest/v1/found_items" not in native and "/rest/v1/lost_cases" not in native
    assert "npbigfqpfokecdgryusm" not in (ROOT / "gradle.properties").read_text(encoding="utf-8")
    for key, path in applied["features"].items():
        assert (ROOT / path).is_file(), key
    print(f"PASS: iOS {lock['commit'][:12]}, {len(lock['files'])} reference hashes, {len(required)} RPCs, shared Supabase and bundled resources")
    print("This verifies contracts and coverage, not pixel-identical rendering or authenticated server workflows.")


if __name__ == "__main__":
    main()
