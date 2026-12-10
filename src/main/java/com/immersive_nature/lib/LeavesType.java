// Ported from Moonlight Lib by MehVahdJukaar (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0.
package com.immersive_nature.lib;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/** Leaves of Minecraft or of any mod. */
public class LeavesType extends BlockType {

    public final Block leaves;

    public LeavesType(ResourceLocation id, Block leaves) {
        super(id);
        this.leaves = leaves;
    }

    @Override
    public String getTranslationKey() {
        return "leaves_type." + this.getNamespace() + "." + this.getTypeName();
    }

    @Override
    protected void initializeChildrenBlocks() {
        this.addChild("leaves", leaves);
    }

    @Override
    protected void initializeChildrenItems() {
        this.addChild("sapling", this.findRelatedEntry("sapling", BuiltInRegistries.ITEM));
    }
}
