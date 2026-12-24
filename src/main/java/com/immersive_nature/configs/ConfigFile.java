package com.immersive_nature.configs;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.file.FileWatcher;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.network.ModNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ConfigFileTypeHandler;
import net.minecraftforge.fml.config.IConfigEvent;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLConfig;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * One config file of Immersive Nature. Forge opens it late, but the mod needs some options while the game still starts,
 * so it is read once before. The common file goes from the server to every player.
 */
public final class ConfigFile {

    private static final Map<String, ConfigFile> BY_FILE_NAME = new HashMap<>();

    private final String fileName;
    private final ForgeConfigSpec spec;
    private final ModConfig modConfig;
    private final ModContainer mod;
    private final boolean synced;
    @Nullable
    private final Runnable onChange;
    /** Moves values of an older file to new defaults (see ConfigBuilder.migrate), run when the file is read. */
    @Nullable
    private final Consumer<CommentedConfig> migration;
    /** The file as Forge opened it. Rereading it and changing an option must never happen at once. */
    @Nullable
    private CommentedFileConfig file;
    private final Object lock = new Object();
    /** The options have the values of the server this player is on, not those of the file. */
    private boolean fromServer;

    ConfigFile(String fileName, ForgeConfigSpec spec, ModConfig.Type type, boolean synced, @Nullable Runnable onChange,
               @Nullable Consumer<CommentedConfig> migration) {
        this.fileName = fileName;
        this.spec = spec;
        this.synced = synced;
        this.onChange = onChange;
        this.migration = migration;
        this.mod = ModLoadingContext.get().getActiveContainer();
        this.modConfig = new ModConfig(type, spec, mod, fileName);
        mod.addConfig(modConfig);
        BY_FILE_NAME.put(fileName, this);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::onForgeRead);
        if (synced) MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
    }

    public ForgeConfigSpec getSpec() {
        return spec;
    }

    public String getFileName() {
        return fileName;
    }

    public Path getFullPath() {
        return FMLPaths.CONFIGDIR.get().resolve(fileName);
    }

    // ----------------------------------------------------------------------------------------------- reading the file

    /** Reads the options now. A missing file is made, from the pack's defaultconfigs folder if it has one. */
    public void loadFromFile() {
        var builder = CommentedFileConfig.builder(getFullPath()).sync().preserveInsertionOrder();
        Path ofPack = FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath()).resolve(fileName);
        if (Files.exists(ofPack)) builder.defaultData(ofPack);
        CommentedFileConfig now = builder.build();
        try {
            now.load();
        } catch (ParsingException e) {
            throw new IllegalStateException("The config file " + getFullPath() + " can't be read. Correct it or delete it", e);
        }
        if (migration != null) migration.accept(now);
        spec.correct(now, (action, option, wrong, right) -> {
            // options the file does not have yet are nothing to talk about
            if (wrong != null) ImmersiveNature.LOGGER.warn("{}: {} was {}, now it is {}", fileName, String.join(".", option), wrong, right == null ? "gone" : right);
        });
        now.save();
        spec.acceptConfig(now);
        changed();
    }

    /** Forge opened the file (then the mod watches it from now on) or somebody told it to read it again. */
    private void onForgeRead(ModConfigEvent event) {
        if (event.getConfig() != modConfig) return;
        if (event instanceof ModConfigEvent.Loading && modConfig.getConfigData() instanceof CommentedFileConfig opened) {
            file = opened;
            try {
                FileWatcher.defaultInstance().setWatch(getFullPath(), this::reread);
            } catch (IOException e) {
                ImmersiveNature.LOGGER.warn("Changes in the config file {} will only be seen after a restart:", fileName, e);
            }
        }
        if (synced && FMLEnvironment.dist.isDedicatedServer()) sendToAllPlayers();
        changed();
    }

    /** The file was changed on the disk: the same steps as Forge's own watcher, but not while the command changes an option. */
    private void reread() {
        synchronized (lock) {
            if (file == null || spec.isCorrecting()) return;
            file.load();
            if (!spec.isCorrect(file)) {
                ImmersiveNature.LOGGER.warn("Config file {} is not correct. Correcting", fileName);
                ConfigFileTypeHandler.backUpConfig(file);
                spec.correct(file);
                file.save();
            }
            spec.afterReload();
        }
        mod.dispatchConfigEvent(IConfigEvent.reloading(modConfig));
    }

    private void changed() {
        if (onChange != null) onChange.run();
    }

    /**
     * Sets an option, writes the file and uses the new value. Rereading the file (every write starts it, in a thread of
     * its own) empties the config for a moment: an option set just then would write the half empty config to the file,
     * and all the options missing in it would go back to their defaults.
     */
    <T> void change(ForgeConfigSpec.ConfigValue<T> option, T value) {
        synchronized (lock) {
            option.set(value); // Forge opens its files so that this writes them too
            changed();
        }
    }

    // --------------------------------------------------------------------------------------------- server and players

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sendTo(player);
    }

    /** Sends the file to a player. The one who runs the world has it already: sharing it with the server, not a copy. */
    private void sendTo(ServerPlayer player) {
        if (player.server.isSingleplayerOwner(player.getGameProfile())) return;
        try {
            ModNetwork.sendTo(player, new SyncConfigPacket(fileName, Files.readAllBytes(getFullPath())));
        } catch (IOException e) {
            ImmersiveNature.LOGGER.error("Could not send the config {} to {}", fileName, player.getGameProfile().getName(), e);
        }
    }

    public void sendToAllPlayers() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) server.getPlayerList().getPlayers().forEach(this::sendTo);
    }

    /** After leaving a server: the player's own files count again. */
    public static void restoreLocal() {
        for (ConfigFile config : BY_FILE_NAME.values()) {
            if (!config.fromServer || config.file == null) continue;
            config.fromServer = false;
            config.spec.acceptConfig(config.file);
            config.changed();
        }
    }

    /** A config file sent by the server. */
    public record SyncConfigPacket(String fileName, byte[] data) {
        public static SyncConfigPacket read(FriendlyByteBuf buf) {
            return new SyncConfigPacket(buf.readUtf(), buf.readByteArray());
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(fileName).writeByteArray(data);
        }

        /** The player's game takes the values of the server, his own file stays as it is. */
        public void handle() {
            ConfigFile config = BY_FILE_NAME.get(fileName);
            if (config == null) return;
            try {
                config.spec.acceptConfig(TomlFormat.instance().createParser().parse(new ByteArrayInputStream(data)));
                config.fromServer = true;
                config.changed();
            } catch (ParsingException e) {
                ImmersiveNature.LOGGER.warn("The server sent a config {} that can't be read:", fileName, e);
            }
        }
    }
}
