package com.immersive_nature.reg;

import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

public class ModSoundEvents {
    public static void init() {
    }

    public static Supplier<SoundEvent> ICICLE_CRACK = registerSoundEvent("icicle_crack");

    @NotNull
    private static Supplier<SoundEvent> registerSoundEvent(@NotNull String name) {
        return Registration.sound(name);
    }
}
