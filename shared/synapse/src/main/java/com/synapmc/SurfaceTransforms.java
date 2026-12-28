package com.synapmc;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Surface coordinates grow right/down, and their readable face points along local +Z. */
public final class SurfaceTransforms {
    private SurfaceTransforms() {}

    public static Object configureFacing(Object receiver, boolean enabled, double clampPitch) {
        if (!Double.isFinite(clampPitch) || clampPitch < 0 || clampPitch > 90)
            throw new IllegalArgumentException("clampPitch must be between 0 and 90 degrees");
        Object result = ScriptApiAccess.call(receiver, new String[]{"rotateToPlayer", "setRotateToPlayer"}, enabled);
        if (result == null) throw new IllegalStateException("Surface camera-facing setter is unavailable");
        ((SurfacePitchClamp) receiver).synapmc$setPitchClamp(clampPitch);
        return receiver;
    }

    /** Also used at native pitch reads in cores whose transform is already repaired upstream. */
    public static double clampPitch(double pitch, Object surface) {
        if (!(surface instanceof SurfacePitchClamp clamp)
                || !Boolean.TRUE.equals(ScriptApiAccess.field(surface, "rotateToPlayer"))) return pitch;
        double limit = clamp.synapmc$getPitchClamp();
        return Math.max(-limit, Math.min(limit, pitch));
    }

    public static Object position(Object surface, float delta) {
        Object position = ScriptApiAccess.field(surface, "pos");
        Object entity = ScriptApiAccess.field(surface, "boundEntity");
        if (entity == null || !Boolean.TRUE.equals(ScriptApiAccess.call(entity, new String[]{"isAlive"}))) return position;
        Object interpolated = ScriptApiAccess.call(entity, new String[]{"getInterpolatedPos", "getPos"}, delta);
        if (interpolated == null) {
            Object raw = ScriptApiAccess.call(entity, new String[]{"getRaw"});
            interpolated = ScriptApiAccess.call(raw, new String[]{"getLerpedPos", "method_30950", "getPosition"}, delta);
        }
        if (interpolated == null) interpolated = ScriptApiAccess.call(entity, new String[]{"getPos"});
        Object offset = ScriptApiAccess.field(surface, "boundOffset");
        SurfaceEntityRotation following = surface instanceof SurfaceEntityRotationAccess access ? access.synapmc$getEntityRotation() : null;
        double[] resolved = new double[]{coordinate(offset, "x"), coordinate(offset, "y"), coordinate(offset, "z")};
        SurfaceAlignment.applyOffset(surface, resolved);
        if (following != null) resolved = following.offset(surface, entity, resolved, delta);
        try {
            return position.getClass().getConstructor(double.class, double.class, double.class).newInstance(
                    coordinate(interpolated, "x") + resolved[0],
                    coordinate(interpolated, "y") + resolved[1],
                    coordinate(interpolated, "z") + resolved[2]);
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot resolve bound surface position", error); }
    }

    /** Preserves native resolution when neither hitbox alignment nor entity rotation is enabled. */
    public static Object entityPosition(Object original, Object surface, float delta) {
        return (surface instanceof SurfaceEntityRotationAccess access && access.synapmc$getEntityRotation() != null)
                || (surface instanceof SurfaceAlignmentAccess alignment && alignment.synapmc$getHitboxAnchor() != null)
                ? position(surface, delta) : original;
    }

    /** Applies just the native renderer's position/rotation/Y-flip prefix; native scaling follows. */
    public static Object apply(Object surface, Object matrices, float delta) {
        Object position = position(surface, delta);
        Object sizes = ScriptApiAccess.field(surface, "sizes");
        Object rotations = ScriptApiAccess.field(surface, "rotations");
        boolean center = Boolean.TRUE.equals(ScriptApiAccess.field(surface, "rotateCenter"));
        faceCamera(surface, position, sizes, rotations, center);
        translate(matrices, coordinate(position, "x"), coordinate(position, "y"), coordinate(position, "z"));
        double halfX = coordinate(sizes, "x") / 2, halfY = -coordinate(sizes, "y") / 2;
        if (center) translate(matrices, halfX, halfY, 0);
        ScriptApiAccess.call(matrices, new String[]{"mulPose", "multiply", "method_22907"}, rotation(surface, rotations));
        if (center) translate(matrices, -halfX, -halfY, 0);
        ScriptApiAccess.call(matrices, new String[]{"scale", "method_22905"}, 1f, -1f, 1f);
        return position;
    }

    /** Used by newer cores which build a standalone transform instead of a matrix-stack prefix. */
    public static Matrix4f matrix(Object surface, Object position) {
        Object sizes = ScriptApiAccess.field(surface, "sizes");
        Object rotations = ScriptApiAccess.field(surface, "rotations");
        boolean center = Boolean.TRUE.equals(ScriptApiAccess.field(surface, "rotateCenter"));
        float halfX = (float) coordinate(sizes, "x") / 2, halfY = -(float) coordinate(sizes, "y") / 2;
        Matrix4f matrix = new Matrix4f().translation((float) coordinate(position, "x"),
                (float) coordinate(position, "y"), (float) coordinate(position, "z"));
        if (center) matrix.translate(halfX, halfY, 0);
        matrix.rotate(rotation(surface, rotations));
        if (center) matrix.translate(-halfX, -halfY, 0);
        float scale = ((Number) ScriptApiAccess.field(surface, "scale")).floatValue();
        return matrix.scale(scale, -scale, scale);
    }

    /** Uses the same binding, yaw tracking, camera facing, and pivot as rendering. */
    public static Matrix4f hitMatrix(Object surface,float delta) {
        Object position=position(surface,delta);
        faceCamera(surface,position,ScriptApiAccess.field(surface,"sizes"),ScriptApiAccess.field(surface,"rotations"),
                Boolean.TRUE.equals(ScriptApiAccess.field(surface,"rotateCenter")));
        return matrix(surface,position);
    }

    private static Quaternionf rotation(Object surface, Object rotations) {
        return new Quaternionf().rotationYXZ((float) Math.toRadians(coordinate(rotations, "y")),
                (float) Math.toRadians(clampPitch(coordinate(rotations, "x"), surface)), (float) Math.toRadians(coordinate(rotations, "z")));
    }

    private static void faceCamera(Object surface, Object position, Object sizes, Object rotations, boolean center) {
        if (!Boolean.TRUE.equals(ScriptApiAccess.field(surface, "rotateToPlayer"))) return;
        Object renderer = ScriptApiAccess.field(ScriptApiAccess.client(), "gameRenderer", "field_1773");
        Object camera = ScriptApiAccess.call(renderer, new String[]{"mainCamera", "getMainCamera", "getCamera", "method_19418"});
        Object cameraPosition = ScriptApiAccess.call(camera, new String[]{"position", "getPosition", "getPos", "method_19326"});
        if (cameraPosition == null) throw new IllegalStateException("Surface camera position is unavailable");
        double dx = coordinate(cameraPosition, "x") - coordinate(position, "x") - (center ? coordinate(sizes, "x") / 2 : 0);
        double dy = coordinate(cameraPosition, "y") - coordinate(position, "y") + (center ? coordinate(sizes, "y") / 2 : 0);
        double dz = coordinate(cameraPosition, "z") - coordinate(position, "z");
        set(rotations, "x", clampPitch(-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), surface));
        set(rotations, "y", Math.toDegrees(Math.atan2(dx, dz)));
        set(rotations, "z", 0);
    }

    private static void translate(Object matrices, double x, double y, double z) {
        ScriptApiAccess.call(matrices, new String[]{"translate", "method_22904"}, x, y, z);
    }

    private static double coordinate(Object position, String axis) {
        if (position == null) return 0;
        String intermediary = axis.equals("x") ? "field_1352" : axis.equals("y") ? "field_1351" : "field_1350";
        return ((Number) ScriptApiAccess.field(position, axis, intermediary)).doubleValue();
    }

    private static void set(Object position, String axis, double value) {
        try { position.getClass().getField(axis).setDouble(position, value); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot update surface rotation", error); }
    }
}
