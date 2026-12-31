"""Build the 26.3 player guide from game resources and localized item descriptions (Python 3.10+)."""
import argparse
import csv
import json
import re
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
GENERATED = ROOT / "common/src/generated/resources"
DATA = GENERATED / "data/pet_home"
ASSETS = GENERATED / "assets/pet_home"
PACKAGE = "com/github/yzqdev/pethome"
COMMON = ROOT / "common/src/main/java" / PACKAGE
SHARED = ROOT / "common/src/loader/java" / PACKAGE
NEO = ROOT / "neoforge/src/main/java" / PACKAGE
FABRIC = ROOT / "fabric/src/main/java" / PACKAGE
CHESTS = {
    "woodland_mansion": "林地府邸", "buried_treasure": "埋藏的宝藏",
    "end_city_treasure": "末地城", "abandoned_mineshaft": "废弃矿井",
    "ancient_city": "远古城市", "nether_bridge": "下界要塞",
    "desert_pyramid": "沙漠神殿", "spawn_bonus_chest": "奖励箱",
}


def read(path):
    return path.read_text(encoding="utf-8")


def load(path):
    return json.loads(read(path))


def check_sets(label, left, right):
    if not left or set(left) != set(right):
        raise ValueError(f"{label}: missing or inconsistent IDs {sorted(set(left) ^ set(right))}")


def local(key):
    if not key.startswith("pet_home:"):
        raise ValueError(f"Unresolved ID or tag {key}")
    return key.removeprefix("pet_home:")


def values(path):
    return [local(v if isinstance(v, str) else v["id"]) for v in load(path)["values"]]


def many(value):
    return value if isinstance(value, list) else [value]


def runtime_sources(keys):
    refs = defaultdict(set)
    for root in (COMMON, SHARED):
        for path in root.rglob("*.java"):
            if path.name == "PHLootType.java":
                continue
            for field, effect in re.findall(r"PHEnchantments\.(\w+)(?:,\s*(\w+)::)?", read(path)):
                if field in keys:
                    source = path.with_name(effect + ".java") if effect else path
                    if not source.exists():
                        raise ValueError(source)
                    refs[keys[field]].add(source.relative_to(ROOT).as_posix())
    return refs


def chest_loot(keys, routes):
    def defaults(root):
        return dict(re.findall(r'defineInRange\(\s*"(\w+)_loot_chance",\s*([\d.]+)',
                               read(root / "PetHomeConfig.java")))

    chances = defaults(NEO)
    if chances != defaults(FABRIC):
        raise ValueError("Loader loot defaults differ")
    types = re.findall(r'(\w+)\("(\w+)", (?:PHEnchantments\.(\w+)|null),',
                       read(SHARED / "loot/PHLootType.java"))
    names = {enum: name for enum, name, _ in types}
    targets = {name: keys[field] if field else name for _, name, field in types}
    check_sets("loot config", targets, chances)
    injections = []
    for file in sorted((DATA / "loot_modifiers").glob("*.json")):
        # The codec omits its default enum value.
        kind = load(file).get("loot_type", "sinister_carrot")
        for chest in re.findall(r'"loot_table_id":\s*"minecraft:chests/(\w+)"', read(file)):
            injections.append((chest, kind))
    entries = re.findall(r'new Entry\("chests/(\w+)", PHLootType\.(\w+)\)',
                         read(FABRIC / "loot/PetHomeLootInjector.java"))
    if sorted(injections) != sorted((chest, names[field]) for chest, field in entries):
        raise ValueError("Loader chest routes differ")
    check_sets("loot modifiers", chances, {kind for _, kind in injections})
    for chest, kind in injections:
        routes[targets[kind]].append(f"{CHESTS[chest]} {float(chances[kind]) * 100:g}%")

    for pool in load(DATA / "loot_table/chests/petshop_chest.json")["pools"]:
        for entry in pool["entries"]:
            if entry["name"].startswith("pet_home:"):
                target = local(entry["name"])
                route = f"宠物店宝箱 {pool['condition']['chance']:.0%}"
                if route not in routes[target]:
                    routes[target].append(route)
            for key in entry.get("modifier", {}).get("enchantments", {}):
                routes[local(key)].append(f"宠物店书池共 {pool['condition']['chance']:.0%}")


def trades(routes):
    rows = []
    for file in sorted((DATA / "trade_set/tamer").glob("*.json")):
        level = file.stem.split("_")[-1]
        pool = load(file)
        tag = local(pool["trades"].removeprefix("#"))
        options = values(DATA / f"tags/villager_trade/{tag}.json")
        for key in options:
            trade = load(DATA / f"villager_trade/{key}.json")
            result = trade["gives"]["id"]
            modifiers = many(trade.get("given_item_modifier", []))
            random_book = any(m.get("options") == "#pet_home:trade_enchantment_book" for m in modifiers)
            if result.startswith("pet_home:") and "驯兽师" not in routes[local(result)]:
                routes[local(result)].append("驯兽师")
            rows.append((level, f"{pool['amount']}/{len(options)}", key, trade, random_book))
    return rows


def catalog(labels):
    zh, en = (load(ASSETS / f"lang/{lang}.json") for lang in ("zh_cn", "en_us"))
    ench = {p.stem: load(p) for p in sorted((DATA / "enchantment").glob("*.json"))}
    keys = dict(re.findall(r'Enchantment> (\w+)\s*=\s*ResourceKey.create\([^;]+?MOD_ID, "(\w+)"',
                           read(COMMON / "registry/PHEnchantments.java")))
    check_sets("enchantment keys", keys.values(), ench)
    tags = {p.stem: values(p) for folder in (DATA, DATA.parent / "minecraft")
            for p in (folder / "tags/enchantment").glob("*.json")}
    check_sets("all enchantments", tags["pet_home_enchantments"], ench)
    refs = runtime_sources(keys)
    check_sets("implementation references", ench, refs)
    blocks = {p.stem for p in (ASSETS / "blockstates").glob("*.json")}
    items = sorted(p.stem for p in (ASSETS / "items").glob("*.json"))
    for root, pattern in [(NEO, r'DEF_REG.registerItem\("(\w+)"'), (FABRIC, r'\bregister\("(\w+)"')]:
        check_sets(root.name + " items", set(items) - blocks,
                   re.findall(pattern, read(root / "registry/PHItemRegistry.java")))
    recipes = defaultdict(list)
    for path in sorted((DATA / "recipe").glob("*.json")):
        recipes[local(load(path)["result"]["id"])].append(path.stem)
    routes = defaultdict(list)
    for key in tags["in_enchanting_table"]:
        routes[key].append("附魔台")
    for key in tags["trade_enchantment_book"]:
        routes[key].append("驯兽师")
    rows = trades(routes)
    chest_loot(keys, routes)
    routes["rotten_apple"].append("掉落的苹果到期时有概率转化")
    routes["net_has_item"].append("空球捕获成功")
    for key in set(routes) | set(recipes) | blocks:
        if key not in items and key not in ench:
            raise ValueError(f"Unknown target {key}")

    edges = {(key, local(other)) for key, spec in ench.items()
             for other in many(spec.get("exclusive_set", []))}
    if any(b not in ench or a == b for a, b in edges):
        raise ValueError("Invalid exclusive_set")
    entries = {}
    for group, ids in labels["groups"].items():
        for key in ids:
            if key in entries:
                raise ValueError(f"Duplicate enchantment {key}")
            spec = ench[key]
            name = f"enchantment.pet_home.{key}"
            if spec["description"]["translate"] != name:
                raise ValueError(name)
            entries[key] = dict(
                id=key, kind="enchantment", group=group, zh=zh[name], en=en[name], sources=routes[key],
                max_level=spec["max_level"], weight=spec["weight"], supported=spec["supported_items"],
                description=zh[name + ".desc"].replace("%%", "%"),
                description_en=en[name + ".desc"].replace("%%", "%"),
                tags=sorted(tag for tag, ids in tags.items() if key in ids),
                excludes=sorted(b for a, b in edges if a == key),
                conflicts=sorted(b for b in ench if (key, b) in edges or (b, key) in edges),
                implementation=sorted(refs[key]),
            )
    check_sets("enchantment groups", ench, entries)
    for key in items:
        kind = "block" if key in blocks else "item"
        name = f"{kind}.pet_home.{key}"
        pattern = "pet_bed_*" if key.startswith("pet_bed_") else key
        entries[key] = dict(id=key, kind=kind, zh=zh[name], en=en[name], sources=routes[key],
                            recipes=recipes[key], description=labels["items"].get(pattern))
    check_sets("item descriptions", set(labels["items"]) | set(labels["internal"]),
               {"pet_bed_*" if k.startswith("pet_bed_") else k for k in items})
    return entries, rows


def trade_stack(stack, labels, entries):
    namespace, key = stack["id"].split(":")
    name = labels["trade_items"][key] if namespace == "minecraft" else entries[key]["zh"]
    count = stack.get("count", 1)
    return name if count == 1 else f"{name} × {count}"


def guide(entries, rows, labels):
    groups = labels["groups"]
    lines = [
        "# Pet Home 玩家图鉴 · 26.3", "",
        "[宠物附魔](#宠物附魔) · [道具与方块](#道具与方块) · [驯兽师](#驯兽师) · [生物球](#生物球)", "",
        "## 宠物附魔", "",
        "将附过魔的项圈标签戴到自己的宠物身上，或直接对它使用宠物附魔书。"
        "**直接用书会替换宠物已有的附魔**。想保留多种效果，先用铁砧在标签上组合兼容的附魔。", "",
        "“上限”是最高等级。“驯兽师”表示可能出现在随机附魔书或项圈中。"
        "宝箱概率采用默认配置，宠物店书池的概率由池中所有书共享。", "",
        " · ".join(f"[{g}](#{g})" for g in groups), "",
    ]
    for group, ids in groups.items():
        lines.extend([f"### {group}", "", "附魔 | 上限 | 效果 | 获取 | 冲突", "---|---:|---|---|---"])
        for key in ids:
            entry = entries[key]
            names = "、".join(entries[k]["zh"] for k in entry["conflicts"]) or "—"
            source = "、".join(entry["sources"]) or "—"
            lines.append(f"**{entry['zh']}** | {entry['max_level']} | {entry['description']} | {source} | {names}")
        lines.append("")

    lines.extend(["关闭生物破坏规则后，枯萎诅咒不会改变方块。", "", "## 道具与方块", "",
                  "平原、沙漠、热带草原、雪原和针叶林村庄都有机会生成宠物店。"
                  "宠物店宝箱还可能开出带有随机附魔的项圈标签。", "",
                  "已有主人的马和僵尸马只能由主人转化。无主马匹可以直接转化。", "",
                  "名称 | 用途 | 获取", "---|---|---"])
    for key, description in labels["items"].items():
        if key == "pet_bed_*":
            lines.append(f"**宠物床（16 色）** | {description} | 木板、骨头和对应颜色的羊毛合成")
            continue
        entry = entries[key]
        options = (["合成"] if entry["recipes"] else []) + entry["sources"]
        source = "、".join(dict.fromkeys(options)) or "—"
        lines.append(f"**{entry['zh']}** | {description} | {source}")

    lines.extend(["", "## 驯兽师", "",
                  "驯兽师会从各等级的候选中选出交易。以下为基础报价，实际价格可能浮动。", "",
                  "等级 | 选取数量 | 付出 → 获得", "---|---|---"])
    offers = defaultdict(list)
    for level, amount, key, trade, random_book in rows:
        costs = [trade_stack(trade[k], labels, entries) for k in ("wants", "additional_wants") if k in trade]
        gives = trade_stack(trade["gives"], labels, entries)
        if random_book:
            gives = "随机附魔书" if trade["gives"]["id"] == "minecraft:enchanted_book" else f"随机附魔的{gives}"
        offers[(level, amount)].append(f"{' + '.join(costs)} → {gives}")
    for (level, amount), choices in offers.items():
        lines.append(f"{level} | {amount} | {'<br>'.join(choices)}")

    lines.extend(["", "## 生物球", "",
                  "用空球右键捕获，用装有生物的球右键方块释放。已有主人的宠物只能由主人捕获。"
                  "发射器消耗空球进行远程捕获。", "",
                  "下表列出默认配置下通过类型检查的原版生物。实际捕获还取决于目标是否存活、归属、"
                  "能否保存以及服务器黑名单。", "", "生物 | 注册 ID", "---|---"])
    lines.extend(f"{name} | `minecraft:{key}`" for key, name in labels["capture"].items())
    return "\n".join(lines) + "\n"


def export(entries, rows, capture):
    directory = ROOT / "build/guide"
    directory.mkdir(parents=True, exist_ok=True)
    data = {"minecraft": "26.3", "namespace": "pet_home", "entries": list(entries.values()),
            "trades": [dict(level=level, selection=amount, id=key, trade=trade)
                       for level, amount, key, trade, _ in rows], "capture_candidates": capture}
    (directory / "catalog.json").write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n",
                                            encoding="utf-8", newline="\n")
    ids = sorted(key for key, entry in entries.items() if entry["kind"] == "enchantment")
    with (directory / "conflicts.csv").open("w", encoding="utf-8", newline="") as file:
        writer = csv.writer(file)
        writer.writerow(["id", *ids])
        for key in ids:
            writer.writerow([key, *["-" if other == key else int(other in entries[key]["conflicts"]) for other in ids]])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Check the player guide without writing")
    parser.add_argument("--capture-log", type=Path, help="Compare candidates to passing GameTest logs")
    args = parser.parse_args()
    if "minecraft_version=26.3" not in read(ROOT / "gradle.properties").splitlines():
        raise ValueError("Review guide and recapture the entity list for this Minecraft version")
    labels = load(ROOT / "scripts/guide.json")
    entries, rows = catalog(labels)
    capture = labels["capture"]
    if args.capture_log:
        log = read(args.capture_log)
        matches = re.findall(r"Pet Home capture candidates = ([a-z0-9_,]+)", log)
        if not matches or len(matches) != len(re.findall(r"All \d+ required tests passed", log)):
            raise ValueError("Expected capture results from passing GameTest runs")
        for result in matches:
            check_sets("capture candidates", capture, result.split(","))
    content = guide(entries, rows, labels)
    path = ROOT / "docs/guide.md"
    if args.check:
        if not path.exists() or read(path) != content:
            raise SystemExit("Stale player guide. Run python scripts/build_catalog.py")
    else:
        path.write_text(content, encoding="utf-8", newline="\n")
        export(entries, rows, capture)
    print(f"{len(entries)} entries, {len(rows)} trades, {len(capture)} capture candidates")


if __name__ == "__main__":
    main()
