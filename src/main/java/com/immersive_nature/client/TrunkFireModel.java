package com.immersive_nature.client;

import com.immersive_nature.integrations.DynamicTreesCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Fire next to a thick Dynamic Trees trunk. Vanilla draws a fire's side flames on the edge of its block, but a thick
 * trunk's bark is somewhere inside its shell blocks, so those flames floated in the air, and one flame stretched over a
 * trunk up to 3 blocks wide. Here the side flames toward the trunk are left out and the trunk's face gets fire textures
 * of their usual size instead, one per block of width, right on the bark; at the trunk's edges a texture is cut off
 * (picture and animation alike, the same frames of the fire atlas sprite). Several fires in a row along one face draw
 * these flames once (the first fire in the row).
 */
public class TrunkFireModel extends BakedModelWrapper<BakedModel> {

    /** Per trunk face: {normal axis is X (1) or Z (0), plane, tangent from, tangent to, direction sign}, in block-local coordinates. */
    private static final ModelProperty<List<float[]>> FACES = new ModelProperty<>();
    private static final ModelProperty<Integer> TRUNK_SIDES = new ModelProperty<>();
    private static final ResourceLocation FIRE_0 = new ResourceLocation("block/fire_0");
    private static final ResourceLocation FIRE_1 = new ResourceLocation("block/fire_1");
    /** Height of a flame, as vanilla's side flames (22.4 pixels). */
    private static final float HEIGHT = 1.4f;

    public TrunkFireModel(BakedModel original) {
        super(original);
    }

    public static void register(ModelEvent.ModifyBakingResult event) {
        Map<ResourceLocation, BakedModel> models = event.getModels();
        for (BlockState state : Blocks.FIRE.getStateDefinition().getPossibleStates()) {
            ModelResourceLocation loc = BlockModelShaper.stateToModelLocation(state);
            BakedModel model = models.get(loc);
            if (model != null && !(model instanceof TrunkFireModel)) models.put(loc, new TrunkFireModel(model));
        }
    }

    private static BooleanProperty sideProperty(Direction d) {
        return switch (d) {
            case NORTH -> FireBlock.NORTH;
            case SOUTH -> FireBlock.SOUTH;
            case EAST -> FireBlock.EAST;
            default -> FireBlock.WEST;
        };
    }

    @Override
    public @NotNull ModelData getModelData(@NotNull BlockAndTintGetter level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ModelData modelData) {
        List<float[]> faces = null;
        int trunkSides = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos n = pos.relative(d);
            BlockState shell = level.getBlockState(n);
            if (!DynamicTreesCompat.isTrunkShell(shell)) continue;
            BlockPos core = DynamicTreesCompat.trunkCore(level, n, shell);
            int radius = DynamicTreesCompat.trunkRadius(level, n, shell);
            if (core == null || radius <= 0) continue;
            trunkSides |= 1 << d.get2DDataValue();
            if (!firstFireInRow(level, pos, d, core)) continue;

            boolean normalX = d.getAxis() == Direction.Axis.X;
            float half = radius / 16f;
            float centerN = (normalX ? core.getX() - pos.getX() : core.getZ() - pos.getZ()) + 0.5f;
            float centerT = (normalX ? core.getZ() - pos.getZ() : core.getX() - pos.getX()) + 0.5f;
            int sign = normalX ? d.getStepX() : d.getStepZ();
            // the bark facing this fire, a hair in front of it
            float plane = centerN - sign * (half + 0.01f);
            if (faces == null) faces = new ArrayList<>(2);
            faces.add(new float[]{normalX ? 1 : 0, plane, centerT - half, centerT + half, sign});
        }
        if (trunkSides == 0) return modelData;
        return modelData.derive().with(TRUNK_SIDES, trunkSides).with(FACES, faces == null ? List.of() : faces).build();
    }

    /** Draw the flames on this trunk face only from the first fire in the row in front of it. */
    private static boolean firstFireInRow(BlockAndTintGetter level, BlockPos pos, Direction toTrunk, BlockPos core) {
        Direction along = toTrunk.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        for (int m = 1; m <= 3; m++) {
            BlockPos other = pos.relative(along, -m);
            BlockState o = level.getBlockState(other);
            if (!(o.getBlock() instanceof FireBlock)) continue;
            BlockPos n = other.relative(toTrunk);
            BlockState shell = level.getBlockState(n);
            if (DynamicTreesCompat.isTrunkShell(shell) && core.equals(DynamicTreesCompat.trunkCore(level, n, shell))) return false;
        }
        return true;
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand,
                                             @NotNull ModelData data, @Nullable RenderType renderType) {
        Integer trunkSides = data.get(TRUNK_SIDES);
        if (state == null || trunkSides == null || trunkSides == 0) {
            return super.getQuads(state, side, rand, data, renderType);
        }
        // vanilla's flames without those floating on the trunk sides
        BlockState base = state;
        boolean hadSides = false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BooleanProperty p = sideProperty(d);
            if (!base.hasProperty(p)) continue;
            hadSides |= base.getValue(p);
            if ((trunkSides & (1 << d.get2DDataValue())) != 0) base = base.setValue(p, false);
        }
        boolean upOrSides = base.hasProperty(FireBlock.UP) && (base.getValue(FireBlock.UP) || base.getValue(FireBlock.NORTH)
                || base.getValue(FireBlock.SOUTH) || base.getValue(FireBlock.EAST) || base.getValue(FireBlock.WEST));
        List<BakedQuad> out = new ArrayList<>();
        // a fire that clung only to the trunk would otherwise show its floor flames in the air
        if (!hadSides || upOrSides) {
            BakedModel baseModel = Minecraft.getInstance().getBlockRenderer().getBlockModel(base);
            BakedModel original = baseModel instanceof TrunkFireModel t ? t.originalModel : baseModel;
            out.addAll(original.getQuads(base, side, rand, ModelData.EMPTY, renderType));
        }
        List<float[]> faces = data.get(FACES);
        if (side == null && faces != null) {
            var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
            TextureAtlasSprite[] sprites = {atlas.apply(FIRE_0), atlas.apply(FIRE_1)};
            for (float[] f : faces) addFace(out, f, sprites);
        }
        return out;
    }

    /** One fire texture per block of the face's width, cut where the bark ends; seen from both sides. */
    private static void addFace(List<BakedQuad> out, float[] f, TextureAtlasSprite[] sprites) {
        boolean normalX = f[0] == 1;
        float plane = f[1];
        float from = f[2];
        float to = f[3];
        int sign = (int) f[4];
        // the face looks away from the trunk, toward the fire
        Direction facing = normalX ? (sign > 0 ? Direction.WEST : Direction.EAST) : (sign > 0 ? Direction.NORTH : Direction.SOUTH);
        for (int k = (int) Math.floor(from); k < to; k++) {
            float t0 = Math.max(k, from);
            float t1 = Math.min(k + 1, to);
            if (t1 - t0 < 0.01f) continue;
            TextureAtlasSprite sprite = sprites[Math.floorMod(k, 2)];
            float u0 = sprite.getU((t0 - k) * 16);
            float u1 = sprite.getU((t1 - k) * 16);
            float v0 = sprite.getV(0);
            float v1 = sprite.getV(16);
            out.add(quad(sprite, facing, normalX, plane, t0, t1, u0, u1, v0, v1, false));
            out.add(quad(sprite, facing.getOpposite(), normalX, plane, t0, t1, u0, u1, v0, v1, true));
        }
    }

    private static BakedQuad quad(TextureAtlasSprite sprite, Direction facing, boolean normalX, float plane, float t0, float t1,
                                  float u0, float u1, float v0, float v1, boolean back) {
        QuadBakingVertexConsumer.Buffered b = new QuadBakingVertexConsumer.Buffered();
        b.setSprite(sprite);
        b.setDirection(facing);
        b.setShade(false);
        b.setHasAmbientOcclusion(false);
        b.setTintIndex(-1);
        float nx = facing.getStepX();
        float nz = facing.getStepZ();
        // corners: (tangent, height) counter-clockwise seen from the facing side
        float[][] corners = {{t0, HEIGHT, u0, v0}, {t0, 0, u0, v1}, {t1, 0, u1, v1}, {t1, HEIGHT, u1, v0}};
        // counter-clockwise seen from the side the quad faces
        boolean flip = normalX ? facing == Direction.EAST : facing == Direction.NORTH;
        for (int i = 0; i < 4; i++) {
            float[] c = corners[flip ? 3 - i : i];
            float x = normalX ? plane : c[0];
            float z = normalX ? c[0] : plane;
            b.vertex(x, c[1], z).color(1f, 1f, 1f, 1f).uv(c[2], c[3]).uv2(0, 0).normal(nx, 0, nz).endVertex();
        }
        return b.getQuad();
    }
}
