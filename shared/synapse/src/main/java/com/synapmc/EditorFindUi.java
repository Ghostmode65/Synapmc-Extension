package com.synapmc;

import java.util.ArrayList;
import java.util.List;

/** Controls in the native overlay; typing is always consumed before editor input. */
public final class EditorFindUi {
    public static final int HEIGHT = 73;
    private record Widget(Object value, int x, int y, int width, int height) { }
    private final Object overlay, editor;
    private final Runnable close;
    private final EditorFind find;
    private final List<Widget> widgets = new ArrayList<>();
    private Object query, replacement, caseButton, wordButton;
    private boolean matchCase, wholeWord, clickShift;
    private int x, y, width;
    private String status = "0/0";

    public EditorFindUi(Object overlay, Object editor, Runnable close) {
        this.overlay = overlay; this.editor = editor; this.close = close; find = new EditorFind(editor);
    }
    public void init() {
        try {
            x = number(overlay, "x"); y = number(overlay, "y"); width = number(overlay, "width");
            query = add(MacroScreenBridge.addTextInput(overlay, x + 32, y + 4, width - 64, 18,
                    value -> search(value)), 32, 4, width - 64, 18);
            MacroScreenBridge.setTooltip(query, "Literal text; Enter: next, Shift+Enter: previous");
            replacement = add(MacroScreenBridge.addTextInput(overlay, x + 32, y + 27, width - 64, 18,
                    value -> { }), 32, 27, width - 64, 18);
            MacroScreenBridge.setTooltip(replacement, "Replacement text; leave empty to delete matches");
            button(width - 28, 4, 20, "X", close);
            Object previous = button(8, 4, 20, "⮝", () -> navigate(true, clickShift));
            MacroScreenBridge.setTooltip(previous, "Previous match; Shift-click: previous match outside visible lines");
            Object next = button(8, 27, 20, "⮟", () -> navigate(false, clickShift));
            MacroScreenBridge.setTooltip(next, "Next match; Shift-click: next match outside visible lines");
            Object replace = button(width - 28, 27, 20, "⮰", () -> replace(false));
            MacroScreenBridge.setTooltip(replace, "Replace selected match and advance");
            Object all = button(width - 104, 50, 96, "Replace All", () -> replace(true));
            MacroScreenBridge.setTooltip(all, "Replace every match; Undo restores them together");
            caseButton = button(8, 50, 60, "Case", () -> {
                matchCase = !matchCase; find.matchCase(matchCase);
                toggleColor(caseButton, matchCase); search(MacroScreenBridge.inputValue(query));
            });
            MacroScreenBridge.setTooltip(caseButton, "Match case (green: on, red: off)");
            toggleColor(caseButton, false);
            wordButton = button(68, 50, 60, "Word", () -> {
                wholeWord = !wholeWord; find.wholeWord(wholeWord);
                toggleColor(wordButton, wholeWord); search(MacroScreenBridge.inputValue(query));
            });
            MacroScreenBridge.setTooltip(wordButton, "Match whole words (green: on, red: off)");
            toggleColor(wordButton, false);
            String selected = find.selection();
            // Native inputs are single-line. Pasted searches remain literal.
            if (!selected.contains("\n") && !selected.contains("\r")) {
                MacroScreenBridge.inputText(query, selected); search(selected);
            }
            focus(query);
        } catch (Exception error) { fail(error); }
    }
    private Object add(Object widget, int left, int top, int w, int h) {
        widgets.add(new Widget(widget, left, top, w, h)); return widget;
    }
    private Object button(int left, int top, int w, String label, Runnable action) throws Exception {
        return add(MacroScreenBridge.addButton(overlay, x + left, y + top, w, 18, label, action), left, top, w, 18);
    }
    private static void toggleColor(Object button, boolean enabled) {
        MacroScreenBridge.textColor(button, enabled ? 0xFF55FF55 : 0xFFFF5555);
    }
    private void focus(Object input) {
        if (query != null) MacroScreenBridge.blurInput(query);
        if (replacement != null) MacroScreenBridge.blurInput(replacement);
        MacroScreenBridge.focusInput(overlay, input);
    }
    private Object focused() {
        if (query != null && MacroScreenBridge.inputFocused(query)) return query;
        if (replacement != null && MacroScreenBridge.inputFocused(replacement)) return replacement;
        return null;
    }
    private void search(String value) {
        try { find.query(value); find.navigate(false, true); updateStatus(); }
        catch (Exception error) { fail(error); }
    }
    private void navigate(boolean backwards) {
        navigate(backwards, false);
    }
    private void navigate(boolean backwards, boolean outsideViewport) {
        try {
            if (outsideViewport) find.navigateOutsideViewport(backwards);
            else find.navigate(backwards, false);
            updateStatus();
        }
        catch (Exception error) { fail(error); }
    }
    public void mouse(double mouseX, double mouseY, int button, boolean shift) {
        clickShift = shift;
        boolean inside = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + HEIGHT;
        int editorWidth = MacroScreenBridge.dimension(editor, "width", "field_22789");
        int editorHeight = MacroScreenBridge.dimension(editor, "height", "field_22790");
        if (!inside && (button == 0 || button == 1) && mouseX >= 0 && mouseX < editorWidth - 10
                && mouseY >= 13 && mouseY < editorHeight - 12) close.run();
    }
    private void replace(boolean all) {
        try {
            String value = MacroScreenBridge.inputValue(replacement);
            if (all) { find.replaceAll(value); find.navigate(false, true); }
            else find.replace(value);
            updateStatus();
        } catch (Exception error) { fail(error); }
    }
    private void updateStatus() throws ReflectiveOperationException {
        List<EditorFind.Match> matches = find.matches();
        status = (find.selected(matches) + 1) + "/" + matches.size();
    }
    public void key(int key, int scan, int modifiers, Object event) {
        if (key == 256) { close.run(); return; }
        if (key == 257 || key == 335 || key == 292) { navigate((modifiers & 1) != 0); return; }
        if (key == 258) { focus(focused() == query ? replacement : query); return; }
        if ((modifiers & 2) != 0 && key == 70) { focus(query); return; }
        forward("keyPressed", "method_25404", event, new Class<?>[] {int.class, int.class, int.class}, key, scan, modifiers);
    }
    public void character(char character, int modifiers, Object event) {
        forward("charTyped", "method_25400", event, new Class<?>[] {char.class, int.class}, character, modifiers);
    }
    private void forward(String named, String mapped, Object event, Class<?>[] parameters, Object... args) {
        Object input = focused();
        if (input == null) return;
        try {
            if (event != null) input.getClass().getMethod(named, event.getClass()).invoke(input, event);
            else input.getClass().getMethod(mapped, parameters).invoke(input, args);
        } catch (Exception error) { fail(error); }
    }
    public void render(Object context) {
        try {
            // Move away from a match near the bottom, keeping its selection visible.
            Object cursor = EditorHistory.field(editor, "cursor");
            int line = number(cursor, "startLine");
            int height = MacroScreenBridge.dimension(editor, "height", "field_22790");
            int bottom = Math.max(14, height - HEIGHT - 16);
            int matchY = 13 + line * number(editor, "lineSpread") - number(editor, "scroll");
            int nextY = matchY >= bottom - 12 ? 14 : bottom;
            if (nextY != y) {
                y = nextY; overlay.getClass().getField("y").setInt(overlay, y);
                for (Widget widget : widgets) MacroScreenBridge.position(widget.value(), x + widget.x(), y + widget.y(), widget.width(), widget.height());
            }
            GuiPaint.fill(context, editor, x, y, x + width, y + HEIGHT, 0xFF161616);
            if (MacroScreenBridge.inputValue(query).isEmpty())
                MacroScreenBridge.drawText(context, editor, "Find", x + 36, y + 9, 0xFF888888);
            if (MacroScreenBridge.inputValue(replacement).isEmpty())
                MacroScreenBridge.drawText(context, editor, "Replace", x + 36, y + 32, 0xFF888888);
            String label = status;
            int counterWidth = width - 248;
            while (!label.isEmpty() && MacroScreenBridge.textWidth(editor, label) > counterWidth) label = label.substring(0, label.length() - 1);
            MacroScreenBridge.drawText(context, editor, label,
                    x + 136 + (counterWidth - MacroScreenBridge.textWidth(editor, label)) / 2, y + 55, 0xFFCCCCCC);
        } catch (Exception error) { fail(error); }
    }
    private static int number(Object owner, String name) throws ReflectiveOperationException {
        return ((Number) EditorHistory.field(owner, name)).intValue();
    }
    private void fail(Exception error) { status = "Search failed. See log."; EditorFind.log(error); }
}
