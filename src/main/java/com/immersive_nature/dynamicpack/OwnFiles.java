package com.immersive_nature.dynamicpack;

import com.immersive_nature.ImmersiveNature;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraftforge.forgespi.locating.IModFile;
import net.minecraftforge.resource.PathPackResources;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Immersive Nature's own files, as the game gets them. The many small json files (models, block states, recipes, loot
 * tables, tags...) lie in the jar as the lines of one text: 1600 separate files took ten times more room, most of it
 * for their names. All other files, and in the development environment the json files too, are read as usual.
 * Resource packs and data packs change every file as before: this pack stands where the mod's usual one would.
 */
public final class OwnFiles extends PathPackResources {
    /** One line per file: its path in the jar, a space, its content (made by gradle/recompress-jar.gradle). */
    private static final String TEXT = "json_files.txt";

    private final IModFile jar;
    /** The text is only kept while the game reads files. */
    private volatile WeakReference<Text> text = new WeakReference<>(null);

    public OwnFiles(IModFile jar) {
        super(jar.getFileName(), true, jar.getFilePath());
        this.jar = jar;
    }

    /** The text and where each file is in it (from, to). */
    private record Text(byte[] bytes, TreeMap<String, int[]> files) {
        IoSupplier<InputStream> open(int[] place) {
            return () -> new ByteArrayInputStream(bytes, place[0], place[1] - place[0]);
        }
    }

    private Text text() {
        Text known = text.get();
        if (known != null) return known;
        synchronized (this) {
            known = text.get();
            if (known == null) text = new WeakReference<>(known = readText());
            return known;
        }
    }

    private Text readText() {
        TreeMap<String, int[]> files = new TreeMap<>();
        Path path = jar.findResource(TEXT);
        if (!Files.exists(path)) return new Text(new byte[0], files);
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(path);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + TEXT + " of " + ImmersiveNature.MOD_ID, e);
        }
        for (int start = 0, end; start < bytes.length; start = end + 1) {
            end = start;
            while (end < bytes.length && bytes[end] != '\n') end++;
            if (bytes[start] == '#') continue; // a remark
            int space = start;
            while (bytes[space] != ' ') space++;
            files.put(new String(bytes, start, space - start, StandardCharsets.UTF_8), new int[]{space + 1, end});
        }
        return new Text(bytes, files);
    }

    @Override
    protected @NotNull Path resolve(String... paths) {
        return jar.findResource(paths);
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        String path = location.getPath();
        if (path.endsWith(".json") || path.startsWith("models/")) {
            Text text = text();
            int[] place = text.files.get(folder(type, location.getNamespace()) + path);
            if (place != null) return text.open(place);
        }
        return super.getResource(type, location);
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        Text text = text();
        String root = folder(type, namespace), folder = root + path + '/';
        for (Map.Entry<String, int[]> file : text.files.tailMap(folder).entrySet()) {
            if (!file.getKey().startsWith(folder)) break;
            output.accept(new ResourceLocation(namespace, file.getKey().substring(root.length())), text.open(file.getValue()));
        }
        super.listResources(type, namespace, path, output);
    }

    @Override
    public @NotNull Set<String> getNamespaces(PackType type) {
        Set<String> namespaces = new HashSet<>(super.getNamespaces(type));
        String root = type.getDirectory() + '/';
        for (String file : text().files.tailMap(root).keySet()) {
            if (!file.startsWith(root)) break;
            namespaces.add(file.substring(root.length(), file.indexOf('/', root.length())));
        }
        return namespaces;
    }

    private static String folder(PackType type, String namespace) {
        return type.getDirectory() + '/' + namespace + '/';
    }
}
