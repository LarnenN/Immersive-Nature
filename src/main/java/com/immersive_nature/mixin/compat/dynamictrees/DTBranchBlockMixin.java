package com.immersive_nature.mixin.compat.dynamictrees;

import com.immersive_nature.configs.CommonConfigs;
import com.immersive_nature.integrations.DynamicTreesCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.ferreusveritas.dynamictrees.block.branch.BranchBlock", remap = false)
public abstract class DTBranchBlockMixin {

    // charred branches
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
        } catch (ReflectiveOperationException | RuntimeException e) {
            // another Dynamic Trees version or an addon's own connections: leave the model as Dynamic Trees made it
            com.immersive_nature.util.OnceLog.warn("dt:charred-model", "Dynamic Trees: could not read the connections of a charred branch, leaving its model as it is", e);
        }
    }

    // stripping a branch drops bark
    @Inject(method = "stripBranch(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"), remap = false, require = 0)
    private void immersiveNature$dropBark(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack, CallbackInfo ci) {
        if (level.isClientSide || !CommonConfigs.AXE_STRIPPING.get()) return;
        Item bark = DynamicTreesCompat.getBranchBark(state, level, pos, player, stack);
        if (bark == null) return;
        // the side of the branch facing the player
        Direction face = player == null ? Direction.UP : Direction.getNearest(player.getX() - (pos.getX() + 0.5), player.getEyeY() - (pos.getY() + 0.5), player.getZ() - (pos.getZ() + 0.5));
        Block.popResourceFromFace(level, pos, face, bark.getDefaultInstance());
    }
}
