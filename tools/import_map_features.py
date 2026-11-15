#!/usr/bin/env python3
"""Pin the three explicitly requested, unmerged iOS map PRs without advancing main."""
import argparse
import hashlib
import json
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCES = {
    14: ("9351fb50a4ba77fd2fa27eb8e5ce4d7be3371368", [
        "ios/Chajajwo/BuildingDirectionsView.swift", "ios/Chajajwo/CampusBuildings.swift",
        "ios/Chajajwo/Core/DirectionsURL.swift", "ios/Chajajwo/DirectionsView.swift",
        "ios/Chajajwo/HomeView.swift", "ios/Chajajwo/Models.swift", "ios/Chajajwo/QuestViews.swift",
        "ios/Chajajwo/SheetView.swift", "ios/Tests/CampusCoreTests/DirectionsURLTests.swift"]),
    15: ("47346a61d85fa4dbbe8d8851de37d4252ce81490", [
        "ios/Chajajwo/CampusBuildings.swift", "ios/Chajajwo/Components.swift",
        "ios/Chajajwo/Core/MapMarkerLayout.swift", "ios/Chajajwo/HomeView.swift",
        "ios/Chajajwo/KakaoMapView.swift", "ios/Tests/BuildingMapUITests/BuildingMapUITests.swift",
        "ios/Tests/CampusCoreTests/MapMarkerLayoutTests.swift"]),
    16: ("72cdd708dad1109faa8c2c58c26d237dc90775cf", [
        "ios/Chajajwo/CampusBuildings.swift", "ios/Chajajwo/HomeView.swift",
        "ios/Chajajwo/KakaoMapView.swift", "ios/Chajajwo/Resources/campus_buildings.json",
        "docs/building-details.md", "ios/Tests/BuildingCatalogChecks/main.swift"]),
}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--sources-root", type=Path, default=ROOT / ".local")
    args = parser.parse_args()
    requests = []
    for number, (commit, files) in SOURCES.items():
        source = (args.sources_root / f"ios-pr-{number}").resolve()
        actual = subprocess.check_output(["git", "-C", str(source), "rev-parse", "HEAD"], text=True).strip()
        assert actual == commit, f"PR #{number} source revision changed; review it before importing"
        hashes = {}
        for relative in files:
            data = (source / relative).read_bytes().replace(b"\r\n", b"\n")
            target = ROOT / "upstream-features/maps" / f"pr-{number}" / relative
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(data)
            hashes[relative] = hashlib.sha256(data).hexdigest()
        requests.append({"number": number, "commit": commit,
                         "url": f"https://github.com/myunlee133-beep/charg_a_joe_app/pull/{number}", "files": hashes})
    catalog = "ios/Chajajwo/Resources/campus_buildings.json"
    data = (ROOT / "upstream-features/maps/pr-16" / catalog).read_bytes()
    old = json.loads((ROOT / "upstream" / catalog).read_bytes())
    new = json.loads(data)
    identity = lambda rows: {b["id"]: (b["latitude"], b["longitude"]) for b in rows}
    assert identity(old) == identity(new), "The enrichment must preserve existing IDs and coordinates"
    (ROOT / "app/src/main/assets/campus_buildings.json").write_bytes(data)
    manifest = {
        "repository": "myunlee133-beep/charg_a_joe_app", "purpose": "Explicit native Android port of iOS PRs #14–#16; not a main baseline advance",
        "pull_requests": requests,
        "resource_overrides": {"campus_buildings.json": {"pr": 16, "path": catalog}},
        "native_features": ["BuildingCatalog.java", "BuildingHitTest.java", "BuildingDetails.java",
                            "DirectionsURL.java", "DirectionsActivity.java", "DirectionsPlannerActivity.java", "HomeMap.java"],
        "resolution": ["PR 15 bounded map/POI selection and filter preservation", "PR 16 offline building/facility information and search", "PR 14 in-app directions and building-to-building planner", "Preserve Android shuttle stability and stops-only map"],
        "verification": "sync/VERIFICATION.md",
        "implemented_on": "2026-11-15",
    }
    (ROOT / "sync/map-features.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Pinned PRs 14–16: {len(new)} buildings, {sum(len(b['details']['facilities']) for b in new)} facilities")


if __name__ == "__main__":
    main()
