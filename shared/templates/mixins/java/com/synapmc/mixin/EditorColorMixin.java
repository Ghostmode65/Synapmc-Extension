package com.synapmc.mixin;

import com.synapmc.EditorColors;
import com.synapmc.EditorHistory;
import com.synapmc.EditorFind;
import com.synapmc.EditorSnippets;
import @CORE_PACKAGE@.client.gui.editor.highlighting.AbstractRenderCodeCompiler;
import @CORE_PACKAGE@.client.gui.editor.highlighting.AutoCompleteSuggestion;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "@CORE_PACKAGE@.client.gui.screens.EditorScreen", remap = false)
public abstract class EditorColorMixin implements EditorFind.Renderer {
    @Unique private final EditorColors synapmc$colors = new EditorColors();

    @Invoker("compileRenderedText")
    public abstract void synapmcRefreshFindText();

    @Inject(method = "@EDITOR_INIT@()V", at = @At("TAIL"), remap = false)
    private void synapmc$historyButton(CallbackInfo ci) { EditorHistory.attach(this); }

    @Inject(method = "@EDITOR_KEY_METHOD@", at = @At("HEAD"), cancellable = true, remap = false)
    private void synapmc$findKey(@EDITOR_KEY_PARAMETERS@, CallbackInfoReturnable<Boolean> ci) {
        if (@EDITOR_KEY_CALL@) ci.setReturnValue(true);
    }

    @Inject(method = "@EDITOR_CHAR_METHOD@", at = @At("HEAD"), cancellable = true, remap = false)
    private void synapmc$findCharacter(@EDITOR_CHAR_PARAMETERS@, CallbackInfoReturnable<Boolean> ci) {
        if (@EDITOR_CHAR_CALL@) ci.setReturnValue(true);
    }

    @Inject(method = "@EDITOR_MOUSE_METHOD@", at = @At("HEAD"), remap = false)
    private void synapmc$findMouse(@EDITOR_MOUSE_PARAMETERS@, CallbackInfoReturnable<Boolean> ci) {
        @EDITOR_MOUSE_CALL@;
    }

    @Inject(method = "@ELEMENT_RENDER_METHOD@(L@EDITOR_CONTEXT_INTERNAL@;IIF)V", at = @At(value = "INVOKE",
            target = "L@GUI_INTERNAL@/overlays/OverlayContainer;render(L@EDITOR_CONTEXT_INTERNAL@;IIF)V"), require = 0, remap = false)
    private void synapmc$findPanel(@EDITOR_CONTEXT@ context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        EditorFind.render(this, context);
    }

    // Legacy and Reloaded editors can delegate overlay rendering to BaseScreen.
    @Inject(method = "@ELEMENT_RENDER_METHOD@(L@EDITOR_CONTEXT_INTERNAL@;IIF)V", at = @At(value = "INVOKE",
            target = "L@GUI_INTERNAL@/BaseScreen;@ELEMENT_RENDER_METHOD@(L@EDITOR_CONTEXT_INTERNAL@;IIF)V"), require = 0, remap = false)
    private void synapmc$findPanelBeforeParent(@EDITOR_CONTEXT@ context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        EditorFind.render(this, context);
    }

    @Inject(method = "save", at = @At("HEAD"), remap = false)
    private void synapmc$historyBeforeSave(CallbackInfo ci) { EditorHistory.capture(this); }

    @Inject(method = "save", at = @At("RETURN"), remap = false)
    private void synapmc$historyAfterSave(CallbackInfo ci) { EditorHistory.capture(this); }


    @Inject(method = "@ELEMENT_RENDER_METHOD@(L@EDITOR_CONTEXT_INTERNAL@;IIF)V", at = @At(value = "INVOKE",
            target = "L@CORE_INTERNAL@/client/gui/editor/highlighting/AbstractRenderCodeCompiler;getRenderedText()[L@TEXT_INTERNAL@;"), require = @EDITOR_REQUIRE@, remap = false)
    private void synapmc$highlightColors(@EDITOR_CONTEXT@ context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        synapmc$colors.render(this, context);
    }

    @Redirect(method = "openRClickMenu", at = @At(value = "INVOKE",
            target = "L@CORE_INTERNAL@/client/gui/editor/highlighting/AbstractRenderCodeCompiler;getRightClickOptions(I)Ljava/util/Map;"), remap = false)
    private Map<String, Runnable> synapmc$colorOption(AbstractRenderCodeCompiler compiler, int index) {
        return EditorSnippets.options(this, index, EditorColors.options(this, index, compiler.getRightClickOptions(index)));
    }

    @Redirect(method = "compileRenderedText", at = @At(value = "INVOKE",
            target = "L@CORE_INTERNAL@/client/gui/editor/highlighting/AbstractRenderCodeCompiler;getSuggestions()Ljava/util/List;"), remap = false)
    private List<AutoCompleteSuggestion> synapmc$snippetSuggestions(AbstractRenderCodeCompiler compiler) {
        if (EditorFind.isOpen(this)) return List.of();
        var markers = EditorSnippets.completions(this);
        if (markers.isEmpty()) return compiler.getSuggestions();
        List<AutoCompleteSuggestion> suggestions = new ArrayList<>();
        for (var marker : markers) suggestions.add(new AutoCompleteSuggestion(marker.start(), marker.text()));
        return suggestions;
    }
}
