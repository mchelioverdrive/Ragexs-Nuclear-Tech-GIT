"""RTM-specific source readers. No Minecraft runtime, network, or third-party modules required."""

import re
from bisect import bisect_right
from pathlib import Path

from common import relative_link, render_catalog_index, slug, source_link


JAVA_ROOT = Path("src/main/java/com/hbm")


def mask_comments(text):
    """Replace Java comments with spaces while preserving offsets and line numbers."""
    out = list(text)
    state = "code"
    quote = ""
    escaped = False
    i = 0
    while i < len(text):
        ch = text[i]
        nxt = text[i + 1] if i + 1 < len(text) else ""
        if state == "line":
            if ch == "\n":
                state = "code"
            else:
                out[i] = " "
        elif state == "block":
            if ch == "*" and nxt == "/":
                out[i] = out[i + 1] = " "
                i += 1
                state = "code"
            elif ch != "\n":
                out[i] = " "
        elif state == "string":
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif ch == quote:
                state = "code"
        elif ch == "/" and nxt == "/":
            out[i] = out[i + 1] = " "
            i += 1
            state = "line"
        elif ch == "/" and nxt == "*":
            out[i] = out[i + 1] = " "
            i += 1
            state = "block"
        elif ch in ('"', "'"):
            quote = ch
            state = "string"
        i += 1
    return "".join(out)


def matching_paren(text, opening):
    depth = 0
    quote = ""
    escaped = False
    for i in range(opening, len(text)):
        ch = text[i]
        if quote:
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif ch == quote:
                quote = ""
        elif ch in ('"', "'"):
            quote = ch
        elif ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
            if depth == 0:
                return i
    return -1


def split_arguments(masked, start, end):
    parts = []
    begin = start
    parens = brackets = braces = 0
    quote = ""
    escaped = False
    for i in range(start, end):
        ch = masked[i]
        if quote:
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif ch == quote:
                quote = ""
            continue
        if ch in ('"', "'"):
            quote = ch
        elif ch == "(":
            parens += 1
        elif ch == ")":
            parens -= 1
        elif ch == "[":
            brackets += 1
        elif ch == "]":
            brackets -= 1
        elif ch == "{":
            braces += 1
        elif ch == "}":
            braces -= 1
        elif ch == "," and parens == brackets == braces == 0:
            parts.append(masked[begin:i].strip())
            begin = i + 1
    tail = masked[begin:end].strip()
    if tail:
        parts.append(tail)
    return parts


def calls(source, expression):
    masked = mask_comments(source)
    line = 1
    previous = 0
    for match in re.finditer(expression, masked):
        opening = masked.find("(", match.start(), match.end() + 1)
        if opening < 0:
            continue
        closing = matching_paren(masked, opening)
        if closing < 0:
            continue
        line += source.count("\n", previous, match.start())
        previous = match.start()
        yield {
            "start": match.start(),
            "line": line,
            "method": match.group(1) if match.lastindex else None,
            "args": split_arguments(masked, opening + 1, closing),
            "code": source[match.start():closing + 1].strip(),
            "masked": masked,
        }


def read_java(root):
    result = {}
    for path in sorted((root / JAVA_ROOT).rglob("*.java")):
        result[path.relative_to(root).as_posix()] = path.read_text(encoding="utf-8")
    return result


def line_link(root, page, source, line):
    return source_link(root, page, source, line, "{}:{}".format(source, line))


def java_literal(value):
    match = re.fullmatch(r'"((?:\\.|[^"\\])*)"', value.strip(), re.S)
    return match.group(1).replace(r"\"", '"').replace(r"\\", "\\") if match else None


def statement_after(text, masked, start):
    parens = brackets = braces = 0
    quote = ""
    escaped = False
    for i in range(start, len(masked)):
        ch = masked[i]
        if quote:
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif ch == quote:
                quote = ""
            continue
        if ch in ('"', "'"):
            quote = ch
        elif ch == "(":
            parens += 1
        elif ch == ")":
            parens -= 1
        elif ch == "[":
            brackets += 1
        elif ch == "]":
            brackets -= 1
        elif ch == "{":
            braces += 1
        elif ch == "}":
            braces -= 1
        elif ch == ";" and parens == brackets == braces == 0:
            return text[start:i].strip()
    return ""


def initializer_index(sources):
    index = {}
    pattern = re.compile(r"\b([A-Za-z_$][\w$]*)\s*=\s*")
    for path, text in sources.items():
        masked = mask_comments(text)
        assignments = {}
        for match in pattern.finditer(masked):
            assignments.setdefault(match.group(1), (match.start(), match.end()))
        line_starts = [0] + [match.start() + 1 for match in re.finditer("\n", text)]
        index[path] = (text, masked, assignments, line_starts)
    return index


def initializer(sources, target, preferred, assignment_index):
    ordered = list(preferred)
    ordered.extend(path for path in sources if path not in preferred)
    for path in ordered:
        if path not in assignment_index or target not in assignment_index[path][2]:
            continue
        text, masked, targets, line_starts = assignment_index[path]
        start, match_end = targets[target]
        expression = statement_after(text, masked, match_end)
        if expression and "new " in expression:
            return path, expression, bisect_right(line_starts, start)
    return None, "", None


def localized_names(root):
    path = root / "src/main/resources/assets/hbm/lang/en_US.lang"
    names = {}
    if not path.is_file():
        return names
    for line in path.read_text(encoding="utf-8").splitlines():
        if "=" not in line or line.lstrip().startswith("#"):
            continue
        key, value = line.split("=", 1)
        names[key.strip()] = value.strip()
    return names


def source_file(root, source, line=None):
    path = root / source
    if line is None:
        return path.is_file()
    return path.is_file() and line <= len(path.read_text(encoding="utf-8").splitlines())


def texture_resource(root, namespace, texture, kind):
    if not texture:
        return None
    name = texture.split(":", 1)[-1]
    candidates = []
    if name.endswith(".png"):
        candidates.append("src/main/resources/assets/{}/{}".format(namespace, name))
    else:
        if name.startswith("textures/"):
            candidates.append("src/main/resources/assets/{}/{}.png".format(namespace, name))
        else:
            folder = "blocks" if kind == "block" else "items"
            candidates.append("src/main/resources/assets/{}/textures/{}/{}.png".format(namespace, folder, name))
            candidates.append("src/main/resources/assets/{}/textures/{}.png".format(namespace, name))
    for candidate in candidates:
        if (root / candidate).is_file():
            return candidate
    return None


def registry_category(record):
    text = "{} {} {}".format(record.get("field", ""), record.get("class", ""), record.get("name", "")).lower()
    if record["kind"] == "item":
        if re.search(r"grenade|missile|warhead|bomb|weapon|gun|ammo|bullet|turret|shell|launch", text):
            return "weapons-and-ammunition"
        if re.search(r"uranium|plutonium|thorium|fuel|reactor|waste|radiation|radioactive|isotope|rbmk|zirnox", text):
            return "nuclear-materials-and-fuels"
        if re.search(r"armor|armour|hazmat|helmet|boots|leggings|plate.*armor|tool|pickaxe|axe|shovel|wrench|geiger", text):
            return "equipment-and-tools"
        if re.search(r"food|meal|drink|medicine|medical|pill|vaccine|disease|syringe|bandage", text):
            return "food-and-medicine"
        if re.search(r"ingot|nugget|powder|dust|ore|crystal|gem|plate|billet|rod|wire|casing|part|circuit|motor|battery|machine|template|component", text):
            return "materials-and-industry"
        return "other-items"
    if re.search(r"ore|cluster|deposit|bedrock|oil|gas|basalt|gneiss|mineral", text):
        return "ores-and-resources"
    if re.search(r"cable|wire|duct|pipe|conveyor|crane|rail|network|switch", text):
        return "networks-and-transport"
    if re.search(r"machine|reactor|turbine|generator|furnace|tank|pump|battery|capacitor|boiler|centrifuge|assembler|foundry|compressor|refinery", text):
        return "machines-and-industry"
    if re.search(r"block|brick|tile|concrete|glass|scaffold|door|fence|lamp|decor", text):
        return "building-and-decoration"
    return "other-blocks"


def add_registry_record(root, sources, names, records, kind, source, call, target, registry_expression, warnings, assignment_index):
    preferred = [
        source,
        "src/main/java/com/hbm/items/ModItems.java",
        "src/main/java/com/hbm/blocks/ModBlocks.java",
    ]
    init_source, init, init_line = initializer(sources, target, preferred, assignment_index)
    record = {
        "kind": kind,
        "field": target,
        "registry_expression": registry_expression,
        "source": source,
        "line": call["line"],
        "initializer_source": init_source,
        "initializer_line": init_line,
        "initializer": init,
    }
    name_match = re.search(r"\.set(?:Unlocalized|Block)Name\(\s*\"([^\"]+)\"", init)
    record["unlocalized_name"] = name_match.group(1) if name_match else None
    class_match = re.search(r"\bnew\s+([\w.$]+)", init)
    record["class"] = class_match.group(1).split(".")[-1] if class_match else None
    texture_match = re.search(r"\.set(?:Texture|BlockTexture)Name\(\s*\"([^\"]+)\"", init)
    record["texture"] = texture_match.group(1) if texture_match else None
    name_key = "{}.{}.name".format("item" if kind == "item" else "tile", record["unlocalized_name"])
    record["name"] = names.get(name_key)
    record["name_key"] = name_key if record["unlocalized_name"] else None
    record["category"] = registry_category(record)
    record["texture_file"] = None
    if record["texture"]:
        namespace, _, texture = record["texture"].partition(":")
        if not texture:
            namespace, texture = "hbm", namespace
        record["texture_file"] = texture_resource(root, namespace, texture, kind)
    if not init:
        warnings.append("{} registration target '{}' has no static initializer resolved".format(source, target))
    if not record["unlocalized_name"]:
        warnings.append("{}:{} '{}' has no literal setUnlocalizedName/setBlockName".format(source, call["line"], target))
    if not record["name"]:
        warnings.append("{} '{}' lacks an en_US localization match ({})".format(kind, target, name_key))
    records.append(record)


def extract_registry(root, sources, names):
    records = []
    warnings = []
    assignment_index = initializer_index(sources)
    registry_pattern = r"GameRegistry\.register(Item|Block)\s*\("
    for source, text in sources.items():
        for call in calls(text, registry_pattern):
            kind = "item" if call["method"] == "Item" else "block"
            if len(call["args"]) < 2:
                warnings.append("{}:{} registration call has no usable arguments".format(source, call["line"]))
                continue
            target = call["args"][0].strip()
            if not re.fullmatch(r"[A-Za-z_$][\w$]*", target):
                warnings.append("{}:{} dynamic {} registration target: {}".format(source, call["line"], kind, target))
                continue
            context = text[max(0, call["start"] - 180):call["start"]]
            if target == "device" and "executionDevices.values()" in context:
                continue
            registry_expression = call["args"][-1]
            add_registry_record(root, sources, names, records, kind, source, call,
                               target, registry_expression, warnings, assignment_index)

    # ModBlocks registers every non-null restraint Kind from the enum-backed map in one loop.
    block_source = "src/main/java/com/hbm/blocks/ModBlocks.java"
    kind_source = "src/main/java/com/hbm/blocks/machine/BlockRestraintDevice.java"
    if block_source in sources and kind_source in sources:
        block_masked = mask_comments(sources[block_source])
        dynamic_registration = next(
            (entry for entry in calls(sources[block_source], r"GameRegistry\.registerBlock\s*\(")
             if entry["args"] and entry["args"][0] == "device"),
            None,
        )
        expansion = re.search(r"executionDevices\.put\(kind,", block_masked)
        registration_line = dynamic_registration["line"] if dynamic_registration else 2805
        expansion_line = sources[block_source].count("\n", 0, expansion.start()) + 1 if expansion else 1463
        expansion_expression = statement_after(
            sources[block_source], block_masked, expansion.start()) if expansion else ""
        enum_text = mask_comments(sources[kind_source])
        enum_match = re.search(r"enum\s+Kind\s*\{(.*?);", enum_text, re.S)
        if enum_match:
            enum_body = enum_match.group(1) + ";"
            for entry in re.finditer(r"\b([A-Z][A-Z0-9_]*)\s*\(\s*\"([^\"]+)\"\s*,[^)]*\)\s*[,;]", enum_body):
                enum_name, registry_name = entry.group(1), entry.group(2)
                target = "executionDevices.get(Kind.{})".format(enum_name)
                if any(record["kind"] == "block" and record.get("field") == "restraint_{}".format(registry_name)
                       for record in records):
                    continue
                definition_line = sources[kind_source].count(
                    "\n", 0, enum_match.start(1) + entry.start()) + 1
                record = {
                    "kind": "block", "field": "restraint_{}".format(registry_name),
                    "registry_expression": '"{}"'.format(registry_name),
                    "source": block_source, "line": registration_line, "initializer_source": block_source,
                    "initializer_line": expansion_line, "initializer": expansion_expression,
                    "unlocalized_name": registry_name, "class": "BlockRestraintDevice",
                    "texture": None, "name_key": "tile.{}.name".format(registry_name),
                    "name": names.get("tile.{}.name".format(registry_name)),
                    "category": "machines-and-industry", "texture_file": None,
                    "definition_source": kind_source, "definition_line": definition_line,
                }
                records.append(record)

    # Keep registrations with distinct runtime names even when they reuse a local variable name.
    unique = {}
    for record in records:
        registry_name = java_literal(record["registry_expression"])
        identity = (record["kind"], "literal", registry_name) if registry_name else (
            record["kind"], "dynamic", record["source"], record["line"], record["field"])
        if identity in unique:
            warnings.append("duplicate registered name {} '{}'".format(record["kind"], registry_name))
            continue
        unique[identity] = record
    return sorted(unique.values(), key=lambda entry: (entry["kind"], entry["field"].lower())), warnings


def extract_fluids(root, sources):
    source = "src/main/java/com/hbm/inventory/fluid/Fluids.java"
    text = sources.get(source, "")
    masked = mask_comments(text)
    records = []
    pattern = re.compile(r"\b([A-Z][A-Z0-9_]*)\s*=\s*new\s+FluidType\s*\(")
    for match in pattern.finditer(masked):
        opening = masked.find("(", match.start(), match.end())
        closing = matching_paren(masked, opening)
        if closing < 0:
            continue
        end = masked.find(";", closing)
        if end < 0:
            continue
        expression = text[match.start():end].strip()
        args = split_arguments(masked, opening + 1, closing)
        name = java_literal(args[0]) if args else None
        temp = re.search(r"\.setTemp\(\s*(-?[\d_]+(?:\.\d+)?[fFdD]?)\s*\)", expression)
        records.append({
            "field": match.group(1), "name": name or match.group(1),
            "source": source, "line": text.count("\n", 0, match.start()) + 1,
            "expression": expression, "temperature": temp.group(1) if temp else None,
        })
    return records


def extract_entities(sources):
    source = "src/main/java/com/hbm/entity/EntityMappings.java"
    text = sources.get(source, "")
    records = []
    for method, kind in (("addEntity", "Entity"), ("addMob", "Living entity / mob")):
        for call in calls(text, r"\b{}\s*\(".format(method)):
            args = call["args"]
            if len(args) < 2 or not args[0].endswith(".class"):
                continue
            class_name = args[0].replace(".class", "").split(".")[-1]
            registry_name = java_literal(args[1])
            if not registry_name:
                continue
            record = {
                "kind": kind, "class": class_name, "registry_name": registry_name,
                "source": source, "line": call["line"], "code": call["code"],
            }
            if kind == "Entity":
                record["tracking_range"] = args[2] if len(args) > 2 else "not specified here"
            else:
                record["primary_color"] = args[2] if len(args) > 2 else "not specified here"
                record["secondary_color"] = args[3] if len(args) > 3 else "not specified here"
            records.append(record)
    for call in calls(text, r"EntityRegistry\.registerModEntity\s*\("):
        args = call["args"]
        if len(args) < 2 or not args[0].endswith(".class"):
            continue
        registry_name = java_literal(args[1])
        if not registry_name:
            continue
        records.append({
            "kind": "EntityRegistry.registerModEntity", "class": args[0].replace(".class", "").split(".")[-1],
            "registry_name": registry_name, "source": source, "line": call["line"],
            "tracking_range": args[4] if len(args) > 4 else "not specified here",
            "code": call["code"],
        })
    return sorted(records, key=lambda entry: (entry["registry_name"].lower(), entry["class"]))


def extract_recipes(root, sources):
    records = []
    pattern = (
        r"(?:GameRegistry|CraftingManager)\."
        r"(?:addRecipe|addShapelessRecipe|addSmelting|addRecipeAuto|addShapelessAuto|addFuel)"
        r"\s*\(|\brecipes\.(?:add|put|register)\s*\("
    )
    for source, text in sources.items():
        path = Path(source)
        if not (source.startswith("src/main/java/com/hbm/crafting/")
                or source.startswith("src/main/java/com/hbm/inventory/recipes/")
                or path.name == "CraftingManager.java"):
            continue
        for call in calls(text, pattern):
            records.append({
                "owner": path.stem, "source": source, "line": call["line"],
                "code": mask_comments(call["code"]),
            })
    return sorted(records, key=lambda entry: (entry["source"], entry["line"]))


def extract_commands(sources):
    records = []
    for source, text in sources.items():
        if not source.startswith("src/main/java/com/hbm/commands/") and "CommandUnderworld.java" not in source:
            continue
        masked = mask_comments(text)
        if not re.search(r"extends\s+CommandBase", masked):
            continue
        command = re.search(r"getCommandName\s*\(\s*\)\s*\{\s*return\s+\"([^\"]+)\"", masked)
        if command:
            records.append({
                "name": command.group(1), "source": source,
                "line": text.count("\n", 0, command.start()) + 1,
                "usage": re.search(r"getCommandUsage\s*\([^)]*\)\s*\{\s*return\s+\"([^\"]+)\"", masked),
            })
            if records[-1]["usage"]:
                records[-1]["usage"] = records[-1]["usage"].group(1)
            else:
                records[-1]["usage"] = None
    return sorted(records, key=lambda entry: entry["name"])


def extract_config_properties(sources):
    records = []
    method_pattern = r"\bconfig\.(getBoolean|getInt|getFloat|getDouble|getString|getStringList|getIntList|get)\s*\("
    for source, text in sources.items():
        if not source.startswith("src/main/java/com/hbm/config/"):
            continue
        for call in calls(text, method_pattern):
            args = call["args"]
            if not args:
                continue
            key = java_literal(args[0])
            records.append({
                "owner": Path(source).stem, "source": source, "line": call["line"],
                "method": re.search(r"\bconfig\.(\w+)\s*\(", call["code"]).group(1),
                "key": key, "code": call["code"],
            })
    return sorted(records, key=lambda entry: (entry["source"], entry["line"]))


def extract_dimensions(sources):
    source = "src/main/java/com/hbm/dim/SolarSystem.java"
    text = sources.get(source, "")
    masked = mask_comments(text)
    records = []
    for match in re.finditer(r"new\s+CelestialBody\s*\(", masked):
        opening = masked.find("(", match.start(), match.end())
        closing = matching_paren(masked, opening)
        if closing < 0:
            continue
        args = split_arguments(masked, opening + 1, closing)
        if not args:
            continue
        name = java_literal(args[0])
        if not name:
            continue
        dimension = args[1] if len(args) > 1 else None
        line = text.count("\n", 0, match.start()) + 1
        excerpt = text[match.start():closing + 1].strip()
        records.append({
            "name": name, "dimension": dimension,
            "registered_dimension": bool(dimension and ("Dimension" in dimension or dimension == "0")),
            "source": source, "line": line, "constructor": excerpt,
        })
    return sorted(records, key=lambda entry: (entry["name"].lower(), entry["line"]))


def extract_config_sources(sources):
    return sorted(
        (source for source in sources if source.startswith("src/main/java/com/hbm/config/")),
        key=str.lower,
    )


def extract_worldgen_sources(sources):
    return sorted(
        source for source in sources
        if source.startswith("src/main/java/com/hbm/world/")
        or source.startswith("src/main/java/com/hbm/dim/")
    )


def extract_structure_assets(root):
    base = root / "src/main/resources/assets/hbm/structures"
    records = []
    if base.is_dir():
        for path in sorted(p for p in base.rglob("*") if p.is_file()):
            relative = path.relative_to(root).as_posix()
            records.append({
                "path": relative, "name": path.name, "size": path.stat().st_size,
            })
    return records


def render_registry_pages(root, records, output):
    labels = {
        "weapons-and-ammunition": "Weapons and ammunition",
        "nuclear-materials-and-fuels": "Nuclear materials and fuels",
        "equipment-and-tools": "Equipment and tools",
        "food-and-medicine": "Food and medicine",
        "materials-and-industry": "Materials and industry",
        "other-items": "Other items",
        "ores-and-resources": "Ores and resources",
        "networks-and-transport": "Networks and transport",
        "machines-and-industry": "Machines and industry",
        "building-and-decoration": "Building and decoration",
        "other-blocks": "Other blocks",
    }
    for group in ("items", "blocks"):
        kind = "item" if group == "items" else "block"
        category_records = {}
        for record in records:
            if record["kind"] == kind:
                category_records.setdefault(record["category"], []).append(record)
        categories = sorted(category_records, key=lambda key: labels[key].lower())
        lines = [
            "# {} catalog".format(group.title()),
            "",
            "Registered content grouped into player-facing families. Open a family for localized names, available textures, registration facts, and source links. These tables are searchable factual indexes, not gameplay descriptions.",
            "",
            "[Wiki home](../../index.md)",
            "",
            "| Content family | Entries | Reference |",
            "| --- | ---: | --- |",
        ]
        related_guides = {
            "weapons-and-ammunition": "../../manual/nuclear-weapons.md",
            "nuclear-materials-and-fuels": "../../../docs/gameplay/nuclear_industry.md",
            "equipment-and-tools": "../../../docs/gameplay/getting_started.md",
            "food-and-medicine": "../../manual/food-and-biological-systems.md",
            "materials-and-industry": "../../../docs/gameplay/materials.md",
            "ores-and-resources": "../../../docs/gameplay/materials.md",
            "networks-and-transport": "../../../docs/gameplay/power_generation.md",
            "machines-and-industry": "../../../docs/gameplay/manufacturing.md",
        }
        for category in categories:
            label = labels[category]
            page_path = "{}/{}.md".format(group, category)
            for record in category_records[category]:
                record["page"] = page_path
            guide = related_guides.get(category)
            reference = "[gameplay guide]({})".format(guide) if guide else "catalog only"
            lines.append("| {} | {} | [{}]({}) · {} |".format(
                label, len(category_records[category]), label, Path(page_path).name, reference))
        lines.append("")

        for category in categories:
            label = labels[category]
            page = Path("wiki/generated/{}/{}.md".format(group, category))
            category_lines = [
                "# {}: {}".format(group.title(), label),
                "",
                "Factual lookup of registered {} in this family. Localized display names and bundled textures are shown when available. Registration source is linked for verification; the declared class and registration expression are supporting metadata, not a gameplay explanation.".format(group[:-1]),
                "",
                "[{} catalog](index.md)".format(group.title()),
                "",
                "| Icon | Display name | Registry field | Registered expression | Class | Registration | Initialization |",
                "| --- | --- | --- | --- | --- | --- | --- |",
            ]
            for record in sorted(category_records[category], key=lambda entry: (entry["name"] or entry["field"]).lower()):
                texture = ""
                if record.get("texture_file"):
                    image = relative_link(page, root / record["texture_file"])
                    texture = "![icon]({})".format(image)
                registration = line_link(root, page, record["source"], record["line"])
                initialization = line_link(root, page, record["initializer_source"],
                                            record["initializer_line"]) if record.get("initializer_source") else "not resolved"
                if record.get("definition_source"):
                    initialization += " · enum " + line_link(
                        root, page, record["definition_source"], record["definition_line"])
                expression = record["registry_expression"].replace("|", r"\|").replace("`", r"\`").replace("\n", " ")
                category_lines.append("| {} | {} | `{}` | `{}` | `{}` | {} | {} |".format(
                    texture, record["name"] or "localization unconfirmed",
                    record["field"], expression,
                    record["class"] or "not resolved", registration, initialization))
            category_lines.extend(["", "[Wiki home](../../index.md)", ""])
            output[page.relative_to("wiki/generated").as_posix()] = "\n".join(category_lines)
        output["{}/index.md".format(group)] = "\n".join(lines)


def render_fluid_pages(root, records, output):
    page = Path("wiki/generated/fluids/index.md")
    lines = ["# Fluids and gases", "",
             "Declared RTM fluid types, grouped in one factual catalog rather than individual implementation pages. Constructor expressions and temperature values are source data, not independently verified physical units or proof that a recipe is enabled.",
             "", "[Chemistry and fluid production guide](../../../docs/gameplay/chemistry.md)", "",
             "| Fluid | Source field | Explicit temperature | Declaration |", "| --- | --- | --- | --- |"]
    for record in records:
        record["page"] = "fluids/index.md"
        temperature = "`{}`".format(record["temperature"]) if record["temperature"] else "not set here"
        expression = "`{}`".format(record["expression"].replace("|", r"\|").replace("`", r"\`"))
        lines.append("| {} | `{}` | {} | {} · {} |".format(
            record["name"], record["field"], temperature,
            line_link(root, page, record["source"], record["line"]), expression))
    output["fluids/index.md"] = "\n".join(lines)


def render_entity_pages(root, records, output):
    page = Path("wiki/generated/entities/index.md")
    index = ["# Entity roster", "", "Registered entity identities are listed here as factual lookup data. Registration does not establish natural spawning, drops, AI, encounter timing, or boss behavior; see the linked encounter and progression guides for traced player-facing systems.", "", "[Creature and encounter guide](../../manual/creatures-and-encounters.md) · [Gemini progression](../../../docs/configuration.md#gemini-invasion-progression) · [Commands](../../../docs/commands.md)", "", "| Registered name | Declared class | Mapping type | Source registration |", "| --- | --- | --- | --- |"]
    for record in records:
        record["page"] = "entities/index.md"
        index.append("| {} | `{}` | {} | {} |".format(
            record["registry_name"], record["class"], record["kind"],
            line_link(root, page, record["source"], record["line"])))
    output["entities/index.md"] = "\n".join(index)


def render_recipe_pages(root, records, output):
    groups = [
        ("Weapons, ammunition and vehicles", r"weapon|missile|warhead|bomb|ammo|gun|grenade|vehicle|launcher"),
        ("Nuclear fuel and reactors", r"nuclear|reactor|rbmk|zirnox|fuel|isotope|irradiat|silex|fusion|breeder|mineral|rodrecipes|exposurechamber|hadron|cyclotron"),
        ("Chemistry and processing", r"chemical|fluid|chem|centrifuge|electro|refin|petroleum|gas|cryst|compress|liquef|solidfuel"),
        ("Food, medicine and consumables", r"food|consum|medical|medicine|pill|farm|seed|crop|restaurant"),
        ("Metallurgy and material processing", r"material|tool|anvil|press|assembly|assembler|weld|fabricat|solder|arc|armor|smelt|powder|crucible|rotaryfurnace|pyrooven|blastfurnace|solidification|combination"),
    ]
    categorized = {label: [] for label, _ in groups}
    categorized["Specialist and general crafting"] = []
    for record in records:
        text = record["owner"].lower()
        category = next((label for label, pattern in groups if re.search(pattern, text)), "Specialist and general crafting")
        categorized[category].append(record)
        record["page"] = "recipes/{}.md".format(slug(category))
    page = Path("wiki/generated/recipes/index.md")
    lines = ["# Recipe and production source index", "",
             "Static Java recipe-registration expressions grouped by player-facing production family. The expressions are not expanded through runtime loops, helper methods, ore-dictionary resolution, or loaded JSON. For usable ingredient lists and the recipes active on your server, open the in-game recipe viewer and follow the [NEI guide](../../../docs/development/nei_reference.md).",
             "", "[Manufacturing](../../../docs/gameplay/manufacturing.md) · [Chemistry](../../../docs/gameplay/chemistry.md) · [Nuclear industry](../../../docs/gameplay/nuclear_industry.md)", "",
             "| Production family | Expressions | Guide |", "| --- | ---: | --- |"]
    category_guides = {
        "Weapons, ammunition and vehicles": "../../manual/nuclear-weapons.md",
        "Nuclear fuel and reactors": "../../../docs/gameplay/nuclear_industry.md",
        "Chemistry and processing": "../../../docs/gameplay/chemistry.md",
        "Food, medicine and consumables": "../../manual/food-and-biological-systems.md",
        "Metallurgy and material processing": "../../../docs/gameplay/materials.md",
        "Specialist and general crafting": "../../../docs/gameplay/manufacturing.md",
    }
    for category, entries in categorized.items():
        if not entries:
            continue
        category_path = "recipes/{}.md".format(slug(category))
        guide = category_guides[category]
        lines.append("| [{}]({}) | {} | [guide]({}) |".format(
            category, Path(category_path).name, len(entries), guide))
        category_page = Path("wiki/generated") / category_path
        category_lines = [
            "# Recipe expressions: {}".format(category),
            "",
            "Source-level registration calls grouped by production family. A row is not a resolved runtime recipe: symbolic ingredients, generated loops, helper methods, and JSON overrides may change the loaded result. Use the linked guide for process context and NEI for active inputs, outputs, and machine requirements.",
            "",
            "[Recipe index](index.md) · [Production guide]({})".format(guide),
            "",
            "| Source owner | Recipe expression | Registration |",
            "| --- | --- | --- |",
        ]
        for entry in entries:
            expression = entry["code"].replace("|", r"\|").replace("`", r"\`").replace("\n", " ")
            category_lines.append("| `{}` | `{}` | {} |".format(
                entry["owner"], expression,
                line_link(root, category_page, entry["source"], entry["line"])))
        category_lines.append("")
        output[category_path] = "\n".join(category_lines)
    lines.append("")
    output["recipes/index.md"] = "\n".join(lines)


def render_command_catalog(root, records, output):
    rows = []
    for record in records:
        path = Path("wiki/generated/commands/index.md")
        rows.append([
            "`/{}`".format(record["name"]),
            "`{}`".format(record["usage"] or "not statically declared"),
            line_link(root, path, record["source"], record["line"]),
        ])
    introduction = "Command names and usage keys are read from `CommandBase` implementations. Permission checks and side effects remain defined by each command's implementation. See the [player/admin command guide](../../../docs/commands.md)."
    output["commands/index.md"] = render_catalog_index(
        "Command catalog", introduction, ["Command", "Usage translation key", "Source"], rows)


def render_config_catalog(root, records, sources, output):
    grouped = {}
    for record in records:
        grouped.setdefault(record["owner"], []).append(record)
    page = Path("wiki/generated/configuration/index.md")
    lines = ["# Configuration source reference", "",
             "Static `Configuration.get*` calls grouped by configuration area. Literal keys, defaults, bounds, and comments are shown where they are present in the call; loop-generated settings, JSON schemas, migrations, and runtime reload behavior require the player-facing [configuration guide](../../../docs/configuration.md).",
             "", "[Player settings and operations](../../../docs/configuration.md) · [Administrative commands](../../../docs/commands.md)", ""]
    for owner in sorted(sources, key=str.lower):
        entries = grouped.get(Path(owner).stem, [])
        if not entries:
            continue
        lines.extend(["## {} ({} calls)".format(Path(owner).stem, len(entries)), "",
                      "| Property key | API and arguments | Source |",
                      "| --- | --- | --- |"])
        for record in entries:
            code = record["code"].replace("|", r"\|").replace("`", r"\`").replace("\n", " ")
            lines.append("| `{}` | `{}` | {} |".format(
                record["key"] or "dynamic", code,
                line_link(root, page, record["source"], record["line"])))
            record["page"] = "configuration/index.md"
    output["configuration/index.md"] = "\n".join(lines)


def render_dimension_catalog(root, records, output):
    page = Path("wiki/generated/dimensions/index.md")
    lines = ["# Dimensions and celestial bodies", "", "Definitions parsed from the solar-system setup. A body with no dimension expression is a visual/system entry, not proof of a playable world; terrain and travel details belong in the [space travel guide](../../../docs/space-travel.md).", "", "[Space travel guide](../../../docs/space-travel.md)", "", "| Body | Dimension expression | Declared playable dimension | Source |", "| --- | --- | --- | --- |"]
    for record in records:
        body = "yes" if record["registered_dimension"] else "not declared in this constructor"
        expression = record["dimension"] or "none"
        lines.append("| {} | `{}` | {} | {} |".format(
            record["name"], expression, body, line_link(root, page, record["source"], record["line"])))
        record["page"] = "dimensions/index.md"
    lines.extend(["", "[Wiki home](../../index.md)", ""])
    output["dimensions/index.md"] = "\n".join(lines)


def render_source_catalog(root, source_entries, sources, output, category, heading, prefix):
    entries = [source for source in source_entries if source.startswith(prefix)]
    index = ["# {} — technical source map".format(heading), "", "This is a technical navigation aid, not player documentation. The linked gameplay guides explain actual operating behavior; source presence alone does not establish that a feature is enabled or encountered in every world.", "", "| Source path | Size |", "| --- | ---: |"]
    for source in entries:
        page = Path("wiki/generated/{}/index.md".format(category))
        index.append("| {} | {} lines · {} |".format(
            line_link(root, page, source, 1), len(sources[source].splitlines()), category))
    index.extend(["", "[Wiki home](../../index.md)", ""])
    output["{}/index.md".format(category)] = "\n".join(index)


def render_structure_catalog(root, records, output):
    page = Path("wiki/generated/structures/index.md")
    lines = ["# Structure resource reference", "", "Bundled structure assets are listed by path and file size. Binary NBT payloads are not decoded by this deterministic source-only generator; filenames do not establish where or when structures generate.", "", "| Resource | Bytes |", "| --- | ---: |"]
    for record in records:
        asset_link = relative_link(page, root / record["path"])
        lines.append("| [{}]({}) | {} |".format(record["path"], asset_link, record["size"]))
    lines.extend(["", "[Wiki home](../../index.md)", ""])
    output["structures/index.md"] = "\n".join(lines)


def extract_all(root):
    sources = read_java(root)
    names = localized_names(root)
    registry, warnings = extract_registry(root, sources, names)
    return {
        "sources": sources,
        "registry": registry,
        "fluids": extract_fluids(root, sources),
        "entities": extract_entities(sources),
        "recipes": extract_recipes(root, sources),
        "commands": extract_commands(sources),
        "config_properties": extract_config_properties(sources),
        "config_sources": extract_config_sources(sources),
        "dimensions": extract_dimensions(sources),
        "worldgen_sources": extract_worldgen_sources(sources),
        "structures": extract_structure_assets(root),
        "warnings": warnings,
    }


def render_all(root, data):
    output = {}
    render_registry_pages(root, data["registry"], output)
    render_fluid_pages(root, data["fluids"], output)
    render_entity_pages(root, data["entities"], output)
    render_recipe_pages(root, data["recipes"], output)
    render_command_catalog(root, data["commands"], output)
    render_config_catalog(root, data["config_properties"], data["config_sources"], output)
    render_dimension_catalog(root, data["dimensions"], output)
    render_source_catalog(root, data["worldgen_sources"], data["sources"], output, "worldgen", "World generation and biome source", "src/main/java/com/hbm/world/")
    render_source_catalog(root, data["worldgen_sources"], data["sources"], output, "space-sources", "Space source", "src/main/java/com/hbm/dim/")
    render_structure_catalog(root, data["structures"], output)
    return output
