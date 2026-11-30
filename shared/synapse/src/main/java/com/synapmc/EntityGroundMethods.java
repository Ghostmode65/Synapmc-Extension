package com.synapmc;

import java.lang.reflect.Constructor;
import java.util.List;

/** Uses Minecraft's collision raycast from an entity's feet down to the world floor. */
public final class EntityGroundMethods {
    private EntityGroundMethods() {}

    public static Object find(Object helper, Double maximumDistance, String core) {
        if (maximumDistance != null && (!Double.isFinite(maximumDistance) || maximumDistance < 0))
            throw new IllegalArgumentException("Maximum distance must be finite and nonnegative, or null for no limit");
        Object entity = ScriptApiAccess.call(helper, new String[]{"getRaw"});
        Object world = ScriptApiAccess.call(entity, new String[]{"level", "getWorld", "method_37908", "method_5770"});
        if (world == null) world = ScriptApiAccess.field(entity, "level", "world", "field_6002");
        if (world == null) return null;
        double x = number(ScriptApiAccess.call(entity, new String[]{"getX", "method_23317"}));
        double y = number(ScriptApiAccess.call(entity, new String[]{"getY", "method_23318"}));
        double z = number(ScriptApiAccess.call(entity, new String[]{"getZ", "method_23321"}));
        double bottom = number(ScriptApiAccess.call(world, new String[]{"getMinY", "getMinBuildHeight", "getBottomY", "method_31607"}));
        double height = number(ScriptApiAccess.call(world, new String[]{"getHeight", "method_31605"}));
        if (y < bottom) return null;
        double endY = maximumDistance == null ? bottom : Math.max(bottom, y - maximumDistance);
        double startY = Math.min(y, bottom + height);
        if (endY > startY) return null;
        try {
            Class<?> vector = findClass("net.minecraft.world.phys.Vec3", "net.minecraft.util.math.Vec3d", "net.minecraft.class_243");
            Constructor<?> vectorConstructor = vector.getConstructor(double.class, double.class, double.class);
            // Include a surface exactly at the feet or the distance boundary.
            Object from = vectorConstructor.newInstance(x, startY + 1e-7, z);
            Object to = vectorConstructor.newInstance(x, endY - 1e-7, z);
            Class<?> context = findClass("net.minecraft.world.level.ClipContext", "net.minecraft.world.RaycastContext", "net.minecraft.class_3959");
            Object ray = null;
            for (Constructor<?> constructor : context.getConstructors()) {
                Class<?>[] params = constructor.getParameterTypes();
                if (params.length != 5 || !params[4].isInstance(entity)) continue;
                Object block = enumValue(params[2], "COLLIDER", "field_17558");
                Object fluid = enumValue(params[3], "NONE", "field_1348");
                ray = constructor.newInstance(from, to, block, fluid, entity);
                break;
            }
            if (ray == null) throw new IllegalStateException("Minecraft collision raycast constructor is unavailable");
            Object hit = ScriptApiAccess.call(world, new String[]{"clip", "raycast", "method_17742"}, ray);
            Object type = ScriptApiAccess.call(hit, new String[]{"getType", "method_17783"});
            if (!(type instanceof Enum)) throw new IllegalStateException("Minecraft raycast result is unavailable");
            if (List.of("MISS", "field_1333").contains(((Enum<?>) type).name())) return null;
            Object position = ScriptApiAccess.call(hit, new String[]{"getBlockPos", "method_17777"});
            Object state = ScriptApiAccess.call(world, new String[]{"getBlockState", "method_8320"}, position);
            Object blockEntity = ScriptApiAccess.call(world, new String[]{"getBlockEntity", "method_8321"}, position);
            Class<?> blockHelper = findClass(core + ".client.api.helpers.BlockDataHelper", core + ".client.api.helpers.world.BlockDataHelper", core + ".client.api.helper.world.BlockDataHelper");
            for (Constructor<?> constructor : blockHelper.getConstructors())
                if (constructor.getParameterCount() == 3) return constructor.newInstance(state, blockEntity, position);
            throw new IllegalStateException("BlockDataHelper constructor is unavailable");
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot find ground beneath entity", e); }
    }

    private static Object enumValue(Class<?> type, String... names) throws ReflectiveOperationException {
        for (String name : names) try { return type.getField(name).get(null); } catch (NoSuchFieldException ignored) {}
        throw new IllegalStateException("Missing collision raycast enum in " + type.getName());
    }
    private static Class<?> findClass(String... names) throws ClassNotFoundException {
        for (String name : names) try { return Class.forName(name); } catch (ClassNotFoundException ignored) {}
        throw new ClassNotFoundException(String.join(" or ", names));
    }
    private static double number(Object value) {
        if (!(value instanceof Number)) throw new IllegalStateException("Entity position or world height is unavailable");
        return ((Number) value).doubleValue();
    }
}
