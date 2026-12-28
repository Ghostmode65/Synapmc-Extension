package com.synapmc.mixin;

import java.util.List;
import java.util.Map;
import java.util.Set;
import com.synapmc.ScriptApiAccess;
import java.util.Locale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "@CORE_PACKAGE@.client.api.library.impl.FKeyBind", remap = false)
public abstract class KeyBindQueriesMixin {
    @Shadow public abstract Set<String> getPressedKeys();
    @Shadow public abstract Map<String, String> getKeyBindings();

    @Unique public boolean isKeyPressed(String key) {
        if (getPressedKeys().contains(key)) return true;
        Object window = ScriptApiAccess.call(ScriptApiAccess.client(), new String[]{"getWindow", "method_22683"});
        Object handle = ScriptApiAccess.call(window, new String[]{"handle", "getWindow", "getHandle", "method_4490"});
        if (!(handle instanceof Number)) return false;
        boolean mouse = key.startsWith("key.mouse.");
        if (!mouse && !key.startsWith("key.keyboard.")) return false;
        String name = key.substring(mouse ? 10 : 13).toUpperCase(Locale.ROOT).replace('.', '_');
        try {
            Class<?> glfw = Class.forName("org.lwjgl.glfw.GLFW");
            int code;
            if (mouse && name.matches("[1-8]")) code = Integer.parseInt(name) - 1;
            else code = glfw.getField((mouse ? "GLFW_MOUSE_BUTTON_" : "GLFW_KEY_") + name).getInt(null);
            return ((Number) glfw.getMethod(mouse ? "glfwGetMouseButton" : "glfwGetKey", long.class, int.class)
                    .invoke(null, ((Number) handle).longValue(), code)).intValue() == 1;
        } catch (ReflectiveOperationException | IllegalArgumentException ignored) { return false; }
    }
    @Unique public boolean isKeyPressed(List<String> keys) { return keys.stream().anyMatch(this::isKeyPressed); }
    @Unique public boolean isBindPressed(String bind) {
        String key = getKeyBindings().get(bind);
        return key != null && isKeyPressed(key);
    }
    @Unique public boolean isBindPressed(List<String> binds) { return binds.stream().anyMatch(this::isBindPressed); }
}
