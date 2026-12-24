package com.immersive_nature.configs;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.file.FileNotFoundAction;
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
import net.minecraftforge.common.util.LogicalSidedProvider;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ConfigFileTypeHandler;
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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * One config file of Immersive Nature. Forge opens it late, but the mod needs some options while the game still starts,
 * so it is read once before. The common file goes from the server to every player.
 */
public final class ConfigFile {

    private static final Map<String, ConfigFile> BY_FILE_NAME = new HashMap<>();
    @Nullable
    private static Thread watcher;

    private final String fileName;
    private final ForgeConfigSpec spec;
    private final ModConfig modConfig;
    private final boolean synced;
    @Nullable
    private final Runnable onChange;
    /** Moves values of an older file to new defaults (see ConfigBuilder.migrate), run when the file is read. */
    @Nullable
    private final Consumer<CommentedConfig> migration;
    /** The file as Forge opened it. */
    @Nullable
    private CommentedFileConfig file;
    /** The state of the file on the disk when the mod last read or wrote it, and when the watcher last looked. */
    private volatile String known = "", seen = "";
    /** The options have the values of the server this player is on, not those of the file. */
    private boolean fromServer;

    ConfigFile(String fileName, ForgeConfigSpec spec, ModConfig.Type type, boolean synced, @Nullable Runnable onChange,
               @Nullable Consumer<CommentedConfig> migration) {
        this.fileName = fileName;
        this.spec = spec;
        this.synced = synced;
        this.onChange = onChange;
        this.migration = migration;
        ModContainer mod = ModLoadingContext.get().getActiveContainer();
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
            throw new IllegalStateException("There is a mistake in the config file " + getFullPath() + " (" + e.getMessage() + "). Correct it or delete the file", e);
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

    /** Forge opened the file, or another mod changed options in it. */
    private void onForgeRead(ModConfigEvent event) {
        if (event.getConfig() != modConfig) return;
        if (event instanceof ModConfigEvent.Loading && modConfig.getConfigData() instanceof CommentedFileConfig opened) {
            file = opened;
            known = state();
            watch();
        }
        changed();
    }

    /** The options have other values now. */
    private void changed() {
        if (onChange != null) onChange.run();
        if (synced) sendToAllPlayers();
    }

    /** Sets an option, writes the file and uses the new value. */
    <T> void change(ForgeConfigSpec.ConfigValue<T> option, T value) {
        if (file != null) reread(); // what somebody wrote into the file just now must not get lost
        option.set(value); // Forge opens its files so that this writes them too
        known = state();
        changed();
    }

    // -------------------------------------------------------------------------------- changes of the file on the disk

    /**
     * From now on the mod looks once a second whether somebody changed the file. Forge's own watcher misses many changes
     * and reads files an editor has only half written: the options in the other half went back to their defaults.
     */
    private void watch() {
        try {
            FileWatcher.defaultInstance().setWatch(getFullPath(), () -> {
            });
        } catch (IOException e) {
            // then Forge does not watch it either
        }
        synchronized (BY_FILE_NAME) {
            if (watcher != null) return;
            watcher = new Thread(() -> {
                while (true) {
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        return;
                    }
                    BY_FILE_NAME.values().forEach(ConfigFile::look);
                }
            }, "Immersive Nature config files");
            watcher.setDaemon(true);
            watcher.start();
        }
    }

    /** When the file was written and how long it is. */
    private String state() {
        try {
            var now = Files.readAttributes(getFullPath(), BasicFileAttributes.class);
            return now.lastModifiedTime() + " " + now.size();
        } catch (IOException e) {
            return known; // gone: some editors put a new file in its place in a moment
        }
    }

    private void look() {
        String now = state();
        boolean finished = now.equals(seen); // else somebody may still be writing
        seen = now;
        if (!finished || now.equals(known) || file == null) return;
        // the game asks for options all the time: they change between two ticks, not in the middle of one
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (synced && server != null) server.execute(this::reread);
        else if (FMLEnvironment.dist.isClient()) LogicalSidedProvider.WORKQUEUE.get(LogicalSide.CLIENT).execute(this::reread);
        else reread();
    }

    /** Reads a changed file again, unless it is empty or has a mistake: then the options stay as they are. */
    private void reread() {
        String now = state();
        if (now.equals(known)) return;
        known = now;
        try {
            if (TomlFormat.instance().createParser().parse(getFullPath(), FileNotFoundAction.THROW_ERROR).isEmpty()) return;
            file.load();
        } catch (ParsingException e) {
            ImmersiveNature.LOGGER.warn("The config file {} has a mistake, the options stay as they were: {}", fileName, e.getMessage());
            return;
        } catch (RuntimeException e) {
            known = ""; // another program does not let go of the file yet: again at the next look
            return;
        }
        if (!spec.isCorrect(file)) {
            ImmersiveNature.LOGGER.warn("Config file {} is not correct. Correcting", fileName);
            ConfigFileTypeHandler.backUpConfig(file);
            spec.correct(file);
            file.save();
        }
        known = state();
        if (fromServer) return;
        spec.afterReload();
        changed();
    }

    // --------------------------------------------------------------------------------------------- server and players

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sendTo(List.of(player));
    }

    private void sendToAllPlayers() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) server.execute(() -> sendTo(server.getPlayerList().getPlayers()));
    }

    /** Sends the options the server goes by: the file itself may just be half written or have a mistake. */
    private void sendTo(List<ServerPlayer> players) {
        if (players.isEmpty() || file == null) return;
        var packet = new SyncConfigPacket(fileName, TomlFormat.instance().createWriter().writeToString(file).getBytes(StandardCharsets.UTF_8));
        for (ServerPlayer player : players) {
            // the one who runs the world has them already: sharing them with the server, not a copy
            if (!player.server.isSingleplayerOwner(player.getGameProfile())) ModNetwork.sendTo(player, packet);
        }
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
