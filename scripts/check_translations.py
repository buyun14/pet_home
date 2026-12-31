"""Check Minecraft translation keys and format arguments, optionally in built JARs."""
import argparse
import json
import re
from collections import Counter
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1] / "common/src"
LANG = "assets/pet_home/lang"
LOCALES = "de_de en_us es_es it_it ja_jp ko_kr pl_pl pt_br ru_ru uk_ua zh_cn zh_tw".split()
TOKEN = re.compile(r"%%|%(?:([1-9]\d*)\$)?s")


def unique(pairs):
    data = {}
    for key, value in pairs:
        if key in data:
            raise ValueError(f"duplicate key {key}")
        data[key] = value
    return data


def arguments(value):
    # Minecraft supports both implicit and numbered arguments, plus escaped percent signs.
    result = Counter()
    index = 0
    for match in TOKEN.finditer(value):
        if match[0] == "%%":
            result["%"] += 1
        elif match[1]:
            result[int(match[1])] += 1
        else:
            index += 1
            result[index] += 1
    return result


def check(jars):
    files = {}
    catalogs = {}
    errors = []
    for folder in ("generated", "main"):
        for path in sorted((ROOT / folder / "resources" / LANG).glob("*.json")):
            if path.name in files:
                raise ValueError(f"Two resource roots provide {path.name}")
            files[path.name] = path.read_bytes()
            catalogs[path.name] = json.loads(files[path.name].decode("utf-8"), object_pairs_hook=unique)

    missing = sorted(set(LOCALES) - {Path(name).stem for name in files})
    if missing:
        raise SystemExit(f"Missing language files: {', '.join(missing)}")
    base = catalogs["en_us.json"]
    for folder in ("generated", "main"):
        tags = ROOT / folder / "resources/data/pet_home/tags/item"
        for path in tags.rglob("*.json"):
            suffix = ".".join(path.relative_to(tags).with_suffix("").parts)
            key = f"tag.item.pet_home.{suffix}"
            if key not in base:
                errors.append(f"en_us.json: missing {key}")
    for name, catalog in catalogs.items():
        for key in sorted(base.keys() ^ catalog.keys()):
            errors.append(f"{name}: {'missing' if key in base else 'unexpected'} {key}")
        for key in base.keys() & catalog.keys():
            value = catalog[key]
            if not isinstance(value, str) or not value.strip():
                errors.append(f"{name}: empty or invalid {key}")
            elif "%" in TOKEN.sub("", value) or not isinstance(base[key], str) or arguments(value) != arguments(base[key]):
                errors.append(f"{name}: invalid format arguments in {key}")

    for path in jars:
        with ZipFile(path) as jar:
            entries = Counter(jar.namelist())
            for name, source in files.items():
                entry = f"{LANG}/{name}"
                if entries[entry] != 1 or jar.read(entry) != source:
                    errors.append(f"{path.name}: missing, duplicate or outdated {entry}")
    if errors:
        raise SystemExit("\n".join(errors))
    print(f"{len(files)} languages, {len(base)} keys each, {len(jars)} JARs checked")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jars", nargs="*", type=Path)
    check(parser.parse_args().jars)
