"""Reusable, dependency-free helpers for source-driven Markdown documentation."""

import json
import os
import re
from pathlib import Path
from string import Template


LINK_RE = re.compile(r"!?\[[^\]]*\]\(([^)]+)\)")


def slug(value):
    value = value.lower().replace("'", "")
    value = re.sub(r"[^a-z0-9._-]+", "-", value).strip("-")
    return value or "entry"


def markdown_cell(value):
    return str(value).replace("|", r"\|").replace("\r", " ").replace("\n", " ")


def markdown_table(headers, rows):
    lines = [
        "| " + " | ".join(markdown_cell(value) for value in headers) + " |",
        "| " + " | ".join("---" for _ in headers) + " |",
    ]
    lines.extend("| " + " | ".join(markdown_cell(value) for value in row) + " |" for row in rows)
    return "\n".join(lines)


def relative_link(from_file, target_file):
    return Path(os.path.relpath(str(target_file), str(from_file.parent))).as_posix()


def source_link(root, from_file, source, line=None, label=None):
    target = root / source
    href = relative_link(from_file, target)
    if line is not None:
        href += "#L{}".format(line)
    return "[{}]({})".format(label or source, href)


def json_text(value):
    return json.dumps(value, ensure_ascii=False, sort_keys=True, indent=2) + "\n"


def render_template(template_path, values):
    """Render a shared Markdown template; missing placeholders are errors."""
    return Template(Path(template_path).read_text(encoding="utf-8")).substitute(values)


def render_catalog_index(title, introduction, headers, rows):
    return "\n".join([
        "# {}".format(title),
        "",
        introduction,
        "",
        markdown_table(headers, rows),
        "",
    ])


def search_index(entries):
    entries = sorted(entries, key=lambda entry: (
        entry.get("type", ""), entry.get("name", "").lower(), entry.get("id", "").lower()))
    return {"schema": 1, "entries": entries}


def write_generated(root, output_files):
    """Write only files owned by the generated tree; preserve all manual pages."""
    generated_root = root / "wiki" / "generated"
    manifest_path = generated_root / "_manifest.json"
    previous = []
    if manifest_path.is_file():
        try:
            previous = json.loads(manifest_path.read_text(encoding="utf-8")).get("files", [])
        except (ValueError, OSError):
            previous = []

    normalized = {}
    for relative, content in output_files.items():
        relative = Path(relative)
        if relative.is_absolute() or ".." in relative.parts or relative.name == "_manifest.json":
            raise ValueError("Invalid generated path: {}".format(relative))
        normalized[relative.as_posix()] = content.rstrip() + "\n"

    current = sorted(normalized)
    for stale in previous:
        stale_path = Path(stale)
        if stale in normalized or stale_path.is_absolute() or ".." in stale_path.parts:
            continue
        path = generated_root / stale_path
        if path.is_file():
            path.unlink()
    for relative in current:
        path = generated_root / Path(relative)
        path.parent.mkdir(parents=True, exist_ok=True)
        content = normalized[relative]
        if not path.is_file() or path.read_text(encoding="utf-8") != content:
            with path.open("w", encoding="utf-8", newline="\n") as stream:
                stream.write(content)
    manifest = {"files": current}
    generated_root.mkdir(parents=True, exist_ok=True)
    with manifest_path.open("w", encoding="utf-8", newline="\n") as stream:
        stream.write(json_text(manifest))


def validate_markdown_links(root, wiki_root):
    """Return repository-local Markdown link failures for files under wiki/."""
    errors = []
    for markdown in sorted(wiki_root.rglob("*.md")):
        text = markdown.read_text(encoding="utf-8")
        for raw in LINK_RE.findall(text):
            href = raw.strip().split()[0].strip("<>")
            if not href or href.startswith(("https://", "http://", "mailto:", "data:")):
                continue
            destination, _, fragment = href.partition("#")
            if not destination:
                target = markdown
            else:
                target = (markdown.parent / destination.split("?", 1)[0]).resolve()
            try:
                target.relative_to(root.resolve())
            except ValueError:
                errors.append("{}: link escapes repository: {}".format(markdown.relative_to(root), href))
                continue
            if not target.is_file():
                errors.append("{}: missing target {}".format(markdown.relative_to(root), href))
                continue
            if re.fullmatch(r"L\d+", fragment):
                line_number = int(fragment[1:])
                if line_number < 1 or line_number > len(target.read_text(encoding="utf-8").splitlines()):
                    errors.append("{}: source line out of range in {}".format(
                        markdown.relative_to(root), href))
                continue
            if not fragment or target.suffix.lower() != ".md":
                continue
            headings = set()
            for heading in re.findall(r"(?m)^#{1,6}\s+(.+?)\s*#*\s*$", target.read_text(encoding="utf-8")):
                base = heading.lower().replace("`", "")
                base = re.sub(r"[^\w -]", "", base, flags=re.UNICODE)
                base = re.sub(r"\s+", "-", base.strip())
                candidate = base
                suffix = 1
                while candidate in headings:
                    suffix += 1
                    candidate = "{}-{}".format(base, suffix)
                headings.add(candidate)
            if fragment not in headings:
                errors.append("{}: missing heading #{} in {}".format(
                    markdown.relative_to(root), fragment, target.relative_to(root)))
    return errors


def validate_source_references(root, files):
    errors = []
    for relative, content in files.items():
        for source, line in re.findall(r"\[\[source:([^#\]]+)#L(\d+)\]\]", content):
            path = root / source
            if not path.is_file():
                errors.append("{}: missing source {}".format(relative, source))
                continue
            if int(line) > len(path.read_text(encoding="utf-8").splitlines()):
                errors.append("{}: source line out of range: {}:{}".format(relative, source, line))
    return errors
