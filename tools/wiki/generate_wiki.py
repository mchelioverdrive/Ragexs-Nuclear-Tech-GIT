#!/usr/bin/env python3
"""Generate and validate the RTM source-backed wiki using only Python's standard library."""

import argparse
import json
import re
import sys
from pathlib import Path

from common import json_text, search_index, slug, validate_markdown_links, write_generated
from rtm_extract import calls, extract_all, render_all


ROOT = Path(__file__).resolve().parents[2]
WIKI = ROOT / "wiki"

FEATURE_GUIDES = [
    {
        "feature": "Installation, compatibility, and first workshop",
        "files": ["README.md", "docs/gameplay/getting_started.md"],
        "guide_files": ["README.md", "docs/gameplay/getting_started.md"],
        "min_words": 700,
        "terms": [r"Forge", r"installation", r"workshop|getting started"],
    },
    {
        "feature": "Mining, materials, and resource preparation",
        "files": ["docs/gameplay/materials.md"],
        "guide_files": ["docs/gameplay/materials.md"],
        "min_words": 500,
        "terms": [r"steel|ore", r"alloy|metal", r"plate|casting|smelt"],
    },
    {
        "feature": "Manufacturing and machine use",
        "files": ["docs/gameplay/manufacturing.md", "docs/development/machine_catalogue.md"],
        "guide_files": ["docs/gameplay/manufacturing.md"],
        "min_words": 600,
        "terms": [r"fabrication|assembler", r"weld|solder|machine", r"recipe|operation"],
    },
    {
        "feature": "Chemistry, fluids, and fuels",
        "files": ["docs/gameplay/chemistry.md", "docs/gameplay/petroleum.md"],
        "guide_files": ["docs/gameplay/chemistry.md", "docs/gameplay/petroleum.md"],
        "min_words": 800,
        "terms": [r"water|acid|gas", r"petroleum|crude", r"fuel|refin"],
    },
    {
        "feature": "Electricity, heat, and steam",
        "files": ["docs/gameplay/power_generation.md", "docs/gameplay/steam_and_heat.md"],
        "guide_files": ["docs/gameplay/power_generation.md", "docs/gameplay/steam_and_heat.md"],
        "min_words": 800,
        "terms": [r"steam|heat", r"generator|turbine", r"kW|power"],
    },
    {
        "feature": "Nuclear industry, radiation, and waste",
        "files": ["docs/gameplay/nuclear_industry.md", "docs/gameplay/getting_started.md"],
        "guide_files": ["docs/gameplay/nuclear_industry.md", "docs/gameplay/getting_started.md"],
        "min_words": 700,
        "terms": [r"reactor|fuel", r"radiation|dose", r"waste|coolant"],
    },
    {
        "feature": "Nuclear weapons, missiles, and blast effects",
        "files": ["wiki/manual/nuclear-weapons.md", "docs/development/nuclear_weapon_reference.md"],
        "guide_files": ["wiki/manual/nuclear-weapons.md"],
        "min_words": 900,
        "terms": [r"missile|warhead", r"fireball|thermal", r"pressure|fallout"],
    },
    {
        "feature": "Agriculture, food, medicine, and disease",
        "files": ["wiki/manual/food-and-biological-systems.md", "docs/configuration.md"],
        "guide_files": ["wiki/manual/food-and-biological-systems.md"],
        "min_words": 900,
        "terms": [r"crop|farm", r"treatment|medicine", r"rabies|aftereffect"],
    },
    {
        "feature": "Creatures, encounters, and bosses",
        "files": ["wiki/manual/creatures-and-encounters.md", "docs/configuration.md", "docs/space-travel.md"],
        "guide_files": ["wiki/manual/creatures-and-encounters.md"],
        "min_words": 900,
        "terms": [r"Gemini|Woodcrawler", r"Sandworm|boss", r"encounter|creature"],
    },
    {
        "feature": "Dimensions, world generation, and space travel",
        "files": ["docs/space-travel.md", "docs/configuration.md"],
        "guide_files": ["docs/space-travel.md"],
        "min_words": 1300,
        "terms": [r"dimension|planet", r"space|rocket", r"biome|world generation|structure"],
    },
    {
        "feature": "Dante's Inferno / Underworld",
        "files": ["wiki/manual/underworld.md"],
        "guide_files": ["wiki/manual/underworld.md"],
        "min_words": 500,
        "terms": [r"circle", r"escape|exit", r"survival|progression"],
    },
    {
        "feature": "Recipes and production-chain lookup",
        "files": ["docs/development/nei_reference.md", "docs/gameplay/manufacturing.md"],
        "guide_files": ["docs/development/nei_reference.md", "docs/gameplay/manufacturing.md"],
        "min_words": 600,
        "terms": [r"NEI|recipe viewer", r"ingredient|output", r"machine|craft"],
    },
    {
        "feature": "Controls, commands, configuration, and administration",
        "files": ["docs/commands.md", "docs/configuration.md", "docs/server-admin.md"],
        "guide_files": ["docs/commands.md", "docs/server-admin.md"],
        "min_words": 1800,
        "terms": [r"command", r"permission|operator", r"configuration|config"],
    },
]


def registration_counts(records):
    result = {"item": 0, "block": 0}
    for record in records:
        result[record["kind"]] += 1
    return result


def make_index(data):
    counts = registration_counts(data["registry"])
    lines = [
        "# Ragex's Nuclear Tech Mod wiki",
        "",
        "Player guides for Ragex's Nuclear Tech Mod (RTM), targeting Minecraft Forge 1.7.10. Start with a practical progression guide; generated catalogs below are factual lookup data, not substitutes for gameplay explanations.",
        "",
        "## Play and learn",
        "",
        "| Topic | Gameplay guidance |",
        "| --- | --- |",
        "| Start and build a workshop | [Installation, compatibility, progression, and first machines](../docs/gameplay/getting_started.md) · [README installation](../README.md#installation) |",
        "| Materials and manufacturing | [Materials](../docs/gameplay/materials.md) · [Manufacturing](../docs/gameplay/manufacturing.md) · [Construction recipes](../docs/construction-recipes.md) |",
        "| Chemistry and production | [Chemistry](../docs/gameplay/chemistry.md) · [Petroleum](../docs/gameplay/petroleum.md) · [NEI recipe lookup](../docs/development/nei_reference.md) |",
        "| Power, heat, and steam | [Power generation](../docs/gameplay/power_generation.md) · [Steam and heat](../docs/gameplay/steam_and_heat.md) |",
        "| Nuclear industry and safety | [Reactors and fuel](../docs/gameplay/nuclear_industry.md) · [Radiation basics](../docs/gameplay/getting_started.md#radiation-basics) |",
        "| Nuclear weapons and missiles | [Player guide](manual/nuclear-weapons.md) · [Implementation and balance reference](../docs/development/nuclear_weapon_reference.md) |",
        "| Agriculture, food, and disease | [Player guide](manual/food-and-biological-systems.md) · [Disease and food settings](../docs/configuration.md#farm-diseases) |",
        "| Creatures and encounters | [Player guide](manual/creatures-and-encounters.md) · [Gemini progression](../docs/configuration.md#gemini-invasion-progression) |",
        "| Dimensions and space | [Space travel](../docs/space-travel.md) · [Upstream changes](../docs/upstream-changes.md) |",
        "| Dante's Inferno | [Underworld progression and escape](manual/underworld.md) |",
        "| Commands and server operation | [Commands](../docs/commands.md) · [Configuration](../docs/configuration.md) · [Server administration](../docs/server-admin.md) |",
        "",
        "## Generated factual references",
        "",
        "These aggregate catalogs keep registration facts, recipe expressions, declared values, and source links searchable without generating a separate page for each implementation class or registry entry.",
        "",
        "| Catalog | Extracted records |",
        "| --- | --- |",
        "| [Items](generated/items/index.md) | {} registration records, grouped by gameplay-facing family |".format(counts["item"]),
        "| [Blocks](generated/blocks/index.md) | {} registration records, grouped by gameplay-facing family |".format(counts["block"]),
        "| [Recipe and production expressions](generated/recipes/index.md) | {} static Java calls; loaded recipes may also come from JSON |".format(len(data["recipes"])),
        "| [Fluids and gases](generated/fluids/index.md) | {} declared fluid types |".format(len(data["fluids"])),
        "| [Entity roster](generated/entities/index.md) | {} registration/mapping entries; behaviors are not inferred from names |".format(len(data["entities"])),
        "| [Dimensions and celestial bodies](generated/dimensions/index.md) | {} body definitions |".format(len(data["dimensions"])),
        "| [Commands](generated/commands/index.md) | {} command declarations |".format(len(data["commands"])),
        "| [Configuration source reference](generated/configuration/index.md) | {} static configuration API calls |".format(len(data["config_properties"])),
        "| [World-generation source map](generated/worldgen/index.md) | technical references only |",
        "| [Space source map](generated/space-sources/index.md) | technical references only |",
        "| [Structure resources](generated/structures/index.md) | {} bundled assets; NBT payloads are not decoded |".format(len(data["structures"])),
        "",
        "## Accuracy and maintenance",
        "",
        "Gameplay explanations are manually maintained and cite implementation where relevant. Generated data is deterministic and uses repository source only; it does not require AI inference, remote services, or a running game. Static source counts do not measure guide completeness. The [player-feature coverage report](generated/coverage.md) checks required guides for meaningful text and topic coverage and separately reports extraction limits.",
        "",
        "The technical documentation and project credits remain available through the [documentation index](../docs/index.md), [credits](../gradle.properties), and [license files](../LICENSE).",
        "",
        "Run `gradlew generateWiki` to refresh factual catalogs. `gradlew validateWiki` verifies generated freshness, internal links, substantive pages, and the feature-guide checklist. The standard-library Python generator updates only `wiki/index.md` and its manifest-owned `wiki/generated/` files; manual gameplay explanations are preserved.",
        "",
    ]
    return "\n".join(lines)


def make_search_index(data):
    entries = []
    for record in data["registry"]:
        group = "items" if record["kind"] == "item" else "blocks"
        entries.append({
            "type": record["kind"],
            "name": record["name"] or record["field"],
            "id": record["field"],
            "class": record["class"],
            "category": record["category"],
            "page": record.get("page", "{}/{}.md".format(group, slug(record["field"]))),
            "source": record["source"],
            "line": record["line"],
        })
    for record in data["fluids"]:
        entries.append({
            "type": "fluid", "name": record["name"], "id": record["field"],
            "page": record.get("page", "fluids/{}.md".format(slug(record["field"]))),
            "source": record["source"], "line": record["line"],
        })
    for record in data["entities"]:
        entries.append({
            "type": "entity", "name": record["registry_name"], "id": record["class"],
            "page": record.get("page", "entities/index.md"), "source": record["source"], "line": record["line"],
        })
    for record in data["dimensions"]:
        entries.append({
            "type": "celestial-body", "name": record["name"], "id": record["dimension"] or "visual-only",
            "page": record.get("page", "dimensions/{}.md".format(slug(record["name"]))),
            "source": record["source"], "line": record["line"],
        })
    for record in data["recipes"]:
        entries.append({
            "type": "recipe-expression",
            "name": "{} recipe at line {}".format(record["owner"], record["line"]),
            "id": "{}:{}:{}".format(record["source"], record["line"], record["owner"]),
            "page": record.get("page", "recipes/index.md"),
            "source": record["source"], "line": record["line"],
        })
    for record in data["commands"]:
        entries.append({
            "type": "command", "name": "/" + record["name"], "id": record["name"],
            "page": "commands/index.md", "source": record["source"], "line": record["line"],
        })
    for record in data["config_properties"]:
        entries.append({
            "type": "configuration", "name": record["key"] or "dynamic key",
            "id": record["owner"] + "." + (record["key"] or "dynamic"),
            "page": record.get("page", "configuration/index.md"),
            "source": record["source"], "line": record["line"],
        })
    return search_index(entries)


def feature_guide_coverage(root):
    results = []
    for guide in FEATURE_GUIDES:
        texts = []
        guide_texts = []
        missing = []
        for relative in guide["files"]:
            path = root / relative
            if not path.is_file():
                missing.append("missing {}".format(relative))
                continue
            content = path.read_text(encoding="utf-8")
            texts.append(content)
            if relative in guide.get("guide_files", guide["files"]):
                guide_texts.append(content)
        text = "\n".join(texts)
        guide_text = "\n".join(guide_texts)
        words = len(re.findall(r"\b[\w'-]+\b", re.sub(r"```.*?```", " ", guide_text, flags=re.S)))
        for term in guide["terms"]:
            if not re.search(term, text, re.I):
                missing.append("missing topic matching /{}/".format(term))
        if words < guide["min_words"]:
            missing.append("{} words; requires {}".format(words, guide["min_words"]))
        results.append({
            "feature": guide["feature"],
            "files": guide["files"],
            "words": words,
            "minimum_words": guide["min_words"],
            "covered": not missing,
            "gaps": missing,
        })
    return results


def make_coverage(root, data):
    counts = registration_counts(data["registry"])
    direct_calls = {"item": 0, "block": 0}
    for source, text in data["sources"].items():
        if source.endswith("ModItems.java"):
            direct_calls["item"] += sum(
                1 for call in calls(text, r"GameRegistry\.register(Item|Block)\s*\(")
                if call["method"] == "Item")
        elif source.endswith("ModBlocks.java"):
            direct_calls["block"] += sum(
                1 for call in calls(text, r"GameRegistry\.register(Item|Block)\s*\(")
                if call["method"] == "Block")
    unresolved = [warning for warning in data["warnings"] if "dynamic" in warning or "duplicate" in warning or "no usable arguments" in warning]
    missing_localizations = [warning for warning in data["warnings"] if "lacks an en_US localization match" in warning]
    missing_initializers = [warning for warning in data["warnings"] if "no static initializer resolved" in warning]
    missing_unlocalized_names = [warning for warning in data["warnings"] if "has no literal setUnlocalizedName/setBlockName" in warning]
    summary = {
        "source_registered_entries": counts,
        "registration_calls_in_main_registry_files": direct_calls,
        "player_feature_guides": feature_guide_coverage(root),
        "recipe_expressions": len(data["recipes"]),
        "fluid_declarations": len(data["fluids"]),
        "entity_mapping_entries": len(data["entities"]),
        "celestial_body_definitions": len(data["dimensions"]),
        "command_implementations": len(data["commands"]),
        "configuration_calls": len(data["config_properties"]),
        "structure_resource_files": len(data["structures"]),
        "unresolved_registration_warnings": unresolved,
        "entries_without_en_us_localization": missing_localizations,
        "entries_without_resolved_initializer": missing_initializers,
        "entries_without_literal_unlocalized_name": missing_unlocalized_names,
        "limits": [
            "Counts are from static source parsing; no client or server was launched.",
            "Dynamic recipe macros and JSON-loaded recipes are not expanded into runtime recipe outputs.",
            "World-generation source listings are not evidence that a generator runs in every dimension/configuration.",
            "The exact item/block registry name is retained as the source registration expression when runtime evaluation would be required.",
            "Binary NBT structures are indexed by file and size, not decoded.",
            "Machine interfaces, placement rules, live operating conditions, and complete production chains are not inferred from registrations; use linked current gameplay/development guides and the cited implementation.",
            "Entity mappings do not establish AI, natural spawning, drops, or encounter strategies; those behaviors require individual source tracing or in-game observation.",
            "Agriculture, food, medicine, diseases, and other biological behavior are not exhaustively summarized by the registration catalog.",
        ],
    }
    return summary


def coverage_markdown(summary):
    features = summary["player_feature_guides"]
    covered = sum(1 for guide in features if guide["covered"])
    lines = [
        "# Player-feature documentation coverage",
        "",
        "> This report measures curated player-facing guides against topic and meaningful-word thresholds. Registration or source-file counts are not treated as documentation coverage. Source inspection is not observed Minecraft execution.",
        "",
        "**Curated feature-guide slots covered: {} of {}.** This does not claim that every registered item, block, entity, recipe, or behavior has a dedicated explanation.".format(covered, len(features)),
        "",
        "| Player-facing feature | Primary guide words | Status |",
        "| --- | ---: | --- |",
    ]
    for guide in features:
        status = "Covered" if guide["covered"] else "Incomplete: " + "; ".join(guide["gaps"])
        lines.append("| {} | {} (minimum {}) | {} |".format(
            guide["feature"], guide["words"], guide["minimum_words"], status))
    lines.extend(["", "## Extracted source facts (not coverage)", "",
        "| Reference data | Source entries |",
        "| --- | ---: |",
        "| Item registrations | {} |".format(summary["source_registered_entries"]["item"]),
        "| Block registrations | {} |".format(summary["source_registered_entries"]["block"]),
        "",
        "| Recipe expressions | {} |".format(summary["recipe_expressions"]),
        "| Fluid declarations | {} |".format(summary["fluid_declarations"]),
        "| Entity mapping entries | {} |".format(summary["entity_mapping_entries"]),
        "| Celestial body declarations | {} |".format(summary["celestial_body_definitions"]),
        "| Command declarations | {} |".format(summary["command_implementations"]),
        "| Configuration API calls | {} |".format(summary["configuration_calls"]),
        "| Structure assets | {} |".format(summary["structure_resource_files"]),
        "",
        "## Unresolved registration coverage",
        "",
    ])
    if summary["unresolved_registration_warnings"]:
        lines.extend("- {}".format(entry) for entry in summary["unresolved_registration_warnings"])
    else:
        lines.append("No unsupported or duplicate item/block registration targets were found by the static scanner.")
    lines.extend([
        "",
        "## Unconfirmed source metadata",
        "",
        "{} entries have no matching English localization, {} lack a literal unlocalized-name setter, and {} lack a statically resolved initializer. These are source-metadata gaps, not evidence that an entry is unregistered.".format(
            len(summary["entries_without_en_us_localization"]),
            len(summary["entries_without_literal_unlocalized_name"]),
            len(summary["entries_without_resolved_initializer"])),
        "",
        "## Extraction boundaries",
        "",
    ])
    lines.extend("- {}".format(limit) for limit in summary["limits"])
    lines.extend([
        "",
        "The recipe index contains Java source expressions, not recipes observed in a running game. Feature guides are manually maintained and linked from the [wiki index](../index.md). The entity roster does not establish AI, natural spawning, drops, or full encounter strategies. Detailed guides still need source inspection or runtime observation where these topics are not covered.",
        "",
    ])
    return "\n".join(lines)


def build_outputs(data):
    generated = render_all(ROOT, data)
    summary = make_coverage(ROOT, data)
    generated["coverage.json"] = json_text(summary)
    generated["coverage.md"] = coverage_markdown(summary)
    generated["search-index.json"] = json_text(make_search_index(data))
    return generated


def validate_search_index(root, content):
    errors = []
    try:
        entries = json.loads(content).get("entries", [])
    except ValueError as error:
        return ["invalid generated search index: {}".format(error)]
    generated_root = (WIKI / "generated").resolve()
    line_counts = {}
    for entry in entries:
        page = entry.get("page")
        if not page:
            errors.append("search entry has no generated page: {}".format(entry.get("id", entry)))
            continue
        target = (generated_root / Path(page)).resolve()
        try:
            target.relative_to(generated_root)
        except ValueError:
            errors.append("search entry escapes generated wiki: {}".format(page))
            continue
        if not target.is_file():
            errors.append("search entry points to missing page: {}".format(page))

        source = entry.get("source")
        line = entry.get("line")
        if source and line is not None:
            if source not in line_counts:
                path = root / source
                line_counts[source] = len(path.read_text(encoding="utf-8").splitlines()) if path.is_file() else 0
            if not line_counts[source]:
                errors.append("search entry points to missing source: {}".format(source))
            elif not 1 <= int(line) <= line_counts[source]:
                errors.append("search entry source line out of range: {}:{}".format(source, line))
    return errors


def validate_outputs(generated, expected_index):
    errors = []
    manifest_path = WIKI / "generated" / "_manifest.json"
    if not manifest_path.is_file():
        errors.append("missing generated manifest; run generateWiki first")
        previous = []
    else:
        try:
            previous = json.loads(manifest_path.read_text(encoding="utf-8")).get("files", [])
        except (OSError, ValueError) as error:
            errors.append("invalid generated manifest: {}".format(error))
            previous = []

    expected = set(generated)
    existing = set(previous)
    for missing in sorted(expected - existing):
        errors.append("generated file missing from manifest: wiki/generated/{}".format(missing))
    for stale in sorted(existing - expected):
        errors.append("stale generated file listed in manifest: wiki/generated/{}".format(stale))
    for relative in sorted(expected):
        path = WIKI / "generated" / Path(relative)
        if not path.is_file():
            errors.append("missing generated page: wiki/generated/{}".format(relative))
        elif path.read_text(encoding="utf-8") != generated[relative].rstrip() + "\n":
            errors.append("generated page is out of date: wiki/generated/{}".format(relative))

    index = WIKI / "index.md"
    if not index.is_file():
        errors.append("missing wiki/index.md")
    elif index.read_text(encoding="utf-8") != expected_index.rstrip() + "\n":
        errors.append("wiki/index.md is out of date")

    errors.extend(validate_markdown_links(ROOT, WIKI))
    if generated.get("search-index.json"):
        errors.extend(validate_search_index(ROOT, generated["search-index.json"]))
    placeholders = (
        r"source-file inventory only",
        r"no implementation behavior is summarized here",
        r"\*\*source-derived entry\*\*",
        r"Java file size:\s*\d+\s+lines",
        r"\b(?:TODO|TBD|lorem ipsum)\b",
    )
    for markdown in sorted(WIKI.rglob("*.md")):
        text = markdown.read_text(encoding="utf-8")
        words = re.findall(r"\b[\w'-]+\b", re.sub(r"```.*?```", " ", text, flags=re.S))
        if len(words) < 50:
            errors.append("{}: empty or insubstantial page ({} words; minimum 50)".format(
                markdown.relative_to(ROOT), len(words)))
        for placeholder in placeholders:
            if re.search(placeholder, text, re.I):
                errors.append("{}: placeholder text matches /{}/".format(
                    markdown.relative_to(ROOT), placeholder))
    if generated.get("coverage.json"):
        coverage = json.loads(generated["coverage.json"])
        if coverage["unresolved_registration_warnings"]:
            errors.extend("unresolved content registration: {}".format(item)
                          for item in coverage["unresolved_registration_warnings"])
        for guide in coverage["player_feature_guides"]:
            if not guide["covered"]:
                errors.append("incomplete player-facing guide '{}': {}".format(
                    guide["feature"], "; ".join(guide["gaps"])))
    return errors


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--validate", action="store_true", help="check generated files and links without writing")
    args = parser.parse_args()
    data = extract_all(ROOT)
    generated = build_outputs(data)
    expected_index = make_index(data)

    if args.validate:
        errors = validate_outputs(generated, expected_index)
        if errors:
            for error in errors:
                print("ERROR: " + error)
            print("Wiki validation failed with {} error(s).".format(len(errors)))
            return 1
        summary = json.loads(generated["coverage.json"])
        guide_count = len(summary["player_feature_guides"])
        covered = sum(1 for guide in summary["player_feature_guides"] if guide["covered"])
        print("Wiki validation passed: {}/{} player-facing feature guides, {} items, {} blocks, {} recipe expressions; generated data and internal links are valid.".format(
            covered, guide_count,
            summary["source_registered_entries"]["item"],
            summary["source_registered_entries"]["block"],
            summary["recipe_expressions"]))
        return 0

    write_generated(ROOT, generated)
    (WIKI / "index.md").parent.mkdir(parents=True, exist_ok=True)
    with (WIKI / "index.md").open("w", encoding="utf-8", newline="\n") as stream:
        stream.write(expected_index.rstrip() + "\n")
    summary = json.loads(generated["coverage.json"])
    print("Generated wiki: {} items, {} blocks, {} recipe expressions, {} fluids, {} entity mappings.".format(
        summary["source_registered_entries"]["item"],
        summary["source_registered_entries"]["block"],
        summary["recipe_expressions"],
        summary["fluid_declarations"],
        summary["entity_mapping_entries"]))
    print("Coverage report: wiki/generated/coverage.md")
    for warning in data["warnings"]:
        if ("lacks an en_US localization match" in warning
                or "no static initializer resolved" in warning
                or "has no literal setUnlocalizedName/setBlockName" in warning):
            continue
        print("WARNING: " + warning)
    return 0


if __name__ == "__main__":
    sys.exit(main())
