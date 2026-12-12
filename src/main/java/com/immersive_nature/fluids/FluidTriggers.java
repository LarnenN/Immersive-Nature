package com.immersive_nature.fluids;

import com.immersive_nature.data.fluid_generators.FluidGeneratorsHandler;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fluids.FluidInteractionRegistry;
import net.minecraftforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Immersive Nature: when a block changes, Forge asks every fluid next to it whether it now interacts with what is
 * around it (lava next to water turning into obsidian, Immersive Nature's fluid generators...), which reads all its
 * neighbours and goes through every rule. Only the block that changed is new around that fluid, and everything else
 * around it was already checked when it changed. So if the new block can't take part in any rule of that fluid (water
 * flowing next to water, a block of stone next to lava), the answer is "no interaction" without reading the rest.
 * The fluid still gets its tick scheduled as before. Fluids with a rule of an unknown kind are always fully checked.
 */
public final class FluidTriggers {
    private FluidTriggers() {
    }

    /** For comparing: start the server with -Dimmersive_nature.fullFluidChecks=true to always check fully. */
    private static final boolean OFF = Boolean.getBoolean("immersive_nature.fullFluidChecks");

    /** The interaction lists of Forge (FluidInteractionRegistry.INTERACTIONS), set by FluidInteractionRegistryMixin. */
    public static volatile Map<FluidType, List<FluidInteractionRegistry.InteractionInformation>> interactions;

    private static final class Trigger {
        final Predicate<BlockState> test;
        final Map<BlockState, Boolean> byState = new ConcurrentHashMap<>();

        Trigger(Predicate<BlockState> test) {
            this.test = test;
        }
    }

    /** What was worked out for one fluid, and from which generators and Forge rules (rebuilt when they change). */
    private record Entry(int version, @Nullable List<?> forgeList, int forgeSize, @Nullable Trigger trigger) {
    }

    private static volatile Map<Object, Entry> cache = new IdentityHashMap<>();

    /**
     * False only if a fluid in this state, next to a block that just changed into changed, is sure not to interact
     * now (given that it was checked when its other neighbours last changed).
     */
    public static boolean mayInteract(FluidState fluid, BlockState changed) {
        if (OFF) return true;
        Trigger trigger = trigger(fluid);
        if (trigger == null) return true;
        Boolean known = trigger.byState.get(changed);
        if (known == null) {
            known = trigger.test.test(changed);
            trigger.byState.put(changed, known);
        }
        return known;
    }

    @Nullable
    private static Trigger trigger(FluidState fluid) {
        Map<FluidType, List<FluidInteractionRegistry.InteractionInformation>> all = interactions;
        if (all == null) return null; // Forge's lists not seen yet
        Object key = fluid.getType();
        List<FluidInteractionRegistry.InteractionInformation> forgeList = all.get(fluid.getFluidType());
        int forgeSize = forgeList == null ? 0 : forgeList.size();
        int version = FluidGeneratorsHandler.triggersVersion();
        Entry e = cache.get(key);
        if (e != null && e.version == version && e.forgeList == forgeList && e.forgeSize == forgeSize) return e.trigger;
        Trigger t = build(fluid, forgeList);
        synchronized (FluidTriggers.class) {
            Map<Object, Entry> copy = new IdentityHashMap<>(cache);
            copy.put(key, new Entry(version, forgeList, forgeSize, t));
            cache = copy;
        }
        return t;
    }

    @Nullable
    private static Trigger build(FluidState fluid, @Nullable List<FluidInteractionRegistry.InteractionInformation> forgeList) {
        Predicate<BlockState> generators = FluidGeneratorsHandler.triggers(fluid.getType() instanceof net.minecraft.world.level.material.FlowingFluid flowing ? flowing.getSource() : fluid.getType());
        if (generators == null) return null;
        FluidType[] types = new FluidType[0];
        boolean forgeBasalt = false;
        if (forgeList != null && !forgeList.isEmpty()) {
            types = FastFluidInteractions.typeChecks(forgeList);
            for (int i = 0; i < types.length; i++) {
                if (types[i] != null) continue;
                // Forge's own lava rule: soul soil under lava and blue ice next to it make basalt
                String name = forgeList.get(i).predicate().getClass().getName();
                if (name.startsWith("net.minecraftforge.fluids.FluidInteractionRegistry$$Lambda")) {
                    forgeBasalt = true;
                } else {
                    return null; // a rule of another mod that can look at anything
                }
            }
        }
        FluidType[] typeChecks = types;
        boolean basalt = forgeBasalt;
        Predicate<BlockState> test = state -> {
            if (generators.test(state)) return true;
            if (typeChecks.length != 0) {
                FluidType type = state.getFluidState().getFluidType();
                for (FluidType t : typeChecks) if (t == type) return true;
            }
            return basalt && (state.is(Blocks.SOUL_SOIL) || state.is(Blocks.BLUE_ICE));
        };
        return new Trigger(test);
    }
}
