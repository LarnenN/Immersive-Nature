package com.immersive_nature.forge.mixins;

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
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dynamic Trees compat: stripping a branch with an axe drops the bark of its tree. Hooked into the strip itself,
 * so a click that strips nothing (claim protection, a branch that can't be stripped) gives no bark.
 * Skipped when Dynamic Trees is not installed.
 */
@Pseudo
@Mixin(targets = "com.ferreusveritas.dynamictrees.block.branch.BranchBlock", remap = false)
public abstract class DTBranchBarkMixin {

    @Inject(method = "stripBranch(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"), remap = false, require = 0)
    private void immersiveNature$dropBark(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack, CallbackInfo ci) {
        if (level.isClientSide || !CommonConfigs.AXE_STRIPPING.get()) return;
        if (player != null && player.isCreative() && !CommonConfigs.CREATIVE_DROP.get()) return;
        Item bark = DynamicTreesCompat.getBranchBark(state, level, pos, player, stack);
        if (bark == null) return;
        // the side of the branch facing the player
        Direction face = player == null ? Direction.UP : Direction.getNearest(player.getX() - (pos.getX() + 0.5), player.getEyeY() - (pos.getY() + 0.5), player.getZ() - (pos.getZ() + 0.5));
        Block.popResourceFromFace(level, pos, face, bark.getDefaultInstance());
    }
}
