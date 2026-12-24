package com.immersive_nature.integrations.jade;

import com.immersive_nature.blocks.campfire.CampfireFuel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Jade: for how many more seconds a campfire burns in the present weather (campfires with a fuel count only). */
public enum CampfireFuelProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    private static final ResourceLocation UID = new ResourceLocation("immersive_nature", "campfire_fuel");
    private static final String KEY = "FuelSeconds";

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof CampfireBlockEntity campfire) {
            int fuel = ((CampfireFuel.Holder) campfire).immersiveNature$getFuel();
            if (fuel >= 0) data.putInt(KEY, CampfireFuel.secondsLeft(accessor.getLevel(), accessor.getPosition(), fuel));
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains(KEY)) return;
        tooltip.add(Component.translatable(CampfireBlock.isLitCampfire(accessor.getBlockState())
                ? "jade.immersive_nature.campfire_burns" : "jade.immersive_nature.campfire_fuel", data.getInt(KEY)));
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
