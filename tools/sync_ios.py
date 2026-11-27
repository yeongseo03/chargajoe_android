#!/usr/bin/env python3
"""Import the pinned iOS main contract. Never claim to translate arbitrary Swift UI."""
import argparse
import base64
import hashlib
import json
import plistlib
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def dump(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", required=True, type=Path)
    args = parser.parse_args()
    source = args.source.resolve()
    revision = subprocess.check_output(["git", "-C", str(source), "rev-parse", "HEAD"], text=True).strip()
    app = source / "ios/Chajajwo"
    config = plistlib.loads((app / "Info.plist").read_bytes())
    public_key = config["COMMUNITY_SUPABASE_PUBLISHABLE_KEY"]
    if not (public_key.startswith("sb_publishable_") or public_key.startswith("eyJ")):
        raise ValueError("iOS must use a public/publishable Supabase key")
    if public_key.startswith("eyJ"):
        payload = public_key.split(".")[1]
        role = json.loads(base64.urlsafe_b64decode(payload + "=" * (-len(payload) % 4))).get("role")
        if role != "anon":
            raise ValueError("Refusing to import a privileged Supabase JWT")
    assets = ROOT / "app/src/main/assets"
    catalog_path = "Core/Resources/campus_buildings.json" if (app / "Core/Resources/campus_buildings.json").exists() else "Resources/campus_buildings.json"
    resources = {"Resources/meals.json": "meals.json", catalog_path: "campus_buildings.json",
                 "Core/Resources/circular_route.json": "circular_route.json"}
    for name in ("building_photos", "campus_amenity_details", "campus_venues", "research_labs"):
        if (app / f"Core/Resources/{name}.json").exists():
            resources[f"Core/Resources/{name}.json"] = name + ".json"
    map_pin = ROOT / "sync/map-features.json"
    maps = json.loads(map_pin.read_text(encoding="utf-8")) if map_pin.exists() else {}
    for original, target in resources.items():
        data = (app / original).read_bytes().replace(b"\r\n", b"\n")
        override = maps.get("resource_overrides", {}).get(target)
        if override:
            pinned = (ROOT / "upstream-features/maps" / f"pr-{override['pr']}" / override["path"]).read_bytes()
            incoming, enriched = json.loads(data), json.loads(pinned)
            identity = lambda rows: {b["id"]: (b["latitude"], b["longitude"]) for b in rows}
            if identity(incoming) != identity(enriched) or (any("details" in b for b in incoming) and data != pinned):
                raise ValueError("Upstream building catalog changed; reconcile the explicit map overlay before synchronizing")
            data = pinned
        (assets / target).write_bytes(data)
    swift = (app / "Core/QuestModels.swift").read_text(encoding="utf-8")
    quests = []
    for row in swift.splitlines():
        if '.init(id: "q' not in row:
            continue
        values = dict(re.findall(r'(\w+): "([^"\n]*)"', row))
        for name in ("reward", "distance", "participants"):
            match = re.search(rf'{name}: (\d+)', row)
            values[name] = int(match.group(1)) if match else 0
        for name in ("category", "mode"):
            values[name] = re.search(rf'{name}: \.(\w+)', row).group(1)
        for name in ("latitude", "longitude"):
            values[name] = float(re.search(rf'{name}: ([\d.]+)', row).group(1))
        quests.append(values)
    if not quests:
        raise ValueError("Quest demo shape changed; update the importer before publishing")
    dump(assets / "quests.json", quests)
    # Verified-center fallback is extracted from the iOS source rather than separately maintained.
    centers = []
    center_swift = (app / "LostFoundAPI.swift").read_text(encoding="utf-8")
    for block in re.findall(r'\.init\(id: "snu.*?checkedOn: "[^"\n]+"\)', center_swift, re.S):
        row = dict(re.findall(r'(\w+): "([^"\n]*)"', block))
        row.update({k: float(v) for k, v in re.findall(r'(latitude|longitude): ([\d.]+)', block)})
        row = {re.sub(r'(?<!^)(?=[A-Z])', '_', k).lower(): v for k, v in row.items()}
        centers.append(row)
    if len(centers) < 2:
        raise ValueError("Verified center shape changed")
    dump(assets / "centers.json", centers)
    contract = {"source_repository": "myunlee133-beep/charg_a_joe_app", "source_branch": "main", "source_commit": revision,
                "supabase_url": config["COMMUNITY_SUPABASE_URL"], "supabase_publishable_key": public_key,
                "kakao_native_key": config["KAKAO_APP_KEY"],
                "tabs": ["home", "dining"],
                "quest_persistence": "session_only",
                "meals_endpoint": re.search(r'static let endpoint = URL\(string: "([^"\n]+)"', (app / "DiningData.swift").read_text(encoding="utf-8")).group(1)}
    dump(assets / "ios-contract.json", contract)
    # Build defaults come from the same generated contract. Do not allow old-server overrides.
    props = ROOT / "ios-defaults.properties"
    props.write_text("# Generated by tools/sync_ios.py; public mobile configuration only.\n" +
                     "\n".join(f"{k}={v}" for k, v in {
                         "SUPABASE_URL": contract["supabase_url"], "SUPABASE_PUBLISHABLE_KEY": public_key,
                         "MEALS_ENDPOINT": contract["meals_endpoint"]}.items()) + "\n", encoding="utf-8")
    icon_sources = {"Assets.xcassets/RestaurantPin.imageset/RestaurantPin@3x.png": "pin_food.png", "Assets.xcassets/ShuttleStop.imageset/ShuttleStop@3x.png": "pin_stop.png"}
    for original, target in icon_sources.items():
        (ROOT / "app/src/main/res/drawable-nodpi" / target).write_bytes((app / original).read_bytes())
    media = {}
    for folder in sorted((app / "Assets.xcassets").glob("*.imageset")):
        name = folder.stem
        if not name.startswith(("BuildingPhoto-", "PlaceMenu-", "Treasure-", "AR")):
            continue
        choices = sorted(p for p in folder.iterdir() if p.suffix.lower() in (".png", ".jpg", ".jpeg"))
        if choices:
            original = choices[-1]
            relative = "media/" + name + original.suffix.lower()
            (assets / "media").mkdir(exist_ok=True)
            (assets / relative).write_bytes(original.read_bytes())
            media[name] = {"path": relative, "source": original.relative_to(source).as_posix(), "sha256": hashlib.sha256(original.read_bytes()).hexdigest()}
    dump(assets / "ios-media.json", media)
    landmarks = (app / "Core/Landmarks.swift")
    if landmarks.exists():
        rows = []
        for block in re.findall(r'\.init\(id:.*?blurb: "[^"\n]*"\)', landmarks.read_text(encoding="utf-8"), re.S):
            row = dict(re.findall(r'(\w+): "([^"\n]*)"', block))
            row["grade"] = re.search(r'grade: \.(\w+)', block).group(1)
            row.update({k: float(v) for k, v in re.findall(r'(latitude|longitude): ([\d.]+)', block)})
            rows.append(row)
        if len(rows) != 9:
            raise ValueError("Review changed treasure catalog before importing")
        dump(assets / "landmarks.json", rows)
    hashes = {}
    for directory in ("ios", "backend", "docs"):
        for path in sorted((source / directory).rglob("*")):
            if path.is_symlink() or not path.resolve().is_relative_to(source):
                raise ValueError(f"Refusing out-of-tree reference: {path}")
            if not path.is_file() or path.suffix not in (".swift", ".plist", ".sql", ".md", ".yml", ".json", ".png", ".jpg", ".jpeg"):
                continue
            rel = path.relative_to(source).as_posix()
            data = path.read_bytes()
            if path.suffix not in (".png", ".jpg", ".jpeg"):
                data = data.replace(b"\r\n", b"\n")
            target = ROOT / "upstream" / rel
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(data)
            hashes[rel] = hashlib.sha256(data).hexdigest()
    upstream = (ROOT / "upstream").resolve()
    for obsolete in upstream.rglob("*"):
        if obsolete.is_file() and obsolete.relative_to(upstream).as_posix() not in hashes:
            if not obsolete.resolve().is_relative_to(upstream):
                raise ValueError("Refusing out-of-tree deletion")
            obsolete.unlink()
    dump(ROOT / "sync/upstream-lock.json", {"repository": contract["source_repository"], "branch": "main",
                                             "commit": revision, "files": hashes})
    print(f"Imported iOS {revision}: {len(quests)} quests, {len(centers)} centers, {len(hashes)} reference files")


if __name__ == "__main__":
    main()
