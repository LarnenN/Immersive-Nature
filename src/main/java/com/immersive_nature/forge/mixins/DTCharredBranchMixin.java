package com.immersive_nature.forge.mixins;

import com.immersive_nature.integrations.DynamicTreesCompat;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dynamic Trees compat: a charred branch (left by fire) stays part of the tree it burnt on,
 * so it still connects to the living branches around it and falls with the tree. A charred trunk also keeps
 * standing on the ground: once the tree is dead its rooty soil turns back into dirt, and without this the
 * bottom branch would stop connecting down and float above the ground. Dynamic Trees asks two different
 * methods for that: getSideConnectionRadius for the outline (thin branches; thick ones have their own) and
 * getConnectionData for the model and the tree's node map, so both are handled.
 * Skipped when Dynamic Trees is not installed.
 */
@Pseudo
@Mixin(targets = "com.ferreusveritas.dynamictrees.block.branch.BranchBlock", remap = false)
public abstract class DTCharredBranchMixin {

    @org.spongepowered.asm.mixin.Shadow(remap = false)
    public abstract int getRadius(net.minecraft.world.level.block.state.BlockState state);

    @org.spongepowered.asm.mixin.Unique
    private static volatile java.lang.reflect.Method immersiveNature$allRadii;

    @Inject(method = "isSameTree(Lcom/ferreusveritas/dynamictrees/block/branch/BranchBlock;)Z",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void immersiveNature$charredIsSameTree(@Coerce Block other, CallbackInfoReturnable<Boolean> cir) {
        if (other == null) return;
        if (DynamicTreesCompat.isCharredBranch((Block) (Object) this) || DynamicTreesCompat.isCharredBranch(other)) {
            cir.setReturnValue(true);
        }
    }


    @Inject(method = "getSideConnectionRadius", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void immersiveNature$charredStandsOnGround(net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
                                                        int radius, net.minecraft.core.Direction side, CallbackInfoReturnable<Integer> cir) {
        if (side != net.minecraft.core.Direction.DOWN || cir.getReturnValueI() != 0) return;
        if (!DynamicTreesCompat.isCharredBranch((Block) (Object) this)) return;
        net.minecraft.core.BlockPos below = pos.below();
        if (level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) {
            cir.setReturnValue(radius);
        }
    }

    /**
     * The branch model (and DT's node mapping, also used to draw a falling tree) reads the connections from
     * getConnectionData, which asks each neighbour directly and never goes through getSideConnectionRadius, so the
     * charred trunk is connected down here too; otherwise it is drawn hanging above the dirt. The radius array is
     * the Connections object's own, so setting it changes the returned connections.
     */
    @Inject(method = "getConnectionData", at = @At("RETURN"), remap = false, require = 0)
    private void immersiveNature$charredModelStandsOnGround(net.minecraft.world.level.BlockAndTintGetter level, net.minecraft.core.BlockPos pos,
                                                             net.minecraft.world.level.block.state.BlockState state, CallbackInfoReturnable<Object> cir) {
        if (state.getBlock() != (Object) this || !DynamicTreesCompat.isCharredBranch((Block) (Object) this)) return;
        Object connections = cir.getReturnValue();
        if (connections == null) return;
        try {
            java.lang.reflect.Method allRadii = immersiveNature$allRadii;
            if (allRadii == null || !allRadii.getDeclaringClass().isInstance(connections)) {
                allRadii = connections.getClass().getMethod("getAllRadii");
                immersiveNature$allRadii = allRadii;
            }
            int[] radii = (int[]) allRadii.invoke(connections);
            int down = net.minecraft.core.Direction.DOWN.get3DDataValue();
            if (radii == null || radii.length <= down || radii[down] != 0) return;
            net.minecraft.core.BlockPos below = pos.below();
            if (level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) {
                radii[down] = getRadius(state);
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // another Dynamic Trees version or an addon's own connections: leave the model as Dynamic Trees made it
        }
    }
}
