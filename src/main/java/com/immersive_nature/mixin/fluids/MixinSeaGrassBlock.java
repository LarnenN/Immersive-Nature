// Flowing Fluids by Traben (https://github.com/Traben-0/flowing_fluids), LGPL-3.0. Built into Immersive Nature.
package com.immersive_nature.mixin.fluids;

import com.immersive_nature.configs.CommonConfigs.FiniteFluids;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SeagrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.immersive_nature.fluids.FFFluidUtils;

@Mixin({SeagrassBlock.class})
public abstract class MixinSeaGrassBlock extends BushBlock {
   protected MixinSeaGrassBlock(Properties properties) {
      super(properties);
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      boolean canSurvive = super.canSurvive(state, level, pos);
      if (canSurvive
         && FiniteFluids.enableMod
         && FiniteFluids.isWaterAllowed()
         && level instanceof LevelAccessor accessor
         && !FFFluidUtils.waterBeside(level, pos)
         && FFFluidUtils.canFluidFlowToNeighbourFromPos(accessor, pos, Fluids.WATER, 8)) {
         return false;
      }

      return canSurvive;
   }

   // bone meal: tall seagrass only where a full block of water is above it, its top half would bring the missing water along
   @ModifyReturnValue(method = "isValidBonemealTarget", at = @At("RETURN"))
   private boolean immersiveNature$fullWater(boolean valid, @Local(argsOnly = true) LevelReader level, @Local(argsOnly = true) BlockPos pos) {
      return valid && FFFluidUtils.holdsPlant(level.getFluidState(pos.above()));
   }

   @ModifyExpressionValue(method = "performBonemeal", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
   private boolean immersiveNature$fullWater(boolean water, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos) {
      return water && FFFluidUtils.holdsPlant(level.getFluidState(pos.above()));
   }
}
