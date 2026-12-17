package com.immersive_nature.mixin.world;

import com.immersive_nature.seasons.SeasonNow;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** The season snapshot of this world (SeasonNow). */
@Mixin(ServerLevel.class)
public abstract class ServerLevelSeasonMixin implements SeasonNow.Cache {

    @Unique
    private volatile SeasonNow.State immersiveNature$season;

    @Override
    public SeasonNow.State immersiveNature$season() {
        return this.immersiveNature$season;
    }

    @Override
    public void immersiveNature$season(SeasonNow.State state) {
        this.immersiveNature$season = state;
    }
}
