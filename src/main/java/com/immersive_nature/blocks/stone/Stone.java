package com.immersive_nature.blocks.stone;

import com.immersive_nature.util.BuildingWeathering;
import com.immersive_nature.util.NatureSaves;
import com.immersive_nature.util.WeatherAgents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * Stones and bricks that change with time: moss grows on them ({@link Moss}) and they crack ({@link Cracks}). Those
 * that are done with it (mossy, cracked) are a plain StoneBlock, StoneSlabBlock..., those that still change are their
 * Weathering... kind, with the property "weathering".
 */
public interface Stone extends BonemealableBlock {

    EnumProperty<Weathering> WEATHERING = EnumProperty.create("weathering", Weathering.class);

    /**
     * FALSE: nothing around makes it change. TRUE: something does, its random ticks may change it. STABLE: a player
     * mended or cleaned it, it stays as it is.
     */
    enum Weathering implements StringRepresentable {
        FALSE, TRUE, STABLE;

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * What happens to a stone.
     *
     * @param moss   moss can grow on it
     * @param cracks it can crack
     * @param mossy  it is mossy: bone meal spreads the moss to the stones around
     * @param brick  what mends its cracks (and falls out when it cracks), null for stones without cracks
     */
    record Kind(boolean moss, boolean cracks, boolean mossy, @Nullable Supplier<Item> brick) {
    }

    Kind MOSSY = new Kind(false, false, true, null);
    Kind GROWS_MOSS = new Kind(true, false, false, null);

    static Kind cracked(Supplier<Item> brick) {
        return new Kind(false, false, false, brick);
    }

    static Kind cracks(Supplier<Item> brick) {
        return new Kind(false, true, false, brick);
    }

    static Kind mossAndCracks(Supplier<Item> brick) {
        return new Kind(true, true, false, brick);
    }

    Kind kind();

    /** The brick that mends this block, null if it has nothing to do with cracks. */
    @Nullable
    static Item brickOf(Block block) {
        return block instanceof Stone stone && stone.kind().brick() != null ? stone.kind().brick().get() : null;
    }

    static boolean isWeathering(BlockState state) {
        return state.hasProperty(WEATHERING) && state.getValue(WEATHERING) == Weathering.TRUE;
    }

    /** The stone as a player leaves it: it changes no more by itself. */
    static BlockState stable(BlockState state) {
        return state.hasProperty(WEATHERING) ? state.setValue(WEATHERING, Weathering.STABLE) : state;
    }

    /**
     * How to set a stone when only "weathering" changes. Nobody can see that: observers must not fire, and the players are
     * not told (their games drew that piece of the world anew for nothing). They are when the stone itself changes (it gets
     * mossy, cracks): that is set with Block.UPDATE_CLIENTS.
     */
    int UNSEEN = Block.UPDATE_KNOWN_SHAPE;

    private Weathering wanted(Level level, BlockPos pos) {
        Kind kind = kind();
        return kind.moss() && Moss.INSTANCE.comesTo(level, pos) || kind.cracks() && Cracks.INSTANCE.comesTo(level, pos) ? Weathering.TRUE : Weathering.FALSE;
    }

    default BlockState placed(@Nullable BlockState state, BlockPlaceContext context) {
        return state == null ? null : state.setValue(WEATHERING, wanted(context.getLevel(), context.getClickedPos()));
    }

    /**
     * Something next to it changed: is there a reason to weather now? A stone that weathers already is not asked: when the
     * reason is gone it finds that out by itself at a random tick (weather). Beside a stream, which comes and goes with
     * every drop, the stones changed hundreds of times a second.
     */
    default void lookAround(BlockState state, Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel) || state.getValue(WEATHERING) != Weathering.FALSE || !hasReason(serverLevel, pos)) return;
        NatureSaves.nature(serverLevel, () -> serverLevel.setBlock(pos, state.setValue(WEATHERING, Weathering.TRUE), UNSEEN));
        level.scheduleTick(pos, state.getBlock(), 1);
    }

    private boolean hasReason(ServerLevel level, BlockPos pos) {
        return WeatherAgents.around(level, pos) && wanted(level, pos) == Weathering.TRUE;
    }

    /**
     * The scheduled tick: a stone that began to weather tells the stones around it, they may begin now too. Nothing else
     * is told: a piston waiting for an update would move.
     */
    default void tellStonesAround(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos side = pos.relative(direction);
            if (level.getBlockState(side).getBlock() instanceof Stone) level.neighborChanged(side, (Block) this, pos);
        }
    }

    /** A random tick of a stone with a reason to weather: moss or cracks come, or it calms down until something around it changes. */
    default void weather(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Kind kind = kind();
        float roll = random.nextFloat();
        boolean moss = kind.moss() && roll < Moss.chance(level, pos), cracks = kind.cracks() && roll < Cracks.chance();
        if (!moss && !cracks) {
            // every fourth time it looks whether there is still a reason
            if (roll >= 0.75f && !hasReason(level, pos)) level.setBlock(pos, state.setValue(WEATHERING, Weathering.FALSE), UNSEEN);
            return;
        }
        if (BuildingWeathering.slowed(level, pos, random)) return;
        // in the frost moss waits (the stone does not calm down: the moss comes in spring)
        if (moss && Moss.stopsInCold(level, pos, random)) moss = false;
        BlockState now = moss && Moss.INSTANCE.comesNow(level, pos) ? Moss.mossy(state)
                : cracks && Cracks.INSTANCE.comesNow(level, pos) ? Cracks.cracked(state) : state;
        if (now != state) level.setBlock(pos, now, Block.UPDATE_CLIENTS);
        else if (moss == kind.moss() && cracks == kind.cracks()) level.setBlock(pos, state.setValue(WEATHERING, Weathering.FALSE), UNSEEN);
    }

    // bone meal on a mossy stone

    @Override
    default boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean isClient) {
        return kind().mossy();
    }

    @Override
    default boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    default void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        Moss.growAround(level, random, pos);
    }
}
