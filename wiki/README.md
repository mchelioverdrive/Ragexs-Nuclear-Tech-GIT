# Ragex's Nuclear Tech Mod wiki

Open the [wiki index](index.md). It is organized around gameplay features, with generated aggregate catalogs under `generated/` and source-traced manual pages under `manual/`. The [coverage report](generated/coverage.md) checks curated feature-guide slots and reports source extraction separately.

The wiki is local documentation, not a separately published GitHub Wiki. It targets the repository's Minecraft Forge 1.7.10 version. Install instructions, required runtime, compatibility notes, and development dependencies are in the [project README](../README.md#installation).

Regenerate with `gradlew generateWiki` (Windows: `gradlew.bat generateWiki`) and check with `gradlew validateWiki` (`gradlew.bat validateWiki`). Python 3 is required for these documentation tasks; no Python packages or external services are used. The generator updates only `wiki/index.md` and files it owns in `wiki/generated/`, preserving this file and all manually maintained explanations.
