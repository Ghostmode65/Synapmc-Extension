package com.synapmc;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Map;

/** Shared files belong to their home directory, independently of game-instance links. */
public final class SharedScriptPaths {
    private SharedScriptPaths() {}

    private static Map<String, String> folders() {
        if (SynapMcShared.roamingDir == null) return Map.of();
        Map<String, String> configured = SynapMcShared.config == null || SynapMcShared.config.unifyFolders == null
                ? Map.of("global", "scripts/macros") : SynapMcShared.config.unifyFolders;
        Map<String, String> valid = new java.util.LinkedHashMap<>();
        configured.forEach((name, value) -> {
            if (name != null && !name.isBlank() && !name.equals(".") && !name.equals("..")
                    && !name.contains("/") && !name.contains("\\") && value != null && !value.isBlank())
                valid.put(name, value);
        });
        return valid;
    }

    public static Path sharedFolder(String name) {
        String value = folders().get(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("No shared folder configured for " + name);
        Path shared = SynapMcShared.roamingDir.toPath().toAbsolutePath().normalize();
        Path path = shared.resolve(value).normalize();
        if (!Path.of(value).isAbsolute() && !path.startsWith(shared))
            throw new IllegalArgumentException("Shared folder must stay inside .jsmacros");
        return physical(path);
    }

    public static Path absolute(Object value) {
        Path path = value instanceof Path p ? p : value instanceof File f ? f.toPath() : Path.of(value.toString());
        if (!path.isAbsolute()) path = SynapMcShared.core.getMacroFolder().toPath().resolve(path);
        path = path.toAbsolutePath().normalize();
        // Older archives can point through a different instance, even one that has
        // since been removed. Recognize only configured links, never ordinary folders.
        Path macroRoot = SynapMcShared.core.getMacroFolder().toPath().toAbsolutePath().normalize();
        for (Path alias = path.getParent(); alias != null; alias = alias.getParent()) {
            String name = alias.getFileName() == null ? "" : alias.getFileName().toString();
            if (!folders().containsKey(name) || alias.getParent() == null) continue;
            Path parent = alias.getParent();
            boolean nativeMacros = parent.endsWith(Path.of("config", "jsMacros", "Macros"));
            if (!parent.equals(macroRoot) && !nativeMacros) continue;
            if (!Files.exists(alias, LinkOption.NOFOLLOW_LINKS))
                return sharedFolder(name).resolve(alias.relativize(path)).normalize();
        }
        return physical(path);
    }

    /** Resolve existing link ancestors too, so a deleted script retains its shared identity. */
    private static Path physical(Path path) {
        Path suffix = Path.of("");
        for (Path parent = path; parent != null; parent = parent.getParent()) {
            try { return parent.toRealPath().resolve(suffix).normalize(); }
            catch (IOException ignored) {
                if (Files.isSymbolicLink(parent)) {
                    try { return parent.getParent().resolve(Files.readSymbolicLink(parent)).normalize().resolve(suffix).normalize(); }
                    catch (IOException unavailable) { }
                }
            }
            if (parent.getFileName() != null) suffix = parent.getFileName().resolve(suffix);
        }
        return path;
    }

    public static String nativePath(Object value, boolean relative) {
        Path path = absolute(value);
        if (!relative) return path.toString();
        Path root = SynapMcShared.core.getMacroFolder().toPath().toAbsolutePath().normalize();
        for (String name : folders().keySet()) {
            Path target = sharedFolder(name), link = root.resolve(name);
            if (!path.startsWith(target)) continue;
            try {
                if (Files.isSameFile(link, target)) return Path.of(name).resolve(target.relativize(path)).toString();
            } catch (IOException ignored) { }
        }
        // Legacy's File(parent, String) API requires a relative path, including
        // when a configured link is unavailable. Point straight at home in that case.
        return root.relativize(path).toString();
    }

    public static String sharedCaption(Object value) {
        Path path = absolute(value);
        String caption = null;
        int length = -1;
        for (String name : folders().keySet()) {
            Path target = sharedFolder(name);
            if (path.startsWith(target) && target.getNameCount() > length) {
                caption = "/" + Path.of(name).resolve(target.relativize(path)).toString().replace('\\', '/');
                length = target.getNameCount();
            }
        }
        return caption;
    }
}
