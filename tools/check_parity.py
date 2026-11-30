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
    map_path = ROOT / "sync/map-features.json"
    maps = json.loads(map_path.read_text(encoding="utf-8")) if map_path.exists() else None
    if maps:
        assert {p["number"] for p in maps["pull_requests"]} == {14, 15, 16}
        for request in maps["pull_requests"]:
            for relative, digest in request["files"].items():
                assert hashlib.sha256((ROOT / "upstream-features/maps" / f"pr-{request['number']}" / relative).read_bytes()).hexdigest() == digest, relative
        for name in maps["native_features"]:
            assert (ROOT / "app/src/main/java/org/chargajoe/chajajwo" / name).is_file(), name
    catalog = "Core/Resources/campus_buildings.json" if (app / "Core/Resources/campus_buildings.json").exists() else "Resources/campus_buildings.json"
    resources = [("Resources/meals.json", "meals.json"), (catalog, "campus_buildings.json"), ("Core/Resources/circular_route.json", "circular_route.json")]
    resources += [(f"Core/Resources/{name}.json", f"{name}.json") for name in ("building_photos", "campus_venues", "research_labs", "campus_amenity_details") if (app / f"Core/Resources/{name}.json").exists()]
    for original, target in resources:
        override = maps.get("resource_overrides", {}).get(target) if maps else None
        reference = ROOT / "upstream-features/maps" / f"pr-{override['pr']}" / override["path"] if override else app / original
        assert reference.read_bytes() == (assets / target).read_bytes(), target
    if (assets / "ios-media.json").exists():
        for name, entry in json.loads((assets / "ios-media.json").read_text(encoding="utf-8")).items():
            assert hashlib.sha256((assets / entry["path"]).read_bytes()).hexdigest() == entry["sha256"], name
            assert (assets / entry["path"]).read_bytes() == (ROOT / "upstream" / entry["source"]).read_bytes(), name
        treasures = json.loads((assets / "landmarks.json").read_text(encoding="utf-8"))
        assert len(treasures) == 9 and len({t["id"] for t in treasures}) == 9
        source = (app / "Core/Landmarks.swift").read_text(encoding="utf-8")
        assert all(all(t[k] in source for k in ("id", "name", "clue", "blurb", "art")) for t in treasures)
        assert contract["tabs"] == ["home", "dining"]
    required = set()
    for name in ("CommunityAPI.swift", "LostFoundAPI.swift"):
        required |= set(re.findall(r'"((?:community|lf|account|quest)_[a-z_]+)"', (app / name).read_text(encoding="utf-8")))
    feature_path = ROOT / "sync/account-feature.json"
    assert feature_path.exists() or not (ROOT / "app/src/main/java/org/chargajoe/chajajwo/AccountScreen.java").exists(), "Account feature source pin is missing"
    feature = json.loads(feature_path.read_text(encoding="utf-8")) if feature_path.exists() else None
    if feature:
        for relative, digest in feature["files"].items():
            assert hashlib.sha256((ROOT / "upstream-features/account" / relative).read_bytes()).hexdigest() == digest, relative
        assert (ROOT / "upstream-features/account/ios/Chajajwo/Resources/account-policies.json").read_bytes() == (assets / "account-policies.json").read_bytes()
        # Shared account deletion supersedes the previous community-only entry.
        for old, new in feature["replaced_rpcs"].items():
            required.discard(old)
            required.add(new)
        required.update(feature["required_rpcs"])
        for name in feature["native_features"]:
            assert (ROOT / "app/src/main/java/org/chargajoe/chajajwo" / name).is_file(), name
    analytics_path = ROOT / "sync/analytics-feature.json"
    if analytics_path.exists():
        analytics = json.loads(analytics_path.read_text(encoding="utf-8"))
        for old, new in analytics["replaced_rpcs"].items():
            required.discard(old); required.add(new)
        required.update(analytics["required_rpcs"])
        for name in analytics["native_features"]:
            assert (ROOT / "app/src/main/java/org/chargajoe/chajajwo" / name).is_file(), name
    native = "\n".join(p.read_text(encoding="utf-8") for p in (ROOT / "app/src/main/java").rglob("*.java"))
    missing = required - set(re.findall(r'"((?:community|lf|account|quest|analytics)_[a-z_]+)"', native))
    assert not missing, f"Missing iOS RPCs: {sorted(missing)}"
    assert "/rest/v1/found_items" not in native and "/rest/v1/lost_cases" not in native
    assert "npbigfqpfokecdgryusm" not in (ROOT / "gradle.properties").read_text(encoding="utf-8")
    for key, path in applied["features"].items():
        assert (ROOT / path).is_file(), key
    print(f"PASS: iOS {lock['commit'][:12]}, {len(lock['files'])} reference hashes, {len(required)} RPCs, shared Supabase and bundled resources")
    if feature: print("PASS: explicit account feature", feature["commit"][:12], "and", len(feature["required_rpcs"]), "account/quest RPCs")
    if maps: print("PASS: explicit map PRs", ", ".join(f"#{p['number']}@{p['commit'][:12]}" for p in maps["pull_requests"]), "and enriched building catalog")
    print("This verifies contracts and coverage, not pixel-identical rendering or authenticated server workflows.")


if __name__ == "__main__":
    main()
