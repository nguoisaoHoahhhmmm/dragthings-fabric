package dragthings.client.bow;

import dragthings.client.DragThingsConfig;
import dragthings.network.BowPoseSyncPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * How a dragged bow LOOKS, for the local player and for everybody else.
 *
 * One pose per dragged bow (by item entity id). It is filled by BowAimHandler
 * for your own bow and by BowPoseSyncPayload for other players' bows, and it
 * is read by three places:
 *
 *   - the bow's model: arrow on the string while nocked, drawn string while drawing
 *   - BowAimRollMixin: turns the flat bow so it points the way it is aimed
 *   - DragArmRenderer: left hand on the grip, right hand on the string
 *
 * The aim is a 3D direction; every viewer projects it onto their own camera
 * plane, so the bow points the same real-world way for everyone.
 *
 * Roll maths: the vanilla bow sprite shoots toward its upper-left corner (135
 * degrees counter-clockwise from "right"), and a held item always faces the
 * camera (ItemOrientationHandler), so turning the sprite by (aim angle - 135
 * degrees) around its own normal makes it point along the aim.
 */
public final class BowPose {

    private BowPose() {}

    public static final int EMPTY = 0;
    public static final int NOCKED = 1;
    public static final int DRAWING = 2;
    // These numbers are the same ones BowPoseSyncPayload sends (CHARGED 4, AIMING 5, THROWING 6).
    /** Crossbow only: loaded, hanging at the side. */
    public static final int CHARGED = 4;
    /** Crossbow only: loaded and raised, cursor free. Looks like DRAWING for the roll and the hands. */
    public static final int AIMING = 5;
    /** Trident only: the click was given, the arm swings forward (drawTicks = ticks since the click). */
    public static final int THROWING = 6;
    /** Fishing rod only: the bobber is coming in and the free hand turns the reel crank. */
    public static final int REELING = 7;

    // ═══ Hand-tuned angles: edit these numbers to change how the drawn bow looks ═══
    //
    // The bow is turned around three axes of its own sprite:
    //   roll  : in the screen plane, so the bow points toward the cursor
    //   tilt  : around the limb line (tip to tip), so the front end goes toward or away from you
    //   twist : around the shooting direction, so the bow rolls sideways like a screwdriver
    // Offsets are added on top of the automatic angle. Positive values are:
    //   roll  counter-clockwise on screen   tilt  front end away from the camera   twist  see the TWIST note

    /** Extra roll in degrees, added to the automatic aim roll. */
    private static final float ROLL_OFFSET_DEG = 0f;
    /** Extra tilt in degrees (positive: front end away from the camera). */
    private static final float TILT_OFFSET_DEG = 0f;
    /** Extra twist in degrees around the shooting direction. */
    private static final float TWIST_OFFSET_DEG = 0f;
    /** How much of the aim's depth tilts the bow: 0 = never tilts, 1 = follows the aim fully. */
    private static final float TILT_STRENGTH = 1.0f;
    /** The tilt that comes from the aim never goes beyond this many degrees (a flat sprite gets thin when turned far). */
    private static final float MAX_AIM_TILT_DEG = 90f;
    /** Direction the vanilla bow sprite shoots, as an angle in its own plane (the sprite points to its upper-left corner). */
    private static final float SPRITE_FORWARD = (float) Math.toRadians(135.0);
    /**
     * Same for the trident: its tip points straight up in its own model (90 degrees).
     * If a wound-up trident points the wrong way, change this number (try 0, 90, 180, 270).
     */
    private static final float TRIDENT_FORWARD = (float) Math.toRadians(0.0);
    /** The fishing rod sprite points to its upper-right corner (45 degrees). */
    private static final float FISHING_FORWARD = (float) Math.toRadians(135.0);
    /** The rear (throwing) hand sits this far behind the grip, in blocks. */
    private static final double TRIDENT_REAR = 0.18;
    /** Fishing: radius of the little circle the free hand draws while cranking the reel, in blocks. */
    private static final double FISHING_CRANK_RADIUS = 0.07;
    /** Fishing: crank speed in radians per client tick (a full turn takes about a second). */
    private static final double FISHING_CRANK_SPEED = 0.32;
    /** Fishing: how far behind the grip the free hand sits while winding up a cast. */
    private static final double FISHING_HAND_BACK = 0.08;

    private static final float ROLL_OFFSET = (float) Math.toRadians(ROLL_OFFSET_DEG);
    private static final float TILT_OFFSET = (float) Math.toRadians(TILT_OFFSET_DEG);
    private static final float TWIST_OFFSET = (float) Math.toRadians(TWIST_OFFSET_DEG);
    private static final float MAX_AIM_TILT = (float) Math.toRadians(MAX_AIM_TILT_DEG);

    /** The sprite's limb line (the string) and its shooting direction, in the sprite's own plane. */
    private static final float R = 0.70710677f;
    private static final float[] LIMB_AXIS = {R, R, 0f};
    private static final float[] FORWARD_AXIS = {-R, R, 0f};

    /** How fast the bow turns toward the aim (1 / seconds). */
    private static final float TURN_RATE = 18f;
    /** How fast the pose fades in and out (1 / seconds). */
    private static final float FADE_RATE = 9f;
    /** Aim that points almost straight along the view has no screen direction: ignore it. */
    private static final double MIN_SCREEN_AIM = 0.12;
    /** A remote bow that stops sending updates stops drawing after this long. */
    private static final long STALE_MS = 1500;

    /** Blocks the string moves back from the grip at full draw. */
    private static final double PULL_BACK = 0.25;
    private static final double REST_BACK = 0.04;
    /** Crossbow hands: the front hand holds the stock this far ahead of the centre, the rear hand this far behind. */
    private static final double CROSSBOW_FRONT = 0.10;
    private static final double CROSSBOW_REAR = 0.12;

    private static final class Pose {
        int state;
        int drawTicks;
        /** Ticks that count as a full draw (20 for a bow, the load time for a crossbow). */
        int denom = 20;
        boolean crossbow;
        boolean trident;
        boolean simpleThrowable;
        boolean fishing;
        long updatedMs;
        boolean remote;
        Vec3 aim = Vec3.ZERO;

        float roll;
        float tilt;
        boolean hasRoll;
        float weight;
        long frameMs;
    }

    public record Hands(Vec3 grip, Vec3 nock) {}

    private static final Map<Integer, Pose> POSES = new HashMap<>();

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(BowPoseSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (payload.state() == BowPoseSyncPayload.NONE) {
                        BowAimHandler.stopRemoteReel(payload.itemId());
                        POSES.remove(payload.itemId());
                        return;
                    }
                    if (payload.state() == BowPoseSyncPayload.REELING) {
                        // While reeling, param carries the bobber id so clients can follow it in.
                        BowAimHandler.followRemoteReel(payload.itemId(), payload.param());
                    }
                    Vec3 aim = new Vec3(payload.aimX(), payload.aimY(), payload.aimZ());
                    set(payload.itemId(), payload.state(), payload.drawTicks(), payload.param(), aim, true);
                }));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> POSES.clear());
        ClientTickEvents.END_CLIENT_TICK.register(BowPose::tick);
        registerModelProperties();
    }

    /**
     * Vanilla's bow model switches on "pulling" and "pull", but those only know
     * about a living entity using the item. A bow lying in the world has no
     * user, so the same two properties are re-registered: with a user they do
     * exactly what vanilla does, without one they read this class (an item
     * entity passes its own id as the "seed").
     */
    private static void registerModelProperties() {
        ItemProperties.register(Items.BOW, ResourceLocation.withDefaultNamespace("pull"),
                (stack, level, entity, seed) -> {
                    if (entity == null) return pull(seed);
                    return entity.getUseItem() != stack ? 0.0F
                            : (float) (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20.0F;
                });
        ItemProperties.register(Items.BOW, ResourceLocation.withDefaultNamespace("pulling"),
                (stack, level, entity, seed) -> {
                    if (entity == null) return hasArrow(seed) ? 1.0F : 0.0F;
                    return entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F;
                });

        // Crossbow: keep vanilla's answer for living users, use the pose for a dragged one.
        // ("charged" and "firework" read the item itself, so they already work.)
        ResourceLocation pullId = ResourceLocation.withDefaultNamespace("pull");
        ResourceLocation pullingId = ResourceLocation.withDefaultNamespace("pulling");
        ItemPropertyFunction vanillaPull = ItemProperties.getProperty(new ItemStack(Items.CROSSBOW), pullId);
        ItemPropertyFunction vanillaPulling = ItemProperties.getProperty(new ItemStack(Items.CROSSBOW), pullingId);
        // Trident: its model switches on "throwing" while it is wound up.
        ResourceLocation throwingId = ResourceLocation.withDefaultNamespace("throwing");
        ItemPropertyFunction vanillaThrowing = ItemProperties.getProperty(new ItemStack(Items.TRIDENT), throwingId);
        ItemProperties.register(Items.TRIDENT, throwingId, (stack, level, entity, seed) -> {
            if (entity != null) return vanillaThrowing == null ? 0.0F : vanillaThrowing.call(stack, level, entity, seed);
            return isWindingUp(seed) ? 1.0F : 0.0F;
        });
        ItemProperties.register(Items.CROSSBOW, pullId, (stack, level, entity, seed) -> {
            if (entity != null) return vanillaPull == null ? 0.0F : vanillaPull.call(stack, level, entity, seed);
            return pull(seed);
        });
        ItemProperties.register(Items.CROSSBOW, pullingId, (stack, level, entity, seed) -> {
            if (entity != null) return vanillaPulling == null ? 0.0F : vanillaPulling.call(stack, level, entity, seed);
            return isLoading(seed) ? 1.0F : 0.0F;
        });
    }

    // ── Writers ────────────────────────────────────────────────────────────

    /** Your own bow (called every tick by BowAimHandler). */
    public static void setLocal(int itemId, int state, int drawTicks, int denom, Vec3 aim) {
        set(itemId, state, drawTicks, denom, aim, false);
    }

    private static void set(int itemId, int state, int drawTicks, int denom, Vec3 aim, boolean remote) {
        Pose p = POSES.computeIfAbsent(itemId, k -> new Pose());
        p.state = state;
        p.drawTicks = drawTicks;
        p.denom = Math.max(1, denom);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(itemId) instanceof ItemEntity ie) {
            p.crossbow = ie.getItem().getItem() instanceof CrossbowItem;
            p.trident = ie.getItem().getItem() instanceof TridentItem;
            p.simpleThrowable = ThrowableWeaponsClient.isSimpleThrowable(ie.getItem());
            p.fishing = ie.getItem().is(Items.FISHING_ROD);
        }
        p.updatedMs = Util.getMillis();
        p.remote = remote;
        if (aim != null && aim.lengthSqr() > 1.0e-6) p.aim = aim.normalize();
    }

    public static void remove(int itemId) {
        POSES.remove(itemId);
    }

    public static void clearAll() {
        POSES.clear();
    }

    private static void tick(Minecraft mc) {
        if (POSES.isEmpty()) return;
        long now = Util.getMillis();
        Iterator<Map.Entry<Integer, Pose>> it = POSES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Pose> e = it.next();
            Pose p = e.getValue();
            boolean gone = mc.level == null || mc.level.getEntity(e.getKey()) == null;
            boolean faded = !active(p) && p.weight <= 0f;
            boolean unused = (p.state == EMPTY || p.state == CHARGED) && faded;
            if (gone || unused) {
                it.remove();
                BowAimHandler.stopRemoteReel(e.getKey());
                continue;
            }
            // A remote player who stops sending updates must not stay drawn forever.
            if (p.remote && active(p) && now - p.updatedMs > STALE_MS) {
                if (p.state == REELING) BowAimHandler.stopRemoteReel(e.getKey());
                p.state = p.state == AIMING ? CHARGED : NOCKED;
            }
        }
    }

    // ── Readers ────────────────────────────────────────────────────────────

    /** True while an arrow is on the string (model shows the nocked arrow). */
    public static boolean hasArrow(int itemId) {
        Pose p = POSES.get(itemId);
        return p != null && (p.state == NOCKED || p.state == DRAWING);
    }

    /** True while both hands are busy: string drawn, crossbow being loaded or raised. */
    public static boolean isDrawing(int itemId) {
        Pose p = POSES.get(itemId);
        return p != null && active(p);
    }

    /** A crossbow that is being loaded right now (drives its "pulling" model). */
    public static boolean isLoading(int itemId) {
        Pose p = POSES.get(itemId);
        return p != null && p.crossbow && p.state == DRAWING;
    }

    private static boolean isWindingUp(int itemId) {
        Pose p = POSES.get(itemId);
        return p != null && (p.trident || p.simpleThrowable) && (p.state == DRAWING || p.state == THROWING);
    }

    private static float forward(Pose p) {
        if (p.fishing) return FISHING_FORWARD;
        return (p.trident || p.simpleThrowable) ? TRIDENT_FORWARD : SPRITE_FORWARD;
    }

    private static boolean active(Pose p) {
        return p.state == DRAWING || p.state == AIMING || p.state == THROWING || p.state == REELING;
    }

    /** Draw time in seconds, the same unit vanilla's "pull" property uses (1 = full power). */
    public static float pull(int itemId) {
        Pose p = POSES.get(itemId);
        if (p == null || p.state != DRAWING) return 0f;
        return ticks(p) / p.denom;
    }

    private static float ticks(Pose p) {
        float extra = p.remote ? (Util.getMillis() - p.updatedMs) / 50f : 0f;
        return Math.max(0f, p.drawTicks + Math.min(extra, 10f));
    }

    /** Moves a pose one frame forward: fade, and turn toward the aim. Safe to call many times per frame. */
    private static void refresh(Pose p) {
        long now = Util.getMillis();
        if (now == p.frameMs) return;
        float dt = p.frameMs == 0 ? 0f : Math.min(0.1f, (now - p.frameMs) / 1000f);
        p.frameMs = now;
        p.weight = clamp01(p.weight + (active(p) ? 1f : -1f) * FADE_RATE * dt);

        Vec3 screen = screenAim(p.aim);
        if (active(p) && screen != null) {
            if (!p.hasRoll) {
                p.roll = 0f;
                p.tilt = 0f;
                p.hasRoll = true;
            }
            float k = 1f - (float) Math.exp(-TURN_RATE * dt);
            float targetRoll = (float) Math.atan2(screen.y, screen.x) - forward(p);
            p.roll += wrap(targetRoll - p.roll) * k;

            // Depth part of the aim: aiming far into the screen pushes the front end away.
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            Vector3f look = camera.getLookVector();
            double depth = p.aim.x * look.x + p.aim.y * look.y + p.aim.z * look.z;
            float targetTilt = (float) Math.asin(Math.max(-1.0, Math.min(1.0, depth))) * TILT_STRENGTH;
            targetTilt = Math.max(-MAX_AIM_TILT, Math.min(MAX_AIM_TILT, targetTilt));
            p.tilt += (targetTilt - p.tilt) * k;
        }
        if (!active(p) && p.weight <= 0f) p.hasRoll = false;
    }

    /**
     * The rotation to apply to a bow item (after its spin) so it points along
     * its aim, or null for every other item and for a bow that is not drawn.
     */
    public static Quaternionf orientation(ItemEntity entity) {
        Pose p = POSES.get(entity.getId());
        if (p == null || !DragThingsConfig.get().feel.holdOrientation) return null;
        refresh(p);

        float w = ease(p.weight);
        if (w <= 0f) return null;
        float roll = (p.roll + ROLL_OFFSET) * w;
        float tilt = (p.tilt + TILT_OFFSET) * w;
        float twist = TWIST_OFFSET * w;

        // Each step turns the frame of the one before it, so the axes stay fixed in the sprite.
        return new Quaternionf()
                .rotateZ(roll)
                .rotateAxis(-tilt, LIMB_AXIS[0], LIMB_AXIS[1], LIMB_AXIS[2])
                .rotateAxis(twist, FORWARD_AXIS[0], FORWARD_AXIS[1], FORWARD_AXIS[2]);
    }

    /** Where the two hands go while the string is drawn; null when they should just hold the item. */
    public static Hands hands(int itemId, Vec3 center) {
        Pose p = POSES.get(itemId);
        if (p == null || !active(p) || (!p.hasRoll && !p.trident && !p.fishing)) return null;
        if (!DragThingsConfig.get().feel.holdOrientation) return null;

        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        Vector3f look = camera.getLookVector();

        float w = ease(p.weight);
        double angle = (p.roll + ROLL_OFFSET) * w + forward(p);
        double tilt = (p.tilt + TILT_OFFSET) * w;
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        // Screen "right" is the opposite of the camera's left vector.
        Vec3 inPlane = new Vec3(-left.x * c + up.x * s, -left.y * c + up.y * s, -left.z * c + up.z * s);
        // Tilted forward: part of it points away from the camera.
        Vec3 forward = inPlane.scale(Math.cos(tilt)).add(new Vec3(look.x, look.y, look.z).scale(Math.sin(tilt)));

        if (p.fishing) {
            // Left hand on the grip; the right hand turns the reel handle in a small circle.
            if (p.state == REELING) {
                double spin = ticks(p) * FISHING_CRANK_SPEED;
                // Circle in the plane perpendicular to the rod: one axis stays on screen,
                // the other goes into the screen (a flat sprite has no third axis).
                Vec3 into = new Vec3(look.x, look.y, look.z);
                Vec3 axis = forward.cross(into);
                if (axis.lengthSqr() < 1.0e-6) axis = inPlane;
                axis = axis.normalize();
                Vec3 depth = forward.cross(axis).normalize();
                double r = FISHING_CRANK_RADIUS * w;
                Vec3 crank = center.add(forward.scale(-0.12 * w))
                        .add(axis.scale(Math.cos(spin) * r))
                        .add(depth.scale(Math.sin(spin) * r));
                return new Hands(center, crank);
            }
            // Casting: the free hand pulls back just a little (the rod itself barely moves).
            double w2 = clamp01(ticks(p) / (double) p.denom) * w;
            return new Hands(center, center.subtract(forward.scale((FISHING_HAND_BACK + 0.05) * w2)));
        }
        if (p.trident || p.simpleThrowable) {
            // The arm itself shortens and thrusts because the item is pulled in and pushed out
            // (BowAimHandler.throwReachScale); the rear hand just stays behind the item.
            return new Hands(center, center.subtract(forward.scale(TRIDENT_REAR)));
        }
        if (p.crossbow) {
            return new Hands(center.add(forward.scale(CROSSBOW_FRONT)), center.subtract(forward.scale(CROSSBOW_REAR)));
        }
        double back = REST_BACK + PULL_BACK * clamp01(ticks(p) / (double) p.denom);
        return new Hands(center, center.subtract(forward.scale(back)));
    }

    /** The aim as a direction in the camera's own plane (x right, y up), or null if it points along the view. */
    private static Vec3 screenAim(Vec3 aim) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        double x = -(aim.x * left.x + aim.y * left.y + aim.z * left.z);
        double y = aim.x * up.x + aim.y * up.y + aim.z * up.z;
        if (Math.hypot(x, y) < MIN_SCREEN_AIM) return null;
        return new Vec3(x, y, 0);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static float ease(float w) {
        return w * w * (3f - 2f * w);
    }

    private static float wrap(float angle) {
        float twoPi = (float) (Math.PI * 2);
        return angle - twoPi * (float) Math.floor((angle + Math.PI) / twoPi);
    }
}