package com.immersive_nature.reg;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.resources.ResourceLocation;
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
