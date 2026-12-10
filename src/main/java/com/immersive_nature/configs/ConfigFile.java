package com.immersive_nature.configs;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.ConfigFormat;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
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
            MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedOut);
        }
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
            SET_CONFIG_DATA.invoke(modConfig, configData);
            modContainer.dispatchConfigEvent(IConfigEvent.loading(modConfig));
            modConfig.save();
        } catch (Exception e) {
            throw new ConfigLoadingException(modConfig, e);
        }
    }

    private void onConfigChange(ModConfigEvent event) {
        if (event.getConfig().getSpec() == this.spec) {
            if (synced && FMLEnvironment.dist.isDedicatedServer()) sendToAllPlayers();
            onRefresh();
        }
    }

    private void onRefresh() {
        if (changeCallback != null) changeCallback.run();
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sendTo(player);
    }

    private void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity().level().isClientSide) onRefresh();
    }

    private void sendTo(ServerPlayer player) {
        try {
            ModNetwork.sendTo(player, new SyncConfigPacket(fileName, Files.readAllBytes(getFullPath())));
        } catch (IOException e) {
            ImmersiveNature.LOGGER.error("Failed to sync common configs {}", fileName, e);
        }
    }

    private void sendToAllPlayers() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) server.getPlayerList().getPlayers().forEach(this::sendTo);
    }

    /** the player's game takes the values the server sent */
    static void acceptSynced(String fileName, byte[] bytes) {
        ConfigFile file = BY_FILE_NAME.get(fileName);
        if (file == null) return;
        try {
            file.modConfig.acceptSyncedConfig(bytes);
        } catch (Exception e) {
            ImmersiveNature.LOGGER.warn("Failed to sync config file {}:", fileName, e);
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
