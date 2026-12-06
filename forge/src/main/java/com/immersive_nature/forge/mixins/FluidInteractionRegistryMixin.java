package com.immersive_nature.forge.mixins;

import com.immersive_nature.data.fluid_generators.FluidGeneratorsHandler;
import com.immersive_nature.data.fluid_generators.IFluidGenerator;
import com.immersive_nature.forge.FastFluidInteractions;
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
 * reading the neighbour again for each of them.
 */
@Mixin(value = FluidInteractionRegistry.class, remap = false)
public class FluidInteractionRegistryMixin {

    @Shadow
    @Final
    private static Map<FluidType, List<FluidInteractionRegistry.InteractionInformation>> INTERACTIONS;

    @Inject(method = "canInteract", at = @At("HEAD"), cancellable = true)
    private static void immersiveWeatheringDataFluidInteraction(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        BlockState state = level.getBlockState(pos);
        FluidState fluidState = state.getFluidState();
        // the blocks around pos, each read at most once (null = not read yet), by Direction
        BlockState[] around = new BlockState[6];
        if (state.getBlock() instanceof LiquidBlock liquid) {
            var successPos = FluidGeneratorsHandler.applyGenerators(liquid.getFluid(), fluidState.isSource(),
                    FluidGeneratorsHandler.POSSIBLE_FLOW_DIRECTIONS, pos, level, around);
            if (successPos.isPresent()) {
                if (fluidState.is(FluidTags.LAVA)) {
                    level.levelEvent(1501, pos, 0);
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
                    interaction.interaction().interact(level, pos, relativePos, fluidState);
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
        cir.setReturnValue(false);
    }
}
