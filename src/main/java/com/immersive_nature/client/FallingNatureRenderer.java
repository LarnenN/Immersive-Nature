package com.immersive_nature.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.model.data.ModelData;

/**
 * Draws icicles, layers and propagules in the air. The game's own drawing of falling sand hides a block while it passes
 * an equal one, so a leaf pile would vanish just before it lands on another pile.
 */
public class FallingNatureRenderer extends EntityRenderer<FallingBlockEntity> {

    private final BlockRenderDispatcher blocks;

    public FallingNatureRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(FallingBlockEntity falling, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        BlockState block = falling.getBlockState();
        if (block.getRenderShape() != RenderShape.MODEL) return;
        var model = blocks.getBlockModel(block);
        // the picture of a block with several is the one it had where it started
        long seed = block.getSeed(falling.getStartPos());
        // lit like the block space its top is in
        BlockPos lightFrom = BlockPos.containing(falling.getX(), falling.getBoundingBox().maxY, falling.getZ());
        pose.pushPose();
        pose.translate(-0.5, 0, -0.5);
        for (var layer : model.getRenderTypes(block, RandomSource.create(seed), ModelData.EMPTY)) {
            var buffer = buffers.getBuffer(RenderTypeHelper.getMovingBlockRenderType(layer));
            blocks.getModelRenderer().tesselateBlock(falling.level(), model, block, lightFrom, pose, buffer, false,
                    RandomSource.create(), seed, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, layer);
        }
        pose.popPose();
        super.render(falling, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(FallingBlockEntity falling) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
