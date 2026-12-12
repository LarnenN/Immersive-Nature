package com.immersive_nature.integrations.jade;

import com.immersive_nature.blocks.campfire.CampfireFuel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Jade: how long a campfire still burns (campfires with a fuel count only). */
public enum CampfireFuelProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    private static final ResourceLocation UID = new ResourceLocation("immersive_nature", "campfire_fuel");
    private static final String KEY = "Fuel";

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof CampfireBlockEntity campfire) {
            int fuel = ((CampfireFuel.Holder) campfire).immersiveNature$getFuel();
            if (fuel >= 0) data.putInt(KEY, fuel);
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (!data.contains(KEY)) return;
        int seconds = data.getInt(KEY) / 20;
        tooltip.add(Component.translatable("jade.immersive_nature.campfire_fuel",
                String.format("%d:%02d", seconds / 60, seconds % 60)));
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
