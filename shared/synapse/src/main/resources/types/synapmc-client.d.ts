
declare namespace Client {
    function getOS(): "windows" | "linux" | "mac" | "unknown";
    function jsVersion(): "legacy" | "community" | "reload";
    function isFullscreen(): boolean;
    function toggleFullscreen(enabled: boolean): boolean;
    function runAtTickStart(callback: Packages.xyz.wagyourtail.jsmacros.core.MethodWrapper<any, any, any, any> | Packages.com.jsmacrosce.jsmacros.core.MethodWrapper<any, any, any, any>): void;
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.library.impl {
    interface FClient {
        getOS(): "windows" | "linux" | "mac" | "unknown";
        jsVersion(): "legacy" | "community" | "reload";
        isFullscreen(): boolean;
        toggleFullscreen(enabled: boolean): boolean;
        runAtTickStart(callback: Packages.xyz.wagyourtail.jsmacros.core.MethodWrapper<any, any, any, any>): void;
    }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.library.impl {
    interface FClient {
        getOS(): "windows" | "linux" | "mac" | "unknown";
        jsVersion(): "legacy" | "community" | "reload";
        isFullscreen(): boolean;
        toggleFullscreen(enabled: boolean): boolean;
        runAtTickStart(callback: Packages.com.jsmacrosce.jsmacros.core.MethodWrapper<any, any, any, any>): void;
    }
}
