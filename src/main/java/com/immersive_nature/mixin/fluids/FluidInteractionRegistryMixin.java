package com.immersive_nature.mixin.fluids;

import com.immersive_nature.data.fluid_generators.FluidGeneratorsHandler;
import com.immersive_nature.data.fluid_generators.IFluidGenerator;
import com.immersive_nature.fluids.FastFluidInteractions;
import com.immersive_nature.fluids.FlowingFluids;
import com.immersive_nature.fluids.LavaMeetsWater;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fluids.FluidInteractionRegistry;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Every fluid update (each time a water or lava block or one next to it changes) asks Forge whether the fluid
 * interacts with what is around it. Immersive Nature's fluid generators run first; then Forge's registered
 * interactions are checked here in Forge's own order with Forge's result, but every block around is read once,
 * shared with the generators, and "is the neighbouring fluid of type X" checks compare that one read instead of
 * reading the neighbour again for each of them. Lava touching water follows Immersive Nature's finite water rules
 * (LavaMeetsWater) instead of Forge's "source makes obsidian, the rest cobblestone".
 */
@Mixin(value = FluidInteractionRegistry.class, remap = false)
public class FluidInteractionRegistryMixin {

    @Shadow
    @Final
    private static Map<FluidType, List<FluidInteractionRegistry.InteractionInformation>> INTERACTIONS;

    @Inject(method = "canInteract", at = @At("HEAD"), cancellable = true)
    private static void immersiveWeatheringDataFluidInteraction(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (com.immersive_nature.fluids.FluidTriggers.interactions == null) com.immersive_nature.fluids.FluidTriggers.interactions = INTERACTIONS;
        // A fluid that turns into a block here (lava hardening into obsidian, stone, basalt...) is used up by it:
        // Flowing Fluids must not push its levels aside as it does for a block placed into a fluid, or the lava
        // would be both the new block and the lava pushed next to it.
        boolean wasManeuvering = FlowingFluids.isManeuveringFluids;
        FlowingFluids.isManeuveringFluids = true;
        long t = com.immersive_nature.util.Stats.start();
        try {
            immersiveNature$interact(level, pos, cir);
        } finally {
            FlowingFluids.isManeuveringFluids = wasManeuvering;
            com.immersive_nature.util.Stats.end(com.immersive_nature.util.Stats.Part.FLUID_INTERACTIONS, t);
        }
    }

    // Forge's lava and water fluid types, looked up once (a registry lookup on every fluid update otherwise)
    @org.spongepowered.asm.mixin.Unique
    private static FluidType immersiveNature$lavaType;
    @org.spongepowered.asm.mixin.Unique
    private static FluidType immersiveNature$waterType;

    @org.spongepowered.asm.mixin.Unique
    private static void immersiveNature$interact(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        BlockState state = level.getBlockState(pos);
        FluidState fluidState = state.getFluidState();
        // the blocks around pos, each read at most once (null = not read yet), by Direction
        BlockState[] around = new BlockState[6];
        if (state.getBlock() instanceof LiquidBlock liquid) {
            var generated = FluidGeneratorsHandler.applyGeneratorsAt(liquid.getFluid(), fluidState.isSource(),
                    FluidGeneratorsHandler.POSSIBLE_FLOW_DIRECTIONS, pos, level, around);
            if (generated != null) {
                if (fluidState.is(FluidTags.LAVA)) {
                    level.levelEvent(1501, pos, 0);
                    // lava that hardened against water (andesite, granite, smooth basalt...) uses up 1 level of it
                    if (generated.generator().usesWater() && LavaMeetsWater.active()) LavaMeetsWater.useTouchingWater(level, pos);
                }
                cir.setReturnValue(false);
                return;
            }
        }
        // nothing changed in the world above, so the blocks read there are still current
        List<FluidInteractionRegistry.InteractionInformation> interactions = INTERACTIONS.getOrDefault(fluidState.getFluidType(), Collections.emptyList());
        if (interactions.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        FluidType[] typeChecks = FastFluidInteractions.typeChecks(interactions);
        // lava touching water: obsidian only from 8 levels of lava, stone from less, and 1 level of the water is used up
        if (immersiveNature$lavaType == null) {
            immersiveNature$lavaType = ForgeMod.LAVA_TYPE.get();
            immersiveNature$waterType = ForgeMod.WATER_TYPE.get();
        }
        FluidType lavaMeetsWater = fluidState.getFluidType() == immersiveNature$lavaType && LavaMeetsWater.active() ? immersiveNature$waterType : null;
        for (Direction direction : LiquidBlock.POSSIBLE_FLOW_DIRECTIONS) {
            Direction side = direction.getOpposite();
            BlockPos relativePos = pos.relative(side);
            FluidType neighbourType = null;
            for (int i = 0; i < typeChecks.length; i++) {
                FluidInteractionRegistry.InteractionInformation interaction = interactions.get(i);
                boolean matches;
                if (typeChecks[i] != null) {
                    if (neighbourType == null) {
                        neighbourType = IFluidGenerator.neighbor(around, level, pos, side).getFluidState().getFluidType();
                    }
                    matches = neighbourType == typeChecks[i];
                } else {
                    matches = interaction.predicate().test(level, pos, relativePos, fluidState);
                }
                if (matches) {
                    if (lavaMeetsWater != null && typeChecks[i] == lavaMeetsWater) {
                        level.setBlockAndUpdate(pos, ForgeEventFactory.fireFluidPlaceBlockEvent(level, pos, pos, LavaMeetsWater.hardened(fluidState)));
                        level.levelEvent(1501, pos, 0);
                        LavaMeetsWater.useWater(level, relativePos);
                    } else {
                        interaction.interaction().interact(level, pos, relativePos, fluidState);
                    }
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
        cir.setReturnValue(false);
    }
}
