# Immersive Nature

Forge 1.20.1 mod that makes the world feel alive: weathering, falling leaves, ash, water erosion and nature slowly reclaiming the land.

## Built from
| Mod | Author | License | What was taken |
|---|---|---|---|
| [Immersive Weathering](https://github.com/Silversmith-Mods/Immersive-Weathering) | Ordana, MehVahdJukaar, Keybounce | LGPL-3.0 | base of the mod |
| [Water Erosion](https://github.com/13rac1/Minecraft-Water-Erosion) | 13rac1 | GPL-3.0 | water erosion (`erosion` package) |
| [Overgrowth](https://github.com/ldtteam/Overgrowth) | ldtteam | GPL-3.0 (per its mods.toml) | ideas only: its world decay/overgrowth mechanics were rewritten as our own block growths |
| [Moonlight Lib](https://github.com/MehVahdJukaar/Moonlight) | MehVahdJukaar | GPL-3.0 | parts ported so the mod no longer needs it: wood and leaves type detection (`lib`), generated data and textures (`dynamicpack`), config file loading (`configs`), the falling block entity and renderer |
| [Kiwi](https://github.com/Snownee/Kiwi) | Snownee | MIT | the block entity sync base class of the snow blocks (`snow/block/entity/SyncedBlockEntity`) |
| [Better Burning](https://www.curseforge.com/minecraft/mc-mods/better-burning) | Darkhax | LGPL-2.1 | idea only: water bottles put fire out, punching fire hurts (`events/FireEvents`) |
| [Fire Arrows Ignite Fire](https://www.curseforge.com/minecraft/mc-mods/fire-arrows-ignite-fire) | Mars | MIT | idea only: burning arrows light fire where they hit (`events/FireEvents`) |
| [Ignition](https://www.curseforge.com/minecraft/mc-mods/ignition) | Mrbysco | MIT | idea only: torches, campfires, furnaces and candles set flammable blocks on fire (`IgniteGrowth`) |
| [Unlit Campfire](https://www.curseforge.com/minecraft/mc-mods/unlit-campfire) | Cech12 | MIT | idea only: campfires are placed unlit and burn fuel (`blocks/campfire/CampfireFuel`) |
| [Serene Seasons Fix](https://www.curseforge.com/minecraft/mc-mods/serene-seasons-fix) | Oros | MIT | idea only: the season follows the world time, seasons only in whitelisted dimensions, season time commands (`seasons/`) |
| [Serene Seasons Plus](https://www.curseforge.com/minecraft/mc-mods/serene-seasons-plus) | Gabou | All rights reserved | idea only, no code: snow memory, snow drifting under roofs, warm season melting (`snow/memory/`) |
| [Snow! Real Magic](https://github.com/Snownee/SnowRealMagic) | Snownee | MIT | whole mod, merged into mod id `immersive_nature` (`com.immersive_nature.snow`) |
| [Flowing Fluids](https://github.com/Traben-0/flowing_fluids) | Traben | LGPL-3.0 | whole mod 1.0.8, merged into mod id `immersive_nature` (`com.immersive_nature.fluids`) |

Own reimplementation (no code copied): rain water gathering on the ground, an idea from
[Rain Water Fixed](https://www.curseforge.com/minecraft/mc-mods/rain-water-fixed) by Link15 (`forge/rainwater`),
and desire paths (grass wearing down where you walk), an idea from
[Desire Paths](https://www.curseforge.com/minecraft/mc-mods/desire-path) by Insane96MCP (`forge/desirepaths`).

Optional compatibility (no code copied): Dynamic Trees.
Required: [Serene Seasons](https://www.curseforge.com/minecraft/mc-mods/serene-seasons) 9.1.0.3 or newer (and its GlitchCore).

## License
GPL-3.0-or-later, including all original code (see `LICENSE`). Original licenses of the included mods are in `licenses/`.
Modified files carry a note saying where they come from.
