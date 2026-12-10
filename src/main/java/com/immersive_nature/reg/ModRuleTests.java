package com.immersive_nature.reg;

import com.mojang.serialization.Codec;
import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.data.rule_tests.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTestType;

import java.util.function.Supplier;

public class ModRuleTests {


    public static void init() {
    }

    public static final Supplier<RuleTestType<BlockPropertyTest>> BLOCK_PROPERTY_TEST = register(
            "block_property_test", BlockPropertyTest.CODEC);
    public static final Supplier<RuleTestType<BlockSetMatchTest>> BLOCK_SET_MATCH_TEST = register(
            "block_set_match", BlockSetMatchTest.CODEC);
    public static final Supplier<RuleTestType<BurnableTest>> BURNABLE_TEST = register(
            "burnable_test", BurnableTest.CODEC);
    public static final Supplier<RuleTestType<FluidMatchTest>> FLUID_MATCH_TEST = register(
            "fluid_match", FluidMatchTest.CODEC);
    public static final Supplier<RuleTestType<LogMatchTest>> LOG_TEST = register(
            "tree_log", LogMatchTest.CODEC);


    private static <P extends RuleTest> Supplier<RuleTestType<P>> register(String name, Codec<P> codec) {
        return Registration.register(name, () -> () -> codec, Registries.RULE_TEST);
    }
}
