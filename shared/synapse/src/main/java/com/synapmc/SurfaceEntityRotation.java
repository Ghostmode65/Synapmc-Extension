package com.synapmc;

/** Follows entity yaw without accumulating rotations or moving the chosen pivot. */
public final class SurfaceEntityRotation {
    private final SurfaceAlignment.Anchor anchor;
    private final double baseYaw, relativeYaw, pivotX, pivotY;

    private SurfaceEntityRotation(Object surface, SurfaceAlignment.Anchor anchor) {
        this.anchor = anchor;
        Object entity = ScriptApiAccess.field(surface, "boundEntity");
        if (entity == null) throw new IllegalStateException("rotateWithEntity(true) requires bindToEntity(entity) before build");
        baseYaw = anchor == null ? yaw(entity, 1) : anchor.entityYaw();
        relativeYaw = coordinate(ScriptApiAccess.field(surface, "rotations"), "y")
                + (anchor != null && anchor.rotated() ? anchor.entityYaw() : 0);
        boolean center = Boolean.TRUE.equals(ScriptApiAccess.field(surface, "rotateCenter"));
        Object sizes = ScriptApiAccess.field(surface, "sizes");
        pivotX = center ? coordinate(sizes, "x")/2 : 0;
        pivotY = center ? -coordinate(sizes, "y")/2 : 0;
    }

    public static void install(Object surface, boolean enabled, SurfaceAlignment.Anchor anchor) {
        ((SurfaceEntityRotationAccess)surface).synapmc$setEntityRotation(enabled ? new SurfaceEntityRotation(surface, anchor) : null);
    }

    /** Returns an adjusted offset and updates yaw, preserving the surface's pitch and roll. */
    public double[] offset(Object surface, Object entity, double[] offset, float delta) {
        double yaw = yaw(entity, delta);
        Object rotations = ScriptApiAccess.field(surface, "rotations");
        try { rotations.getClass().getField("y").setDouble(rotations, relativeYaw-yaw); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot update surface yaw", error); }
        double x = offset[0] + pivotX, y = offset[1] + pivotY, z = offset[2];
        if (anchor != null) { x -= anchor.x(); y -= anchor.y(); z -= anchor.z(); }
        double angle = Math.toRadians(baseYaw-yaw), sin = Math.sin(angle), cos = Math.cos(angle);
        double rotatedX = cos*x + sin*z, rotatedZ = -sin*x + cos*z;
        if (anchor != null) {
            double[] hitbox = SurfaceAlignment.offset(entity, anchor.side(), yaw);
            rotatedX += hitbox[0]; y += hitbox[1]; rotatedZ += hitbox[2];
        }
        boolean center = Boolean.TRUE.equals(ScriptApiAccess.field(surface, "rotateCenter"));
        Object sizes = ScriptApiAccess.field(surface, "sizes");
        return new double[]{rotatedX - (center ? coordinate(sizes, "x")/2 : 0),
                y + (center ? coordinate(sizes, "y")/2 : 0), rotatedZ};
    }

    private static double yaw(Object entity, float delta) {
        Object raw = ScriptApiAccess.call(entity, new String[]{"getRaw"});
        Object interpolated = ScriptApiAccess.call(raw, new String[]{"getYaw", "getYRot", "method_5705"}, delta);
        if (interpolated instanceof Number value) return value.doubleValue();
        double current = ((Number)ScriptApiAccess.call(entity, new String[]{"getYaw"})).doubleValue();
        Object previous = ScriptApiAccess.field(raw, "lastYaw", "yRotO", "field_5982");
        if (!(previous instanceof Number value)) return current;
        double difference = ((current-value.doubleValue())%360+540)%360-180;
        return value.doubleValue()+difference*delta;
    }

    private static double coordinate(Object position, String axis) {
        return position == null ? 0 : ((Number)ScriptApiAccess.field(position, axis)).doubleValue();
    }
}
