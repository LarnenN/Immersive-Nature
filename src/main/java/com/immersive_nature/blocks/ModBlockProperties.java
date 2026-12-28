package com.immersive_nature.blocks;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public class ModBlockProperties {

    public static final BooleanProperty SOAKED = BooleanProperty.create("soaked");
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    public static final BooleanProperty SMOLDERING = BooleanProperty.create("smoldering");
    public static final BooleanProperty MOLTEN = BooleanProperty.create("molten");
    public static final IntegerProperty CRACKED = IntegerProperty.create("cracked", 0,3);
    public static final IntegerProperty SANDINESS = IntegerProperty.create("sandiness", 0,1);
    /**
     * Sand still trickles from this sandy block (Sandy). It shows nowhere. How many layers are left is not counted: 0 to 4
     * would be two and a half times as many block states, and a sandy wall has 1296 of them already.
     */
    public static final BooleanProperty TRICKLES = BooleanProperty.create("trickles");
    public static final BooleanProperty CAN_EXPAND = BooleanProperty.create("can_expand");
    public static final IntegerProperty LEAF_LAYERS = IntegerProperty.create("layers", 0, 8);
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 10);
    public static final IntegerProperty OVERHANG = IntegerProperty.create("overhang", 0, 2);

}
