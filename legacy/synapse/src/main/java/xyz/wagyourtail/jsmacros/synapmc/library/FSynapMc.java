package xyz.wagyourtail.jsmacros.synapmc.library;

import xyz.wagyourtail.jsmacros.core.library.Library;
import xyz.wagyourtail.jsmacros.core.library.PerExecLibrary;
import xyz.wagyourtail.jsmacros.core.language.BaseScriptContext;
import xyz.wagyourtail.jsmacros.core.Core;
import com.synapmc.library.FDownload;
import com.synapmc.library.FEditor;
import com.synapmc.library.FPort;
import com.synapmc.library.FSynapse;

import java.io.File;
import java.util.Map;

@Library("synapmc")
public final class FSynapMc extends PerExecLibrary {
    private final FSynapse service;
    public final String version = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("synapmc").map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("unknown");

    public FSynapMc(BaseScriptContext<?> ctx) {
        super(ctx);
        service = new FSynapse(Core.getInstance(), ctx);
    }


    public String roaming() { return service.roaming(); }
    public FPort port() { return new FPort(); }
    public FPort port(String nameOrAddress) { return new FPort(nameOrAddress); }
    public FDownload download(String url) { return download(url, true); }
    public FDownload download(String url, boolean overwrite) { return new FDownload(url, overwrite); }
    public Map<String, Object> getConfig() { return service.getConfig(); }
    public boolean saveConfig(String name, Object value) { return service.saveConfig(name, value); }
    public Map<String, Object> getJsConfig() { return service.getJsConfig(); }
    public boolean saveJsConfig(String name, Object value) { return service.saveJsConfig(name, value); }
    public int closeAllContexts(boolean keepThisScriptAlive) {
        return service.closeAllContexts(keepThisScriptAlive);
    }

    @Library("JavaUtils")
    public static final class JavaUtils extends xyz.wagyourtail.jsmacros.core.library.BaseLibrary {
        public String generateUUID() { return java.util.UUID.randomUUID().toString(); }
    }




}
