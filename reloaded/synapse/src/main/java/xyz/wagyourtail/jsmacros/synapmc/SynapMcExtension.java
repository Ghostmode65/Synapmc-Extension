package xyz.wagyourtail.jsmacros.synapmc;

import xyz.wagyourtail.jsmacros.core.Core;
import xyz.wagyourtail.jsmacros.core.extensions.Extension;
import xyz.wagyourtail.jsmacros.core.extensions.LanguageExtension;
import xyz.wagyourtail.jsmacros.core.extensions.LibraryExtension;
import xyz.wagyourtail.jsmacros.core.library.BaseLibrary;
import xyz.wagyourtail.jsmacros.synapmc.library.FSynapMc;
import com.synapmc.ICoreAccess;
import com.synapmc.MinecraftAccess;
import com.synapmc.LanguageAccess;
import com.synapmc.SynapMcShared;
import com.synapmc.SynapMcSettingsUi;
import com.synapmc.LoreWindow;
import com.synapmc.TooltipDrawQueue;
import com.synapmc.TooltipEvents;
import com.synapmc.event.EventTooltip;
import com.synapmc.event.EventScoreboard;
import com.synapmc.ScoreboardUpdate;
import com.synapmc.TickStartEvents;
import com.synapmc.event.EventTickStart;

import java.io.File;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public final class SynapMcExtension implements Extension, LibraryExtension, ICoreAccess {
    private Core<?, ?> core;

    @Override public String getExtensionName() { return "synapmc"; }
    @Override public void init(Core<?, ?> core) {
        this.core = core;
        TooltipEvents.register(core.eventRegistry, EventTooltip.class);
        TooltipEvents.register(core.eventRegistry, "Scoreboard", EventScoreboard.class);
        TickStartEvents.register(core.eventRegistry, EventTickStart.class);
        SynapMcShared.init(this);
        try { core.config.addOptions("synapmc", SynapMcOptions.class); }
        catch (Exception error) { SynapMcShared.error("[SynapMc] Could not register settings: " + error); }
    }
    @Override public Map<String, String> getTranslations(String language) {
        return SynapMcSettingsUi.translations(language);
    }
    @Override public Set<Class<? extends BaseLibrary>> getLibraries() {
        return new LinkedHashSet<Class<? extends BaseLibrary>>(Arrays.<Class<? extends BaseLibrary>>asList(
                FSynapMc.class, FSynapMc.Tag.class));
    }
    @Override public void exec(String language, String script, File file, Consumer<Throwable> onError) {
        core.exec(language, script, file, null, null, onError);
    }
    @Override public File getMacroFolder() { return core.config.macroFolder; }
    @Override public File getExtensionFolder() { return new File(core.config.configFolder, "Extensions"); }
    @Override public File getMinecraftDir() { return MinecraftAccess.gameDirectory(); }
    @Override public File captureMinecraftScreenshot(String filename) throws Exception { return MinecraftAccess.screenshot(filename); }
    @Override public Map<String, Object> getClientInfo() { return MinecraftAccess.clientInfo(); }
    @Override public boolean isClientInfoPreAuth() { return SynapMcShared.config.clientInfoPreAuth; }
    @Override public Object getJsMacrosConfigManager() { return core.config; }
    @Override public String getScriptTriggerClassName() { return "xyz.wagyourtail.jsmacros.core.config.ScriptTrigger"; }
    @Override public Object getProfile() { return core.profile; }
    @Override public void triggerTooltipEvent(Object element, TooltipDrawQueue drawings) {
        core.profile.triggerEvent(new EventTooltip(core, (LoreWindow) element, drawings));
    }
    @Override public void triggerScoreboardEvent(ScoreboardUpdate update) {
        EventScoreboard event = new EventScoreboard(core, update);
        try { core.profile.triggerEvent(event); }
        finally { if (event.isCanceled()) update.cancel((Object) null); }
    }
    @Override public Object getServices() { return core.services; }
    @Override public void triggerTickStartEvent() { core.profile.triggerEvent(new EventTickStart(core)); }
    @Override public void logTickStartError(Throwable error) { core.profile.logError(error); }
    @Override public String getJsVersion() { return "reload"; }
    @Override public String getLanguageForFile(File file) {
        LanguageExtension extension = core.extensions.getExtensionForFile(file);
        return LanguageAccess.forFile(extension, file);
    }
    @Override public Map<String, String> getAvailableLanguages() { return LanguageAccess.available(core.extensions); }
    @Override public Object createScriptDropScreen() { return new ScriptDropScreen(); }
}
