# Credits

Mod icon: `antique_atlas_reborn.png` by AxosotleLabs.

Antique Atlas Reborn is a fork of **Antique Atlas** by Hunternif and of **Antique Atlas 4** by Sisby folk and contributors.

## Textures

Textures are created by **Hunternif** and **lumiscosity**, with compositing by **Sisby folk**,
and are licensed under [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/).

Assets taken from [sleepingdragoninn/antique-atlas](https://github.com/sleepingdragoninn/antique-atlas/tree/1.20):

- `assets/minecraft/textures/atlas/dimension/overworld.png`, `the_nether.png`, `the_end.png` — dimension icons (Hunternif)
- `assets/antique_atlas_reborn/textures/gui/bookmark_bottom.png` — dimension bookmark (Hunternif)
- `assets/antique_atlas_reborn/textures/gui/icons/unknown.png` — fallback dimension icon (Hunternif)

Structure tile textures (`textures/atlas/tile/structure/**`), structure marker textures
(`textures/atlas/marker/structure/**`) and structure provider definitions (`assets/minecraft/atlas/structure/**`)
come from [sisby-folk/antique-atlas](https://github.com/sisby-folk/antique-atlas/tree/1.21)
(textures — CC BY-NC-SA 4.0, data — LGPLv3).

Per-texture attribution follows the upstream `CREDITS` file.

The compass rose `assets/antique_atlas_reborn/textures/gui/compass_rose.png` is taken from
[Azimuth](https://github.com/AxosotleLabs/azimuth) by **AxosotleLabs** — a mod by the same author.

## Pale Garden

The Pale Garden tiles (`textures/atlas/tile/biome/woodland/forest/pale/*`) are derived from the dark forest tiles
(hollow, light crowns with hanging moss) and follow the license of the source textures.

## Minecraft 26.x

Tiles and markers for content added in Minecraft 26.x are original art for Antique Atlas Reborn:
the Sulfur Caves cave tile (`textures/atlas/tile/biome/cave/sulfur_caves.png`)
and the abandoned camp marker (`textures/atlas/marker/structure/abandoned_camp.png`).
The Dappled Forest reuses the existing forest tiles.

## Twilight Forest compatibility

The Twilight Forest icons are original art drawn for Antique Atlas Reborn:
the dimension icon `assets/twilightforest/textures/atlas/dimension/twilight_forest.png` and the generic dimension silhouette
`assets/antique_atlas_reborn/textures/gui/icons/unknown_dimension.png`.
The dimension id is taken from
[Twilight Forest](https://github.com/TeamTwilight/twilightforest/tree/1.21.1) by **TeamTwilight**; no Twilight Forest assets are included.
The Magic Atlas shows Twilight Forest landmarks with the magic map icons (`twilightforest:textures/map/decorations/*`)
and structure names of the installed Twilight Forest mod; they are read at runtime and are not bundled.

## Diorama compatibility

The "Diorama" atlas style draws the explored land with the renderer of the installed
[Diorama](https://modrinth.com/mod/diorama-map) mod by **SunkenInTime** (Dara Adedeji),
[source](https://github.com/SunkenInTime/minecraft-orthogonal-map), MIT License.
Diorama is an optional dependency: its code and assets are not included in Antique Atlas Reborn and no Diorama code is copied;
the atlas calls the installed mod at runtime (`compat/DioramaCompat`) and turns Diorama's own minimap, map screen and key bindings off.
The watercolour shaders (`shaders/core/diorama_ink.*`, `shaders/core/diorama_blit.*`) are original work for Antique Atlas Reborn.

## Fabric

On Fabric the atlas slot is provided by the required [Accessories](https://modrinth.com/mod/accessories) mod
by **wisp-forest** (MIT License) up to 1.21.1, and by [Trinkets](https://modrinth.com/mod/trinkets-updated) from 1.21.11;
the slot is declared by data files of Antique Atlas Reborn
(`data/antique_atlas_reborn/accessories/**`, `data/accessories/tags/item/atlas.json`), no Accessories or Trinkets code is included.
On Forge and NeoForge the slot is provided by the required [Curios API](https://modrinth.com/mod/curios).
The slot icon `assets/antique_atlas_reborn/textures/gui/slot/atlas.png` is the same original icon as the Curios slot icon.
The settings button in [Mod Menu](https://modrinth.com/mod/modmenu) by **TerraformersMC** (MIT License) is optional;
no Mod Menu code is included, the settings screen is part of Antique Atlas Reborn.
