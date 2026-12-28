package com.synapmc.mixin;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Enumeration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Keep Legacy's native GraalJS SDK and service providers separate from GraalPy. */
@Mixin(targets = "xyz.wagyourtail.jsmacros.core.extensions.ExtensionClassLoader", remap = false)
public abstract class LegacyGraalLoaderMixin extends URLClassLoader {
    @Unique private volatile boolean synapmc$nativeGraal;

    protected LegacyGraalLoaderMixin(URL[] urls) { super(urls); }

    @Unique private boolean synapmc$hasNativeGraal() {
        if (synapmc$nativeGraal) return true;
        for (URL url : getURLs()) {
            if (url.getPath().contains("/graal-sdk-")) {
                synapmc$nativeGraal = true;
                return true;
            }
        }
        return false;
    }

    @Unique private static boolean synapmc$graalPackage(String name) {
        return name.startsWith("org.graalvm.") || name.startsWith("com.oracle.truffle.")
                || name.startsWith("com.oracle.js.") || name.startsWith("com.ibm.icu.");
    }

    @Unique private static boolean synapmc$graalResource(String name) {
        if (name.startsWith("META-INF/services/")) name = name.substring("META-INF/services/".length());
        return synapmc$graalPackage(name.replace('/', '.')) || name.startsWith("META-INF/truffle/");
    }

    @Override protected synchronized Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (!synapmc$graalPackage(name) || !synapmc$hasNativeGraal()) return super.loadClass(name, resolve);
        Class<?> type = findLoadedClass(name);
        // Falling back to the parent's newer SDK would recreate the mixed runtime.
        if (type == null) type = findClass(name);
        if (resolve) resolveClass(type);
        return type;
    }

    @Override public URL getResource(String name) {
        return synapmc$graalResource(name) && synapmc$hasNativeGraal() ? findResource(name) : super.getResource(name);
    }

    @Override public Enumeration<URL> getResources(String name) throws IOException {
        return synapmc$graalResource(name) && synapmc$hasNativeGraal() ? findResources(name) : super.getResources(name);
    }
}
