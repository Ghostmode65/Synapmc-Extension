package com.synapmc.mixin;

import com.synapmc.TextClickEvents;
import com.synapmc.MinecraftAccess;
import java.util.Map;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.TextHelper", remap = false)
public abstract class TextHelperMixin {
    @Shadow public abstract String getJson();
    @Shadow public abstract String getString();

    @Unique public boolean contains(String value) { return getString().contains(value); }
    @Unique public boolean contains(List<String> values) { return values.stream().anyMatch(this::contains); }
    @Unique public int indexOf(String value) { return getString().indexOf(value); }
    @Unique public int indexOf(String value, int fromIndex) { return getString().indexOf(value, fromIndex); }
    @Unique public boolean startsWith(String value) { return getString().startsWith(value); }
    @Unique public boolean startsWith(List<String> values) { return values.stream().anyMatch(this::startsWith); }
    @Unique public boolean endsWith(String value) { return getString().endsWith(value); }
    @Unique public boolean endsWith(List<String> values) { return values.stream().anyMatch(this::endsWith); }
    @Unique public boolean matches(String value) { return getString().equals(value); }
    @Unique public boolean matches(List<String> values) { return values.stream().anyMatch(this::matches); }
    @Unique public void copyToClipboard() { MinecraftAccess.copyToClipboard(getString()); }

    @Unique public List<Map<String, Object>> getClickEvent() {
        return TextClickEvents.fromJson(getJson());
    }
}
