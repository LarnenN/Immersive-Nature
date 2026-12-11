package com.immersive_nature.data.position_tests;

import com.immersive_nature.seasons.Climate;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.function.Supplier;

/** Immersive Nature: is it cold here in the current season (Serene Seasons), see {@link Climate}. */
record ColdTest(boolean cold) implements IPositionRuleTest {

    public static final String NAME = "cold_test";
    public static final Codec<ColdTest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("cold").forGetter(ColdTest::cold)
    ).apply(instance, ColdTest::new));
    static final Type<ColdTest> TYPE = new Type<>(ColdTest.CODEC, ColdTest.NAME);

    @Override
    public Type<ColdTest> getType() {
        return TYPE;
    }

    @Override
    public boolean test(Supplier<Holder<Biome>> biome, BlockPos pos, Level level) {
        return Climate.isCold(level, pos, biome.get()) == cold;
    }
}
