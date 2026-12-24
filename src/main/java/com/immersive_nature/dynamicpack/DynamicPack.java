package com.immersive_nature.dynamicpack;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A resource pack or data pack that exists only in memory: models, pictures, loot tables, recipes and tags of the leaf
 * piles and barks made for the trees of other mods. Always on, above all other packs.
 */
public final class DynamicPack implements PackResources {

    /** The game writes it into every world: with another id old worlds would miss a pack. */
    public static final String ID = "Immersive Nature Generated Pack";
    private static final Component ABOUT = Component.literal("Leaf piles and barks for the trees of other mods");

    private final String id;
    private final PackType type;
    /** What is in the pack, by path (textures/block/x.png); all of it belongs to immersive_nature. */
    private final Map<String, byte[]> files = new ConcurrentHashMap<>();
    @Nullable
    private final Runnable beforeReading;

    /** @param beforeReading called whenever the game wants something from the pack: fills it the first time */
    public DynamicPack(String id, PackType type, @Nullable Runnable beforeReading) {
        this.id = id;
        this.type = type;
        this.beforeReading = beforeReading;
    }

    public void register(IEventBus modBus) {
        modBus.addListener((AddPackFindersEvent event) -> {
            if (event.getPackType() != type) return;
            int version = SharedConstants.getCurrentVersion().getPackVersion(type);
            // hidden: not in the list of packs, it can't be switched off
            var info = new Pack.Info(ABOUT, version, version, FeatureFlagSet.of(), true);
            event.addRepositorySource(packs -> packs.accept(Pack.create(id, Component.literal(ID), true, name -> this, info,
                    type, Pack.Position.TOP, false, PackSource.BUILT_IN)));
        });
    }

    public void clear() {
        files.clear();
    }

    /** @param file immersive_nature:textures/block/x.png */
    public void put(ResourceLocation file, byte[] content) {
        files.put(file.getPath(), content);
    }

    public void put(ResourceLocation file, String text) {
        put(file, text.getBytes(StandardCharsets.UTF_8));
    }

    private boolean isAsked(PackType asked, String namespace) {
        if (asked != type || !namespace.equals(ImmersiveNature.MOD_ID)) return false;
        if (beforeReading != null) beforeReading.run();
        return true;
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getResource(PackType asked, ResourceLocation file) {
        byte[] content = isAsked(asked, file.getNamespace()) ? files.get(file.getPath()) : null;
        return content == null ? null : () -> new ByteArrayInputStream(content);
    }

    @Override
    public void listResources(PackType asked, String namespace, String folder, ResourceOutput output) {
        if (isAsked(asked, namespace)) files.forEach((path, content) -> {
            if (path.startsWith(folder + '/')) output.accept(ImmersiveNature.res(path), () -> new ByteArrayInputStream(content));
        });
    }

    @Override
    public @NotNull Set<String> getNamespaces(PackType asked) {
        return asked == type ? Set.of(ImmersiveNature.MOD_ID) : Set.of();
    }

    /** pack.mcmeta and pack.png: there are none */
    @Nullable
    @Override
    public IoSupplier<InputStream> getRootResource(String... path) {
        return null;
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T> T getMetadataSection(MetadataSectionSerializer<T> section) {
        return section == PackMetadataSection.TYPE
                ? (T) new PackMetadataSection(ABOUT, SharedConstants.getCurrentVersion().getPackVersion(type)) : null;
    }

    @Override
    public @NotNull String packId() {
        return id;
    }

    @Override
    public boolean isBuiltin() {
        return true;
    }

    @Override
    public boolean isHidden() {
        return true;
    }

    @Override
    public void close() {
    }

    @Override
    public String toString() {
        return id;
    }
}
