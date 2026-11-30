package com.synapmc;

import java.util.ArrayList;
import java.util.List;

public final class TradeMethods {
    private TradeMethods() {}

    public static Object findTrade(Object inventory, String nameOrId, boolean select) {
        if (nameOrId == null || nameOrId.isBlank()) return null;
        Object offers = ScriptApiAccess.call(inventory, new String[]{"getTrades"});
        if (!(offers instanceof Iterable)) return null;
        String id = nameOrId.indexOf(':') < 0 ? "minecraft:" + nameOrId : nameOrId;
        for (Object offer : (Iterable<?>) offers) {
            Object output = ScriptApiAccess.call(offer, new String[]{"getOutput"});
            Object outputId = ScriptApiAccess.call(output, new String[]{"getItemId", "getItemID"});
            Object name = ScriptApiAccess.call(output, new String[]{"getName"});
            Object text = ScriptApiAccess.call(name, new String[]{"getString"});
            if (id.equals(outputId) || text instanceof String && nameOrId.equalsIgnoreCase((String) text)) {
                if (select) ScriptApiAccess.call(inventory, new String[]{"selectTrade"}, index(offer, offers));
                return offer;
            }
        }
        return null;
    }

    private static int index(Object offer, Object offers) {
        Object value = ScriptApiAccess.call(offer, new String[]{"getIndex"});
        if (!(value instanceof Number)) value = ScriptApiAccess.field(offer, "index");
        if (value instanceof Number) return ((Number) value).intValue();
        return ((List<?>) offers).indexOf(offer);
    }

    public static boolean canTrade(Object helper) {
        if (!Boolean.TRUE.equals(ScriptApiAccess.call(helper, new String[]{"isAvailable"}))) return false;
        Object player = ScriptApiAccess.field(ScriptApiAccess.client(), "player", "field_1724");
        Object inventory = ScriptApiAccess.call(player, new String[]{"getInventory", "method_31548"});
        if (inventory == null) return false;
        int size = count(ScriptApiAccess.call(inventory, new String[]{"getContainerSize", "size", "method_5439"}));
        List<Object> stacks = new ArrayList<>();
        // Native merchant autofill takes from the 36 main/hotbar slots, not equipped items.
        for (int slot = 0; slot < Math.min(36, size); slot++)
            stacks.add(ScriptApiAccess.call(inventory, new String[]{"getItem", "getStack", "method_5438"}, slot));
        Object villager = ScriptApiAccess.field(helper, "inv");
        Object screen = ScriptApiAccess.call(villager, new String[]{"getRawContainer"});
        if (screen != null && screen == ScriptApiAccess.screen()) {
            Object handler = ScriptApiAccess.call(screen, new String[]{"getMenu", "getScreenHandler", "method_17577"});
            for (int slot = 0; slot < 2; slot++) {
                Object input = ScriptApiAccess.call(handler, new String[]{"getSlot", "method_7611"}, slot);
                stacks.add(ScriptApiAccess.call(input, new String[]{"getItem", "getStack", "method_7677"}));
            }
        }
        return hasResources(ScriptApiAccess.call(helper, new String[]{"getRaw"}), stacks);
    }

    /** Use Minecraft's own predicates and adjusted cost, while allocating each item only once. */
    public static boolean hasResources(Object offer, Iterable<?> stacks) {
        Object disabled = ScriptApiAccess.call(offer, new String[]{"isOutOfStock", "isDisabled", "method_8255"});
        if (Boolean.TRUE.equals(disabled)) return false;
        Object first = ScriptApiAccess.call(offer, new String[]{"getCostA", "getDisplayedFirstBuyItem", "method_19272"});
        Object second = ScriptApiAccess.call(offer, new String[]{"getCostB", "getDisplayedSecondBuyItem", "method_8247"});
        if (first == null || second == null) return false;
        int firstCost = stackCount(first), secondCost = stackCount(second);
        if (firstCost <= 0) return false;
        long firstOnly = 0, secondOnly = 0, shared = 0;
        for (Object stack : stacks) {
            int amount = stackCount(stack);
            if (amount <= 0) continue;
            boolean acceptsFirst = matches(offer, withCount(stack, firstCost), second);
            boolean acceptsSecond = secondCost > 0 && matches(offer, first, withCount(stack, secondCost));
            if (acceptsFirst && acceptsSecond) shared += amount;
            else if (acceptsFirst) firstOnly += amount;
            else if (acceptsSecond) secondOnly += amount;
        }
        return Math.max(0, firstCost - firstOnly) + Math.max(0, secondCost - secondOnly) <= shared;
    }

    private static boolean matches(Object offer, Object first, Object second) {
        return Boolean.TRUE.equals(ScriptApiAccess.call(offer, new String[]{"satisfiedBy", "matchesBuyItems", "method_16952"}, first, second));
    }

    private static Object withCount(Object stack, int amount) {
        Object copy = ScriptApiAccess.call(stack, new String[]{"copy", "method_7972"});
        if (copy == null || copy == stack) throw new IllegalStateException("ItemStack copy is unavailable");
        ScriptApiAccess.call(copy, new String[]{"setCount", "method_7939"}, amount);
        return copy;
    }

    private static int stackCount(Object stack) {
        if (stack == null || Boolean.TRUE.equals(ScriptApiAccess.call(stack, new String[]{"isEmpty", "method_7960"}))) return 0;
        return count(ScriptApiAccess.call(stack, new String[]{"getCount", "method_7947"}));
    }

    private static int count(Object value) {
        if (!(value instanceof Number)) throw new IllegalStateException("Inventory count is unavailable");
        return ((Number) value).intValue();
    }
}
