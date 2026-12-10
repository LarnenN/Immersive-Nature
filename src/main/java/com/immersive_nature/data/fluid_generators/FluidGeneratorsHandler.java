package com.immersive_nature.data.fluid_generators;

import com.google.common.collect.ImmutableList;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.immersive_nature.ImmersiveNature;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.mehvahdjukaar.moonlight.api.misc.RegistryAccessJsonReloadListener;
import net.mehvahdjukaar.moonlight.api.platform.PlatHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class FluidGeneratorsHandler extends RegistryAccessJsonReloadListener {

    public static final ImmutableList<Direction> POSSIBLE_FLOW_DIRECTIONS = ImmutableList.of(
            Direction.DOWN, Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.WEST
    );

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static final FluidGeneratorsHandler RELOAD_INSTANCE = new FluidGeneratorsHandler();

    private static final Map<Fluid, ImmutableList<IFluidGenerator>> STILL_GENERATORS = new Object2ObjectOpenHashMap<>();
    private static final Map<Fluid, ImmutableList<IFluidGenerator>> FLOWING_GENERATORS = new Object2ObjectOpenHashMap<>();
    private static final Set<Fluid> HAS_GENERATOR = new HashSet<>();

    public FluidGeneratorsHandler() {
        super(GSON, "fluid_generators");
    }

    @Override
    public void parse(Map<ResourceLocation, JsonElement> jsonMap, RegistryAccess registryAccess) {
        Map<ResourceLocation, JsonElement> map = new HashMap<>();
        for (var e : jsonMap.entrySet()) {
            map.put(e.getKey(), e.getValue().deepCopy());
        }

        List<IFluidGenerator> generators = new ArrayList<>();

        for (var e : map.entrySet()) {
            var json = e.getValue();

            var result = IFluidGenerator.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, registryAccess), json);
            var o = result.resultOrPartial(error -> ImmersiveNature.LOGGER.error("Failed to read liquid generator JSON object for {} : {}", e.getKey(), error));

            o.ifPresent(generators::add);
        }
        ImmersiveNature.LOGGER.info("Loaded {} liquid generators configurations", map.size());

        STILL_GENERATORS.clear();
        FLOWING_GENERATORS.clear();
        HAS_GENERATOR.clear();

        Map<Fluid, List<IFluidGenerator>> flowingMap = new HashMap<>();
        Map<Fluid, List<IFluidGenerator>> stillMap = new HashMap<>();

        for (var g : generators) {
            HAS_GENERATOR.add(g.getFluid());

            if (g.getFluidType().isFlowing()) {
                var list = flowingMap.computeIfAbsent(g.getFluid(), e -> new ArrayList<>());

                list.add(g);
                Collections.sort(list);
            }

            if (g.getFluidType().isStill()) {
                var list = stillMap.computeIfAbsent(g.getFluid(), e -> new ArrayList<>());

                list.add(g);
                Collections.sort(list);
            }
        }
        flowingMap.forEach((key, value) -> FLOWING_GENERATORS.put(key, ImmutableList.copyOf(value)));
        stillMap.forEach((key, value) -> STILL_GENERATORS.put(key, ImmutableList.copyOf(value)));

        // which blocks next to a fluid can make one of its generators work (see triggers)
        Map<Fluid, java.util.function.Predicate<BlockState>> triggers = new HashMap<>();
        Map<Fluid, List<IFluidGenerator>> byFluid = new HashMap<>();
        for (var g : generators) byFluid.computeIfAbsent(g.getFluid(), f -> new ArrayList<>()).add(g);
        byFluid.forEach((fluid, list) -> {
            List<java.util.function.Predicate<BlockState>> parts = new ArrayList<>();
            for (var g : list) {
                var t = g.trigger();
                if (t == null) {
                    parts = null;
                    break;
                }
                parts.add(t);
            }
            if (parts == null) {
                triggers.put(fluid, null);
            } else {
                var all = List.copyOf(parts);
                triggers.put(fluid, state -> {
                    for (var t : all) if (t.test(state)) return true;
                    return false;
                });
            }
        });
        TRIGGERS = triggers;
        triggersVersion++;

    }

    private static volatile Map<Fluid, java.util.function.Predicate<BlockState>> TRIGGERS = Map.of();
    private static volatile int triggersVersion = 0;

    /**
     * The blocks that, next to the given fluid (its source form), can make one of its generators work: when none of
     * the blocks around passes it, no generator of that fluid can do anything. Fluids without generators get a test
     * that passes nothing; null if that can't be told for this fluid (a generator test of an unknown kind).
     */
    @Nullable
    public static java.util.function.Predicate<BlockState> triggers(Fluid source) {
        Map<Fluid, java.util.function.Predicate<BlockState>> map = TRIGGERS;
        if (!map.containsKey(source)) return state -> false;
        return map.get(source);
    }

    /** Changes every time the generators are reloaded. */
    public static int triggersVersion() {
        return triggersVersion;
    }

    /** What a generator made: the position it changed and the generator itself. */
    public record Generated(BlockPos pos, IFluidGenerator generator) {
    }

    /**
     * Runs the fluid's generators at pos (the still or the flowing list) and returns what the first one that worked
     * made, or null. neighborCache is the caller's cache of the blocks around pos (one slot per Direction, null = not
     * read yet): blocks the generators read stay in it for the caller (only valid while nothing was generated).
     */
    @Nullable
    public static Generated applyGeneratorsAt(FlowingFluid fluid, boolean isSource, List<Direction> possibleFlowDir,
                                              BlockPos pos, Level level, @Nullable BlockState[] neighborCache) {
        var source = fluid.getSource();
        if (HAS_GENERATOR.contains(source)) {
            var list = isSource ? STILL_GENERATORS.get(source) : FLOWING_GENERATORS.get(source);
            return generate(possibleFlowDir, pos, level, list, neighborCache);
        }
        return null;
    }

    @Nullable
    private static Generated generate(List<Direction> possibleFlowDir, BlockPos pos, Level level,
                                      ImmutableList<IFluidGenerator> list, @Nullable BlockState[] cache) {
        if (list == null || list.isEmpty()) return null;
        // generators read the blocks next to pos and a placed block updates the ones next to it: away from a chunk
        // border all of these are in the fluid's own (loaded) chunk, so the loaded check is only needed near the border
        int x = pos.getX() & 15, z = pos.getZ() & 15;
        boolean inside = x >= 2 && x <= 13 && z >= 2 && z <= 13;
        if (!inside && !PlatHelper.isAreaLoaded(level, pos, 2)) return null;
        BlockState[] neighborCache = cache != null ? cache : new BlockState[6];
        for (var generator : list) {
            var res = generator.tryGenerating(possibleFlowDir, pos, level, neighborCache);
            if (res.isPresent()) return new Generated(res.get(), generator);
        }
        return null;
    }

}
