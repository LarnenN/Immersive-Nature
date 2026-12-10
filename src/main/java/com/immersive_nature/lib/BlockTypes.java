// Ported from Moonlight Lib by MehVahdJukaar (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0:
// the wood and leaves type registries, how they are found, the known odd woods of other mods, and the late
// registration of blocks and items made for every type.
package com.immersive_nature.lib;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Every wood and leaves type of the game, found by the names of their blocks after all mods registered their blocks.
 * Immersive Nature makes a leaf pile for each leaves type and a bark for each wood type: those are registered here,
 * late, once the types are known.
 */
public final class BlockTypes {

    public static final Registry<WoodType> WOOD = new Registry<>("wood_type") {
        @Override
        protected Optional<WoodType> detect(Block block, ResourceLocation id) {
            return detectWood(this, block, id);
        }
    };

    public static final Registry<LeavesType> LEAVES = new Registry<>("leaves_type") {
        @Override
        protected Optional<LeavesType> detect(Block block, ResourceLocation id) {
            return detectLeaves(this, block, id);
        }
    };

    /** Minecraft's oak leaves, known from the start (the azalea flower pile uses it) */
    public static final LeavesType OAK_LEAVES = new LeavesType(new ResourceLocation("oak"), Blocks.OAK_LEAVES);

    /** what to register for the found types, run in this order */
    private static final List<Runnable> BLOCK_REGISTRATIONS = new ArrayList<>();
    private static final List<Runnable> ITEM_REGISTRATIONS = new ArrayList<>();
    private static volatile boolean registered;

    private BlockTypes() {
    }

    @SuppressWarnings("unchecked")
    static <T extends BlockType> Registry<T> registryOf(BlockType type) {
        return (Registry<T>) (type instanceof WoodType ? WOOD : LEAVES);
    }

    @Nullable
    public static <T extends BlockType> T getBlockTypeOf(ItemLike itemLike, Class<T> typeClass) {
        Registry<?> reg = typeClass == WoodType.class ? WOOD : LEAVES;
        return typeClass.cast(reg.getBlockTypeOf(itemLike));
    }

    public static <T extends BlockType> void addDynamicBlockRegistration(Registry<T> types, BiConsumer<BiConsumer<ResourceLocation, Block>, Collection<T>> function) {
        BLOCK_REGISTRATIONS.add(() -> run(ForgeRegistries.BLOCKS, types, function));
    }

    public static <T extends BlockType> void addDynamicItemRegistration(Registry<T> types, BiConsumer<BiConsumer<ResourceLocation, Item>, Collection<T>> function) {
        ITEM_REGISTRATIONS.add(() -> run(ForgeRegistries.ITEMS, types, function));
    }

    private static <T extends BlockType, E> void run(IForgeRegistry<E> registry, Registry<T> types,
                                                       BiConsumer<BiConsumer<ResourceLocation, E>, Collection<T>> function) {
        if (registry instanceof ForgeRegistry<E> fr) {
            boolean frozen = fr.isLocked();
            fr.unfreeze();
            function.accept(registry::register, types.getValues());
            if (frozen) fr.freeze();
        }
    }

    /** true once every wood and leaves type is known and their blocks and items are registered */
    public static boolean isReady() {
        return registered;
    }

    public static void init(IEventBus modBus) {
        // the entity types are registered right after all blocks and items: every mod's blocks exist by then
        modBus.addListener(EventPriority.HIGHEST, BlockTypes::onRegister);
    }

    private static void onRegister(RegisterEvent event) {
        if (registered || !event.getRegistryKey().equals(ForgeRegistries.ENTITY_TYPES.getRegistryKey())) return;
        long start = System.nanoTime();
        addKnownTypes();
        WOOD.buildAll();
        LEAVES.buildAll();
        WOOD.finalizeAndFreeze();
        LEAVES.finalizeAndFreeze();
        BLOCK_REGISTRATIONS.forEach(Runnable::run);
        ITEM_REGISTRATIONS.forEach(Runnable::run);
        BLOCK_REGISTRATIONS.clear();
        ITEM_REGISTRATIONS.clear();
        registered = true;
        ImmersiveNature.LOGGER.info("Found {} wood and {} leaves types in {} ms", WOOD.getValues().size(),
                LEAVES.getValues().size(), (System.nanoTime() - start) / 1_000_000);
    }

    // ---------------------------------------------------------------------------------------------------------- types

    private static final Set<String> WOOD_BLACKLISTED_MODS = Set.of(
            "chipped", "compressedblocks", "securitycraft",
            "absentbydesign", "immersive_weathering", "dynamictrees", "dt");

    private static Optional<WoodType> detectWood(Registry<WoodType> reg, Block baseBlock, ResourceLocation baseRes) {
        String name = null;
        String path = baseRes.getPath();
        String namespace = baseRes.getNamespace();

        // TerraFirmaCraft and ArborFirmaCraft
        if (namespace.equals("tfc") || namespace.equals("afc")) {
            if (path.contains("wood/planks/")) {
                var log = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(namespace, path.replace("planks", "log")));
                if (log.isPresent()) {
                    ResourceLocation id = new ResourceLocation(namespace, path.replace("wood/planks/", ""));
                    return Optional.of(new WoodType(id, baseBlock, log.get()));
                }
            }
            return Optional.empty();
        }

        if (path.endsWith("_planks")) {
            name = path.substring(0, path.length() - "_planks".length());
        } else if (path.startsWith("planks_")) {
            name = path.substring("planks_".length());
        } else if (path.endsWith("_plank")) {
            name = path.substring(0, path.length() - "_plank".length());
        } else if (path.startsWith("plank_")) {
            name = path.substring("plank_".length());
        }
        if (name != null && !WOOD_BLACKLISTED_MODS.contains(namespace)) {
            BlockState state = baseBlock.defaultBlockState();
            // a full block: at most two properties and not a slab
            if (state.getProperties().size() <= 2 && !(baseBlock instanceof SlabBlock)) {
                name = name.replace("/", "_");
                ResourceLocation id = new ResourceLocation(namespace, name);
                Block logBlock = WoodType.findLog(id);
                if (logBlock != null && !reg.contains(id)) {
                    return Optional.of(new WoodType(id, baseBlock, logBlock));
                }
            }
        }
        return Optional.empty();
    }

    private static Optional<LeavesType> detectLeaves(Registry<LeavesType> reg, Block baseBlock, ResourceLocation blockId) {
        String name = null;
        String path = blockId.getPath();
        if (path.endsWith("_leaves")) {
            name = path.substring(0, path.length() - "_leaves".length());
        } else if (path.startsWith("leaves_")) {
            name = path.substring("leaves_".length());
        }
        String namespace = blockId.getNamespace();
        boolean blacklisted = namespace.equals("securitycraft") || namespace.equals("dynamic_trees") ||
                namespace.matches("dynamictrees|dt\\w+") || path.contains("hanging");
        if (name != null && !blacklisted && baseBlock instanceof LeavesBlock) {
            ResourceLocation id = new ResourceLocation(namespace, name);
            if (!reg.contains(id)) return Optional.of(new LeavesType(id, baseBlock));
        }
        return Optional.empty();
    }

    /** Minecraft's own types first, then woods and leaves of other mods that their names alone don't reveal */
    private static void addKnownTypes() {
        WOOD.register(new WoodType(new ResourceLocation("oak"), Blocks.OAK_PLANKS, Blocks.OAK_LOG));
        WOOD.register(new WoodType(new ResourceLocation("spruce"), Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_LOG));
        WOOD.register(new WoodType(new ResourceLocation("birch"), Blocks.BIRCH_PLANKS, Blocks.BIRCH_LOG));
        WOOD.register(new WoodType(new ResourceLocation("jungle"), Blocks.JUNGLE_PLANKS, Blocks.JUNGLE_LOG));
        WOOD.register(new WoodType(new ResourceLocation("acacia"), Blocks.ACACIA_PLANKS, Blocks.ACACIA_LOG));
        WOOD.register(new WoodType(new ResourceLocation("cherry"), Blocks.CHERRY_PLANKS, Blocks.CHERRY_LOG));
        WOOD.register(new WoodType(new ResourceLocation("dark_oak"), Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_LOG));
        WOOD.register(new WoodType(new ResourceLocation("mangrove"), Blocks.MANGROVE_PLANKS, Blocks.MANGROVE_LOG));
        WOOD.register(new WoodType(new ResourceLocation("bamboo"), Blocks.BAMBOO_PLANKS, Blocks.BAMBOO_BLOCK));
        WOOD.register(new WoodType(new ResourceLocation("crimson"), Blocks.CRIMSON_PLANKS, Blocks.CRIMSON_STEM));
        WOOD.register(new WoodType(new ResourceLocation("warped"), Blocks.WARPED_PLANKS, Blocks.WARPED_STEM));

        LEAVES.register(OAK_LEAVES);
        LEAVES.register(new LeavesType(new ResourceLocation("spruce"), Blocks.SPRUCE_LEAVES));
        LEAVES.register(new LeavesType(new ResourceLocation("birch"), Blocks.BIRCH_LEAVES));
        LEAVES.register(new LeavesType(new ResourceLocation("jungle"), Blocks.JUNGLE_LEAVES));
        LEAVES.register(new LeavesType(new ResourceLocation("acacia"), Blocks.ACACIA_LEAVES));
        LEAVES.register(new LeavesType(new ResourceLocation("cherry"), Blocks.CHERRY_LEAVES));
        LEAVES.register(new LeavesType(new ResourceLocation("dark_oak"), Blocks.DARK_OAK_LEAVES));
        LEAVES.register(new LeavesType(new ResourceLocation("mangrove"), Blocks.MANGROVE_LEAVES));

        // the bamboo wood keeps its stripped block as a child
        WOOD.addFinder(() -> {
            var b = new WoodType(new ResourceLocation("bamboo"), Blocks.BAMBOO_PLANKS, Blocks.BAMBOO_BLOCK);
            b.addChild("stripped_log", Blocks.STRIPPED_BAMBOO_BLOCK);
            return Optional.of(b);
        });

        // woods of other mods with odd block names (the list Moonlight keeps)
        wood("mofus_better_end_", "weepingstar").childSuffix("leaves", "_leaf");
        wood("mofus_better_end_", "frost_root").planksSuffix("_plank");
        wood("burnt", "smoldering_bamboo").logSuffix("_block");
        wood("caverns_and_chasms", "azalea").childSuffix("leaves", "_leaves");
        wood("outer_end", "azure").childSuffix("wood", "_pith").childSuffix("stripped_wood", "_stripped_pith");
        wood("deeperdarker", "bloom").log("blooming_stem").child("stripped_log", "stripped_blooming_stem");
        wood("blocksplus", "chorus");
        wood("blocksplus", "bamboo");
        wood("blocksplus", "mushroom");
        wood("integrateddynamics", "menril");
        wood("domum_ornamentum", "cactus").planks("green_cactus_extra").log(() -> Blocks.CACTUS);
        wood("domum_ornamentum", "cactus_extra").planks("cactus_extra").log(() -> Blocks.CACTUS);
        wood("netherexp", "claret").log("cerebrage_claret_stem").child("wood", "cerebrage_claret_hyphae");
        wood("piglin_ruins", "ominous").log("ominous_stalk_block");
        wood("unusualend", "chorus_nest").planks("chorus_nest_planks").log("chorus_cane_block")
                .child("stripped_log", "stripped_chorus_cane_block").child("fence", "chorus_nest_mosaic_fence");
        for (String nox : new String[]{"ivory", "slate", "ebony", "chestnut"}) {
            wood("spectrum", nox + "_noxwood").log(nox + "_noxcap_stem")
                    .child("stripped_log", "stripped_" + nox + "_noxcap_stem")
                    .child("wood", nox + "_noxcap_hyphae")
                    .child("stripped_wood", "stripped_" + nox + "_noxcap_hyphae");
        }
        wood("ars_nouveau", "blue_archwood").planks("archwood_planks");
        wood("blue_skies", "crystallized");
        wood("darkerdepths", "petrified");
        wood("pokecube_legends", "concrete");
        wood("terraqueous", "storm_cloud").planks("storm_cloud").log("storm_cloud_column");
        wood("terraqueous", "light_cloud").planks("light_cloud").log("light_cloud_column");
        wood("terraqueous", "dense_cloud").planks("dense_cloud").log("dense_cloud_column");
        wood("rats", "pirat");
        wood("byg", "embur").planks("embur_pedu").log("embur_pedu_top");
        wood("nethers_exoticism", "jabuticaba").planks("jaboticaba_planks").log("jabuticaba_log");
        wood("mynethersdelight", "powdery").logSuffix("_block");
        wood("nourished_end", "verdant").logSuffix("_stalk").child("wood", "verdant_hyphae");
        wood("nourished_end", "cerulean").logSuffix("_stem_thick").childSuffix("stripped_log", "_stem_stripped")
                .childSuffix("wood", "_hyphae").childSuffix("stripped_wood", "_hyphae");
        wood("gardens_of_the_dead", "soulblight");
        wood("gardens_of_the_dead", "whistlecane").planks("whistlecane_planks").log("whistlecane_block")
                .childItem("stick", "whistlecane");
        wood("luminous_nether", "mushroom").planks("mushroom_planks").log("goldenstem")
                .child("stripped_log", "shredded_stem").child("wood", "goldmushroom")
                .child("sapling", "golden_mushroom").childItem("stick", "whistlecane");
        wood("desolation", "charred").log("charredlog");
        wood("dawnoftimebuilder", "waxed_oak").log("waxed_oak_log_stripped").planks("waxed_oak_planks");
        wood("dawnoftimebuilder", "charred_spruce").log("charred_spruce_log_stripped").planks("charred_spruce_planks");
        wood("habitat", "fairy_ring_mushroom").planks("fairy_ring_mushroom_planks").log("enhanced_fairy_ring_mushroom_stem");
        wood("ecologics", "flowering_azalea").child("leaves", () -> Blocks.FLOWERING_AZALEA_LEAVES);
        wood("ecologics", "azalea").child("leaves", () -> Blocks.AZALEA_LEAVES);
        wood("quark", "azalea").child("leaves", () -> Blocks.AZALEA_LEAVES);

        // leaves of other mods with odd block names
        for (String name : new String[]{"pink_cherry", "white_cherry", "strawberry", "peach", "jacaranda"}) {
            leaves("mysticsbiomes", name).leaves(name + "_blossoms");
        }
        leaves("ecologics", "coconut").child("sapling", "coconut_seedling");
        leaves("pokecube_legends", "dyna_pastel_pink").leaves("dyna_leaves_pastel_pink");
        leaves("pokecube_legends", "dyna_pink").leaves("dyna_leaves_pink");
        leaves("pokecube_legends", "dyna_red").leaves("dyna_leaves_red");
    }

    private static WoodFinder wood(String namespace, String name) {
        WoodFinder f = new WoodFinder(new ResourceLocation(namespace, name));
        WOOD.addFinder(f);
        return f;
    }

    private static LeavesFinder leaves(String namespace, String name) {
        LeavesFinder f = new LeavesFinder(new ResourceLocation(namespace, name));
        LEAVES.addFinder(f);
        return f;
    }

    private abstract static class Finder<T extends BlockType> implements Supplier<Optional<T>> {
        protected final ResourceLocation id;
        private final Map<String, Supplier<ItemLike>> children = new HashMap<>();

        Finder(ResourceLocation id) {
            this.id = id;
        }

        @SuppressWarnings("unchecked")
        <S extends Finder<T>> S child(String key, Supplier<ItemLike> child) {
            children.put(key, child);
            return (S) this;
        }

        <S extends Finder<T>> S child(String key, String blockName) {
            ResourceLocation rl = BlockType.idWithOptionalNamespace(blockName, id.getNamespace());
            return child(key, () -> BuiltInRegistries.BLOCK.getOptional(rl).orElseThrow());
        }

        <S extends Finder<T>> S childSuffix(String key, String suffix) {
            return child(key, id.getPath() + suffix);
        }

        <S extends Finder<T>> S childItem(String key, String itemName) {
            ResourceLocation rl = BlockType.idWithOptionalNamespace(itemName, id.getNamespace());
            return child(key, () -> BuiltInRegistries.ITEM.getOptional(rl).orElseThrow());
        }

        protected static Supplier<Block> block(ResourceLocation rl, String what) {
            return () -> BuiltInRegistries.BLOCK.getOptional(rl).orElseThrow(() -> new IllegalStateException("Failed to find " + what + " block: " + rl));
        }

        protected abstract T make();

        @Override
        public Optional<T> get() {
            if (!ModList.get().isLoaded(id.getNamespace())) return Optional.empty();
            try {
                T type = make();
                children.forEach((key, value) -> {
                    try {
                        type.addChild(key, Objects.requireNonNull(value.get()));
                    } catch (Exception e) {
                        ImmersiveNature.LOGGER.warn("Failed to find child for block type: {} - {}. Ignored! ERROR: {}", id, key, e.getMessage());
                    }
                });
                return Optional.of(type);
            } catch (Exception e) {
                ImmersiveNature.LOGGER.warn("Failed to find custom block type: {} - ", id, e);
                return Optional.empty();
            }
        }
    }

    private static final class WoodFinder extends Finder<WoodType> {
        private Supplier<Block> planks;
        private Supplier<Block> log;

        WoodFinder(ResourceLocation id) {
            super(id);
            this.log = () -> WoodType.findLog(id);
            this.planks = () -> WoodType.findPlanks(id);
        }

        WoodFinder planks(String name) {
            this.planks = block(BlockType.idWithOptionalNamespace(name, id.getNamespace()), "planks");
            return this;
        }

        WoodFinder planksSuffix(String suffix) {
            return planks(id.getPath() + suffix);
        }

        WoodFinder log(String name) {
            this.log = block(BlockType.idWithOptionalNamespace(name, id.getNamespace()), "log");
            return this;
        }

        WoodFinder log(Supplier<Block> log) {
            this.log = log;
            return this;
        }

        WoodFinder logSuffix(String suffix) {
            return log(id.getPath() + suffix);
        }

        @Override
        protected WoodType make() {
            Block p = Objects.requireNonNull(planks.get(), () -> "failed to find a plank block for " + id);
            Block l = Objects.requireNonNull(log.get(), () -> "failed to find a log block for " + id);
            return new WoodType(id, p, l);
        }
    }

    private static final class LeavesFinder extends Finder<LeavesType> {
        private Supplier<Block> leaves;

        LeavesFinder(ResourceLocation id) {
            super(id);
            leaves(id.getPath() + "_leaves");
        }

        LeavesFinder leaves(String name) {
            this.leaves = block(BlockType.idWithOptionalNamespace(name, id.getNamespace()), "leaves");
            return this;
        }

        @Override
        protected LeavesType make() {
            return new LeavesType(id, Objects.requireNonNull(leaves.get(), () -> "failed to find a leaf block for " + id));
        }
    }

    // ------------------------------------------------------------------------------------------------------- registry

    public abstract static class Registry<T extends BlockType> {
        private final String name;
        private final List<Supplier<Optional<T>>> finders = new ArrayList<>();
        private final Map<ResourceLocation, T> values = new LinkedHashMap<>();
        private final Map<Object, T> childrenToType = new HashMap<>();
        private boolean frozen;

        Registry(String name) {
            this.name = name;
        }

        public String typeName() {
            return name;
        }

        protected abstract Optional<T> detect(Block block, ResourceLocation id);

        boolean contains(ResourceLocation id) {
            return values.containsKey(id);
        }

        void register(T type) {
            if (frozen) throw new UnsupportedOperationException("Tried to register a " + name + " after registry events");
            values.putIfAbsent(type.id, type);
        }

        void addFinder(Supplier<Optional<T>> finder) {
            finders.add(finder);
        }

        void buildAll() {
            finders.forEach(f -> f.get().ifPresent(this::register));
            for (Block b : BuiltInRegistries.BLOCK) {
                detect(b, BuiltInRegistries.BLOCK.getKey(b)).ifPresent(this::register);
            }
            finders.clear();
        }

        void finalizeAndFreeze() {
            frozen = true;
            values.values().forEach(BlockType::initializeChildrenBlocks);
            values.values().forEach(BlockType::initializeChildrenItems);
        }

        @Nullable
        public T get(ResourceLocation id) {
            return values.get(id);
        }

        public Collection<T> getValues() {
            return Collections.unmodifiableCollection(values.values());
        }

        void mapObjectToType(Object itemLike, BlockType type) {
            @SuppressWarnings("unchecked") T t = (T) type;
            childrenToType.put(itemLike, t);
            if (itemLike instanceof BlockItem bi && !childrenToType.containsKey(bi.getBlock())) {
                childrenToType.put(bi.getBlock(), t);
            }
        }

        @Nullable
        public T getBlockTypeOf(ItemLike itemLike) {
            var blockType = childrenToType.get(itemLike);
            if (blockType != null) return blockType;
            if (itemLike == Items.AIR || itemLike == Blocks.AIR) return null;
            if (itemLike instanceof BlockItem bi) {
                var ofBlock = childrenToType.get(bi.getBlock());
                if (ofBlock != null) return ofBlock;
            }
            if (itemLike instanceof Block block) {
                Item item = block.asItem();
                if (item == Items.AIR) return null;
                return childrenToType.get(item);
            }
            return null;
        }
    }
}
