# CrynaArmorBridge

Java 25 / Paper 26.4 plugin foundation for auditing custom-content packs and preparing a Java-to-Bedrock compatibility workflow.

## Important compatibility note

Geyser does **not** convert Java resource packs or generate custom item mappings automatically. A Bedrock resource pack plus Geyser custom mappings (or a Geyser extension) is required. Arbitrary Java models, armor geometry, shaders, predicates, and plugin-specific formats cannot be universally converted without format-specific rules and validation. This initial build is an honest working foundation: it detects integrations, inventories imported pack files, and writes a scan report. It does not yet perform model conversion or automatically deliver packs.

## Build

Requires JDK 25 and Maven 3.9+:

```bash
mvn -U clean package
```

Artifact: `target/CrynaArmorBridge-1.0.0.jar`

GitHub Actions builds it on push, pull request, or manual workflow dispatch. Download the JAR from the workflow run's **Artifacts** section.

## Install

1. Use a Paper 26.4 server running Java 25.
2. Install Geyser and Floodgate if Bedrock players connect through them.
3. Put the JAR in `plugins/` and restart.
4. Put exported `.zip`, `.jar`, `.mcpack`, `.json`, or `.png` pack files in `plugins/CrynaArmorBridge/imports/`.
5. Run `/cab scan`; inspect `plugins/CrynaArmorBridge/output/scan-report.txt`.
6. Run `/cab status` to see detected integrations.

Commands: `/cab scan`, `/cab status`, `/cab reload` (alias `/crynaarmorbridge`). Permission: `crynaarmorbridge.admin` (OP by default).

## Pack layout starter

`bedrock-pack/` is a starter directory for a separately-authored Bedrock pack. Add a valid Bedrock `manifest.json`, textures, attachables, and Geyser mappings only after matching them to the source Java item/model identifiers. Do not ship an empty or incomplete pack to players.

## Integrations

- Geyser/Floodgate: detected by plugin name only in this initial version.
- ItemsAdder/Oraxen/Nexo: detected by plugin name only. Their pack formats and APIs differ; format-specific adapters are not implemented yet.

## Target API

Paper Maven metadata uses the 26.4.1 build line and Java 25 toolchain. If Paper changes its API/build metadata, update the dependency version in `pom.xml` to the exact published build.
