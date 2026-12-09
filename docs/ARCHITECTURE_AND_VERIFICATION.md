# OmniAscension - Architecture, Provenance, and Verification

## Development Provenance

Consolidates five character-build progression systems designed for our OmniSMP RPG server since July 2026 (`OmniInsignia`, `OmniBloodPact`, `OmniRelic`, `OmniStatTome`, `OmniLoadouts`) into a unified `/ascension` suite.

## Module Architecture

Independent toggleable modules under `com.salyvn.omniascension.*`: `insignia` (milestone crests & slot caps), `bloodpact` (clamped risk-reward pacts), `relic` (active cooldown artifacts), `stattome` (permanent bounded stat upgrades), `loadout` (lossless inventory presets), and `store` (autosaved persistence).

## Concurrency, Folia Safety, and Persistence

Folia-supported (`folia-supported: true`), clamped health penalty floors preventing fatal attribute math, strict inventory slot validation during loadout swaps, and atomic player storage.

## Project Icon Asset

The project icon (`assets/icon_3d.png`) is a deterministic 3D orthographic isometric render created in Blender 5.0.1 (`BLENDER_EEVEE`, `Closest` nearest-neighbor pixel filtering) using standard Minecraft 1.21.4 block and extruded 3D item geometry. Zero generative AI image models were used.

## Automated Testing and Live Verification

Verified with JUnit 5 domain suites (`OmniAscensionTest`, `AscensionDomainEdgeTest`), `./gradlew test shadowJar`, strict bytecode audit (0 Folia/I/O errors), and full 05:45 live Paper 1.21.4 walkthrough.

- Public Source Repository: https://github.com/Omnisamp/OmniAscension
- 3D Blender Icon Asset: https://github.com/Omnisamp/OmniAscension/blob/main/assets/icon_3d.png
- Live Paper 1.21.4 Gameplay Walkthrough: https://omnisamp.github.io/omni-media/videos/omniascension_showcase.mp4?v=4
