package com.immersive_nature.configs;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Builds one Immersive Nature config file (a Forge config). Every option gets its comment and, in the file, its
 * place under the sections pushed before it. Same file names and layout as the Moonlight Lib builder used before.
 */
public final class ConfigBuilder {

    private final ResourceLocation name;
    private final ModConfig.Type type;
    private final ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
    private boolean synced;
    private Runnable changeCallback;
    private java.util.function.Consumer<com.electronwill.nightconfig.core.CommentedConfig> migration;

    private ConfigBuilder(ResourceLocation name, ModConfig.Type type) {
        this.name = name;
        this.type = type;
    }

    /** the file is (namespace)-(path).toml, e.g. immersive_nature-common.toml */
    public static ConfigBuilder create(ResourceLocation name, ModConfig.Type type) {
        return new ConfigBuilder(name, type);
    }

    public static ConfigBuilder create(String path, ModConfig.Type type) {
        return create(ImmersiveNature.res(path), type);
    }

    public ConfigBuilder push(String category) {
        builder.push(category);
        return this;
    }

    public ConfigBuilder pop() {
        builder.pop();
        return this;
    }

    public ConfigBuilder comment(String comment) {
        builder.comment(comment);
        return this;
    }

    public ForgeConfigSpec.BooleanValue define(String name, boolean defaultValue) {
        return builder.define(name, defaultValue);
    }

    public ForgeConfigSpec.DoubleValue define(String name, double defaultValue, double min, double max) {
        return builder.defineInRange(name, defaultValue, min, max);
    }

    public ForgeConfigSpec.IntValue define(String name, int defaultValue, int min, int max) {
        return builder.defineInRange(name, defaultValue, min, max);
    }

    public ForgeConfigSpec.ConfigValue<String> define(String name, String defaultValue) {
        return builder.define(name, defaultValue, o -> o instanceof String);
    }

    public ForgeConfigSpec.ConfigValue<String> define(String name, String defaultValue, Predicate<Object> validator) {
        return builder.define(name, defaultValue, validator);
    }

    @SuppressWarnings("unchecked")
    public <T extends String> Supplier<List<String>> define(String name, List<? extends T> defaultValue) {
        var value = builder.defineList(name, defaultValue, s -> true);
        return () -> (List<String>) value.get();
    }

    @SuppressWarnings("unchecked")
    public <T extends String> Supplier<List<String>> define(String name, List<? extends T> defaultValue, Predicate<Object> predicate) {
        var value = builder.defineList(name, defaultValue, predicate);
        return () -> (List<String>) value.get();
    }

    public <V extends Enum<V>> ForgeConfigSpec.EnumValue<V> define(String name, V defaultValue) {
        return builder.defineEnum(name, defaultValue);
    }

    /** the server sends this file to the players (common config only) */
    public ConfigBuilder setSynced() {
        if (this.type == ModConfig.Type.CLIENT) {
            throw new UnsupportedOperationException("Config syncing cannot be used for client config as its not needed");
        }
        this.synced = true;
        return this;
    }

    public ConfigBuilder onChange(Runnable callback) {
        this.changeCallback = callback;
        return this;
    }

    /** Called with the values read from the file, before they are checked: moves old values to new ones. */
    public ConfigBuilder migrate(java.util.function.Consumer<com.electronwill.nightconfig.core.CommentedConfig> migration) {
        this.migration = migration;
        return this;
    }

    public ConfigFile buildAndRegister() {
        ConfigFile file = new ConfigFile(name.getNamespace() + "-" + name.getPath() + ".toml", builder.build(), type,
                synced, changeCallback);
        file.setMigration(migration);
        file.register();
        return file;
    }
}
