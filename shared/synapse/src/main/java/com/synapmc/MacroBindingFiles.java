package com.synapmc;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.Objects;

/** Presentation and recovery for bindings whose script has moved or disappeared. */
public final class MacroBindingFiles {
    public static final int MISSING_COLOR = 0xFFFF8080;

    public static final class Row {
        private Object button;
        private String path, caption;
        private Field color;
        private int normalColor;
        private Boolean missing;
        private long checked;
    }

    private MacroBindingFiles() {}

    public static File resolve(Object value) {
        Path path = value instanceof Path p ? p : value instanceof File f ? f.toPath() : Path.of(value.toString());
        return (path.isAbsolute() ? path : SynapMcShared.core.getMacroFolder().toPath().resolve(path))
                .toAbsolutePath().normalize().toFile();
    }

    private static Path chooserPath(File file) {
        if (file == null || SynapMcShared.core == null || SynapMcShared.core.getMacroFolder() == null) return null;
        Path root = SynapMcShared.core.getMacroFolder().toPath().toAbsolutePath().normalize();
        Path path = file.toPath().toAbsolutePath().normalize();
        if (path.startsWith(root)) return path;
        // Convert a physical shared path back through this instance's configured link.
        try {
            Path relative = Path.of(SharedScriptPaths.nativePath(path, true));
            Path alias = root.resolve(relative).normalize();
            if (alias.startsWith(root) && java.nio.file.Files.isSameFile(alias, path)) return alias;
        } catch (Exception ignored) { }
        return null;
    }

    public static File chooserFile(File file) {
        if (file == null || !file.isFile()) return null;
        Path selected = chooserPath(file);
        return selected == null ? null : selected.toFile();
    }

    public static File chooserDirectory(File file) {
        File selected = chooserFile(file);
        return selected == null ? SynapMcShared.core.getMacroFolder().toPath().toAbsolutePath().normalize().toFile()
                : selected.getParentFile();
    }

    public static boolean isMacroChooserRoot(File root) {
        return root != null && SynapMcShared.core != null && SynapMcShared.core.getMacroFolder() != null
                && root.toPath().toAbsolutePath().normalize().equals(
                    SynapMcShared.core.getMacroFolder().toPath().toAbsolutePath().normalize());
    }

    /** Keep the macro chooser inside its local root, including after stale or malformed navigation. */
    public static File safeChooserDirectory(File directory, File chooserRoot) {
        if (!isMacroChooserRoot(chooserRoot)) return directory;
        Path root = SynapMcShared.core.getMacroFolder().toPath().toAbsolutePath().normalize();
        Path candidate = chooserPath(directory);
        if (candidate == null || !candidate.toFile().isDirectory() || candidate.toFile().listFiles() == null) return root.toFile();
        return candidate.toFile();
    }

    public static void update(Row state, Object button, Object value, boolean reset) {
        if (button == null || value == null) return;
        String path = value.toString();
        long now = System.nanoTime();
        try {
            if (reset || state.button != button || !Objects.equals(path, state.path)) {
                boolean newButton = state.button != button;
                state.button = button; state.path = path;
                state.caption = MacroScreenBridge.widgetCaption(button);
                if (!path.isBlank()) {
                    String sharedCaption = SharedScriptPaths.sharedCaption(value);
                    if (sharedCaption != null) state.caption = sharedCaption;
                }
                if (newButton) {
                    state.color = null;
                    for (Class<?> type = button.getClass(); type != null; type = type.getSuperclass()) {
                        try { state.color = type.getDeclaredField("textColor"); break; }
                        catch (NoSuchFieldException ignored) { }
                    }
                    if (state.color == null) throw new NoSuchFieldException("Button.textColor");
                    state.color.setAccessible(true);
                    state.normalColor = state.color.getInt(button);
                }
                state.missing = null;
            } else if (now - state.checked < 500_000_000L) return;
            state.checked = now;
            // Empty bindings are the native unassigned state, not deleted scripts.
            boolean missing = !path.isBlank() && !resolve(value).isFile();
            if (Objects.equals(state.missing, missing)) return;
            String name = path.replace('\\', '/');
            name = name.substring(name.lastIndexOf('/') + 1);
            MacroScreenBridge.caption(button, missing ? name : state.caption);
            state.color.setInt(button, missing ? MISSING_COLOR : state.normalColor);
            state.missing = missing;
        } catch (Exception error) {
            SynapMcShared.error("[SynapMc] Could not update script binding: " + error);
        }
    }
}
