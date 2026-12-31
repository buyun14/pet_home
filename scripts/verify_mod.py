"""Verify one deployable Minecraft 26.3 mod against the checked-out resources."""
import argparse
import json
from pathlib import Path
from zipfile import ZipFile

from check_translations import check as check_translations


def verify(loader):
    fabric = loader == "fabric"
    root = Path(__file__).resolve().parents[1]
    jars = list((root / loader / "build/libs").glob("*.jar"))
    if len(jars) != 1 or not jars[0].name.endswith(f"-{loader}-26.3.jar"):
        raise SystemExit(f"Expected one {loader} release jar, found {jars}")
    package = "com/github/yzqdev/pethome/"
    adapters = {"fabric": "FabricPlatform", "neoforge": "NeoForgePlatform"}
    metadata = {"fabric": "fabric.mod.json", "neoforge": "META-INF/neoforge.mods.toml"}
    other = "neoforge" if fabric else "fabric"
    required = {
        metadata[loader], "pet_home.mixins.json", package + "pet/PetTicks.class",
        package + f"platform/{adapters[loader]}.class", package + "PetHomeMod.class",
        "assets/pet_home/blockstates/drum.json", "assets/pet_home/items/whistle.json",
        "assets/pet_home/particles/zzz.json", "data/pet_home/recipe/whistle.json",
        "data/pet_home/loot_table/blocks/pet_bed_black.json",
    }
    forbidden = {metadata[other], package + f"platform/{adapters[other]}.class"}
    foreign = b"net/neoforged/" if fabric else b"net/fabricmc/"
    with ZipFile(jars[0]) as jar:
        names = set(jar.namelist())
        if len(names) != len(jar.namelist()) or jar.testzip() is not None:
            raise SystemExit("Duplicate entries or corrupted jar")
        if fabric:
            mod = json.loads(jar.read(metadata[loader]))
            if mod["id"] != "pet_home" or mod["depends"]["minecraft"] != "26.3" or "$" in str(mod):
                raise SystemExit("Invalid Fabric metadata")
            required.add(mod["accessWidener"])
            for key in ("main", "client"):
                required.update(x.replace(".", "/") + ".class" for x in mod["entrypoints"][key])
        mixins = json.loads(jar.read("pet_home.mixins.json"))
        for key in ("mixins", "client"):
            for name in mixins[key]:
                required.add((mixins["package"] + "." + name).replace(".", "/") + ".class")
        for folder in ("main", "generated"):
            resources = root / "common/src" / folder / "resources"
            for path in resources.rglob("*"):
                if not path.is_file() or ".cache" in path.parts:
                    continue
                name = path.relative_to(resources).as_posix()
                if fabric and "/loot_modifiers/" in name:
                    continue
                if name not in names or jar.read(name) != path.read_bytes():
                    raise SystemExit(f"Missing or changed resource {name}")
        for name in names:
            if (name.startswith(".cache/") or name.endswith(".jar") or "GameTests" in name
                    or "FabricClientTests" in name or (fabric and "/loot_modifiers/" in name)
                    or (name.endswith(".class") and foreign in jar.read(name))):
                forbidden.add(name)
        if required - names or forbidden & names:
            raise SystemExit(f"Missing {required - names}, unexpected {forbidden & names}")
        check_translations(jars)
        print(f"Verified {jars[0].name} ({len(names)} entries)")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("loader", choices=("neoforge", "fabric"))
    verify(parser.parse_args().loader)
