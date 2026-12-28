package com.immersive_nature.mixin.fluids;

import com.immersive_nature.fluids.FlowSteps;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Which fluids of this section wait for their next step already (see FlowSteps). */
@Mixin(LevelChunkSection.class)
public abstract class LevelChunkSectionMixin implements FlowSteps.Section {
    @Unique
    private FlowSteps immersiveNature$flowSteps;

    @Override
    public FlowSteps immersiveNature$flowSteps() {
        return this.immersiveNature$flowSteps;
    }

    @Override
    public void immersiveNature$setFlowSteps(FlowSteps steps) {
        this.immersiveNature$flowSteps = steps;
    }
}
