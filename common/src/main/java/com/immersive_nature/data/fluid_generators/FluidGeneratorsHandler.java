package com.immersive_nature.data.fluid_generators;

import com.google.common.collect.ImmutableList;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Pair;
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
import net.minecraft.sounds.SoundEvent;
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

    }

    public static Optional<Pair<BlockPos, @Nullable SoundEvent>> applyGenerators(FlowingFluid fluid, List<Direction> possibleFlowDir,
                                                                                 BlockPos pos, Level level) {
        var source = fluid.getSource();
        if (!HAS_GENERATOR.contains(source)) return Optional.empty();
        return applyGenerators(fluid, level.getFluidState(pos).isSource(), possibleFlowDir, pos, level);
    }

    /** Same, for a caller that already knows if the fluid at pos is a source (saves reading it again). */
    public static Optional<Pair<BlockPos, @Nullable SoundEvent>> applyGenerators(FlowingFluid fluid, boolean isSource, List<Direction> possibleFlowDir,
                                                                                 BlockPos pos, Level level) {
        return applyGenerators(fluid, isSource, possibleFlowDir, pos, level, null);
    }

    /**
     * Same, with the caller's cache of the blocks around pos (one slot per Direction, null = not read yet): blocks the
     * generators read stay in it for the caller (only valid while no generator placed anything, i.e. the result is empty).
     */
    public static Optional<Pair<BlockPos, @Nullable SoundEvent>> applyGenerators(FlowingFluid fluid, boolean isSource, List<Direction> possibleFlowDir,
                                                                                 BlockPos pos, Level level, @Nullable BlockState[] neighborCache) {
        Generated result = applyGeneratorsAt(fluid, isSource, possibleFlowDir, pos, level, neighborCache);
        return result == null ? Optional.empty() : Optional.of(Pair.of(result.pos(), result.generator().getSound()));
    }

    /** What a generator made: the position it changed and the generator itself. */
    public record Generated(BlockPos pos, IFluidGenerator generator) {
    }

    /** Same as applyGenerators, but also says which generator worked; null if none did. */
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
