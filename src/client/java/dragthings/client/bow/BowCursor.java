package dragthings.client.bow;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The free cursor used while aiming a dragged weapon, and the ray cast from it. */
final class BowCursor {

    private BowCursor() {}

    /** GUI pixels the cursor moves per mouse pixel (before GUI scale). */
    private static final double CURSOR_SPEED = 1.0;
    private static final double AIM_RANGE = 64.0;

    private static double x;
    private static double y;
    private static boolean ready;

    static double x() { return x; }

    static double y() { return y; }

    static void addDelta(double dx, double dy) {
        Minecraft mc = Minecraft.getInstance();
        double scale = Math.max(1.0, mc.getWindow().getGuiScale());
        ensure();
        x = Mth.clamp(x + dx / scale * CURSOR_SPEED, 0, mc.getWindow().getGuiScaledWidth() - 1);
        y = Mth.clamp(y + dy / scale * CURSOR_SPEED, 0, mc.getWindow().getGuiScaledHeight() - 1);
    }

    static void ensure() {
        if (ready) return;
        Minecraft mc = Minecraft.getInstance();
        x = mc.getWindow().getGuiScaledWidth() / 2.0;
        y = mc.getWindow().getGuiScaledHeight() / 2.0;
        ready = true;
    }

    static void reset() {
        ready = false;
    }

    /** Direction the projectile should fly, from the weapon toward whatever the cursor points at. */
    static Vec3 aimDirection(Minecraft mc, Vec3 from) {
        ensure();
        Camera camera = mc.gameRenderer.getMainCamera();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();

        double ndcX = x / w * 2.0 - 1.0;
        double ndcY = 1.0 - y / h * 2.0;
        double tanHalfFov = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        double aspect = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());

        Vector3f look = camera.getLookVector();
        Vector3f up = camera.getUpVector();
        Vector3f left = camera.getLeftVector();
        Vec3 ray = new Vec3(look.x(), look.y(), look.z())
                .add(new Vec3(left.x(), left.y(), left.z()).scale(-ndcX * aspect * tanHalfFov))
                .add(new Vec3(up.x(), up.y(), up.z()).scale(ndcY * tanHalfFov))
                .normalize();

        Vec3 camPos = camera.getPosition();
        Vec3 end = camPos.add(ray.scale(AIM_RANGE));
        BlockHitResult hit = mc.level.clip(new ClipContext(camPos, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        Vec3 target = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();

        // `from` is the dragged weapon's position, which is raw when the
        // weapon lives in a sub-level; convert it to global so the aim
        // direction is measured in world space.
        Vec3 fromGlobal = dragthings.api.DragSpaces.toGlobal(mc.level, from);
        Vec3 toTarget = target.subtract(fromGlobal);
        // Very close or behind the weapon: the plain camera ray is the safer direction.
        if (toTarget.lengthSqr() < 2.25 || toTarget.dot(ray) <= 0) return ray;
        return toTarget.normalize();
    }
}
