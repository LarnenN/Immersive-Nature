package com.immersive_nature.fluids;

import net.minecraftforge.fluids.FluidInteractionRegistry;
import net.minecraftforge.fluids.FluidType;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Immersive Nature: Forge checks every fluid update against the registered fluid interactions, and most of them
 * (Forge's own water + lava, and e.g. Biomes O' Plenty's blood and liquid null with every fluid) only ask "is the
 * fluid next to it of type X". Such a check is remembered here when it is made (FluidInteractionInfoMixin), so the
 * fluid next to it can be read once and compared with every such type, instead of being read again per check.
 */
public final class FastFluidInteractions {
    /** "Is the neighbouring fluid of this type" checks, by their predicate object. */
    private static final Map<Object, FluidType> TYPE_CHECKS = new ConcurrentHashMap<>();
    /** Per interaction list: the type of each interaction that is such a check, null for any other kind. */
    private static volatile Map<List<?>, FluidType[]> compiled = new IdentityHashMap<>();

    private FastFluidInteractions() {
    }

    public static void rememberTypeCheck(Object predicate, FluidType type) {
        TYPE_CHECKS.put(predicate, type);
    }

    public static FluidType[] typeChecks(List<FluidInteractionRegistry.InteractionInformation> interactions) {
        FluidType[] types = compiled.get(interactions);
        if (types != null && types.length == interactions.size()) return types;
        synchronized (FastFluidInteractions.class) {
            types = new FluidType[interactions.size()];
            for (int i = 0; i < types.length; i++) {
                types[i] = TYPE_CHECKS.get(interactions.get(i).predicate());
            }
            Map<List<?>, FluidType[]> copy = new IdentityHashMap<>(compiled);
            copy.put(interactions, types);
            compiled = copy;
            return types;
        }
    }
}
