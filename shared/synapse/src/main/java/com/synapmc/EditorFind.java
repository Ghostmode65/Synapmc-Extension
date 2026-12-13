package com.synapmc;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Literal search and native, undoable edits of the unsaved editor buffer. */
public final class EditorFind {
    public interface Panel { EditorFindUi findUi(); }
    public interface Renderer { void synapmcRefreshFindText(); }
    public record Match(int start, int end) { }
    private final Object editor;
    private String query = "";
    private boolean matchCase, wholeWord;

    public EditorFind(Object editor) { this.editor = editor; }
    public void query(String value) { query = value; }
    public void matchCase(boolean value) { matchCase = value; }
    public void wholeWord(boolean value) { wholeWord = value; }
    public String source() throws ReflectiveOperationException {
        return (String) EditorHistory.field(EditorHistory.field(editor, "history"), "current");
    }
    private Object cursor() throws ReflectiveOperationException { return EditorHistory.field(editor, "cursor"); }
    private int index(String name) throws ReflectiveOperationException { return (int) EditorHistory.field(cursor(), name); }
    public String selection() throws ReflectiveOperationException {
        return source().substring(Math.min(index("startIndex"), index("endIndex")), Math.max(index("startIndex"), index("endIndex")));
    }

    public List<Match> matches() throws ReflectiveOperationException { return matches(source()); }
    private List<Match> matches(String source) {
        List<Match> result = new ArrayList<>();
        if (query.isEmpty()) return result;
        for (int at = 0; at <= source.length() - query.length();) {
            int end = at + query.length();
            if (source.regionMatches(!matchCase, at, query, 0, query.length())
                    && (!wholeWord || ((at == 0 || !word(source.codePointBefore(at)))
                    && (end == source.length() || !word(source.codePointAt(end)))))) {
                result.add(new Match(at, end)); at = end;
            } else at++;
        }
        return result;
    }
    private static boolean word(int point) { return Character.isUnicodeIdentifierPart(point) || point == '$'; }

    public int selected(List<Match> matches) throws ReflectiveOperationException {
        int start = index("startIndex"), end = index("endIndex");
        return matches.indexOf(new Match(Math.min(start, end), Math.max(start, end)));
    }
    public boolean navigate(boolean backwards, boolean includeSelection) throws ReflectiveOperationException {
        List<Match> matches = matches();
        if (matches.isEmpty()) return false;
        int start = Math.min(index("startIndex"), index("endIndex"));
        int end = Math.max(index("startIndex"), index("endIndex"));
        Match chosen = backwards ? matches.get(matches.size() - 1) : matches.get(0);
        if (backwards) {
            for (Match match : matches) if (match.start() < start || (includeSelection && match.start() == start)) chosen = match;
        } else {
            for (Match match : matches) if (match.start() >= (includeSelection ? start : end)) { chosen = match; break; }
        }
        select(chosen.start(), chosen.end()); return true;
    }

    /** Skips every match touching the visible lines, wrapping at the document ends. */
    public boolean navigateOutsideViewport(boolean backwards) throws ReflectiveOperationException {
        String source = source();
        List<Match> matches = matches(source);
        int first = ((Number) EditorHistory.field(editor, "firstLine")).intValue();
        int last = ((Number) EditorHistory.field(editor, "lastLine")).intValue();
        int visibleStart = lineStart(source, first), visibleEnd = lineStart(source, last + 1);
        Match above = null, below = null;
        for (Match match : matches) {
            if (match.end() <= visibleStart && (backwards || above == null)) above = match;
            if (match.start() >= visibleEnd && (backwards || below == null)) below = match;
        }
        Match chosen = backwards ? (above != null ? above : below) : (below != null ? below : above);
        if (chosen == null) return navigate(backwards, false);
        select(chosen.start(), chosen.end()); return true;
    }
    private static int lineStart(String source, int line) {
        int start = 0;
        for (int current = 0; current < line; current++) {
            int newline = source.indexOf('\n', start);
            if (newline < 0) return source.length();
            start = newline + 1;
        }
        return start;
    }

    public boolean replace(String replacement) throws ReflectiveOperationException {
        String source = source();
        List<Match> matches = matches(source);
        int selected = selected(matches);
        if (selected < 0) { navigate(false, true); return false; }
        Match match = matches.get(selected);
        edit(source, match.start(), match.end(), replacement);
        // Continue after the inserted text, even when the replacement contains the query.
        navigate(false, false);
        return true;
    }
    public int replaceAll(String replacement) throws ReflectiveOperationException {
        String source = source();
        List<Match> matches = matches(source);
        if (matches.isEmpty()) return 0;
        StringBuilder result = new StringBuilder();
        int previous = 0;
        for (Match match : matches) {
            result.append(source, previous, match.start()).append(replacement); previous = match.end();
        }
        result.append(source, previous, source.length());
        // One History step makes the entire operation undoable together.
        edit(source, 0, source.length(), result.toString());
        select(Math.min(matches.get(0).start() + replacement.length(), result.length()),
                Math.min(matches.get(0).start() + replacement.length(), result.length()));
        return matches.size();
    }
    private void edit(String expected, int start, int end, String replacement) throws ReflectiveOperationException {
        Object history = EditorHistory.field(editor, "history");
        if (!expected.equals(source())) throw new IllegalStateException("Editor changed. Search again.");
        if (!expected.substring(start, end).equals(replacement)) {
            history.getClass().getMethod("replace", int.class, int.class, String.class).invoke(history, start, end - start, replacement);
            // Native History.onChange updates Save's color, not the compiled code display.
            ((Renderer) editor).synapmcRefreshFindText();
        }
        select(start + replacement.length(), start + replacement.length());
    }
    private void select(int start, int end) throws ReflectiveOperationException {
        Object cursor = cursor(); String source = source();
        cursor.getClass().getMethod("updateStartIndex", int.class, String.class).invoke(cursor, start, source);
        cursor.getClass().getMethod("updateEndIndex", int.class, String.class).invoke(cursor, end, source);
        cursor.getClass().getField("dragStartIndex").set(cursor, start);
        cursor.getClass().getField("arrowLineIndex").set(cursor, EditorHistory.field(cursor, "endLineIndex"));
        cursor.getClass().getField("arrowEnd").set(cursor, true);
        editor.getClass().getMethod("scrollToCursor").invoke(editor);
    }

    public static void open(Object editor) {
        try {
            if (!canOpen(editor)) return;
            Object existing = EditorHistory.field(editor, "overlay");
            if (existing != null) {
                for (Method method : editor.getClass().getMethods()) if (method.getName().equals("closeOverlay")
                        && method.getParameterCount() == 1 && method.getParameterTypes()[0].isInstance(existing)) {
                    method.invoke(editor, existing); break;
                }
            }
            int width = Math.min(360, MacroScreenBridge.dimension(editor, "width", "field_22789") - 12);
            int height = MacroScreenBridge.dimension(editor, "height", "field_22790");
            Object font = EditorHistory.field(editor, hasField(editor, "font") ? "font" : "field_22793");
            Class<?> type = Class.forName("com.synapmc.EditorFindOverlay");
            Object overlay = type.getConstructors()[0].newInstance(
                    MacroScreenBridge.dimension(editor, "width", "field_22789") - width - 6,
                    Math.max(14, height - EditorFindUi.HEIGHT - 16), width, EditorFindUi.HEIGHT, font, editor);
            for (Method method : editor.getClass().getMethods()) if (method.getName().equals("openOverlay") && method.getParameterCount() == 1) {
                method.invoke(editor, overlay); return;
            }
        } catch (Exception error) { log(error); }
    }
    private static boolean hasField(Object owner, String name) {
        try { EditorHistory.field(owner, name); return true; } catch (ReflectiveOperationException ignored) { return false; }
    }
    private static EditorFindUi panel(Object editor) {
        try { return EditorHistory.field(editor, "overlay") instanceof Panel panel ? panel.findUi() : null; }
        catch (ReflectiveOperationException ignored) { return null; }
    }
    public static boolean isOpen(Object editor) { return panel(editor) != null; }
    private static boolean canOpen(Object editor) {
        try {
            Object overlay = EditorHistory.field(editor, "overlay");
            return overlay == null || overlay.getClass().getSimpleName().equals("SelectorDropdownOverlay");
        } catch (ReflectiveOperationException ignored) { return false; }
    }
    public static void render(Object editor, Object context) { EditorFindUi panel = panel(editor); if (panel != null) panel.render(context); }
    public static void mouse(Object editor, double mouseX, double mouseY, int button, boolean shift) {
        EditorFindUi panel = panel(editor);
        if (panel != null) panel.mouse(mouseX, mouseY, button, shift);
    }
    public static boolean key(Object editor, int key, int scan, int modifiers, Object event) {
        EditorFindUi panel = panel(editor);
        if (panel != null) { panel.key(key, scan, modifiers, event); return true; }
        if ((modifiers & 2) != 0 && (modifiers & 4) == 0 && key == 70 && canOpen(editor)) {
            open(editor);
            return true;
        }
        return false;
    }
    public static boolean keyEvent(Object editor, Object event) {
        try { return key(editor, eventInt(event, "key"), eventInt(event, "scancode"), eventInt(event, "modifiers"), event); }
        catch (Exception error) { log(error); return panel(editor) != null; }
    }
    public static boolean character(Object editor, char character, int modifiers, Object event) {
        EditorFindUi panel = panel(editor);
        if (panel == null) return false;
        panel.character(character, modifiers, event); return true;
    }
    public static boolean characterEvent(Object editor, Object event) { return character(editor, '\0', 0, event); }
    private static int eventInt(Object event, String name) throws ReflectiveOperationException {
        return (int) event.getClass().getMethod(name).invoke(event);
    }
    static void log(Exception error) { SynapMcShared.error("[SynapMc] Editor Find: " + error); }
}
