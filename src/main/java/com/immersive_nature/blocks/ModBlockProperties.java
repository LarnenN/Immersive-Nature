package com.immersive_nature.blocks;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public class ModBlockProperties {

    public static final BooleanProperty SOAKED = BooleanProperty.create("soaked");
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    public static final BooleanProperty SMOLDERING = BooleanProperty.create("smoldering");
    public static final BooleanProperty FERTILE = BooleanProperty.create("fertile");
    public static final BooleanProperty MOLTEN = BooleanProperty.create("molten");
    public static final IntegerProperty CRACKED = IntegerProperty.create("cracked", 0,3);
    public static final IntegerProperty SANDINESS = IntegerProperty.create("sandiness", 0,1);
    // how many sand layers a sandy block can still drop below it: a sand layer gives it 0-4 (SandLayerGrowth), so
    // 5-10 were never used and only multiplied the block states (a sandy wall had 7128 of them, now 3240)
    public static final IntegerProperty SAND_AGE = IntegerProperty.create("sand_age", 0, 4);
    public static final BooleanProperty CAN_EXPAND = BooleanProperty.create("can_expand");
    public static final IntegerProperty LEAF_LAYERS = IntegerProperty.create("layers", 0, 8);
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 10);
    public static final IntegerProperty OVERHANG = IntegerProperty.create("overhang", 0, 2);
    public static final IntegerProperty NORTH = IntegerProperty.create("north", 0, 2);
    public static final IntegerProperty SOUTH = IntegerProperty.create("south", 0, 2);
    public static final IntegerProperty EAST = IntegerProperty.create("east", 0, 2);
    public static final IntegerProperty WEST = IntegerProperty.create("west", 0, 2);

}
