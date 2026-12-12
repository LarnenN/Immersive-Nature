package com.immersive_nature.configs;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.config.ModConfig;

import java.util.function.Supplier;

public class ClientConfigs {

    public static ConfigFile CLIENT_SPEC;


    //client configs

    public static Supplier<Boolean> LEAF_DECAY_PARTICLES;
    public static Supplier<Boolean> LEAF_DECAY_SOUND;

    // snow graphics, copied from the config when it loads (read while drawing)
    public static boolean snowParticlesThroughLeaves = true;
    public static boolean snowVariants = true;
    private static Supplier<Boolean> SNOW_PARTICLES_THROUGH_LEAVES;
    private static Supplier<Boolean> SNOW_VARIANTS;

    public static void init() {
        ConfigBuilder builder = ConfigBuilder.create(ImmersiveNature.res("client"), ModConfig.Type.CLIENT);

        builder.push("general");
        LEAF_DECAY_PARTICLES = builder.define("leaves_decay_particles", true);
        LEAF_DECAY_SOUND = builder.define("decay_sound", true);
        builder.pop();

        // snow graphics
        builder.push("snow");
        SNOW_PARTICLES_THROUGH_LEAVES = builder.comment("Snowflakes fall under snow-covered leaves").define("particles_through_leaves", true);
        SNOW_VARIANTS = builder.comment("Some snow-covered plants look different").define("snow_variants", true);
        builder.pop();
        builder.onChange(ClientConfigs::bake);

        CLIENT_SPEC = builder.buildAndRegister();

        //load early
        CLIENT_SPEC.loadFromFile();
        bake();

    }

    private static void bake() {
        snowParticlesThroughLeaves = SNOW_PARTICLES_THROUGH_LEAVES.get();
        boolean variants = SNOW_VARIANTS.get();
        boolean changed = snowVariants != variants;
        snowVariants = variants;
        // redraw the world after snow variants were switched on or off
        if (changed && Minecraft.getInstance().level != null) {
            Minecraft.getInstance().levelRenderer.allChanged();
        }
    }
}
