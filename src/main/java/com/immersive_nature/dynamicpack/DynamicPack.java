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
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A resource pack (or data pack) kept in memory, filled while the game runs: the models, textures, loot tables,
 * recipes and tags of the leaf piles and barks made for the trees of other mods. Always on, above the other packs.
 */
public class DynamicPack implements PackResources {

    /** the pack id Moonlight Lib gave it, so worlds made with older versions find their pack again */
    public static final String ID = "Immersive Nature Generated Pack";

    private final String id;
    private final PackType type;
    private final Map<ResourceLocation, byte[]> resources = new ConcurrentHashMap<>();
    private final Set<String> namespaces = Set.of(ImmersiveNature.MOD_ID);
    @Nullable
    private final Runnable beforeRead;

    /**
     * @param beforeRead called before anything is read from the pack (fills it the first time), or null
     */
    public DynamicPack(String id, PackType type, @Nullable Runnable beforeRead) {
        this.id = id;
        this.type = type;
        this.beforeRead = beforeRead;
    }

    /** shows the pack to the game: required, so it is always enabled */
    public void register(IEventBus modBus) {
        modBus.addListener((AddPackFindersEvent event) -> {
            if (event.getPackType() != type) return;
            event.addRepositorySource(consumer -> consumer.accept(Pack.create(id,
                    Component.literal(ID), true, s -> this,
                    new Pack.Info(Component.literal("Leaf piles and barks for the trees of other mods"),
                            SharedConstants.getCurrentVersion().getPackVersion(type), FeatureFlagSet.of()),
                    type, Pack.Position.TOP, false, PackSource.BUILT_IN)));
        });
    }

    public void clear() {
        resources.clear();
    }

    /** location with its folder, e.g. immersive_nature:textures/block/x.png */
    public void addBytes(ResourceLocation location, byte[] bytes) {
        resources.put(location, bytes);
    }

    public boolean contains(ResourceLocation location) {
        return resources.containsKey(location);
    }

    private void prepare() {
        if (beforeRead != null) beforeRead.run();
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getRootResource(String... elements) {
        return null;
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getResource(PackType packType, ResourceLocation location) {
        if (packType != type) return null;
        prepare();
        byte[] bytes = resources.get(location);
        return bytes == null ? null : () -> new ByteArrayInputStream(bytes);
    }

    @Override
    public void listResources(PackType packType, String namespace, String path, ResourceOutput output) {
        if (packType != type) return;
        prepare();
        String prefix = path.endsWith("/") ? path : path + "/";
        resources.forEach((loc, bytes) -> {
            if (loc.getNamespace().equals(namespace) && loc.getPath().startsWith(prefix)) {
                output.accept(loc, () -> new ByteArrayInputStream(bytes));
            }
        });
    }

    @Override
    public Set<String> getNamespaces(PackType packType) {
        return packType == type ? namespaces : Set.of();
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T> T getMetadataSection(MetadataSectionSerializer<T> deserializer) {
        if (deserializer == PackMetadataSection.TYPE) {
            return (T) new PackMetadataSection(Component.literal("Leaf piles and barks for the trees of other mods"),
                    SharedConstants.getCurrentVersion().getPackVersion(type));
        }
        return null;
    }

    @Override
    public String packId() {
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
