package com.immersive_nature.reg;

import net.minecraft.core.particles.SimpleParticleType;

import java.util.function.Supplier;

public class ModParticles {

    public static void init() {
    }

    public static Supplier<SimpleParticleType> registerParticle(String name) {
        return Registration.particle(name);
    }

    public static final Supplier<SimpleParticleType> GRAVITY_AZALEA_FLOWER = registerParticle("gravity_azalea_flower");
    public static final Supplier<SimpleParticleType> GRAVITY_OAK_FLOWER = registerParticle("gravity_oak_flower");
    public static final Supplier<SimpleParticleType> SCRAPE_RUST = registerParticle("scrape_rust");
    public static final Supplier<SimpleParticleType> EMBERSPARK = registerParticle("emberspark");
    public static final Supplier<SimpleParticleType> MOSS = registerParticle("moss");
}
