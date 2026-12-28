package com.synapmc;

import java.util.Set;

/** Aligns a builder against its bound entity's current hitbox. */
public final class SurfaceAlignment {
    private static final Set<String> SIDES = Set.of("feet", "head", "front", "leftSide", "rightSide", "back");

    private SurfaceAlignment() {}

    public record Centered(double width, double height) {}
    public record Anchor(String side, double entityYaw, boolean rotated, double x, double y, double z) {}

    /** Offset of a side's anchor from the entity position, using the current hitbox. */
    public static double[] offset(Object entity, String side, double entityYaw) {
        Object raw = ScriptApiAccess.call(entity, new String[]{"getRaw"});
        Object box = ScriptApiAccess.call(raw, new String[]{"getBoundingBox", "method_5829"});
        if (box == null) throw new IllegalStateException("Entity hitbox is unavailable");
        double minX = number(ScriptApiAccess.field(box, "minX", "field_1323"));
        double minY = number(ScriptApiAccess.field(box, "minY", "field_1322"));
        double minZ = number(ScriptApiAccess.field(box, "minZ", "field_1321"));
        double maxX = number(ScriptApiAccess.field(box, "maxX", "field_1320"));
        double maxY = number(ScriptApiAccess.field(box, "maxY", "field_1325"));
        double maxZ = number(ScriptApiAccess.field(box, "maxZ", "field_1324"));
        double x = (minX + maxX) / 2, y = (minY + maxY) / 2, z = (minZ + maxZ) / 2;
        if (side.equals("head")) y = maxY;
        else if (side.equals("feet")) y = minY;
        else {
            double yaw = -entityYaw + sideYaw(side);
            double dx = Math.sin(Math.toRadians(yaw)), dz = Math.cos(Math.toRadians(yaw));
            double distance = Math.min(Math.abs(dx) < 1e-12 ? Double.POSITIVE_INFINITY : (maxX-minX)/(2*Math.abs(dx)),
                    Math.abs(dz) < 1e-12 ? Double.POSITIVE_INFINITY : (maxZ-minZ)/(2*Math.abs(dz)));
            x += dx * distance; z += dz * distance;
        }
        Object position = ScriptApiAccess.call(entity, new String[]{"getPos"});
        return new double[]{x-coordinate(position, "x"), y-coordinate(position, "y"), z-coordinate(position, "z")};
    }

    private static double sideYaw(String side) {
        return side.equals("leftSide") ? 90 : side.equals("rightSide") ? -90 : side.equals("back") ? 180 : 0;
    }

    public static Object align(Object builder, String side, boolean rotateToSide) {
        if (side == null || !SIDES.contains(side))
            throw new IllegalArgumentException("Hitbox side must be feet, head, front, leftSide, rightSide, or back");
        Object entity = ScriptApiAccess.call(builder, new String[]{"getBoundEntity"});
        if (entity == null) throw new IllegalStateException("Call bindToEntity(entity) before alignToEntityHitbox");
        Object position = ScriptApiAccess.call(entity, new String[]{"getPos"});
        double entityX = coordinate(position, "x"), entityY = coordinate(position, "y"), entityZ = coordinate(position, "z");
        double entityYaw = number(ScriptApiAccess.call(entity, new String[]{"getYaw"}));
        double[] anchor = offset(entity, side, entityYaw);
        double x = entityX + anchor[0], y = entityY + anchor[1], z = entityZ + anchor[2];
        double pitch = side.equals("head") ? -90 : side.equals("feet") ? 90 : 0;
        double yaw = -entityYaw + sideYaw(side);
        double width = number(ScriptApiAccess.call(builder, new String[]{"getWidth"}));
        double height = number(ScriptApiAccess.call(builder, new String[]{"getHeight"}));
        // Native surfaces store their top-left position; their center is (+width/2, -height/2).
        x -= width / 2;
        y += height / 2;
        // Keep alignment separate from the native boundOffset, which belongs to the script.
        invoke(builder, "pos", x, y, z);
        invoke(builder, "rotateCenter", true);
        if (rotateToSide) {
            invoke(builder, "rotation", pitch, yaw, 0d);
            invoke(builder, "rotateToPlayer", false);
        }
        ((SurfaceAlignmentAccess)builder).synapmc$setCenteredAlignment(new Centered(width, height));
        ((SurfaceAlignmentAccess)builder).synapmc$setHitboxAnchor(new Anchor(side, entityYaw, rotateToSide,
                anchor[0], anchor[1], anchor[2]));
        return builder;
    }

    /** Keeps the selected center fixed when size/width/height are configured after alignment. */
    public static void prepare(Object builder) {
        SurfaceAlignmentAccess access = (SurfaceAlignmentAccess)builder;
        Centered previous = access.synapmc$getCenteredAlignment();
        if (previous == null) return;
        double width = number(ScriptApiAccess.call(builder, new String[]{"getWidth"}));
        double height = number(ScriptApiAccess.call(builder, new String[]{"getHeight"}));
        double dx = (previous.width() - width) / 2, dy = (height - previous.height()) / 2;
        if (dx == 0 && dy == 0) return;
        Object position = ScriptApiAccess.call(builder, new String[]{"getPos"});
        invoke(builder, "pos", coordinate(position, "x") + dx, coordinate(position, "y") + dy, coordinate(position, "z"));
        access.synapmc$setCenteredAlignment(new Centered(width, height));
    }

    /** Each built surface retains its alignment independently of later builder changes. */
    public static void install(Object surface, SurfaceAlignmentAccess builder) {
        SurfaceAlignmentAccess access = (SurfaceAlignmentAccess)surface;
        access.synapmc$setHitboxAnchor(builder.synapmc$getHitboxAnchor());
        access.synapmc$setCenteredAlignment(builder.synapmc$getCenteredAlignment());
    }

    /** Adds the aligned top-left origin without replacing the script's extra offset. */
    public static void applyOffset(Object surface, double[] offset) {
        if (!(surface instanceof SurfaceAlignmentAccess access)) return;
        Anchor anchor = access.synapmc$getHitboxAnchor();
        if (anchor == null) return;
        Centered centered = access.synapmc$getCenteredAlignment();
        offset[0] += anchor.x() - (centered == null ? 0 : centered.width()/2);
        offset[1] += anchor.y() + (centered == null ? 0 : centered.height()/2);
        offset[2] += anchor.z();
    }

    private static double coordinate(Object position, String axis) {
        return position == null ? 0 : number(ScriptApiAccess.field(position, axis));
    }

    private static void invoke(Object builder, String method, Object... args) {
        if (ScriptApiAccess.call(builder, new String[]{method}, args) == null)
            throw new IllegalStateException("Surface builder method is unavailable: " + method);
    }

    private static double number(Object value) {
        if (!(value instanceof Number) || !Double.isFinite(((Number) value).doubleValue()))
            throw new IllegalStateException("Entity hitbox, position, or yaw is unavailable");
        return ((Number) value).doubleValue();
    }
}
