# Immersive Nature changelog

## 1.8.0
### Added
- `/immersive_nature stats [seconds]` (operators): measures for 30 seconds (or the given 5-600) how much server time each part of the mod takes: random ticks of chunks, blocks and fluids, water and lava flowing, fluid interactions, water erosion, block growths, growths under the sky, Overgrowth, snow weather, rain water and desire paths, in ms per second, share of the tick time, calls per second and time per call. The result is a few short lines in English, sent to the one who ran it and written to the server log; it also says when automatic performance has shortened the water flow distance.

### Fixed
- Lava and water with Flowing Fluids levels: lava with all 8 levels hardens into obsidian when it touches water, lava with fewer levels into stone (was cobblestone). Each time lava hardens against water it uses up 1 level of that water and the rest stays (falling water and water in waterlogged blocks are not used up). The same goes for the stones Immersive Nature makes from lava and water (andesite, granite, diorite, smooth basalt, crying obsidian). Lava flowing down into water still turns that water block into stone, but only 1 level of its water is used up; the rest is pushed into the water and air around it. Lava that hardens (into obsidian, stone, basalt and the other stones) is used up by the new block: it is no longer also pushed into the blocks around it, which made extra lava and could turn the water next to it into stone. Before, Flowing Fluids' rules for this never ran on Forge, so the water was never used up. Removed `fluids.refill_and_evaporation.min_lava_level_for_obsidian` (it never worked).
- Snow melts in the rain: while rain (not snow) falls on snow layers, every random tick takes one layer off, so thin snow is gone within a minute or two and deep snow within one rain. Before, two rules fought over the same tick: the old Immersive Weathering one removed the whole stack at once, the Snow! Real Magic one ignored rain, and which one won depended on the load order.
- Tall plants never grew from block growth: short grass, ferns and seagrass that were meant to grow into tall grass, large ferns and tall seagrass vanished instead (seagrass left a pocket of air under water), and tall flowers (lilac, rose bush, peony, sunflower) never grew on grass. Both halves are placed now, so these plants grow as intended.
- Sandstorms no longer delete what stands on stone, cobblestone and stone brick blocks (torches, rails, redstone, flowers...): the sand pile they leave on top only goes into free air.
- Adventure mode: using tools and items on blocks (cracking or repairing bricks, scraping or sponging rust, shearing moss and azalea, burning moss, putting bark back on logs, sanding and snowing blocks, lighting or putting out Dynamic Trees branches) no longer works in adventure mode, like vanilla tools.
- Thin ice: landing on it cracked random neighbouring ice on the screen too, different from the cracks in the world, and those fake cracks stayed visible. Only the server cracks the ice now.
- A shovel on a sandy block changed the block twice (clean, then sandy again); it now takes one sand level off in one step.
- Statistics: an item that got used up by Immersive Nature blocks (the last bucket, a tool that breaks, the last moss clump) was counted as "air"; the real item is counted now.
- Lightning cracks bricks again: stone bricks, bricks, nether bricks, deepslate bricks and tiles and other crackable blocks (and their stairs, slabs and walls) around a strike now crack, like sand turns into vitrified sand. The code was there but checked the wrong thing, so it never worked. Turned off together with `lightning_growths.vitrified_lightning`.
- Icicles react to noise again: an explosion, lightning, a door, chest or note block nearby can make hanging icicles fall. The loudness of every sound was read as 0, so they never fell.
- `rusting.rusting = false` now really turns rusting off (before, only the recipe viewer read it).
- Fulgurite made by lightning glows and gives a redstone signal for one minute after it forms, then turns off. Before, it stayed lit and powered forever.
- Snowy blocks: the check for water or lava next to them could skip its safety check for water (it could not go wrong with the built-in blocks).

### Changed
- Leaf piles under trees: each random tick of a leaves block with air under it drops a pile with a 5% chance (was 40%), so piles build up about 8 times slower (roughly one try every 23 minutes per bottom leaf instead of every 3). Icicles that hang from leaves in cold biomes come along with it, as before.
- Smoldering charred wood (logs, planks, slabs, stairs, fences, fence gates) and smoldering Dynamic Trees branches give light level 4 (was 2). Smoldering ash stays at 3.
- Biomes O' Plenty: hand-drawn textures for thin jacaranda and snowblossom leaf piles.
- Dark forests no longer grow joke "scarecrows" (a dark oak fence with a carved pumpkin or jack o'lantern on top) on their grass.
- Less work per tick: desire paths leave standing mobs alone before any other check (every mob ran several lookups every tick), the leaf pile blacklist is only checked when it has entries, and charred blocks look up their biome once per random tick instead of six times.
- Performance: random ticks are about twice as cheap. Every block a chunk random tick picks (stone, dirt and air included) was looked up in two growth tables; each block now keeps its own growth list, so most blocks are done with one field read, and the block is read again only if it ticked itself. Growth, leaf piles and moss spread exactly as before (checked side by side with the old build).
- Performance: water and lava updates are lighter. Fluid generators (basalt, tuff, molten nulch cooling, moss burning...) run on every fluid update, which with flowing fluids is constantly; they no longer create helper objects, read the fluid twice or check the loaded chunks around every update (only near a chunk border).
- Performance: moss and crack spreading works out its state without maps, lists and shuffles (same random numbers, same result), and stops at once when lava blocks it. Water putting out fire skips air at once.
- Performance: flowing fluids no longer hash the whole dimension type on every water tick when no sea level override is set, the Weather2 storm lookup no longer locks on every rain check, and Overgrowth reads each picked block once.
- Performance: when a block changes next to water or lava, the fluid is only checked for interactions (lava hardening, Immersive Nature's fluid generators, Forge's rules) if the new block can take part in one of them; otherwise it just gets its tick as before. In a test with a large body of water flowing down, these checks went from 17% to 4.5% of the server's tick time (345,000 to 76,000 per second) and a water flow step got about 15% faster. Forge's lava and water types are looked up once instead of on every check. Water soaking skips ground that no soaking rule can change.
- Performance: during random ticks, finding a block's biome (growths, snow, ice, rain, water) reads the biomes of the ticked chunk straight from that chunk, and the neighbour checks of block growths no longer build a new list and random on every check. Same biomes and same results (checked on 438,000 positions).
- Performance: everything Immersive Nature does in a chunk's tick (block growths, Overgrowth, the snow weather and the growths under the open sky) is hooked in one place instead of four separate ones, and a Flowing Fluids check that ran on every random tick pick (is this block a fluid that should tick?) is gone. Liquid blocks were already marked as ticking, so water and lava tick exactly as often as before. Growth results are the same (checked side by side).
- Client: fresh leaf piles skip the colour mixing, and soot, frost and frosty glass register their render type once instead of twice.
- Config: removed `general.creative_tab` (items stay in the vanilla creative tabs) and `general.drop_in_creative` (tools now always drop their items in creative too: bricks, bark, rust, moss, sand, snow).
- Biomes O' Plenty: its own leaf piles are placed in world generation again, the way BOP places them (removed `leaf_piles.no_bop_leaf_piles` and the code that stopped them). They burn like ours: a burning one throws fire around itself (`leaf_piles.leaf_pile_fires`).
- Config: `general.block_growths` is gone; `general.block_growth_blacklist` alone turns growths off (empty = all of them work). Its comment lists every growth name, ready to copy in.
- Putting out fire, smoldering charred blocks or smoldering Dynamic Trees branches with water uses up one level of that water each time (the last level is gone after it). Falling water and waterlogged blocks are not used up. Water puts things out when it arrives in a block (flowing in, poured, placed, rain water), no longer on every change of its level, so water that keeps moving levels around costs nothing extra.
- Config: icicles always react to vibrations (removed `icicle.react_to_vibrations`); `icicle.spawn_rarity` = 0 now stops icicles from growing (removed `icicle.disable_icicles`). Icicles from world generation are not affected.
- Config: options are grouped by mechanic, so related ones sit together: `plants` (growth blacklist, plant growth, grass over mycelium, azalea shearing, weed thorns), `leaf_piles` (now with leaf pile fires), `mossy_blocks` (with moss near water, moss shearing and burning), `cracked_blocks` (with pickaxe cracking), `rusting` (with sponge and axe), `bark`, `charring`, `soot`, `ice` (icicles and thin ice), `lightning_growths`, `water_erosion`, `water_soaking` (with wet earthen clay), `rain_water`, `desire_paths`, `storms`, `weather2`. Moved options go back to their default value in existing config files.
- New defaults: cracking bricks with a pickaxe drops a brick (`cracked_blocks.cracking_drops_brick = true`), a wet sponge dries when it rusts iron (`rusting.sponge_rust_drying = true`), and logs from other mods without their own bark give oak bark when stripped (`bark.generic_bark = "immersive_nature:oak_bark"`).
- Bricks, stone bricks, tiles and their stairs, slabs and walls now crack on their own where they touch air, on average about once an hour of game time per block (`cracked_blocks.crack_next_to_air_minutes`, 0 = off). Before, they only cracked near lava, fire or other cracks.
- Config: `cracked_blocks.spread_speed` sets how fast cracks spread from lava, fire and other cracks (1 = normal, 0 = no spreading).
- Icicles and the ice sickle can no longer be eaten.
- Lightning on sand now always has a 60% chance to make fulgurite (removed `lightning_growths.fulgurite_chance`).
- Dynamic Trees: every burning branch chars, thin or thick (removed `charring.dynamic_trees.branch_charring` and the thin/medium/thick radius and chance options; `smoldering_chance` stays).
- Rain water is always on (removed `rain_water.enabled`) and no longer depends on where players are: it gathers in every loaded active chunk where it rains (the chunks around players, the spawn chunks and force-loaded chunks), as densely as it used to near a player. `rain_water.radius` and `rain_water.chance` were replaced by `rain_water.chance_per_chunk` (each chunk has a 1 in 7350 chance per tick, about once every 6 minutes per chunk). It also falls in other dimensions where it rains (`rain_water.other_dimensions = true`).
- Rain adds water only as rain water: it falls into the world as new water and then flows, fills puddles and ponds and (with `rain_water.floods`) raises lakes like any other water. The Flowing Fluids rain refill, which made water open to the sky gain levels on its own during rain (and only near players), is removed, together with `fluids.refill_and_evaporation.rain_refill_chance` and `fluids.refill_and_evaporation.rain_fills_water_higher`.
- Rain water falls one level at a time: each spot of rain water adds 1 water level (`rain_water.amount` 1, was 4), so it gathers as thin puddles that grow and join while the rain goes on instead of appearing as half blocks. With the same `chance_per_chunk` this is a quarter of the water it was. Existing config files keep their value.
- Mud forms only where water soaks into the ground (`water_soaking`): rain no longer turns dirt and grass straight into mud (removed `overgrowth.mud_in_rain`), and water erosion washes coarse dirt into gravel instead of mud. Rain still makes mud, the natural way: its water gathers in puddles that soak into the ground.
- Weather2: its storms always count as rain and its sandstorms always make Immersive Nature sand piles (removed `weather2.storms_are_rain` and `weather2.sandstorms_make_sand_piles`). New rain water amounts per storm: rain 3, thunderstorm 2, high wind 0.5, hail 0.8, tornado 1.5 (all were 1).
- Desire paths: sand needs twice as much walking to lose a layer (`sand_wear_to_change` 1000, was 500).
- Removed Overgrowth's torch burn-out (Hardcore Torches does it) and its option to let animals spawn in caves; snow always falls like sand (removed `snow.gravity`).
- Removed Overgrowth changes that copied Immersive Nature mechanics or made no sense: coast decline (made water out of nothing), lava degradation (cracks near lava already do this), underwater plants (seagrass and coral growths already do this) and anvils pressing sand into sandstone.
- More natural defaults: snow piles up during any snowfall, not only in thunderstorms; thin ice always melts on warm days without rain, in the Nether and where it is too bright (removed `natural_melting`), and stays in freezing biomes; flowing water pushes players and boats; falling snow that lands in water melts instead of turning into ice (removed `snow.making_ice`).
- Desire paths: one `wear_to_change` for all ground (grass, podzol, dirt, grassy silt, grassy sandy dirt, loam and the extra transformations) replaces the six separate options; sand keeps `sand_wear_to_change`.
- Flowing water looks for a slope to flow down up to 16 blocks away by default (`fluids.general.water_flow_distance`, was 4); it can now be set up to 64 (was 8). Higher values cost more server time.
- Performance: flowing water finds its way down about 10 times faster. The search for the nearest drop (up to `water_flow_distance` blocks away) now looks at every block once and stops at the first drop found, instead of walking the same blocks again and again for every direction. A test world with caves full of draining water went from 75 to 35 ms per tick. Water takes the same way as before (checked side by side on 720 000 searches; in 24 rare cases at the edge of a cave pool it now picks another way down).
- Performance: water and lava updates take about 25-30% less server time, with exactly the same results (checked side by side on millions of updates). Every fluid update asks Forge whether the fluid touches something it reacts with (lava and water, or Biomes O' Plenty's blood and liquid null, which it registers for every fluid): the blocks around are now read once, shared with Immersive Nature's fluid generators, instead of once per registered reaction. The flow decision uses reusable arrays instead of new maps, lists and pairs on every update and reads each block only once, and spreading extra water into connected water keeps its visited blocks in a fast number set. On the test world with water at full speed the tick went from 216-227 to 159-164 ms (the slowest ticks from 356-394 to 248-278 ms).
- Performance: random ticks are about 20% cheaper on land and 25% cheaper on water (oceans, rivers, lakes), with the same results. Code that runs during a chunk's random ticks (water erosion and soaking, the Flowing Fluids water random tick, grass spreading and snow on grass) used to look up the chunk for every block it read, and that lookup usually missed Minecraft's chunk cache; blocks inside the ticked chunk are now read straight from it (checked on 17 million reads: always the same block). The water random tick also looks up its biome and sky light only when a check gets that far, which most ticks never do.
- Water takes a flow step every 4 ticks by default (`fluids.general.water_tick_delay` 2 → 4): it spreads half as fast as before and costs the server about half as much, for example where the sea pours into caves. Existing config files keep their value.
- One way to change settings: the config file. Every option in it (fluids, snow and all the others) can also be read and changed in game with `/immersive_nature config`: without arguments it lists the sections, `/immersive_nature config <section>` lists its options with their values, `/immersive_nature config <option>` shows the value, the default, what is allowed and the description, and `/immersive_nature config <option> <value>` changes it (`default` puts the default back, lists are written as `a,b,c`). The change is checked against the allowed values, written into the config file and applied at once, also for the players online. Operators and the owner of a single player world can use it. The command and the file use the same list of options, so a new option shows up in both, with one default.
- Automatic fluid performance reworked (`fluids.performance`, on by default): while the server's average tick time stays above `target_mspt` (25 ms), water looks less far for a way down: `water_flow_distance` is lowered 2 blocks per step, down to `min_flow_distance` (4), and raised again 1 block per check up to the configured distance while the tick time is below `raise_below_mspt` (20 ms). The flow speed and every other setting stay as set: it no longer overwrites anything (before, it reset 10 fluid settings to built-in values and ignored the config file). It waits 30 seconds after the server starts and writes one short line to the log when the distance changes (`messages`). Removed the `/flowing_fluids` command and its presets: those settings are in the config file and in `/immersive_nature config`.
- `fluids.refill_and_evaporation.dimension_sea_level_overrides` takes dimension ids now, e.g. `["minecraft:the_nether=31"]` (before, it took a number that only the removed `/flowing_fluids` command could show). Old number entries are ignored.
- Frost forms on the ground in icy biomes: at night, now and then a layer of frost appears on top of open stone, grass, dirt, podzol, gravel, cobblestone, andesite, diorite, granite, deepslate, tuff and calcite, and frost spreads a little to the blocks around it (`frost_growth` and `frost_spreading`, were turned off with chance 0). Glass already frosted over at night in these biomes and still does.
- Dynamic Trees: a charred trunk keeps standing on the ground after its tree died (the bottom branch connects down to the dirt instead of floating above it), and the top of a thick smoldering trunk shows its texture instead of a broken one.
- Code cleanup: removed 24 unused waxed iron block models (waxed blocks use the normal models), a few unused methods, the unused `wart_grow_blocks` tag (nether wart still grows only on soul sand), a duplicate tag registration, a leftover comment and a wrong "deprecated" mark. Also removed the code that newer code in this version replaced: the old map-based moss and crack spreading helpers, the old fluid generator entry points and their unused sound hook, the old water search cache key, an unused rust helper and unused imports.

## 1.7.0
### Added
- Fire spreads from burning leaf piles: when fire burns a leaf pile, 2 fires start on free spots right around it. New option `charring.leaf_pile_fires` (2, 0 = off).
- Biomes O' Plenty: its own maple leaf piles no longer generate in the world. New option `leaf_piles.no_bop_leaf_piles` (on). Chunks generated before keep their piles.
- Fire spreads from smoldering wood: when a log or a Dynamic Trees branch chars into a smoldering one, fire starts next to it on 3 different sides. New option `charring.smoldering_log_fires` (3, 0 = off).
- Dynamic Trees: a branch that touches charred branches on 3 of its sides chars too (smoldering if the charred one next to it smolders), so no living trunk piece is left inside a charred tree.
- Dynamic Trees: right-click a smoldering charred branch to put it out (with an empty hand or any item that is not a block to place).
- Dynamic Trees: smoldering charred branches burn out by themselves. With no fire or magma next to them, they go out after about 3.5 minutes on average, so a burnt tree stops smoldering on its own.

### Changed
- Fire chars wood twice as often: `charring.fire_chars_wood` 0.3 → 0.6 (logs, planks and other wood become charred instead of burning away). Existing config files keep their value.
- Filling a glass bottle takes 1 level of water (before: 2-3).
- Lakes and ponds dry out 5 times slower: `fluids.refill_and_evaporation.evaporation_chance_per_level` 0.1 → 0.02 (a lake surface now loses one block of depth in about 7.5 hours of clear weather instead of 1.5). Existing config files keep their value.
- Smoldering charred wood and smoldering Dynamic Trees branches give light level 2 (before: 5 for charred wood, 3 for branches).
- Grass grows back slower where plants already are and faster on bare grass: the plain grass growth in every biome (`grass_block_base`) went from 0.003 to 0.00011 per random tick (about once every 40 minutes somewhere on a chunk of open grass instead of every 1.5 minutes), and grass sprouting on grass blocks with no plants around (`general.grass_seeding_chance`) from 0.00002 to 0.00022 (about once every 20 minutes per chunk instead of every 3.7 hours). Existing config files keep their old `grass_seeding_chance`.
- Smaller jar: 2.57 MB → 2.16 MB. The compiled code no longer carries local variable names (crash reports still point to the exact lines), the mod icon uses 256 colours (267 KB → 55 KB, looks the same) and the icicle cracking sounds are mono (see Fixed).
- Water random ticks with Flowing Fluids are about a quarter cheaper: a full water block with water above it (most of a lake, river or ocean) skips the rain and evaporation checks it can never pass.
- Small speed-ups: the Dynamic Trees compat remembers its reflection lookups (also the ones that find nothing) and recognises charred branches without a registry lookup, and snow on leaf piles checks a block's name only once.

### Fixed
- Ash no longer stays on the tip of a thin Dynamic Trees trunk: it rolls off to the side and falls.
- Ash no longer hangs in the air: when the block under an ash pile burns away or is broken, the ash falls. Ash already left hanging falls on its next random tick.
- Dynamic Trees: a tree stops growing once it starts to burn. When one of its branches chars, the tree loses its soil fertility, so it no longer grows new branches over the fire.
- Flowing Fluids: pouring a water bucket straight into a block that can hold water (a Dynamic Trees branch, a charred branch, a slab, a fence...) no longer destroys it. A full bucket waterlogs it if it can; otherwise the water goes in front of it, like in vanilla.
- Bark dropped from a log even when the axe stripped nothing: in claimed areas, in adventure mode, when another mod stopped the stripping, or on a Dynamic Trees branch that can't be stripped. Bark now drops only when the log or branch really gets stripped, and the strip sound no longer plays twice.
- Bone meal on leaves touching azalea leaves (for example on azalea leaves themselves) was used up for nothing. Only flowering azalea leaves take bone meal now.
- Falling piles (sand, ash and leaf piles) that fell out of the world or got stuck in the air were never removed and stayed in the world forever. Now they break (dropping their item, like a falling block) once they are below the world after 5 seconds of falling, or after 30 seconds of falling anywhere.
- Icicle cracking sounds were stereo, and Minecraft plays stereo sounds at full volume with no direction, so the crack sounded the same from everywhere nearby. They are mono now (and almost 3 times smaller).
- Overgrowth: `overgrowth.global_speed = 0` crashed the server. 0 now turns Overgrowth off.
- Flowing Fluids: using a bucket on a cauldron wrote a debug line into the log every time.
- Block growths: a growth switched off by a data pack (a `no_op` entry) was still checked on random ticks.
- Dynamic Trees seed drops look up the seed method on the base tree type, so a tree type from an add-on that overrides it can no longer break the drop.

## 1.6.0
### Added
- Water puts out what it touches right away: when water flows onto or next to a smoldering charred block, a smoldering Dynamic Trees branch or fire (flowing water, puddles, rain water, a bucket), it goes out with a hiss and a puff of smoke. Before, smoldering wood next to water only went out slowly on random ticks. New option `charring.water_extinguishes` (on).
### Changed
- Config: `snow.accumulation.melt_in_warm_biomes` is now a choice instead of on/off: OFF, SNOW (default) or SNOW_AND_ICE. Removed developer options: `general.debug_save_dynamic_pack` and the `snow.debug` section (those two fixes for world generation are always on now).
- Overgrowth: farm animals appear on grass less often by default (`entity_spawning` 23 → 10). Existing config files keep their value.
- Sand recipes match the sand piles: 1 sand (or red sand) gives 8 piles, and 8 piles craft back into 1 block (before: 3 sand gave 6 piles and 4 piles gave 1 sand).
- Rusting reworked around water: iron standing in water (waterlogged bars, doors, trapdoors) or with a puddle or rain water lying on top rusts as fast as iron in a bubble column; water at a side still rusts it a bit slower. Rain falling on the block now rusts weathered iron too (before only clean and exposed iron, and exposed iron rusted in rain with no chance check at all).
- Flower crown special looks are now picked by number instead of secret names: rename the crown on an anvil to 2 ... 19 for the other looks, or to 1 (or no name) for the normal crown.
- Removed the joke game rules `immersive_nature:blizzardStrength` and `immersive_nature:blizzardFrequency` (snow blocks falling from the sky). Normal snow gravity stays.
- Removed leftover fluids debug code: random tick logging, water level colouring (4 rendering hooks that ran for every water block), world generation logging and the three debug settings.
- `/flowing_fluids performance_and_presets presets` only lists the 6 normal presets; the 30 `~auto_perf_...` steps used by automatic performance handling are hidden.
- Removed the developer `/flowing_fluids ~debug` commands and the `fluids.debug` config section.
- Translations cleaned up: removed 53 entries for things that no longer exist (43 config options, 7 never-added blocks, the old snow layer name, the Trinkets tag, a removed command text).
- Removed the fluids start message shown to the first player joining a world, together with the `/flowing_fluids hide_start_message` command and the `fluids.hide_start_message` option.
- Removed the `/debugmobspawning` debug command and its `snow.debug.mob_spawning_command` option.
- Removed the `/disable_enable_rain_water` command and its `rain_water.can_disable` option: rain water can no longer be switched off per player.
- The Create mod settings (water wheels and pipes) are now only in the config (`fluids` section: `create_water_wheel_mode`, `create_infinite_pipes`, `create_water_wheel_flow_max_tick_interval`); the `/flowing_fluids create_mod_compat` commands are gone.
- Water evaporation reworked: water evaporates one level at a time, from puddles and full blocks alike, but only where nothing is above its surface (no roof, glass or leaves) and no rain falls on it. Oceans, rivers, swamps and waterlogged blocks don't evaporate. The option is now `fluids.refill_and_evaporation.evaporation_chance_per_level` (0.1 per random tick; the old `evaporation_chance` is no longer used). Rain refill no longer depends on the evaporation chance.
- Removed all Immersive Nature advancements (the 24 in the Immersive Nature tab) and the changes to the vanilla "Wax On" and "Wax Off" advancements, which are back to vanilla. Hidden recipe-book unlocks are kept.
- Translations: Ukrainian and Portuguese now have every text (131 and 117 entries were missing and fell back to English): block names, tooltips and all `/flowing_fluids` command texts. Removed 40 command texts for commands that no longer exist from all languages.
- Smaller jar (about 50 KB): JSON-like `.mcmeta` files are minified like the other JSON files and the finished jar is re-packed with the strongest compression. Nothing inside changes.
- Metadata cleanup: the mod resource pack no longer calls itself "Example Mod" and uses the 1.20.1 pack format (15); the built-in "Visual Waxed Iron Items" resource pack is marked for 1.20.1 too, so Minecraft no longer shows it as made for an older version. `mods.toml` requires Forge 47 (the 1.20.1 Forge) instead of 40 and links to the GitHub page and issue tracker. Removed the encoder tag from the icicle sounds and unused build settings (Maven publishing, source jars, old Fabric/Quilt/Mod Menu/Cloth versions).
- More cleanup: removed developer notes left in the code (TODO/FIXME notes, jokes, commented-out code, a debug method that wrote JSON files into a "test" folder, unused ivy growth checks and other unused methods) and 17 dead entries from every language: 12 old config descriptions Moonlight never reads, death messages and a subtitle for icicle damage that does not exist, and a name for an item tag that does not exist.
- Code cleanup: removed unused code left over from the original mods (Fabric-only methods that never ran on Forge, empty config stubs, unused helpers, commented-out code), unused models and textures (for never-added blocks such as snow bricks and rooted silt/loam, and duplicate waxed iron models), 4 recipe-book unlocks for recipes that don't exist, and translations for blocks that don't exist (vertical slabs, rotten wood, snow bricks...) in Ukrainian and Portuguese.
### Fixed
- Names were missing for the Dynamic Trees rooty soils on Immersive Nature soils (e.g. Rooty Silt), hanging roots on walls and the falling icicle, falling pile and falling propagule entities, so Jade and death messages showed raw keys. Charred branches now have names in German, French, Spanish and Chinese too.
- Honeycomb could not wax the Immersive Nature iron blocks (plate iron, cut iron, iron doors, trapdoors and bars), and scraping already waxed ones with an axe could crash the game: the wax list was never registered. Fixed.
- Leaf piles could not catch fire: their flammability was only set for Fabric. They burn again now.
- The hint shown for `/gamerule snowAccumulationHeight` used a wrong key and showed raw text.
- Flowing Fluids rain refill added water to puddles and ponds wherever it was raining in the world, even in snowy biomes (where it snows), so ponds there overflowed and flooded. Water is now refilled only where rain actually falls on it.
- Fire burns a block either by removing it or by putting fire in its place. Logs and planks charred only the first way; now they char both ways, with the same `fire_chars_wood` chance.
- Snow never melted in warm biomes, so snow piled up by Weather2 snowstorms outside cold biomes (and the snowy stones under it) stayed forever. Now snow melts in warm biomes under the open sky (`melt_in_warm_biomes` = SNOW, the default), and the snowy stones thaw afterwards. Ice melts there only with SNOW_AND_ICE.

## 1.5.0
### Added
- Desire paths: loam wears down into dirt and then coarse dirt. New option `desire_paths.loam_wear_to_change` (100).
- Dynamic Trees: smoldering charred branches, like the smoldering charred log. A branch that just charred keeps smoldering with a chance (new option `charring.dynamic_trees.smoldering_chance`, 0.5). Smoldering branches have an animated glowing texture, give a little light, give off embers and burn mobs that step on them. Rain, a wet biome or water next to them put them out; fire or magma next to them, a flint and steel or a fire charge light them again.

### Changed
- Soot appears 4 times as often from all sources: campfires, furnaces, smokers, blast furnaces and fire. New option `charring.soot_multiplier` (4); the wall soot next to fire (`soot_fire.json`) has its chance raised from 0.05 to 0.2.
- Soot from campfires, furnaces, smokers and blast furnaces lands on walls and ceilings anywhere in a circle of radius 2 around the smoke and up to 10 blocks above the campfire or the furnace opening, instead of only right above them. The smoke stops at the first ceiling, so no soot appears above a roof. Signal campfires still reach up to 23 blocks. New options `charring.soot_radius` (2) and `charring.soot_height` (10).
- Dynamic Trees: burning branches always char for now (`thin_char_chance`, `medium_char_chance` and `thick_char_chance` default to 1).

### Fixed
- Dynamic Trees: ash, sand and leaf piles no longer sit on thin branches as floating squares; they fall through branches thinner than a full block down to the free space below (both piles that land there and piles that fall from above).
- Dynamic Trees: piles no longer stay on top of trunks (or any branch a full block thick); they roll off to a free side and fall.
- Dynamic Trees: piles no longer hang on the sides of thick trunks (trunks wider than one block); they slide off away from the middle of the trunk and fall down.
- Dynamic Trees: burning trees often lost their whole top instead of charring. Fire burns a block in two ways: it removes it, or replaces it with fire. Only the first way could char, and when a branch was replaced by fire, Dynamic Trees dropped everything above it as a burning falling tree. Now a branch can char both ways.
- Dynamic Trees: charred branches have no leaves, so the tree slowly rotted them away. Charred branches no longer rot, and a burnt tree stays as a charred skeleton.
- Dynamic Trees: charred branches could catch fire and burn again, and a burnt branch makes Dynamic Trees drop the whole tree above it. So most trees charred and then fell anyway. Charred branches no longer burn.
- Dynamic Trees: roots under a charred trunk turned black. Before the bottom trunk piece chars, the rooty block now saves which tree grew there, so its roots keep their color. Roots under trunks that charred before this fix are drawn plain gray instead of black.

## 1.4.0
### Added
- Desire paths: a full sand block counts as 8 layers. Walking over sand or red sand presses it into a pile of 7 layers, and the pile keeps losing one layer at a time until the last layer is gone. A sand or red sand pile that reaches 8 layers turns into a full sand block.
- Desire paths: grassy silt wears down into silt and grassy sandy dirt into sandy dirt; grass can grow back on them later.
- Every desire path has its own wear speed in the config (`desire_paths`): `grass_block_wear_to_change`, `podzol_wear_to_change`, `dirt_wear_to_change`, `grassy_silt_wear_to_change`, `grassy_sandy_dirt_wear_to_change` (all 100, about 20 walks) and `sand_wear_to_change` (500, about 100 walks per layer); 0 turns one off. `wear_to_change` is now only for extra entries in `transformations`, which is empty by default. Also new: `sand_layers`, `sand_blocks` and `sand_min_layers`.
- Lit furnaces, smokers and blast furnaces leave soot on the wall above their opening and on the ceiling above their front. New option `charring.furnace_soot` (0.3 per random tick, 0 = off).
- Weather2 compat: Weather2 storms (rain, lightning, high wind and hail) count as rain under them, even when vanilla weather is clear: rain water puddles, Flowing Fluids rain refill, moss, mud, rain block growths and the other rain effects work there. Sandstorms pile up Immersive Nature sand piles instead of Weather2's own sand layer, and a pile of 8 layers becomes a sand block. New config section `weather2` (`storms_are_rain`, `sandstorms_make_sand_piles`). How much rain water each kind of Weather2 storm makes is set in `weather2.rain_water`: `storm_rain`, `storm_lightning`, `storm_highwind`, `storm_hail` and `tornado` (tornadoes and hurricanes); 1 = as much as normal rain, 2 = twice as much, 0 = none.
- Blocks turn sandy 3 times faster during a sandstorm (a thunderstorm in a desert-like biome, or a Weather2 sandstorm) and snowy 3 times faster during a blizzard (a thunderstorm while it snows, or a Weather2 snowstorm). Weather2 sandstorms and snowstorms also make blocks sandy and snowy while vanilla weather is clear. New option `general.storm_sandy_snowy_multiplier`.
- Moss spreads 3 times faster while it rains on the block or right next to it. New option `mossy_blocks.rain_multiplier`.
- Dynamic Trees compat: burning branches can turn into charred branches of the same thickness instead of burning away. Charred branches stay connected to the rest of the tree. New config section `charring.dynamic_trees`: `branch_charring` on/off, the size groups `thin_max_radius` (3) and `medium_max_radius` (8), and a char chance for each group: `thin_char_chance` (0.7), `medium_char_chance` (0.9), `thick_char_chance` (0.95).

### Changed
- Lone grass plants sprout 5 times less often on grass blocks with no plants around (0.0001 -> 0.00002). New option `general.grass_seeding_chance` (0 = off, needs /reload).

### Fixed
- Grass blocks spread onto silt, sandy dirt, earthen clay, permafrost and rooted dirt again, turning them into their grassy versions. The built-in snow code replaced the grass spreading code and only knew plain dirt.
- Grass drowned under water turns into dirt, coarse dirt or mud by the `water_soaking` rules again (the same snow code always made plain dirt).
- Placing a snow layer by hand (snow item with no block data) crashed the game. Caused by a wrong check of the item data in 1.3.0.

## 1.3.0
### One mod
- Immersive Weathering, Water Erosion, Overgrowth, Snow! Real Magic and Flowing Fluids are now one mod with one mod id, `immersive_nature`. The separate Snow! Real Magic and Flowing Fluids mods are marked incompatible.
- Old worlds are converted automatically: `snowrealmagic:*` and `immersive_weathering:*` blocks, items and block entities load as `immersive_nature:*` (with clearer names, e.g. `snowy_fence`, `snow_layer`). The old `immersive_weathering:*` ids were not remapped correctly before.
- One config file: `config/immersive_nature-common.toml` holds all settings in sections (`overgrowth`, `snow`, `fluids` and the rest). Before, there was a per-world Overgrowth config, two snow YAML files and a fluids JSON file. Graphics settings, including snow, are in `immersive_nature-client.toml`. Changes made with `/flowing_fluids` are saved into the same file and keep its section order. Old separate config files are no longer read.
- New mod icon, and the mod list shows Immersive Nature with credits to the original authors.

### Added
- Rain floods: long rain also raises lakes, rivers and oceans, so their shores can flood. New `rain_water.floods` option (on by default); turn it off to let rain only fill puddles.
- Biomes O' Plenty: the Seasonal Forest maple leaf pile features place Immersive Nature leaf piles (1-3 layers) instead of BOP's own piles. Flowering oak leaves get oak leaf pile textures; the "null" leaves no longer get a leaf pile.
- Leaf piles of leaves from other mods can use hand-drawn textures: `textures/block/<mod id>/light_<type>_leaves.png`, `medium_...` and `heavy_...`.

### Translations
- All texts come from the mod's language files (`assets/immersive_nature/lang`). The `/flowing_fluids` command texts, the fluids join message and the rain water command are now translatable.
- Languages: English, Russian, Ukrainian, German, French, Spanish, Portuguese (Brazil) and Chinese (Simplified). Missing lines and other languages fall back to English.

### Fixed
- Dynamic Trees: the thin mangrove root blocks under the trunk were drawn black. They now let light through, never hold water (water already inside drains on a random tick), and already generated ones are relit automatically.
- Falling icicles really shatter now. Before, the icicle block was placed in the same tick it landed, before the shatter check could run.
- Overgrowth: the nylium spread setting now controls nylium spreading (it used the mud drying value).
- Snow game rule texts and the falling snow entity name are updated for the merged mod.

### Performance
- Weathering and growth area checks no longer create temporary position lists and Random objects. Area offsets are cached per size and reused with per-thread buffers, with the same order and results as before. Checks are about 2x faster and allocate ~99% less memory.

### Smaller jar
- The jar is about 14% smaller (3.08 MB -> 2.65 MB):
  - Snow-covered blocks are drawn with the plain Forge model API, so the bundled Fabric renderer libraries (fabric-api-base, fabric-renderer-api, fabric-renderer-indigo, ~195 KB) are gone. The blocks look the same.
  - 25 unused textures removed (old branch textures, `snow_bricks_alternate`, `ice_sickle_legacy`, `edge_grass`).
  - PNG textures are recompressed without metadata Minecraft never reads (color profiles, DPI, sRGB tags). The build also does this for every PNG it packs, and JSON files are minified. Pixels are unchanged.

### Other
- Code moved to the `com.immersive_nature` package; classes, mixin configs and the creative tab are renamed to Immersive Nature.
- Removed junk code: 90 unused imports, commented-out code, 8 config options that no code ever read, and an unused test class.
- The mod also starts in a development environment (runClient / runServer).

## 1.2.0
### Added
- Desire Paths: grass and podzol slowly wear into dirt, then coarse dirt, where players and mobs walk. Each block remembers how much it was walked on and forgets after a while.
- Water soaking: standing water soaks into the ground, turning grass into dirt, coarse dirt or mud, and dirt into mud, each with its own configurable chance.
- Grass can sprout on bare grass blocks, and other plants spread from it.
- Lily pads pop off when there is no water under them.

### Changed
- Rain water places a configurable number of Flowing Fluids water levels (default 4) and tops up existing puddles; radius configurable (default 20).
- Wet earthen clay leaves a configurable number of water levels when broken (default 4).
- Falling icicles shatter with sound and particles.
- Overgrowth's entity paths are replaced by Desire Paths.

### Performance
- Overgrowth skips air-only chunk sections, block growths skip blocks without rules early, water erosion works out the flow once per tick, unused code and files removed, textures recompressed, JSON minified in the jar.
