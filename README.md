# Vision Mods

In-game mods for **Vision Client**, FIRE's Minecraft client. This repository
holds the rebranded source trees of the mods Vision Client ships in-game,
plus the bundle/data storage that tells the launcher what to download.

The rebrand is display-only: in-game names, config titles, keybind labels,
notifications, and brand artwork say Vision, while mod IDs, package names,
config file names, and lang keys are unchanged. That means the Vision Config
jar is a drop-in replacement for OneConfig — the satellite mods' runtime
dependency on `oneconfigv1` is satisfied by our jar, with no code changes
needed in the satellites.

## Mods

| Upstream (Polyfrost) | Vision name | Source tree | What it is |
|---|---|---|---|
| [OneConfig](https://github.com/Polyfrost/OneConfig) | **Vision Config** (client branding: Vision Client) | `src/OneConfig-1` | Config/HUD framework every other mod builds on |
| [Chatting](https://github.com/Polyfrost/Chatting) | **Vision Chat** | `src/Chatting-main` | Chat tabs, buttons, and chat HUD |
| [EvergreenHUD](https://modrinth.com/mod/evergreenhud) | **Vision HUD** | `src/EvergreenHUD-oneconfig` | ~40 HUD elements for the HUD editor |
| [PolyCrosshair](https://github.com/Polyfrost/PolyCrosshair) | **Vision Crosshair** | `src/PolyCrosshair-main` | Customizable crosshair |
| [PolyNametag](https://github.com/Polyfrost/PolyNametag) | **Vision Nametag** | `src/PolyNametag-main` | Customizable nametags |
| [PolyTime](https://github.com/Polyfrost/PolyTime) | **Vision Time** | `src/PolyTime-main` | In-game / real-life time HUD |
| [ColorSaturation](https://github.com/Polyfrost/ColorSaturation) | **Vision Color Saturation** | `src/ColorSaturation-main` | Screen color saturation controls |
| [DamageTint](https://github.com/Polyfrost/DamageTint) | **Vision Damage Tint** | `src/DamageTint-main` | Customizable damage vignette/tint |
| [SmartSearch](https://github.com/Polyfrost/SmartSearch) | **Vision Smart Search** | `src/SmartSearch-main` | Semantic search over settings/mods (single plain Fabric build, no stonecutter node; only the fabric jar is collected) |
| [PolyCompose](https://github.com/Polyfrost/PolyCompose) | **Vision Compose** | `src/PolyCompose-main` | Compose UI library other mods render with (no OneConfig dependency) |
| [PolyBlur](https://github.com/Polyfrost/PolyBlur) | **Vision Blur** | `src/PolyBlur-main` | Motion blur |
| [VanillaHUD](https://github.com/Polyfrost/VanillaHUD) | **Vision Vanilla HUD** | `src/VanillaHUD-main` | Customizable vanilla HUD elements (bossbar, scoreboard, tab list, …) |
| [BehindYouV3](https://github.com/Polyfrost/BehindYouV3) | **Vision Behind You** | `src/BehindYouV3-main` (upstream branch `3.x`) | Look behind you (SnapLook) |
| [CrashPatch](https://github.com/Polyfrost/CrashPatch) | **Vision Crash Patch** | `src/CrashPatch-main` | Crash recovery screen instead of the game closing |
| [PolyHitbox](https://github.com/Polyfrost/PolyHitbox) | **Vision Hitbox** | `src/PolyHitbox-main` | Customizable entity hitbox rendering |
| [PolyWeather](https://github.com/Polyfrost/PolyWeather) | **Vision Weather** | `src/PolyWeather-main` | Weather/time changer |
| [DataStorageV2](https://github.com/Polyfrost/DataStorageV2) | Vision Client bundle data | `src/DataStorageV2-main` | Packwiz bundle definitions (`.mrpacks`) and launcher data served to Vision Client |
| [PolyPlus](https://github.com/Polyfrost/PolyPlus) | **Vision Plus** | `src/PolyPlus-main` | In-game menu / lobby / cosmetics / social (the big one: ~1,400 source files). Its Epic EOS native libraries, lobby music, and legacy lobby scenes are fetched from upstream PolyPlus at build time instead of bundled — see Binary assets below |

## License and attribution

These mods are forks of open-source work by [Polyfrost](https://github.com/Polyfrost)
(<https://polyfrost.org>) and its contributors. All upstream `LICENSE` files
are kept intact in each source tree, author credits still name Polyfrost, and
`sources`/`issues` metadata still points upstream:

- **OneConfig** is licensed under the GNU Lesser General Public License v3
  (LGPL-3.0) with Polyfrost's Additional Terms; the Vision Config build keeps
  the required attribution ("Powered by OneConfig by Polyfrost") and does not
  use OneConfig/Polyfrost branding as the product name.
- **Chatting, EvergreenHUD, PolyCrosshair, PolyNametag, PolyTime,
  ColorSaturation, SmartSearch, PolyPlus, PolyBlur, VanillaHUD,
  BehindYouV3, CrashPatch, PolyHitbox, PolyWeather, and
  DataStorageV2** are
  licensed under the GNU General Public License v3 (GPL-3.0).
- **DamageTint** is licensed under the GNU Lesser General Public
  License v3 (LGPL-3.0).
- **PolyCompose** is licensed under the LGPL-3.0 with Polyfrost's
  Additional Terms, kept the same way as OneConfig: attribution
  retained ("Powered by PolyCompose by Polyfrost"), product name
  rebranded.

Vision Client and Vision Mods are distributed under those same terms: the
source in this repository is the corresponding source for the jars Vision
Client ships. If you redistribute these mods or a modified version, keep the
license files and attribution, and offer your source under the same license.

## Building

Jars are built in CI, not committed to this repository. The GitHub Actions
workflow at `.github/workflows/vision-mods-build.yml`:

1. Checks out this repo.
2. **Restores the binary assets** (see below).
3. Sets up JDK 25 (Temurin) and caches Gradle.
4. Builds Vision Config first
   (`src/OneConfig-1`: `./gradlew :minecraft:26.2-fabric:build -x test`),
   then each satellite mod (`./gradlew :26.2:build -x test`).
5. **Fetches the batch-B upstream binaries** (gradle wrappers, mod icons,
   PolyCompose's Inter fonts — see Binary assets below), then builds
   Vision Time, Vision Color Saturation, and Vision Damage Tint
   (`./gradlew :26.2:build -x test` in each tree), Vision Smart Search
   (`src/SmartSearch-main`: plain `./gradlew :build -x test` — it has no
   stonecutter 26.2 node and builds against Minecraft 26.4.1, with the
   one jar published as compatible with 1.21.1–26.4.1), and Vision
   Compose (`src/PolyCompose-main`: `./gradlew :26.2-fabric:build -x test`).
6. Builds the phase-2 mods — Vision Blur, Vision Vanilla HUD,
   Vision Behind You, Vision Crash Patch, Vision Hitbox, and
   Vision Weather (each `./gradlew :26.2:build -x test` in its tree;
   their gradle wrappers and icons are in the binary bundle).
7. **Fetches the Vision Plus upstream binaries** (EOS natives, lobby music,
   legacy lobby scenes) from the upstream PolyPlus repo, then builds
   Vision Plus (`src/PolyPlus-main`: `./gradlew :26.2-fabric:build -x test` —
   note this tree's and PolyCompose's stonecutter versions are named
   `26.2-fabric`, unlike the satellites' plain `26.2`).
8. Collects the jars from `*/build/libs/` (excluding `-sources`, `-dev`,
   `-shadow`, and SmartSearch's `-ornithe` variant jar) into the
   `vision-mods-26.2-jars` workflow artifact.

The satellite mods compile against the OneConfig API from Polyfrost's Maven
repository; at runtime the Vision Config jar satisfies their `oneconfigv1`
dependency. Built jars are published as GitHub Release assets, and the
DataStorageV2 bundle entries are pointed at those Release URLs so Vision
Client instances download Vision jars instead of upstream ones.

To build locally you need JDK 25 and network access for Gradle to download
Loom/Kotlin/Minecraft artifacts; run the same `./gradlew` commands as the
workflow from each tree under `src/` (restore the binary assets and fetch
the batch-B and Vision Plus upstream binaries first).

## Binary assets

Binary files (mod icons, version artwork, `gradle-wrapper.jar` files, UI
sounds, Vision Plus artwork/scenes/font) are not stored as loose files in
this repo. They travel in a base64 bundle at the repo root —
`vision-mods-assets.zip.b64.part0` … `part9` — and `ASSETS-MANIFEST.txt`
lists every bundled path, the zip's SHA-256, and what was deliberately
left out or fetched instead. Restore them before building:

```sh
cat vision-mods-assets.zip.b64.part* | base64 -d > /tmp/vision-mods-assets.zip
unzip -o /tmp/vision-mods-assets.zip
```

**Fetched at build time, not bundled:** the bundle is kept at exactly
10 parts (part size grows as binaries are added), so the batch-B mods' 12 build-needed
binaries — 5 `gradle-wrapper.jar` files, the Vision Time / Vision Color
Saturation / Vision Damage Tint icon PNGs, and PolyCompose's 4 Inter
TTF fonts (~1.6 MB total) — are downloaded by the workflow from
`raw.githubusercontent.com/Polyfrost/<Repo>/<branch>/…` right before
building those mods (SmartSearch's branch is `master`, the other four
are `main`), and their SHA-256 sums are printed in the log (reference
hashes are in the manifest). Their `.github` README screenshot GIFs are
left out of staging permanently.

17 Vision Plus files are also too big
for the bundle — the Epic EOS native libraries (~96 MB of proprietary SDK
redistributables: Windows/Linux/macOS plus the xaudio2 redist), the lobby
music (9 OGG files, ~9 MB), and the 4 legacy lobby scenes (only used by
the 1.8.9 Ornithe build; the 26.2 jar excludes them). Upstream PolyPlus
has no Gradle task that downloads these; they are checked into its repo
under `src/main/resources/` and packaged into the jar from there. The
workflow therefore downloads them from
`raw.githubusercontent.com/Polyfrost/PolyPlus/main/…` into
`src/PolyPlus-main/` right before building Vision Plus, and prints their
SHA-256 sums in the log (reference hashes are in the manifest). Without
them the build still succeeds, but the jar would have no EOS voice /
host-world P2P, no lobby music, and no legacy scenes — so if upstream
ever moves those files, the fetch step fails loudly instead of shipping
a silently incomplete jar. For a local Vision Plus build, run the same
fetch commands from the workflow, or copy the 17 files from an upstream
PolyPlus checkout.

Left out of staging entirely to keep the bundle small (see the manifest
for the full list): upstream README screenshot GIFs (including Vision
Time's and Vision Color Saturation's), the 14 MB smart-search embedding
cache, and OneConfig's ambient sound pack, which the mod downloads at
runtime instead of packaging in the jar. Vision Plus has no README GIFs;
everything else in its tree is either text in `src/PolyPlus-main`, in
the bundle, or in the fetched list above. Likewise everything in the
batch-B trees is either text in `src/<Tree>`, fetched as listed above,
or an excluded README GIF. The phase-2 trees (PolyBlur, VanillaHUD,
BehindYouV3, CrashPatch, PolyHitbox, PolyWeather) are the same except
their 11 build-needed binaries (6 gradle wrappers, 5 icon PNGs;
PolyHitbox's icon is an SVG and stays as text) are in the bundle.
