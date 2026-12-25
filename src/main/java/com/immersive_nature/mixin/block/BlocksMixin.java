package com.immersive_nature.mixin.block;

import com.immersive_nature.blocks.stone.*;
import com.immersive_nature.blocks.ModPropaguleBlock;
import com.immersive_nature.blocks.rusty.Rustable;
import com.immersive_nature.blocks.rusty.RustableBarsBlock;
import com.immersive_nature.blocks.rusty.RustableDoorBlock;
import com.immersive_nature.blocks.rusty.RustableTrapdoorBlock;
import com.immersive_nature.reg.ModItems;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(Blocks.class)
public abstract class BlocksMixin {

    @Redirect(method = "<clinit>", at = @At(
            value = "NEW",
            target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/MangrovePropaguleBlock;",
            ordinal = 0
    ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=mangrove_propagule"
                    )
            )
    )
    private static MangrovePropaguleBlock mangrovePropaguleBlock(BlockBehaviour.Properties settings) {
        return new ModPropaguleBlock(settings);
    }

    @Redirect(method = "<clinit>", at = @At(
            value = "NEW",
            target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
            ordinal = 0
    ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=polished_blackstone_bricks"
                    )
            )
    )
    private static Block polishedBlackstoneBricks(BlockBehaviour.Properties settings) {
        return new WeatheringStoneBlock(Stone.cracks(() -> ModItems.BLACKSTONE_BRICK.get()), settings);
    }

    @Redirect(method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=polished_blackstone_brick_slab"
                    )
            )
    )
    private static SlabBlock polishedBlackstoneBrickSlab(BlockBehaviour.Properties settings) {
        return new WeatheringStoneSlabBlock(Stone.cracks(() -> ModItems.BLACKSTONE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=polished_blackstone_brick_stairs"
                    )
            )
    )
    private static StairBlock polishedBlackstoneBricksStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new WeatheringStoneStairsBlock(Stone.cracks(() -> ModItems.BLACKSTONE_BRICK.get()), () -> Blocks.POLISHED_BLACKSTONE_BRICKS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/WallBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=polished_blackstone_brick_wall"
                    )
            )
    )
    private static WallBlock polishedBlackstoneBrickWall(BlockBehaviour.Properties settings) {
        return new WeatheringStoneWallBlock(Stone.cracks(() -> ModItems.BLACKSTONE_BRICK.get()), settings);
    }


    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice
                    (
                            from = @At
                                    (
                                            value = "CONSTANT",
                                            args = "stringValue=cracked_polished_blackstone_bricks"
                                    )
                    )
    )
    private static Block crackedPolishedBlackstoneBricks(BlockBehaviour.Properties settings) {
        return new StoneBlock(Stone.cracked(() -> ModItems.BLACKSTONE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice
                    (
                            from = @At
                                    (
                                            value = "CONSTANT",
                                            args = "stringValue=cracked_stone_bricks"
                                    )
                    )
    )
    private static Block crackedStoneBricks(BlockBehaviour.Properties settings) {
        return new StoneBlock(Stone.cracked(() -> ModItems.STONE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice
                    (
                            from = @At
                                    (
                                            value = "CONSTANT",
                                            args = "stringValue=cracked_deepslate_bricks"
                                    )
                    )
    )
    private static Block crackedDeepslateBricks(BlockBehaviour.Properties settings) {
        return new StoneBlock(Stone.cracked(() -> ModItems.DEEPSLATE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice
                    (
                            from = @At
                                    (
                                            value = "CONSTANT",
                                            args = "stringValue=cracked_deepslate_tiles"
                                    )
                    )
    )
    private static Block crackedDeepslateTiles(BlockBehaviour.Properties settings) {
        return new StoneBlock(Stone.cracked(() -> ModItems.DEEPSLATE_TILE.get()), settings);
    }


    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=deepslate_bricks"
                    )
            )
    )
    private static Block deepslateBricks(BlockBehaviour.Properties settings) {
        return new WeatheringStoneBlock(Stone.cracks(() -> ModItems.DEEPSLATE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=deepslate_brick_slab"
                    )
            )
    )
    private static SlabBlock deepslateBrickSlab(BlockBehaviour.Properties settings) {
        return new WeatheringStoneSlabBlock(Stone.cracks(() -> ModItems.DEEPSLATE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice
                    (
                            from = @At(
                                    value = "CONSTANT",
                                    args = "stringValue=deepslate_brick_stairs"
                            )
                    )
    )
    private static StairBlock deepslateBrickStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new WeatheringStoneStairsBlock(Stone.cracks(() -> ModItems.DEEPSLATE_BRICK.get()), () -> Blocks.DEEPSLATE_BRICKS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/WallBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=deepslate_brick_wall"
                    )
            )
    )
    private static WallBlock deepslateBrickWall(BlockBehaviour.Properties settings) {
        return new WeatheringStoneWallBlock(Stone.cracks(() -> ModItems.DEEPSLATE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=deepslate_tiles"
                    )
            )
    )
    private static Block deepslateTiles(BlockBehaviour.Properties settings) {
        return new WeatheringStoneBlock(Stone.cracks(() -> ModItems.DEEPSLATE_TILE.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=deepslate_tile_slab"
                    )
            )
    )
    private static SlabBlock deepslateTileSlab(BlockBehaviour.Properties settings) {
        return new WeatheringStoneSlabBlock(Stone.cracks(() -> ModItems.DEEPSLATE_TILE.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=deepslate_tile_stairs"
                    )
            )
    )
    private static StairBlock deepslateTileStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new WeatheringStoneStairsBlock(Stone.cracks(() -> ModItems.DEEPSLATE_TILE.get()), () -> Blocks.DEEPSLATE_TILES, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/WallBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=deepslate_tile_wall"
                    )
            )
    )
    private static WallBlock deepslateTileWall(BlockBehaviour.Properties settings) {
        return new WeatheringStoneWallBlock(Stone.cracks(() -> ModItems.DEEPSLATE_TILE.get()), settings);
    }

    @Redirect
            (
                    method = "<clinit>",
                    at = @At(
                            value = "NEW",
                            target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                            ordinal = 0
                    ),
                    slice = @Slice(
                            from = @At(
                                    value = "CONSTANT",
                                    args = "stringValue=nether_bricks"
                            )
                    )
            )
    private static Block netherBricks(BlockBehaviour.Properties settings) {
        return new WeatheringStoneBlock(Stone.cracks(() -> Items.NETHER_BRICK), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=nether_brick_slab"
                    )
            )
    )
    private static SlabBlock netherBrickSlab(BlockBehaviour.Properties settings) {
        return new WeatheringStoneSlabBlock(Stone.cracks(() -> Items.NETHER_BRICK), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice
                    (
                            from = @At
                                    (
                                            value = "CONSTANT",
                                            args = "stringValue=nether_brick_stairs"
                                    )
                    )
    )
    private static StairBlock netherBrickStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new WeatheringStoneStairsBlock(Stone.cracks(() -> Items.NETHER_BRICK), () -> Blocks.NETHER_BRICKS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/WallBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=nether_brick_wall"
                    )
            )
    )
    private static WallBlock netherBrickWall(BlockBehaviour.Properties settings) {
        return new WeatheringStoneWallBlock(Stone.cracks(() -> Items.NETHER_BRICK), settings);
    }


    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice
                    (
                            from = @At(
                                    value = "CONSTANT",
                                    args = "stringValue=cracked_nether_bricks"
                            )
                    )
    )
    private static Block crackedNetherBricks(BlockBehaviour.Properties settings) {
        return new StoneBlock(Stone.cracked(() -> Items.NETHER_BRICK), settings);
    }


    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=bricks"
                    )
            )
    )
    private static Block bricks(BlockBehaviour.Properties settings) {
        return new WeatheringStoneBlock(Stone.mossAndCracks(() -> Items.BRICK), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=brick_slab"
                    )
            )
    )
    private static SlabBlock brickSlab(BlockBehaviour.Properties settings) {
        return new WeatheringStoneSlabBlock(Stone.mossAndCracks(() -> Items.BRICK), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=brick_stairs"
                    )
            )
    )
    private static StairBlock brickStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new WeatheringStoneStairsBlock(Stone.mossAndCracks(() -> Items.BRICK), () -> Blocks.BRICKS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/WallBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=brick_wall"
                    )
            )
    )
    private static WallBlock brickWall(BlockBehaviour.Properties settings) {
        return new WeatheringStoneWallBlock(Stone.mossAndCracks(() -> Items.BRICK), settings);
    }


    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=stone_bricks"
                    )
            )
    )
    private static Block stoneBricks(BlockBehaviour.Properties settings) {
        return new WeatheringStoneBlock(Stone.mossAndCracks(() -> ModItems.STONE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=stone_brick_slab"
                    )
            )
    )
    private static SlabBlock stoneBrickSlab(BlockBehaviour.Properties settings) {
        return new WeatheringStoneSlabBlock(Stone.mossAndCracks(() -> ModItems.STONE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=stone_brick_stairs"
                    )
            )
    )
    private static StairBlock stoneBricksStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new WeatheringStoneStairsBlock(Stone.mossAndCracks(() -> ModItems.STONE_BRICK.get()), () -> Blocks.STONE_BRICKS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/WallBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=stone_brick_wall"
                    )
            )
    )
    private static WallBlock stoneBrickWall(BlockBehaviour.Properties settings) {
        return new WeatheringStoneWallBlock(Stone.mossAndCracks(() -> ModItems.STONE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=cobblestone"
                    )
            )
    )
    private static Block cobblestone(BlockBehaviour.Properties settings) {
        return new WeatheringStoneBlock(Stone.GROWS_MOSS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=chiseled_stone_bricks"
                    )
            )
    )
    private static Block chiseled_stone_bricks(BlockBehaviour.Properties settings) {
        return new WeatheringStoneBlock(Stone.GROWS_MOSS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=cobblestone_slab"
                    )
            )
    )
    private static SlabBlock cobblestoneSlab(BlockBehaviour.Properties settings) {
        return new WeatheringStoneSlabBlock(Stone.GROWS_MOSS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=cobblestone_stairs"
                    )
            )
    )
    private static StairBlock cobblestoneStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new WeatheringStoneStairsBlock(Stone.GROWS_MOSS, () -> Blocks.COBBLESTONE, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/WallBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=cobblestone_wall"
                    )
            )
    )
    private static WallBlock cobblestoneWall(BlockBehaviour.Properties settings) {
        return new WeatheringStoneWallBlock(Stone.GROWS_MOSS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=mossy_stone_bricks"
                    )
            )
    )
    private static Block mossyStoneBricks(BlockBehaviour.Properties settings) {
        return new StoneBlock(Stone.MOSSY, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=mossy_stone_brick_slab"
                    )
            )
    )
    private static SlabBlock mossyStoneBrickSlab(BlockBehaviour.Properties settings) {
        return new StoneSlabBlock(Stone.MOSSY, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=mossy_stone_brick_stairs"
                    )
            )
    )
    private static StairBlock mossyStoneBrickStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new StoneStairsBlock(Stone.MOSSY, () -> Blocks.MOSSY_STONE_BRICKS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/WallBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=mossy_stone_brick_wall"
                    )
            )
    )
    private static WallBlock mossyStoneBrickWall(BlockBehaviour.Properties settings) {
        return new StoneWallBlock(Stone.MOSSY, settings);
    }


    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=mossy_cobblestone"
                    )
            )
    )
    private static Block mossyCobblestone(BlockBehaviour.Properties settings) {
        return new StoneBlock(Stone.MOSSY, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=mossy_cobblestone_slab"
                    )
            )
    )
    private static SlabBlock mossyCobblestoneSlab(BlockBehaviour.Properties settings) {
        return new StoneSlabBlock(Stone.MOSSY, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=mossy_cobblestone_stairs"
                    )
            )
    )
    private static StairBlock mossyCobblestoneStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new StoneStairsBlock(Stone.MOSSY, () -> Blocks.MOSSY_COBBLESTONE, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/WallBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=mossy_cobblestone_wall"
                    )
            )
    )
    private static WallBlock mossyCobblestoneWall(BlockBehaviour.Properties settings) {
        return new StoneWallBlock(Stone.MOSSY, settings);
    }


    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/IronBarsBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=iron_bars"
                    )
            )
    )
    private static IronBarsBlock ironBars(BlockBehaviour.Properties settings) {
        return new RustableBarsBlock(Rustable.RustLevel.UNAFFECTED, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;Lnet/minecraft/world/level/block/state/properties/BlockSetType;)Lnet/minecraft/world/level/block/DoorBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=iron_door"
                    )
            )
    )

    private static DoorBlock ironDoor(BlockBehaviour.Properties properties, BlockSetType type) {
        return new RustableDoorBlock(Rustable.RustLevel.UNAFFECTED, properties);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;Lnet/minecraft/world/level/block/state/properties/BlockSetType;)Lnet/minecraft/world/level/block/TrapDoorBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=iron_trapdoor"
                    )
            )
    )
    private static TrapDoorBlock ironTrapdoor(BlockBehaviour.Properties properties, BlockSetType type) {
        return new RustableTrapdoorBlock(Rustable.RustLevel.UNAFFECTED, properties);
    }


    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=prismarine_bricks"
                    )
            )
    )
    private static Block prismarineBricks(BlockBehaviour.Properties settings) {
        return new WeatheringStoneBlock(Stone.cracks(() -> ModItems.PRISMARINE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=prismarine_brick_slab"
                    )
            )
    )
    private static SlabBlock prismarineBrickSlab(BlockBehaviour.Properties settings) {
        return new WeatheringStoneSlabBlock(Stone.cracks(() -> ModItems.PRISMARINE_BRICK.get()), settings);
    }

    @Shadow
    @Final
    public static Block PRISMARINE_BRICKS;

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=prismarine_brick_stairs"
                    )
            )
    )
    private static StairBlock prismarineBricksStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new WeatheringStoneStairsBlock(Stone.cracks(() -> ModItems.PRISMARINE_BRICK.get()), () -> PRISMARINE_BRICKS, settings);
    }


    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=end_stone_bricks"
                    )
            )
    )
    private static Block endStoneBricks(BlockBehaviour.Properties settings) {
        return new WeatheringStoneBlock(Stone.cracks(() -> ModItems.END_STONE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=end_stone_brick_slab"
                    )
            )
    )
    private static SlabBlock endStoneBrickSlab(BlockBehaviour.Properties settings) {
        return new WeatheringStoneSlabBlock(Stone.cracks(() -> ModItems.END_STONE_BRICK.get()), settings);
    }

    @Shadow
    @Final
    public static Block END_STONE_BRICKS;

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=end_stone_brick_stairs"
                    )
            )
    )
    private static StairBlock endStoneBricksStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new WeatheringStoneStairsBlock(Stone.cracks(() -> ModItems.END_STONE_BRICK.get()), () -> END_STONE_BRICKS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/WallBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=end_stone_brick_wall"
                    )
            )
    )
    private static WallBlock endStoneBrickWall(BlockBehaviour.Properties settings) {
        return new WeatheringStoneWallBlock(Stone.cracks(() -> ModItems.END_STONE_BRICK.get()), settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/Block;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=stone"
                    )
            )
    )
    private static Block stone(BlockBehaviour.Properties settings) {
        return new WeatheringStoneBlock(Stone.GROWS_MOSS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/SlabBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=stone_slab"
                    )
            )
    )
    private static SlabBlock stoneSlab(BlockBehaviour.Properties settings) {
        return new WeatheringStoneSlabBlock(Stone.GROWS_MOSS, settings);
    }

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)Lnet/minecraft/world/level/block/StairBlock;",
                    ordinal = 0
            ),
            slice = @Slice(
                    from = @At(
                            value = "CONSTANT",
                            args = "stringValue=stone_stairs"
                    )
            )
    )
    private static StairBlock stoneStairs(BlockState baseBlockState, BlockBehaviour.Properties settings) {
        return new WeatheringStoneStairsBlock(Stone.GROWS_MOSS, () -> Blocks.STONE, settings);
    }

}