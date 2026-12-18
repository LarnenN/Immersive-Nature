package com.immersive_nature.data.position_tests;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;

import java.util.function.Supplier;

/**
 * Immersive Nature: is this spot warmed by something: the block light of torches, lanterns, campfires, fires, lava,
 * furnaces... at least "light" here or right next to it. A lit house is warm, a dark one is as cold as outside.
 */
record WarmTest(boolean warm, int light) implements IPositionRuleTest {

    public static final String NAME = "warm_test";
    public static final Codec<WarmTest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("warm").forGetter(WarmTest::warm),
            Codec.intRange(1, 15).optionalFieldOf("light", 8).forGetter(WarmTest::light)
    ).apply(instance, WarmTest::new));
    static final Type<WarmTest> TYPE = new Type<>(WarmTest.CODEC, WarmTest.NAME);

    @Override
    public Type<WarmTest> getType() {
        return TYPE;
    }

    @Override
    public int cost() {
        return 2; // light levels
    }

    @Override
    public boolean test(Supplier<Holder<Biome>> biome, BlockPos pos, Level level) {
        return isWarm(level, pos, light) == warm;
    }

    static boolean isWarm(Level level, BlockPos pos, int light) {
        if (level.getBrightness(LightLayer.BLOCK, pos) >= light) {
            return true;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (Direction d : Direction.values()) {
            if (level.getBrightness(LightLayer.BLOCK, p.setWithOffset(pos, d)) >= light) {
                return true;
            }
        }
        return false;
    }
}
