package com.immersive_nature.mixin.fire;

import com.immersive_nature.events.FireEvents;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Soot inside the frame (a fire in it leaves some) doesn't keep a Nether portal from lighting. */
@Mixin(PortalShape.class)
public abstract class PortalShapeMixin {
    @ModifyReturnValue(method = "isEmpty", require = 0, at = @At("RETURN"))
    private static boolean immersiveNature$overSoot(boolean empty, BlockState state) {
        return empty || FireEvents.isFreeForFire(state);
    }
}
