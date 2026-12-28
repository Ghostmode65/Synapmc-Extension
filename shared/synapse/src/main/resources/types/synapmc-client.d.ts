
declare namespace Client {
    function getOS(): "windows" | "linux" | "mac" | "unknown";
    function runAtTickStart(callback: Packages.xyz.wagyourtail.jsmacros.core.MethodWrapper<any, any, any, any> | Packages.com.jsmacrosce.jsmacros.core.MethodWrapper<any, any, any, any>): void;
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.library.impl {
    interface FClient {
        getOS(): "windows" | "linux" | "mac" | "unknown";
        runAtTickStart(callback: Packages.xyz.wagyourtail.jsmacros.core.MethodWrapper<any, any, any, any>): void;
    }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.library.impl {
    interface FClient {
        getOS(): "windows" | "linux" | "mac" | "unknown";
        runAtTickStart(callback: Packages.com.jsmacrosce.jsmacros.core.MethodWrapper<any, any, any, any>): void;
    }
}

declare namespace JsMacros {
    const edition: "legacy" | "community" | "reload";
    const version: string;
    function openEditor(file: string | JavaObject, line?: number): void;
}
declare namespace synapmc { const version: string; }
