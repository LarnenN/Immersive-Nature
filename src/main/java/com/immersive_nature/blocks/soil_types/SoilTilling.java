package com.immersive_nature.blocks.soil_types;

import com.immersive_nature.reg.ModBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.level.BlockEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The hoe on our soils, as on dirt: it needs air above. The hoe itself asks what the soil becomes, plays the sound and
 * wears down, so the plough of Create and the tools of other mods till our soils too.
 */
public final class SoilTilling {
    private SoilTilling() {
    }

    public static void till(BlockEvent.BlockToolModificationEvent event) {
        BlockState soil = event.getState();
        if (event.getFinalState() != soil) return; // another mod has its own answer
        if (soil.is(ModBlocks.ROOTED_GRASS_BLOCK.get())) {
            // as rooted dirt: only the roots come off
            if (!event.isSimulated() && event.getLevel() instanceof ServerLevel level) {
                Block.popResourceFromFace(level, event.getPos(), event.getContext().getClickedFace(), new ItemStack(Items.HANGING_ROOTS));
            }
            event.setFinalState(Blocks.GRASS_BLOCK.withPropertiesOf(soil));
            return;
        }
        Block farmland = farmland(soil.getBlock());
        if (farmland == null || !event.getLevel().getBlockState(event.getPos().above()).isAir()) return;
        boolean wet = soil.hasProperty(BlockStateProperties.WATERLOGGED) && soil.getValue(BlockStateProperties.WATERLOGGED);
        event.setFinalState(farmland.defaultBlockState().setValue(BlockStateProperties.MOISTURE, wet ? 7 : 0));
    }

    @Nullable
    private static Block farmland(Block soil) {
        if (soil == ModBlocks.LOAM.get()) return ModBlocks.LOAMY_FARMLAND.get();
        if (soil == ModBlocks.SILT.get() || soil == ModBlocks.GRASSY_SILT.get()) return ModBlocks.SILTY_FARMLAND.get();
        if (soil == ModBlocks.SANDY_DIRT.get() || soil == ModBlocks.GRASSY_SANDY_DIRT.get()) return ModBlocks.SANDY_FARMLAND.get();
        if (soil == ModBlocks.EARTHEN_CLAY.get() || soil == ModBlocks.GRASSY_EARTHEN_CLAY.get()) return ModBlocks.EARTHEN_CLAY_FARMLAND.get();
        return null;
    }
}
