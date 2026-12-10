package com.immersive_nature.reg;

import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.entities.FallingIcicleEntity;
import com.immersive_nature.entities.FallingLayerEntity;
import com.immersive_nature.entities.FallingPropaguleEntity;
import com.immersive_nature.entities.IcicleBlockEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

public class ModEntities {

    public static void init() {
    }

    //entities
    public static Supplier<EntityType<FallingIcicleEntity>> FALLING_ICICLE = Registration.entity("falling_icicle", FallingIcicleEntity::new, MobCategory.MISC, 0.98F, 0.98F);

    public static Supplier<EntityType<FallingLayerEntity>> FALLING_LAYER = Registration.entity("falling_layer", FallingLayerEntity::new, MobCategory.MISC, 0.98F, 0.98F);

    public static Supplier<EntityType<FallingPropaguleEntity>> FALLING_PROPAGULE = Registration.entity("falling_propagule", FallingPropaguleEntity::new, MobCategory.MISC, 0.28F, 0.98F);


    //block entities

    public static final Supplier<BlockEntityType<IcicleBlockEntity>> ICICLE_TILE = Registration.blockEntity("icicle",
            () -> BlockEntityType.Builder.of(IcicleBlockEntity::new, ModBlocks.ICICLE.get()).build(null));


}
