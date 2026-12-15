package dragthings.client.shield;

import dragthings.client.EatDrinkHandler;
import dragthings.client.ItemDragHandler;
import dragthings.network.ShieldGuardPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Client side of the dragged shield.
 *
 * Hold the eat/drink key (R) while dragging a shield: it grows, moves close to
 * the screen a little below the middle, and faces where you look. The camera
 * stays free; the server blocks hits that come from the way you are facing.
 */
public final class ShieldGuard {

    private ShieldGuard() {}

    // ═══ Hand-tuned numbers ═══
    /** How far in front of the eyes the raised shield floats, in blocks. */
    private static final double GUARD_DISTANCE = 0.9;
    /** How far below the middle of the screen it sits, in blocks. */
    private static final double GUARD_DROP = 0.65;
    /** Size of the raised shield compared with the normal dragged item. */
    private static final float GUARD_SCALE = 2.2f;
    /** Ticks the shield takes to go up or down. */
    private static final float RAISE_TICKS = 4f;
    private static final float GUARD_FLIP_DEG = 180f;

    private static KeyMapping key;
    private static int boundId = -1;
    private static boolean up;
    private static float weight;
    private static float prevWeight;
    private static long disabledUntilMs;

    public static void init() {
        key = EatDrinkHandler.key();
        ClientPlayNetworking.registerGlobalReceiver(ShieldGuardPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    // Server can force-lower (e.g. axe disabled shield).
                    if (!payload.up() && payload.itemId() == boundId) {
                        up = false;
                        disabledUntilMs = Util.getMillis() + 5000;
                    }
                }));
        ClientTickEvents.END_CLIENT_TICK.register(ShieldGuard::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
    }

    private static void tick(Minecraft mc) {
        ItemEntity held = ItemDragHandler.getDraggedItem();
        if (mc.player == null || held == null || !(held.getItem().getItem() instanceof ShieldItem)) {
            reset();
            return;
        }
        if (held.getId() != boundId) {
            reset();
            boundId = held.getId();
        }

        boolean down = key.isDown() && Util.getMillis() >= disabledUntilMs;
        if (down != up) {
            up = down;
            if (ClientPlayNetworking.canSend(ShieldGuardPayload.TYPE)) {
                ClientPlayNetworking.send(new ShieldGuardPayload(boundId, up));
            }
        }
        prevWeight = weight;
        weight = Mth.clamp(weight + (up ? 1f : -1f) / RAISE_TICKS, 0f, 1f);
    }

    private static void reset() {
        if (up && boundId >= 0 && ClientPlayNetworking.canSend(ShieldGuardPayload.TYPE)) {
            ClientPlayNetworking.send(new ShieldGuardPayload(boundId, false));
        }
        boundId = -1;
        up = false;
        weight = 0f;
        prevWeight = 0f;
        disabledUntilMs = 0;
    }

    private static float eased(float partial) {
        float w = Mth.lerp(partial, prevWeight, weight);
        return w * w * (3f - 2f * w);
    }

    /** Where the dragged item should float: the normal target while lowered, in front of the face while raised. */
    public static Vec3 blend(Minecraft mc, ItemEntity item, Vec3 normalTarget) {
        if (item.getId() != boundId || weight <= 0f && prevWeight <= 0f) return normalTarget;
        float w = eased(1f);
        Camera camera = mc.gameRenderer.getMainCamera();
        Vector3f upVec = camera.getUpVector();
        Vec3 guard = mc.player.getEyePosition()
                .add(mc.player.getLookAngle().scale(GUARD_DISTANCE))
                .subtract(new Vec3(upVec.x(), upVec.y(), upVec.z()).scale(GUARD_DROP));
        return normalTarget.lerp(guard, w);
    }

    /** Render scale of a dragged item: 1 for everything but a raised shield. */
    public static float scale(ItemEntity item, float partial) {
        if (item.getId() != boundId) return 1f;
        return 1f + (GUARD_SCALE - 1f) * eased(partial);
    }
    public static float flipDegrees(ItemEntity item, float partial) {
        if (item.getId() != boundId) return 0f;
        return GUARD_FLIP_DEG * eased(partial);
    }
}
