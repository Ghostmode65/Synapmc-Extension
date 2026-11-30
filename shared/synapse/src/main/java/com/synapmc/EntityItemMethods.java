package com.synapmc;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Set;

/** Item and entity conveniences shared by all JsMacros editions. */
public final class EntityItemMethods {
    private EntityItemMethods() {}

    public static boolean isDamaged(Object helper, double percentage) {
        if (!Double.isFinite(percentage) || percentage < 0 || percentage > 100)
            throw new IllegalArgumentException("Percentage must be between 0 and 100");
        if (!Boolean.TRUE.equals(ScriptApiAccess.call(helper, new String[]{"isDamageable"}))) return false;
        Number maximum = number(ScriptApiAccess.call(helper, new String[]{"getMaxDurability", "getMaxDamage"}));
        if (maximum.doubleValue() <= 0) return false;
        Object remaining = ScriptApiAccess.call(helper, new String[]{"getDurability"});
        double durability = remaining instanceof Number ? ((Number) remaining).doubleValue()
            : maximum.doubleValue() - number(ScriptApiAccess.call(helper, new String[]{"getDamage"})).doubleValue();
        return Math.floor(durability / maximum.doubleValue() * 100) < percentage;
    }

    public static boolean isMob(Object helper) {
        return hasType(raw(helper), Set.of("net.minecraft.world.entity.Mob", "net.minecraft.entity.mob.MobEntity", "net.minecraft.class_1308"));
    }

    public static boolean isPassive(Object helper) {
        if (hasType(raw(helper), Set.of("net.minecraft.world.entity.monster.Enemy", "net.minecraft.entity.mob.Monster", "net.minecraft.class_1569"))) return false;
        return hasType(raw(helper), Set.of(
            "net.minecraft.world.entity.AgeableMob", "net.minecraft.entity.passive.PassiveEntity", "net.minecraft.class_1296",
            "net.minecraft.world.entity.ambient.AmbientCreature", "net.minecraft.entity.mob.AmbientEntity", "net.minecraft.class_1421",
            "net.minecraft.world.entity.animal.WaterAnimal", "net.minecraft.world.entity.animal.fish.WaterAnimal",
            "net.minecraft.entity.mob.WaterCreatureEntity", "net.minecraft.class_1480",
            "net.minecraft.world.entity.animal.AbstractGolem", "net.minecraft.world.entity.animal.golem.AbstractGolem",
            "net.minecraft.entity.passive.GolemEntity", "net.minecraft.class_1427",
            "net.minecraft.world.entity.animal.allay.Allay", "net.minecraft.world.entity.animal.Allay",
            "net.minecraft.entity.passive.AllayEntity", "net.minecraft.class_7298"));
    }

    private static boolean hasType(Object entity, Set<String> names) {
        if (entity == null) return false;
        for (Class<?> type = entity.getClass(); type != null; type = type.getSuperclass())
            if (matchesType(type, names)) return true;
        return false;
    }

    private static boolean matchesType(Class<?> type, Set<String> names) {
        if (names.contains(type.getName())) return true;
        for (Class<?> implemented : type.getInterfaces()) if (matchesType(implemented, names)) return true;
        return false;
    }

    public static Object closestEntity(Object helper, String entityType, double distance) {
        if (!Double.isFinite(distance) || distance < 0) throw new IllegalArgumentException("Distance must be finite and nonnegative");
        if (entityType == null || !entityType.matches("[a-z0-9_.-]+:[a-z0-9/._-]+"))
            throw new IllegalArgumentException("Entity type must be a namespaced ID such as minecraft:cow");
        String id = entityType;
        Object entity = raw(helper);
        Object world = ScriptApiAccess.call(entity, new String[]{"level", "getWorld", "method_37908", "method_5770"});
        if (world == null) world = ScriptApiAccess.field(entity, "level", "world", "field_6002");
        Object loaded = ScriptApiAccess.call(world, new String[]{"entitiesForRendering", "getEntities", "method_18112"});
        if (!(loaded instanceof Iterable)) return null;
        double x = coordinate(entity, "getX", "method_23317");
        double y = coordinate(entity, "getY", "method_23318");
        double z = coordinate(entity, "getZ", "method_23321");
        double nearestDistance = distance;
        Object nearest = null;
        for (Object candidate : (Iterable<?>) loaded) {
            if (candidate == entity || Boolean.FALSE.equals(ScriptApiAccess.call(candidate, new String[]{"isAlive", "method_5805"}))) continue;
            double dx = coordinate(candidate, "getX", "method_23317") - x;
            double dy = coordinate(candidate, "getY", "method_23318") - y;
            double dz = coordinate(candidate, "getZ", "method_23321") - z;
            double candidateDistance = Math.hypot(Math.hypot(dx, dy), dz);
            if (candidateDistance > nearestDistance || nearest != null && candidateDistance == nearestDistance) continue;
            Object wrapped = wrapEntity(helper.getClass(), candidate);
            if (!id.equals(ScriptApiAccess.call(wrapped, new String[]{"getType"}))) continue;
            nearest = wrapped;
            nearestDistance = candidateDistance;
        }
        return nearest;
    }

    private static Object wrapEntity(Class<?> helper, Object entity) {
        for (Class<?> type = helper; type != null; type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                if (method.getName().equals("create") && Modifier.isStatic(method.getModifiers())
                        && method.getParameterCount() == 1 && method.getParameterTypes()[0].isInstance(entity)) {
                    try { method.setAccessible(true); return method.invoke(null, entity); }
                    catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot wrap closest entity", e); }
                }
            }
        }
        throw new IllegalStateException("EntityHelper factory is unavailable");
    }

    private static double coordinate(Object entity, String... names) { return number(ScriptApiAccess.call(entity, names)).doubleValue(); }
    private static Object raw(Object helper) { return ScriptApiAccess.call(helper, new String[]{"getRaw"}); }
    private static Number number(Object value) {
        if (!(value instanceof Number)) throw new IllegalStateException("Item or entity value is unavailable");
        return (Number) value;
    }
}
