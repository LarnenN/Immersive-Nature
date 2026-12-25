package com.immersive_nature.mixin.entity;

import com.immersive_nature.blocks.snowy.Snowy;
import com.immersive_nature.reg.ModTags;
import com.immersive_nature.util.WeatheringHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Snowball.class)
public abstract class SnowballMixin extends ThrowableItemProjectile {

    protected SnowballMixin(EntityType<? extends ThrowableItemProjectile> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "onHit", at = @At("TAIL"))
    protected void onCollision(HitResult hitResult, CallbackInfo ci) {
        if (!(hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return;
        Level level = this.level();
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        var snowy = Snowy.getSnowy(state);
        if (!state.is(ModTags.SNOWABLE) || snowy.isEmpty()) return;
        if (!(level instanceof ServerLevel serverLevel)) {
            ParticleUtils.spawnParticlesOnBlockFaces(level, pos, new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SNOW_BLOCK.defaultBlockState()), UniformInt.of(3, 5));
        } else if (WeatheringHelper.mayChange(this, serverLevel, pos, hit.getDirection())) {
            level.setBlockAndUpdate(pos, snowy.get());
        }
    }
}
