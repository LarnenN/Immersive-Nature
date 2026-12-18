package com.immersive_nature.data.position_tests;

import com.immersive_nature.seasons.Climate;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.function.Supplier;

/**
 * Immersive Nature: is it cold here in the current season (Serene Seasons), see {@link Climate}.
 * outside_snowy_chance: where the biome itself isn't snowy (a cold season elsewhere), a cold spot only passes with this
 * chance, so frost there is rarer than in snowy biomes.
 */
record ColdTest(boolean cold, float outsideSnowyChance) implements IPositionRuleTest {

    public static final String NAME = "cold_test";
    public static final Codec<ColdTest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("cold").forGetter(ColdTest::cold),
            Codec.FLOAT.optionalFieldOf("outside_snowy_chance", 1f).forGetter(ColdTest::outsideSnowyChance)
    ).apply(instance, ColdTest::new));
    static final Type<ColdTest> TYPE = new Type<>(ColdTest.CODEC, ColdTest.NAME);

    @Override
    public Type<ColdTest> getType() {
        return TYPE;
    }

    @Override
    public int cost() {
        return 4; // the biome and its temperature
    }

    @Override
    public boolean test(Supplier<Holder<Biome>> biome, BlockPos pos, Level level) {
        Holder<Biome> b = biome.get();
        boolean isCold = Climate.isCold(level, pos, b);
        if (isCold && outsideSnowyChance < 1 && !b.value().coldEnoughToSnow(pos) && level.random.nextFloat() >= outsideSnowyChance) {
            isCold = false;
        }
        return isCold == cold;
    }
}
