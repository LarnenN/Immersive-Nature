package com.immersive_nature.configs;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.ConfigFormat;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.file.FileWatcher;
import com.electronwill.nightconfig.core.io.WritingMode;
import com.immersive_nature.ImmersiveNature;
import com.immersive_nature.network.ModNetwork;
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
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * One Immersive Nature config file: registered with Forge, read early (the mod needs some options while it starts),
 * and for the common file sent from the server to each player.
 */
public final class ConfigFile {

    private static final Method SET_CONFIG_DATA = ObfuscationReflectionHelper.findMethod(ModConfig.class, "setConfigData", CommentedConfig.class);
    private static final Method SETUP_CONFIG_FILE = ObfuscationReflectionHelper.findMethod(ConfigFileTypeHandler.class,
            "setupConfigFile", ModConfig.class, Path.class, ConfigFormat.class);
    private static final Map<String, ConfigFile> BY_FILE_NAME = new HashMap<>();

    private final String fileName;
    private final ForgeConfigSpec spec;
    private final ModConfig modConfig;
    private final ModContainer modContainer;
    private final ModConfig.Type type;
    private final boolean synced;
    @Nullable
    private final Runnable changeCallback;
    /** Moves values of an older file to new defaults (see ConfigBuilder.migrate), run when the file is read. */
    @Nullable
    private java.util.function.Consumer<CommentedConfig> migration;
    /** The player's own config while the values of a server are in use. */
    @Nullable
    private CommentedConfig localData;
    /** The config as Forge opened it from the file; rereading the file and changing an option never happen at once. */
    @Nullable
    private CommentedFileConfig fileData;
    private final Object lock = new Object();
    private boolean early;

    ConfigFile(String fileName, ForgeConfigSpec spec, ModConfig.Type type, boolean synced, @Nullable Runnable onChange) {
        this.fileName = fileName;
        this.spec = spec;
        this.type = type;
        this.synced = synced;
        this.changeCallback = onChange;
        this.modContainer = ModLoadingContext.get().getActiveContainer();
        this.modConfig = new ModConfig(type, spec, modContainer, fileName);
        BY_FILE_NAME.put(fileName, this);
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        if (onChange != null || synced) bus.addListener(this::onConfigChange);
        if (synced) {
            MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        }
    }

    void setMigration(@Nullable java.util.function.Consumer<CommentedConfig> migration) {
        this.migration = migration;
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

    void register() {
        modContainer.addConfig(this.modConfig);
    }

    /** reads the file now, like Forge does later during loading (makes it with the defaults if it is missing) */
    public void loadFromFile() {
        try {
            Path configPath = FMLPaths.CONFIGDIR.get().resolve(modConfig.getFileName());
            CommentedFileConfig configData = CommentedFileConfig.builder(configPath).sync()
                    .preserveInsertionOrder()
                    .autosave()
                    .onFileNotFound((newfile, configFormat) -> {
                        try {
                            return (Boolean) SETUP_CONFIG_FILE.invoke(modConfig.getHandler(), modConfig, newfile, configFormat);
                        } catch (Exception e) {
                            throw new ConfigLoadingException(modConfig, e);
                        }
                    })
                    .writingMode(WritingMode.REPLACE)
                    .build();
            configData.load();
            if (migration != null) migration.accept(configData);
            SET_CONFIG_DATA.invoke(modConfig, configData);
            early = true;
            modContainer.dispatchConfigEvent(IConfigEvent.loading(modConfig));
            early = false;
            modConfig.save();
        } catch (Exception e) {
            throw new ConfigLoadingException(modConfig, e);
        }
    }

    /**
     * Sets an option, writes the file and uses the new value. Rereading the file (every write starts it, in a thread of
     * its own) empties the config for a moment: an option set just then would write the half empty config to the file,
     * and all the options missing in it would go back to their defaults.
     */
    <T> void change(ForgeConfigSpec.ConfigValue<T> option, T value) {
        synchronized (lock) {
            option.set(value); // Forge opens its files with autosave: this writes the file too
            onRefresh();
        }
    }

    /** The file was changed: the same steps as Forge's own watcher, but not while the command changes an option. */
    private void reread() {
        synchronized (lock) {
            if (fileData == null || spec.isCorrecting()) return;
            fileData.load();
            if (!spec.isCorrect(fileData)) {
                ImmersiveNature.LOGGER.warn("Config file {} is not correct. Correcting", fileName);
                ConfigFileTypeHandler.backUpConfig(fileData);
                spec.correct(fileData);
                fileData.save();
            }
            spec.afterReload();
        }
        modContainer.dispatchConfigEvent(IConfigEvent.reloading(modConfig));
    }

    private void watch(CommentedFileConfig data) {
        fileData = data;
        try {
            FileWatcher.defaultInstance().setWatch(getFullPath(), this::reread);
        } catch (IOException e) {
            ImmersiveNature.LOGGER.warn("Changes in the config file {} will only be seen after a restart:", fileName, e);
        }
    }

    private void onConfigChange(ModConfigEvent event) {
        if (event.getConfig().getSpec() == this.spec) {
            // opened by Forge: from now on the file is watched
            if (event instanceof ModConfigEvent.Loading && !early && modConfig.getConfigData() instanceof CommentedFileConfig data) watch(data);
            if (synced && FMLEnvironment.dist.isDedicatedServer()) sendToAllPlayers();
            onRefresh();
        }
    }

    private void onRefresh() {
        if (changeCallback != null) changeCallback.run();
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !isHost(player)) sendTo(player);
    }

    /**
     * The player who runs a single player or LAN world shares this config with the server. Sending it to him would
     * swap the file for a copy in memory, and changes made with /immersive_nature config would no longer be saved.
     */
    private static boolean isHost(ServerPlayer player) {
        return player.server.isSingleplayerOwner(player.getGameProfile());
    }

    private void sendTo(ServerPlayer player) {
        try {
            ModNetwork.sendTo(player, new SyncConfigPacket(fileName, Files.readAllBytes(getFullPath())));
        } catch (IOException e) {
            ImmersiveNature.LOGGER.error("Failed to sync common configs {}", fileName, e);
        }
    }

    /** Sends the config to every connected player except the host of the world. */
    public void sendToAllPlayers() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!isHost(player)) sendTo(player);
        }
    }

    /** the player's game takes the values the server sent */
    static void acceptSynced(String fileName, byte[] bytes) {
        ConfigFile file = BY_FILE_NAME.get(fileName);
        if (file == null) return;
        try {
            if (file.localData == null) file.localData = file.modConfig.getConfigData();
            file.modConfig.acceptSyncedConfig(bytes);
        } catch (Exception e) {
            ImmersiveNature.LOGGER.warn("Failed to sync config file {}:", fileName, e);
        }
    }

    /** After leaving a server: the player's own config file is used again (called when the player disconnects). */
    public static void restoreLocal() {
        for (ConfigFile file : BY_FILE_NAME.values()) {
            if (file.localData == null) continue;
            try {
                SET_CONFIG_DATA.invoke(file.modConfig, file.localData);
                file.localData = null;
                file.modContainer.dispatchConfigEvent(IConfigEvent.reloading(file.modConfig));
            } catch (Exception e) {
                ImmersiveNature.LOGGER.warn("Failed to restore config file {}:", file.fileName, e);
            }
        }
    }

    private static class ConfigLoadingException extends RuntimeException {
        ConfigLoadingException(ModConfig config, Exception cause) {
            super("Failed loading config file " + config.getFileName() + " of type " + config.getType() + " for modid " + config.getModId() + ". Try deleting it", cause);
        }
    }

    /** a config file sent by the server */
    public record SyncConfigPacket(String fileName, byte[] data) {
        public static SyncConfigPacket read(net.minecraft.network.FriendlyByteBuf buf) {
            return new SyncConfigPacket(buf.readUtf(), buf.readByteArray());
        }

        public void write(net.minecraft.network.FriendlyByteBuf buf) {
            buf.writeUtf(fileName);
            buf.writeByteArray(data);
        }

        public void handle() {
            acceptSynced(fileName, data);
        }
    }
}
