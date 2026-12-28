# Immersive Nature changelog

## 2.5.0
### Moved to an addon
- The flower crown, the ice sickle and both golden moss clumps are now in the decorative addon Immersive Nature: Ethereal. Without the addon these items disappear from old worlds.

### Added
- Leaf piles lie turned four ways by chance, so big leaves like those of palms no longer all point the same way.
- The first layer of hellbark leaves (Biomes O' Plenty) has its own picture.
- A recipe for tinted glass panes.
- Fallen leaves of the flowering azalea can drop the azalea seed of Dynamic Trees.
- Rabbits eat the carrots on our farmlands too.
- 22 more settings in the config file have a description.

### Changed
- All commands begin with `/immersive` now: `/immersive config`, `/immersive stats`, `/immersive snow` and `/immersive season`. `/immersive_nature` is gone.
- One level of water washes nothing away: rails, redstone, torches, carpets and plants stay, and the water goes another way. From two levels on it washes them away as before.
- Only running water washes the ground away. Ponds, swamps and banks keep their bed.
- Water that fills half a block or more dries slowly like a lake, not fast like a puddle.
- Torches set fires 20 times less often, and candles less often too.
- Cracks no longer pass from brick to brick, only from lava and fire. Bricks in the open still crack slowly by themselves.
- Fire spreads over soot and burns it away. Ivy, hanging roots on walls and dune grass can burn.
- Rusty iron can be mined with any pickaxe.
- A cauldron holds 3 levels of water, one for each mark.
- Earthen clay takes 4 levels of water when it gets wet and gives them back.
- The recipe of mortar needs a full bucket of water.
- Snow, ice and moss farther than 24 blocks away appear in groups every 5 seconds, farther than 64 blocks every 30 seconds. Near you they come one by one as before.
- Sandy blocks still drop 2 layers of sand on average, but now and then more than 4.

### Performance
- In our tests a server with 8 players needs 22% less time per tick than with 2.4.0, and with one player 8-19% less.
- With one player a tick takes 1.7 times less time than with 2.0.0 and 2.6 times less than with 1.8.0. When a dam with 18,000 blocks of water breaks, it takes 2.9 and 4.3 times less.
- In winter a player's game redraws 2.4 to 3.4 times fewer pieces of the world.
- Water that nobody can see is sent to the players in bundles: half the traffic where a river runs into a cave.
- Random ticks only go to blocks that do something with them. Each block still gets them as often as before.
- A flow step of water costs about 18% less. Rain, snow, frost and the levelling of lakes cost less too.
- When the rest of the server needs nearly the whole tick, flowing water takes only what is left of it (`fluids.general.time_limit_ms`).
- The game needs 39 MB less memory: sandy blocks have 7,400 block states fewer.

### Fixed
- Water out of nothing and lost water:
  - Two water buckets in the crafting grid gave three.
  - Furnaces and tanks of other mods took a bucket with one level for a full one.
  - Dispensers filled bottles without taking water, and a fish caught in 3 levels of water came out in 8.
  - One level of lava melted nulch and gave a full bucket back.
  - Bone meal on seagrass and sea pickles and growing mangroves made water.
  - Stairs, fences, chests and second slab halves made water disappear when they were put into water that was not full.
  - One drink emptied a slab with water in it, and stacks of empty buckets were gone at a cauldron or in a dispenser.
  - Blocks and plants with water in them ran dry beside ponds and just above the sea.
- Water in the world:
  - Dripstone, lily pads, frogspawn, fishing, Frost Walker and striders work with fewer than 8 levels of water or lava.
  - The swamps of Biomes O' Plenty and other mods no longer dry up in summer.
  - Grass and mycelium drown under a full block of water, as without the mod.
  - One name in `fluid_blacklist` is enough for the still and the flowing fluid.
- Plants and animals:
  - High grass and sea oats of Biomes O' Plenty, weeds, dune grass, ivy and plants in the water live through the winter. Grass on our soils stays under deep snow.
  - Pumpkins and melons give fruit on our farmlands, pitcher pods can be planted there, farmers work on them, and wet farmland is faster than dry.
  - Sheep eat the grass of our soils, sniffers dig there, and frogs and parrots appear there.
  - Mangrove propagules drop as an item when the ground under them goes.
  - Cobwebs come to attics made only of planks, and leaves fall from every treetop.
  - Bone meal works on ivy, and on a moss block it no longer turns bricks and cobblestone into moss.
  - Animals that the mod brings differ in colour and follow the game rule `doMobSpawning`. Paths worn by animals follow `mobGriefing`.
  - Mobs walk around hot blocks, and animals get through high leaf piles.
- Fire, ice and snow:
  - Flint and steel, fire charges, dispensers, burning arrows and Nether portals work where soot lies.
  - Fortune gives more charcoal from charred wood.
  - Ice no longer eats slabs, fences, signs and chests that stand in the water.
  - With Feather Falling a fall on thin ice did no damage from any height, and the ice never broke.
  - Snow lies on frost and clover too, and nobody can build into a mob that stands in the snow.
- Redstone and blocks:
  - Rusty and waxed iron doors and trapdoors end as the signal says, and water runs out of open trapdoors.
  - Pistons move stairs, slabs, fences, walls and gates under snow and shake the snow off. Explosions treat them like bare ones.
  - Frosty glass conducts no redstone. Mobs no longer spawn on it, on thin ice and on rusty trapdoors.
  - Sand is not worn down under rails, redstone and doors.
  - Walls of prismarine bricks crack like other bricks, and conduits work with the cracked ones.
  - Pickaxes dig thin ice and axes dig ivy faster.
- Buckets, trampling on farmland, burning arrows and snowballs respect spawn protection and the claims of other mods. In adventure and spectator mode our blocks can't be changed.
- Other mods:
  - Create: the hose pulley no longer replaces solid blocks and really empties its tank. Pumps get 125 mB for each level of water.
  - Hoes and ploughs of other mods till our soils, and the crops of Farmer's Delight get the bonus of our farmlands.
  - Crashes with lava next to a mossy vertical slab of Quark and with machines that use a moss clump.
  - EMI shows the right recipes.

### Removed
- The stripped charred branches of Dynamic Trees, which looked like the others. Old ones turn into plain ones.
- Dynamic Trees soils for blocks of other mods that this mod does not need.

### Code and licences
- The erosion is our own code now, no code of Water Erosion is left.
- About 1,000 lines of code and 250 files less. The jar shrinks from 1345 to 1304 KB.
- `LICENSE` has the official text of the GPL.

## 2.4.0
### Added
- Icicles grow in winter. On clear cold days hanging icicles get longer, each to its own length (1 to 3 blocks), and leave 2 blocks of air below them. With water above the block they hang from they grow 4 times as fast, up to 8 blocks long and down to the ground (`ice.icicle_growth_speed`, `ice.icicle_max_length`).
- Jade shows for how many more seconds a campfire burns in the present weather, and for how many seconds the fuel of an unlit one lasts.
- `leaf_piles.leaf_piles_blacklist` takes the names of trees, for example `oak`, `fir` or `biomesoplenty:red_maple`: their leaves no longer make leaf piles. It also covers Dynamic Trees and the maple leaf piles Biomes O' Plenty puts into new chunks.
- `fluids.general.time_limit_ms` (10): flowing water and lava take at most this many milliseconds of a server tick. The rest of a big flood flows on in the next ticks instead of making the server lag.
- `performance.nature_save_minutes` (5): chunks in which only nature changed something (falling leaves, moss, snow, flowing water) are written to the disk at most once in 5 minutes instead of every 10 seconds. Chunks changed by players, mobs or machines are written as before; only a crash can lose these few minutes of nature.
- More woods of other mods have a bark, for example the green, purple and red archwood of Ars Nouveau.

### Changed
- Water flows about 1.6 times as fast (`fluids.general.water_tick_delay` 16 → 10). Config files that still have the old default get the new one.
- A campfire that runs out of fuel fades down to light 5 and leaves glowing ash.
- Icicles melt from the tip up on warm days instead of crashing down.
- `/immersive_nature config` only offers the 60 settings that are simple and safe to change while playing. All others are in the config file, and the command says so.
- The config file can be edited while the game runs: a saved change works after 2-3 seconds. If the file has a mistake, the settings stay as they were and the log says what is wrong. If the game can't start because of a mistake in the file, it names the file and the mistake.
- Soul campfires use the fuel settings of normal campfires.
- The charred fence gate sounds like the other charred blocks.
- The pack with the pictures the mod makes itself no longer shows up in the list of resource packs.
- The jar is 29% smaller (1885 → 1345 KB).
- Three items for rare mods changed: the jaboticaba bark of Nether's Exoticism has a new id, the cerulean bark of Nourished End and the pink `dyna` leaf pile of Pokécube Legends are gone.

### Performance
- In two test worlds with a lot of flowing water a server tick takes about 20 instead of 32 ms (-37%), and ticks over 50 ms are 4 times rarer.
- No more freezes while exploring: at the edge of the loaded world snow and levelling water made the server wait for chunks that were not there yet.
- A broken dam with 18,000 blocks of water takes 16 instead of 42 ms per server tick in our test, and no tick takes more than 50 ms any more.
- A flow step of water costs about 15% less, with the same flow.
- Redstone on stone and brick floors costs the server no more than on planks (it was up to 3 times as much). The signals themselves are as fast as before.
- Coming back to a place that missed a lot of snow (teleport, portal): the snow is added over several ticks.
- Icicles, frost, moss and silt are placed faster in new chunks.

### Fixed
- Water:
  - Falling water was lost when it came into a block that had just drained, and sometimes water came out of nothing.
  - Water that was not a full block multiplied when it froze.
  - Create's pipes gather a bucket from connected water that is not full, and no longer delete the water that is already there when they pour.
  - Animals nearly always needed water nearby to breed (90% instead of 10%).
  - Thin ice: water ran out of it without end when a block next to it changed, buckets got water out of it for free, and it left water in the Nether. There it goes up in steam now.
- Redstone works as without the mod, except for fulgurite and rusty blocks, which differ on purpose:
  - Eight layers of snow carried a signal like a full block.
  - Stones whose weathering had only just begun, which nobody can see, fired observers and moved pistons. Observers still fire at every change you can see (moss, cracks, sand, rust).
- Snow, ice and fire:
  - Frozen oceans froze and thawed over and over.
  - Campfires got their burnt fuel back when their chunk was unloaded.
  - Campfires burning down got darker than meant, and darker again with every `/reload`.
  - Sandy farmland without support fell and left a second block behind. It falls as sandy dirt now, and the plant on it breaks off.
- Config:
  - Changes in the file were often missed while the game ran, and sometimes settings went back to their defaults. Several settings changed by command one after another could reset the file.
  - A number in a list of the config stopped the game at the start, and an impossible id in `bark.generic_bark` wrote an error at every stripped log.
  - Players who joined a server whose config file had a mistake kept their own settings.
- Resource packs: the bark of logs with small, empty or broken textures was the pink and black missing texture, and packs with other oak leaf pile models took the models of the flowering oak leaf piles away.
- The game kept a world you had left in memory.
- Dynamic Trees: an error in the log about the roots of unknown trees.

### Removed
- 23 settings that did nothing, only broke things or that hardly anybody needs. With their default values nothing changes:
  - moss and cracks: `interest_for_face`, `patchiness`, `immune_chance`, `needs_air`
  - fire: `soul_campfire_start_fuel`, `soul_campfire_fuel_per_item`, `soul_campfire_max_fuel`
  - snow: `fancy_snow_on_upper_slab`, `during_snowstorm`, `natural_melting`, `winter_only`, `weather_tick_slowness`
  - water: `tick_delay_spread` (always half of `water_tick_delay` now), `player_block_distance_for_flowing`, `fast_biome_refill_at_sea_level_only`, `infinite_biome_non_consume_chance`, `default_sea_level_override`, `drowned_grass_uses_rules`
  - performance: `share_block_shapes_all_mods`
- The mod no longer shares equal block shapes to save memory: FerriteCore does this and more for the blocks of all mods, and we recommend installing it.

### Code and licences
- The parts that came from Moonlight Lib and Kiwi are gone: the trees of other mods with their leaf piles and barks, the config file, falling blocks and the data of snow-covered blocks are our own code now.
- The authors and licences of everything inside the mod are in the jar (`LICENSE`).
- About 1,300 lines of code less: unused code and small helper classes are gone.

## 2.3.0
### Added
- Oak flowers and the oak flower pile, for Biomes O' Plenty's flowering oak (hidden when that mod is not installed). They do everything azalea flowers do:
  - The flowering oak leaf pile drops them (12.5%), and shears take them off flowering oak leaves, leaf piles and saplings.
  - Used on oak leaves, an oak leaf pile or an oak sapling, or crafted with them, they make them flower.
  - They can be eaten and composted, crafted into oak flower piles, and used to craft or repair the flower crown.
  - Their own falling petals, and entries in EMI.
- Leaf piles of a tree and of the same tree in flower now stack: azalea with flowering azalea, oak with flowering oak. It works by hand, for falling leaves and for falling piles. The pile on the ground grows and keeps its kind.
- Bone meal on Biomes O' Plenty's flowering oak leaves makes the oak leaves around them flower, like flowering azalea leaves.
- Biomes O' Plenty: a hand-drawn texture for thin palm leaf piles, and new flowering oak leaf piles whose flowers keep their own colour.
- For texture makers: a picture named `<stage>_<type>_leaves_overlay.png` is drawn over a generated leaf pile without the colour of the leaves.
- Tree names of Biomes O' Plenty in German, Spanish, French, Portuguese and Chinese.

### Changed
- All of the mod's recipes now show up in the recipe book: 116 recipes were never unlocked before.
- Frost breaks as fast as a carpet.
- The flowering oak leaf pile counts as a flower, so bees like it.
- New texture for thin flowering azalea leaf piles.
- Steel wool is in the Tools & Utilities creative tab.
- Translations use Minecraft's and Biomes O' Plenty's own names. French was mostly rewritten; there are many fixes in Portuguese, and smaller ones in Chinese, German, Spanish, Ukrainian and Russian.

### Fixed
- Crash when a Weather2 sandstorm covered blocks with sand (since 2.2.0).
- Breaking snow that lay on a plant dropped the plant but left it standing, so flowers and berries could be copied endlessly. It now drops snowballs, like normal snow.
- Memory grew with every `/reload` (about 19 MB each time, since 2.2.0).
- Thin leaf piles no longer turned brown with age (since 2.2.0).
- Frost could not be collected. Any item with Silk Touch works now.
- Leaf piles sounded like azalea bushes.
- Azalea flower piles could drop acorns with Dynamic Trees.
- Bone meal on the flowering oak leaf pile made azaleas flower instead of oak leaves.
- A double mossy brick slab dropped only one slab.
- The thick top of a smoldering charred log was black.
- World generation with icicles filled the log with warnings.
- Sandy stairs, slabs and walls placed by commands were upside down or full of water.

## 2.2.0
### Added
- A shovel turns loam, silt, sandy dirt, earthen clay and their grassy forms into a dirt path, like dirt and grass (block tag `immersive_nature:flattens_to_dirt_path`). Earthen clay holding water stays as it is.
- Desire paths: grassy earthen clay wears into earthen clay and then dirt, like the other soils.
- Biomes O' Plenty: hand-drawn textures for thin dead and empyreal leaf piles.
- `seasons.tropical_biomes` and `seasons.normal_season_biomes`: make biomes tropical (a wet and a dry season) or keep the four normal seasons in them. They are added to Serene Seasons' tag `sereneseasons:tropical_biomes`, so other mods see them too.
- `performance.share_block_shapes_all_mods` (off): blocks of all mods keep equal block shapes once in memory, which saves memory in big modpacks.

### Changed
- Loamy, silty, sandy and earthen clay farmland drink from the water that keeps them wet, like vanilla farmland (`fluids.refill_and_evaporation.farmland_drain_water_chance`), and dry out faster in summer, like vanilla farmland (`seasons.summer_farmland_drying`). Earthen clay farmland looks for water before rain, as vanilla does.
- Leaf piles of all trees enrich the ground: acacia, cherry, azalea and Biomes O' Plenty leaf piles turn the dirt or grass below into loam, BOP fir, pine, redwood and cypress piles into podzol. Hellbark and empyreal leaf piles don't.
- Snow catching up on newly loaded chunks spends at most 2 ms per tick (up to 8 chunks), so loading many chunks at once no longer causes lag spikes; the other chunks catch up over the next ticks.
- Plants under snow and the Dynamic Trees compat no longer hide errors: a block from another mod that fails is still skipped as before, but the first failure of each kind is written to the log.
- Players and the server both need 2.2.0 (network version 2).

### Performance
- Random ticks are much cheaper, with the same results (checked side by side). In a test world with Biomes O' Plenty, Dynamic Trees and Serene Seasons, one chunk tick took, compared with 2.1.0: 3.26 → 1.40 µs in summer (-57%), 2.44 → 1.39 µs in autumn (-43%), 4.12 → 2.98 µs in winter with snow (-28%).
  - The season is read once per tick; biomes and the cold check are remembered for each ticked chunk; below y 81 the cold check is remembered per biome until the sub-season changes.
  - Chunk sections that are all one biome, and cells inside one biome at a biome border, answer biome lookups at once.
  - Snow weather skips dry columns and the snowfall maths when nothing falls; snow memory checks at most 4 columns per tick.
  - Growth checks run the cheapest tests first and roll one chance for all rare growths of a block (each still happens as often as before).
  - Our farmlands skip the block-by-block water search when the chunk sections around them hold no water.
- Less memory: our block states share equal shapes, and sandy blocks keep only the 5 sand ages the game uses (a sandy wall had 7128 block states, now 3240). Server memory after start in the same test: 573 → 540 MB.
- Faster world generation: icicles, frost, moss patches and silt aquifers use a faster version of vanilla's placement (same positions), and icicle clusters skip areas that are all air.
- Leaf piles and sandy blocks age without sending block updates to players (the age isn't shown anywhere).

### Fixed
- Sandy farmland dropped brown (dirt) dust instead of sand-coloured dust.
- Frosty glass panes hid the side of a glass block next to them, leaving a see-through hole.
- Jacaranda leaf piles: nearly invisible stray pixels made the pile look muddy from afar.

### Code cleanup
- One tick handler for the whole mod and one season snapshot per tick.
- Shared soil classes: one each for tillable soils, grassy soils and soil farmland (earthen clay farmland too) instead of one per soil.
- One effect packet instead of three; the icicle and the ice sickle use plain vanilla item classes; one drip particle helper.
- Settings read on every tick are kept in plain fields.

## 2.1.0
### Added
- Bees stay in their hives when it is cold enough to snow, the same as in rain, and fly out again when it gets warm (`seasons.bees_stay_home_in_cold`).
- Snowfall burns campfire fuel faster, the same as rain, for campfires under the open sky.
- Furnaces, smokers and blast furnaces can set fire to flammable blocks they touch (block growth `ignite_furnaces`).
- New config options:
  - `snow.accumulation.snowfall_amount`: how much snow falls. The default 0.25 gives about 2 layers per snowy day instead of a whole block.
  - `fluids.refill_and_evaporation.lake_evaporation`: full water blocks and water over water evaporate 20 times slower than puddles, so ponds and lakes no longer dry out in one season.
  - `mossy_blocks.spread_speed`: how fast moss spreads (default 0.2).
- `config_version`: old config files get the new default values once. Values you changed yourself are kept.

### Changed
- Snow melts at the speed of the climate: a block of snow takes about 5 days in early spring and about 2 in late spring (it used to melt in a few hours). Torches and other heat still melt it at once (`snow_melt_speed` 1.5 -> 0.07).
- Slower world changes: mud dries in about 11 days and never in swamps, empty farmland turns into dirt in about a season, unused paths in about a year.
- Cracks next to air form slower (`crack_next_to_air_minutes` 60 -> 1440), iron rusts slower (`rusting_rate` 0.06 -> 0.015).
- Grass survives a short puddle (grass rules of `water_soaking` x0.1).
- Torches set things on fire 20 times more rarely and have their own block growth (`ignite_torches`); campfires are unchanged.
- `winter_fire_speed` 0.75 -> 1.0: the cold of winter already slows fire.
- Spider webs only appear in rooms at least 3 blocks high, never at head height.
- Candles are recognised by the candles tag, so candles from other mods work too.
- Plain loot tables (blocks that drop themselves, slabs, doors) are made in code. They are the same as before, and data packs can still replace them.

### Removed
- Cut iron and plate iron with their stairs, slabs, rust stages and waxed versions (48 blocks), their recipes and 17 recipe advancements. **In old worlds these blocks turn into air.**
- The optional "visual waxed iron items" resource pack. Waxed blocks still have their own names, so you can tell them apart in tooltips and Jade.
- `winter_evaporation`: the season temperature already sets evaporation.

### Fixed
- Snow melted by random ticks ignored the snow melt speed and melted about 2.5 times faster than set.

### Smaller jar (2121 KB -> 1846 KB)
- Files are packed with zopfli, a stronger deflate that every zip reader understands; folder entries are left out.
- Smaller mod icon (480x241, looks the same in the mod list).
- Smaller icicle sounds.
- Unused classes removed.

## 2.0.0
### Added
#### Seasons and climate
- Climate by biome (config section `climate`): evaporation follows the biome temperature, rain water and snowfall follow the biome wetness, snow melts by temperature and season. Per-biome lists (`biome_evaporation`, `biome_rain`, `biome_snowfall`, `biome_snow_melt`) override the values worked out from the biome, for example for deserts.
- Melting snow leaves water: 1/8 block per layer with a chance, at the spot or at the foot of the pile (`climate.snow_meltwater`). No meltwater next to torches and other light sources.
- Plants (grass, flowers, saplings, mushrooms, vines, moss) don't grow where it is cold enough to snow (`seasons.cold_plant_growth`). In caves they keep growing in winter.
- Fire burns and spreads faster in summer and in hot biomes, slower in winter and in cold ones (`climate.fire_temperature_effect`, `summer_fire_speed`, `winter_fire_speed`). Snowfall puts fire out like rain (`climate.snowfall_puts_out_fire`). Outside the season dimensions (the Nether) fire is unchanged.
- In winter cold-loving animals (rabbits, foxes, polar bears, wolves, goats) spawn more often and the others less, only from the biome's own spawn list (`seasons.cold_animals`, `winter_cold_animal_spawn`, `winter_other_animal_spawn`).
- Seasonal speeds for path decay, mud drying, spider webs, farm animals and farmland decay (`seasons.seasonal_world_changes`).
- Oceans and rivers freeze only along the shore: 1 block wide, 2 in mid winter, 3 in late winter. Lakes freeze fully.
- Frost also forms on walls, ceilings and windows, but not in lit (warm) rooms. It melts through the morning and stays in the shade where it is cold enough to snow. Outside snowy biomes frost forms 4 times less often.

#### World changes (instead of Overgrowth)
- Spider webs in dark corners of rooms built of planks and stone bricks.
- Empty farmland slowly turns back into dirt; planted farmland and its crops are left alone.
- Small lava pools cool into cobblestone; mud away from water dries into dirt; dirt paths nobody walks on turn back into dirt; nylium spreads onto netherrack; grass spawns the animals of its biome now and then.

#### Fire
- Fire spreads to thick Dynamic Trees trunks and chars them; the fire on the trunk sides is drawn in tiles instead of one stretched texture.

#### Buildings
- Lived-in places weather slower: moss, cracks and rust on blocks lit by torches, lanterns and other light sources happen 4 times less often, and cobwebs appear only in dark rooms (config section `lit_buildings`: `weathering_multiplier`, `light_level`, `webs_need_darkness`).

#### Biomes O' Plenty
- Hand-drawn textures for thin red, orange and yellow maple leaf piles.

### Changed
- All snow, ice and weather temperature comes from Serene Seasons: snow and ice melt wherever it is too warm for snow, so cold biomes keep their snow and ice all year.
- Campfires start with 6000 ticks of fuel and hold up to 20000 (were 4000 and 8000); how much faster they burn in the rain is set by `fire.campfires.rain_fuel_multiplier`.
- Autumn leaf fall x1.5 (was x3), summer evaporation x1.5 (was x2).
- Mulch uses the Serene Seasons temperature instead of a hot biome tag.

### Removed
- The Overgrowth system (its mechanics are now block growths, see above).
- Our own warm season and `snow.accumulation.warm_season_melting` (melting follows Serene Seasons).
- Config options that did nothing: `melt_in_warm_biomes` and the client falling leaf particle options.
- 16 unused tags, 8 unused block growth position tests (`and`, `or`, `nand`, `height`, `entity`, `light`, `pos_random`, `temperature_range`), unused models and the Fabric Seasons compat tag.
- The bark item for woods that can't be stripped (charred wood).

### Fixed
- Cold-loving animals never spawned in winter.
- Snow melting in warm weather made every weather column do up to 7 times more work; now only spots with snow repeat the melting.
- Each wood drops and repairs with its own bark again (the generic bark is only for woods without one).
- Fulgurite drops itself when mined with a pickaxe.
- Snowfall frosts grass and ferns again.
- Falling icicles fall all the way and hurt what they land on (they used to shatter right away).
- Rooted dirt and rooted grass spread only within 2 blocks of a living tree trunk (they spread everywhere).
- Snow memory no longer melts columns that are still cold.
- Missing names: cherry and mangrove leaf piles, cherry, bamboo and mangrove bark; Biomes O' Plenty wood names in Russian and Ukrainian.

### Code cleanup
- One entry point and one registration; the snow, fluids, desire paths, config command and compat code sorted into their own packages.
- Mixins sorted by topic (block, plants, fire, entity, world, fluids, snow, compat, client); several merged; compat mixins are skipped when their mod is missing (no more class loading warnings).
- Dead code, unused methods, accessors and imports removed.
- All PNG files re-packed without metadata (pixels unchanged).

## 1.9.0
### Required
- Serene Seasons 9.1.0.3 or newer is now required. Serene Seasons Fix is marked incompatible (its season clock is built in).
- Kiwi and Moonlight Lib are no longer needed: the parts of them the mod used are now its own code.

### Added
#### Seasons
- The season follows the world time: sleeping and `/time set` move the season too (`seasons.follow_world_time`). With `doSeasonCycle` off, or with nobody online when seasons don't progress offline, the season stays put.
- Seasons and `/season` work only in the dimensions Serene Seasons allows.
- `/immersive_nature season info | sync | set <time> | start <time>`.
- Everything that depends on warmth now uses the temperature of the current season from Serene Seasons instead of the plain biome temperature: ice melting by day, icicles (growing, melting, dripping), thin ice, ice growth, snowy blocks and blizzards in thunderstorms.
- Frost no longer needs one of the icy biomes: it forms on cold nights anywhere, for example in plains in winter.
- From late spring to early autumn plants on grass grow faster: twice as fast by default (`seasons.summer_plant_growth`). In tropical biomes this happens in the wet season (`seasons.tropical_wet_season_plant_growth`).
- In autumn leaves fall into leaf piles 3 times more often (`seasons.autumn_leaf_fall`). Leaf piles take the seasonal leaf colour from Serene Seasons.
- Water evaporates twice as fast in summer (`seasons.summer_evaporation`) and 4 times slower in winter (`seasons.winter_evaporation`). It doesn't evaporate where it is cold enough to freeze. In tropical biomes the dry season counts as summer.
- Farmland away from water dries out twice as fast in summer (`seasons.summer_farmland_drying`).
- In the cold the top layer of water freezes also where it has no open sky: under roofs, under leaves, in caves. Ice doesn't grow down through the water under it.
- From late spring to early autumn all snow melts, also in cold biomes, and so does the ice made by freezing water. Glaciers and ice you placed stay in cold biomes (`snow.accumulation.warm_season_melting`).

#### Snow
- Snow piles up without a limit: each snowfall tick adds one layer, also on top of old snow, and a full layer gets a new one on top. How deep it gets depends on how long it snows.
- Wind blows falling snow up to 3 blocks sideways, also under roofs and overhangs: 50% falls straight down, 25% lands 1 block away, 15% 2 blocks, 10% 3 blocks (`snow.accumulation.drift`).
- Snow also falls next to heat (torches, campfires, lava), but melts again within a few seconds.
- No snow falls in a chunk whose neighbouring chunks are not loaded.
- During snowfall still water freezes all over, not only at its edges (`snow.accumulation.freeze_water_during_snowfall`).
- Blizzards: in a thunderstorm while it snows, snow falls 3 times faster (`snow.accumulation.blizzard_multiplier`).
- Weather2: its snowstorms count as snowfall, also outside cold biomes (that snow melts again there later). How much snow they bring is set by `snow.accumulation.weather2_snowstorm_snow` (3 by default, 0 = none from Immersive Nature).
- Snow memory (`snow.memory.enabled`): the world remembers how much snow lies on the ground. Chunks far from players, and chunks loaded later, get the snow that fell or melted meanwhile, so the whole world matches the snow around the players. If the snow is gone around the players, newly loaded chunks get none, however long ago the snowfall was. Spots a player cleared during a snowfall are not filled again by the same snowfall. Ice made by freezing is remembered so it can melt in spring, the top layer first.
- `/immersive_nature snow info | depth <layers>` shows and sets the snow depth.

#### Fire
- A water bottle used on fire puts it out and becomes an empty bottle (`fire.putting_out.water_bottle`).
- Putting out fire with your hand costs 1 health point (`fire.putting_out.punch_damage`).
- A burning arrow sets fire where it hits and burns away grass and ferns there (`fire.spreading.fire_arrows`).
- Lit torches, campfires and furnaces set flammable blocks up to 2 blocks away on fire; lit candles only the blocks they touch (`fire.spreading.torches_campfires_furnaces`, `fire.spreading.candles`; only with `doFireTick`).
- Campfires burn fuel. A campfire placed by a player is unlit and has 4000 ticks of fuel. Right-clicking it with a burnable item adds 500 ticks, up to 8000. In the rain it burns twice as fast. Over its last 1000 ticks it slowly gets darker, and with no fuel left it turns into a layer of ash; the food on it burns with it. A lit campfire also burns the time skipped by sleeping. Put out with a shovel it keeps its fuel. Campfires from structures, old worlds and commands never go out. The values are in `fire.campfires`, separately for soul campfires.
- Jade shows how long a campfire still burns.

#### Water
- Water soaks into the ground only when it has at most 5 of 8 levels (`water_soaking.max_water_levels`).

### Changed
- Lighter default water physics: water looks 4 blocks for a way down (`water_flow_distance`, was 16) and makes a flow step every 16 ticks (`water_tick_delay`, was 4), plus up to 8 random ticks (`tick_delay_spread`, was 0) so water doesn't move all at once. In a fresh test world the server tick went from 55 ms to about 18 ms. Existing config files keep their old values.
- The old Overgrowth rule "campfires go out over time" is replaced by campfire fuel.

### Removed
- Automatic fluid performance and the `fluids.performance` section (water always uses `water_flow_distance`).
- Old block ids from Immersive Weathering and Snow! Real Magic are no longer converted when an old world is loaded.
- Config options `snow.accumulation.max_layers` (snow has no limit now), `snow.accumulation.spawn_max_light_level` (heat melts snow instead) and `campfires_go_out`.

### Fixed
- Heavy leaf pile textures keep their real colours (red and blue were swapped).
- In single player and on LAN the host's config is no longer replaced by a copy in memory, so `/immersive_nature config` saves again. After leaving a server you play with your own config again.

### Config
- One section `fire` with `charring`, `soot`, `spreading`, `putting_out` and `campfires` (charring, soot, campfires, leaf pile fires and moss burning moved there).
- New options in `seasons`, `snow.accumulation`, `snow.memory` and `water_soaking` (see above).

### Code cleanup
- One Gradle project for Forge instead of common + forge; Architectury and Fabric leftovers removed.
- One config inside: snow, fluids and Overgrowth read the Immersive Nature config directly.
- All mixins in one list, one mixin per Minecraft class; one network channel for all packets.
- Snow blocks register through Forge (same ids).

### Credits
- Ideas, no code taken: Better Burning, Fire Arrows Ignite Fire, Ignition, Unlit Campfire, Serene Seasons Fix, Serene Seasons Plus.

## 1.8.0
### Added
- `/immersive_nature config`: every option of the config file (fluids, snow and all the others) can be read and changed in game. Without arguments it lists the sections; `/immersive_nature config <section>` lists its options with their values; `/immersive_nature config <option>` shows the value, the default, what is allowed and the description; `/immersive_nature config <option> <value>` changes it (`default` puts the default back, lists are written as `a,b,c`). The change is checked, written into the config file and applied at once, also for the players online. For operators and the owner of a single player world.
- `/immersive_nature stats [seconds]` (operators): measures for 30 seconds (or 5-600) how much server time each part of the mod takes (random ticks, water and lava flow, fluid interactions, erosion, growths, Overgrowth, snow weather, rain water, desire paths) and prints a few short lines in English: ms per second, share of the tick, calls per second and time per call. Also written to the server log.
- Automatic fluid performance (`fluids.performance`, on by default): while the server's average tick stays at `target_mspt` (25 ms) or above, water looks less far for a way down (`water_flow_distance` is lowered 2 blocks per check, down to `min_flow_distance`, 4); while the tick is below `raise_below_mspt` (20 ms) it goes back up 1 block per check to the configured distance. Flow speed and all other settings are never touched. It starts 30 seconds after the server starts and logs one short line when the distance changes (`messages`).
- Frost forms on the ground in icy biomes: at night a layer of frost now and then appears on open stone, grass, dirt, podzol, gravel, cobblestone, andesite, diorite, granite, deepslate, tuff and calcite, and spreads a little. It melts by day as before. Glass still frosts over at night.
- Bricks, stone bricks, tiles and their stairs, slabs and walls crack on their own where they touch air, about once an hour of game time per block (`cracked_blocks.crack_next_to_air_minutes`, 0 = off). `cracked_blocks.spread_speed` sets how fast cracks spread from lava, fire and other cracks.
- Biomes O' Plenty: hand-drawn textures for thin jacaranda and snowblossom leaf piles.

### Fixed
- Lava and water with Flowing Fluids levels: lava with all 8 levels hardens into obsidian when it touches water, lava with fewer levels into stone (was cobblestone), and each time 1 level of that water is used up (falling water and waterlogged blocks are not). The same goes for andesite, granite, diorite, smooth basalt and crying obsidian. Lava flowing down into water turns that block into stone and uses up only 1 level; the rest is pushed aside. Hardened lava is no longer also pushed into the blocks around it (that made extra lava and could turn the water next to it into stone). Before, these rules never ran on Forge.
- Snow melts in the rain: every random tick in the rain takes one layer off (before, two rules fought: one removed the whole stack at once, the other ignored rain).
- Tall plants grow again: tall grass, large ferns, tall seagrass and tall flowers (lilac, rose bush, peony, sunflower). Before, the short plant vanished instead (seagrass left air under water).
- Lightning cracks bricks again (stone bricks, bricks, nether and deepslate bricks, tiles and their stairs, slabs and walls).
- Icicles react to noise again: explosions, lightning, doors, chests and note blocks can make them fall.
- `rusting.rusting = false` really turns rusting off.
- Fulgurite glows and gives a redstone signal for one minute after it forms, then turns off (it stayed on forever).
- Sandstorms no longer delete what stands on stone, cobblestone and stone bricks (torches, rails, redstone, flowers).
- Adventure mode: tools and items no longer change blocks (cracking, rust, moss, bark, sand, snow, Dynamic Trees branches), like vanilla.
- Thin ice no longer shows fake cracks on the screen.
- A shovel on a sandy block takes one sand level off in one step (it changed the block twice).
- Statistics count the real item used up by Immersive Nature blocks (it was "air").
- Dynamic Trees: a dead charred trunk stands on the ground instead of floating, and the top of a thick smoldering trunk has its texture.
- After a `/immersive_nature config` change in single player, the automatic performance settings no longer fall back to their defaults.

### Changed
- Rain water rework: it is always on and no longer depends on where players are; it gathers in every loaded active chunk where it rains, also in other dimensions (`rain_water.other_dimensions`). `rain_water.radius` and `rain_water.chance` became `rain_water.chance_per_chunk` (about once every 6 minutes per chunk). Each spot adds 1 water level (`rain_water.amount`, was 4), so puddles grow slowly while it rains. Rain adds water only this way: the Flowing Fluids rain refill is removed.
- Mud forms only where water soaks into the ground: rain no longer turns dirt into mud directly, and water erosion washes coarse dirt into gravel.
- Putting out fire, smoldering charred blocks or smoldering branches with water uses up one level of that water (falling water and waterlogged blocks are not used up). Water puts things out when it arrives in a block, not on every level change.
- Water: a flow step every 4 ticks by default (`water_tick_delay`, was 2) and looks for a way down up to 16 blocks away (`water_flow_distance`, was 4, can be set up to 64). Existing config files keep their values.
- Leaf piles under trees: 5% chance per random tick of a bottom leaf (was 40%), so they build up about 8 times slower.
- Smoldering charred wood and smoldering Dynamic Trees branches give light level 4 (was 2). Smoldering ash stays at 3.
- Biomes O' Plenty places its own leaf piles in world generation again; they burn like ours (`leaf_piles.leaf_pile_fires`).
- Dynamic Trees: every burning branch chars, thin or thick.
- Weather2: storms always count as rain and sandstorms always make sand piles. Rain water per storm: rain 3, thunderstorm 2, high wind 0.5, hail 0.8, tornado 1.5 (all were 1).
- More natural defaults: snow piles up in any snowfall; thin ice melts on warm days without rain, in the Nether and where it is too bright; flowing water pushes players and boats; falling snow that lands in water melts.
- New defaults: cracking bricks with a pickaxe drops a brick, a wet sponge dries when it rusts iron, logs from other mods without their own bark give oak bark.
- Lightning on sand always has a 60% chance to make fulgurite.
- Desire paths: one `wear_to_change` for all ground; sand needs twice as much walking (`sand_wear_to_change` 1000).
- Icicles and the ice sickle can't be eaten.
- Dark forests no longer grow "scarecrows" (fence with a pumpkin).
- Removed Overgrowth parts that copied our mechanics or made no sense (coast decline, lava degradation, underwater plants, anvils pressing sand) and its torch burn-out (Hardcore Torches does it).
- `fluids.refill_and_evaporation.dimension_sea_level_overrides` takes dimension ids, e.g. `["minecraft:the_nether=31"]`.

### Config
- Options grouped by mechanic: `plants`, `leaf_piles`, `mossy_blocks`, `cracked_blocks`, `rusting`, `bark`, `charring`, `soot`, `ice`, `lightning_growths`, `water_erosion`, `water_soaking`, `rain_water`, `desire_paths`, `storms`, `weather2`, `fluids.performance`. Moved options go back to their default in existing files.
- Removed options: `general.creative_tab`, `general.drop_in_creative`, `general.block_growths` (use `block_growth_blacklist`), `leaf_piles.no_bop_leaf_piles`, `icicle.react_to_vibrations`, `icicle.disable_icicles` (`spawn_rarity = 0` stops icicles), `lightning_growths.fulgurite_chance`, the Dynamic Trees charring radius and chance options, `rain_water.enabled`, `rain_water.radius`, `rain_water.chance`, `weather2.storms_are_rain`, `weather2.sandstorms_make_sand_piles`, `overgrowth.mud_in_rain`, `snow.gravity`, `snow.making_ice`, `natural_melting`, `fluids.refill_and_evaporation.rain_refill_chance`, `rain_fills_water_higher` and `min_lava_level_for_obsidian`.
- Removed the `/flowing_fluids` command and its presets; everything is in the config file and `/immersive_nature config`.
- The config command and the file use one list of options with one default each.

### Performance
- Random ticks: each block keeps its own list of growths, so most blocks are done with one read; blocks inside the ticked chunk and their biomes are read straight from that chunk; everything Immersive Nature does in a chunk tick runs from one place; growth checks no longer build lists and randoms. Same results, checked side by side.
- Water and lava: the search for a way down looks at each block once (about 10 times faster); fluid generators and Forge's fluid reactions read the blocks around once; when a block changes next to a fluid, the fluid is only fully checked if the new block can take part in a reaction (these checks went from 17% to 4.5% of the tick in a water test); fewer temporary objects in every flow step.
- Smaller savings in desire paths, charred blocks, moss and crack spreading, Weather2 lookups, Overgrowth and water soaking.
- Client: fresh leaf piles skip colour mixing; render types are registered once.

### Code cleanup
- Removed unused models, methods, tags and imports, the old Flowing Fluids command, presets and automatic performance, and the code replaced by newer code in this version.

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
