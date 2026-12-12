package com.immersive_nature.data.position_tests;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class ModPositionRuleTests {

    public static void register(){}

    private static final Map<String, IPositionRuleTest.Type<?>> TYPES;

    static {
        var b = new HashMap<String , IPositionRuleTest.Type<?>>();

        b.put(IsDayTest.TYPE.name(), IsDayTest.TYPE);
        b.put(ColdTest.TYPE.name(), ColdTest.TYPE);
        b.put(WarmTest.TYPE.name(), WarmTest.TYPE);
        b.put(BiomeSetMatchTest.TYPE.name(), BiomeSetMatchTest.TYPE);
        b.put(BlockTest.TYPE.name(), BlockTest.TYPE);

        TYPES = b;
    }

    public static <B extends IPositionRuleTest.Type<?>> B register(B newType){
        TYPES.put(newType.name(), newType);
        return newType;
    }


    public static Optional<? extends IPositionRuleTest.Type<? extends IPositionRuleTest>> get(String name) {
        return Optional.ofNullable(TYPES.get(name));
    }


    /** Immersive Nature: the test only lets a growth happen where it is cold (frost, icicles...). */
    public static boolean requiresCold(IPositionRuleTest test) {
        return test instanceof ColdTest c && c.cold();
    }
}
