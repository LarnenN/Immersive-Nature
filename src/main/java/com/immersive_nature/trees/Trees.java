package com.immersive_nature.trees;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.integrations.DynamicTreesCompat;
import com.immersive_nature.reg.ModBlocks;
import com.immersive_nature.reg.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The trees of the game, of Minecraft and of every other mod: found by the names of their blocks (fir_leaves,
 * fir_planks, fir_log, stripped_fir_log) as soon as all mods have made their blocks. Then the mod adds a leaf pile for
 * every kind of leaves and a bark for every wood an axe can strip.
 */
public final class Trees {

    /** Oak leaves, known before the others: the flower piles count as a pile of them. */
    public static final Leaves OAK = new Leaves(new ResourceLocation("oak"), Blocks.OAK_LEAVES);

    private static final String[] PLANKS = {"planks", "plank"};
    private static final String[] LOG = {"log", "stem", "stalk"};
    private static final String[] WOOD = {"wood", "hyphae", "bark"};
    /** Mods whose logs and leaves are copies of those of other mods, with a lock or another pattern. */
    private static final Set<String> COPIES = Set.of("absentbydesign", "chipped", "compressedblocks", "securitycraft");

    private static final Map<ResourceLocation, Leaves> LEAVES = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Wood> WOODS = new LinkedHashMap<>();
    /** The wood each log, wood and stripped block belongs to. */
    private static final Map<Block, Wood> WOOD_OF = new HashMap<>();
    private static volatile boolean found;

    private Trees() {
    }

    /** True once all trees are known and their leaf piles and barks exist. */
    public static boolean areFound() {
        return found;
    }

    @Nullable
    public static Leaves leaves(ResourceLocation id) {
        return LEAVES.get(id);
    }

    /** The wood that has this log or wood, stripped or not. */
    @Nullable
    public static Wood woodOf(Block block) {
        return WOOD_OF.get(block);
    }

    public static void init(IEventBus modBus) {
        // mods add blocks first, then items, then entity types: by then no block is missing
        modBus.addListener(EventPriority.HIGHEST, (RegisterEvent event) -> {
            if (!found && event.getRegistryKey().equals(ForgeRegistries.Keys.ENTITY_TYPES)) findAll();
        });
    }

    private static void findAll() {
        long start = System.nanoTime();
        findLeaves();
        findWoods();
        reopen(ForgeRegistries.BLOCKS, () -> ModBlocks.registerLeafPiles(LEAVES.values()));
        reopen(ForgeRegistries.ITEMS, () -> ModItems.registerOfTrees(WOODS.values()));
        found = true;
        ImmersiveNature.LOGGER.info("Found the leaves of {} and the wood of {} trees in {} ms",
                LEAVES.size(), WOODS.size(), (System.nanoTime() - start) / 1_000_000);
    }

    /** Adds something to a registry that Forge has already closed. */
    private static void reopen(IForgeRegistry<?> registry, Runnable adding) {
        ForgeRegistry<?> forge = (ForgeRegistry<?>) registry;
        boolean closed = forge.isLocked();
        forge.unfreeze();
        adding.run();
        if (closed) forge.freeze();
    }

    private static void findLeaves() {
        List<Block> others = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            // Dynamic Trees has blocks of its own for the leaves of other mods
            if (!(block instanceof LeavesBlock) || DynamicTreesCompat.isDynamicLeaves(block)) continue;
            ResourceLocation id = idOf(block);
            // hanging leaves belong to a tree that has leaves already
            if (COPIES.contains(id.getNamespace()) || id.getPath().contains("hanging")) continue;
            String tree = treeOf(id, "leaves");
            if (tree != null) LEAVES.putIfAbsent(id.withPath(tree), new Leaves(id.withPath(tree), block));
            else others.add(block);
        }
        // leaves that are called something else, like peach_blossoms: the tree also has a log or a sapling
        for (Block block : others) {
            ResourceLocation id = idOf(block);
            String tree = StringUtils.substringBeforeLast(id.getPath(), "_");
            if (blockOf(id, tree, "log", "stem", "sapling") != null) LEAVES.putIfAbsent(id.withPath(tree), new Leaves(id.withPath(tree), block));
        }
    }

    /** A wood is known by its planks: they burn or not, and the log of the same mod is called like them. */
    private static void findWoods() {
        Map<Block, Block> stripped = stripped();
        Map<Block, Block> logs = new LinkedHashMap<>(); // the log for all planks, null if none is called like them
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = idOf(block);
            String tree = COPIES.contains(id.getNamespace()) ? null : treeOf(id, PLANKS);
            if (tree != null) logs.put(block, blockOf(id, tree, LOG));
        }
        logs.forEach((planks, log) -> {
            ResourceLocation id = idOf(planks);
            String tree = treeOf(id, PLANKS);
            if (log != null) addWood(id.withPath(tree), planks, log, stripped);
            else for (Block other : logsOfOtherName(id, tree, logs, stripped.keySet())) {
                String own = treeOf(idOf(other), LOG);
                addWood(id.withPath(own != null && own.endsWith('_' + tree) ? own : tree), planks, other, stripped);
            }
        });
    }

    /**
     * Some logs are not called like their planks. The tree may still be somewhere in the name: bamboo_block,
     * blooming_stem (bloom_planks), blue_archwood_log and red_archwood_log (archwood_planks). Or these are the only planks
     * of the mod without a log and that is its only log without planks: chorus_cane_block (chorus_nest_planks).
     */
    private static List<Block> logsOfOtherName(ResourceLocation planks, String tree, Map<Block, Block> logs, Set<Block> strippable) {
        boolean onlyPlanks = logs.keySet().stream().filter(other -> logs.get(other) == null && isOfMod(planks, other)).count() == 1;
        return strippable.stream().filter(log -> {
            String name = idOf(log).getPath();
            boolean isWood = treeOf(idOf(log), WOOD) != null || StringUtils.endsWithAny(name, WOOD);
            return isOfMod(planks, log) && !isWood && !logs.containsValue(log) && (onlyPlanks || ('_' + name).contains('_' + tree));
        }).toList();
    }

    private static void addWood(ResourceLocation id, Block planks, Block log, Map<Block, Block> stripped) {
        Block wood = blockOf(id, id.getPath(), WOOD);
        if (wood == null && StringUtils.endsWithAny(id.getPath(), WOOD)) wood = get(id); // livingwood_log, livingwood
        Wood found = new Wood(id, log, wood, stripped.get(log), wood == null ? null : stripped.get(wood),
                planks.defaultBlockState().ignitedByLava());
        if (WOODS.putIfAbsent(id, found) != null) return;
        for (Block block : new Block[]{log, wood, found.strippedLog(), found.strippedWood()}) {
            if (block != null) WOOD_OF.putIfAbsent(block, found);
        }
    }

    /** What an axe makes of the logs and woods of all mods: from its own list, else by the names of the blocks. */
    private static Map<Block, Block> stripped() {
        Map<Block, Block> stripped = new LinkedHashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            BlockState state = block.defaultBlockState();
            BlockState bare = state.hasProperty(BlockStateProperties.AXIS) ? AxeItem.getAxeStrippingState(state) : null;
            if (bare != null) stripped.put(block, bare.getBlock());
        }
        for (Block bare : BuiltInRegistries.BLOCK) {
            ResourceLocation id = idOf(bare);
            if (!id.getPath().contains("stripped")) continue;
            Block block = get(id.withPath(id.getPath().replace("stripped_", "").replace("_stripped", "")));
            if (block != null && block != bare) stripped.putIfAbsent(block, bare);
        }
        return stripped;
    }

    /** The tree in the name of a block: "fir" in fir_leaves and leaves_fir, "ash" in wood/planks/ash (TerraFirmaCraft). */
    @Nullable
    private static String treeOf(ResourceLocation block, String... things) {
        String path = block.getPath(), name = path.substring(path.lastIndexOf('/') + 1);
        for (String thing : things) {
            if (name.endsWith('_' + thing)) return StringUtils.removeEnd(name, '_' + thing);
            if (name.startsWith(thing + '_')) return StringUtils.removeStart(name, thing + '_');
            if (path.equals("wood/" + thing + '/' + name)) return name;
        }
        return null;
    }

    /** The other way round: the block of the same mod that is one of these things and is called like the tree. */
    @Nullable
    private static Block blockOf(ResourceLocation mod, String tree, String... things) {
        for (String thing : things) {
            for (String name : new String[]{tree + '_' + thing, thing + '_' + tree, "wood/" + thing + '/' + tree}) {
                Block block = get(mod.withPath(name));
                if (block != null) return block;
            }
        }
        return null;
    }

    private static ResourceLocation idOf(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block);
    }

    private static boolean isOfMod(ResourceLocation mod, Block block) {
        return idOf(block).getNamespace().equals(mod.getNamespace());
    }

    @Nullable
    private static Block get(ResourceLocation id) {
        return BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
    }
}
