# Wiki generator

The generator is deterministic and uses only the Python standard library. The Gradle entry points are `generateWiki` and `validateWiki`; run the legacy wrapper with the repository-supported JDK 8. Neither task changes gameplay files or contacts remote services.

## Layout

- `common.py` contains RTM-independent Markdown tables/templates, relative links, manifest-owned output, search indexing, and repository-local link validation. Reuse these helpers for other mod projects.
- `rtm_extract.py` contains RTM-specific source discovery and parsing for registrations, language, recipes, fluids, entities, commands, configuration, dimensions, and source/resource indexes. Its output is grouped into aggregate factual catalogs; it does not create one page per class or entry.
- `generate_wiki.py` connects extraction, generated navigation/search data, and validation. `FEATURE_GUIDES` defines required player-facing coverage separately from source extraction counts.
- `wiki/manual/` is hand-maintained and contains source-traced explanations. Existing `docs/` guides remain canonical where linked. Regeneration writes `wiki/index.md` and only manifest-listed files beneath `wiki/generated/`.

## Factual scope

The extractor reads checked-in Java and resource files. It does not initialize Forge, evaluate Java expressions, launch a game, download data, or infer gameplay. Recipe expressions are transcribed from source; dynamic loops and server-loaded recipe overrides are not represented as fully evaluated runtime recipes. Unresolved source metadata is reported separately from feature-guide coverage. Extend the RTM adapter when a new authoritative registration format is introduced, and add generic functionality to `common.py` only when it is reusable by another mod.

Run `python tools/wiki/generate_wiki.py --validate` to validate without writing. Validation checks guide-specific word/topic thresholds, empty and known-placeholder pages, unresolved item/block registration targets, generated freshness/manifest coverage, local links, and line-number source references. Registration counts are factual catalog statistics, not documentation coverage.
