package dragthings.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.item.ItemEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Keeps a dragged item facing the player instead of spinning on its own.
 *
 * Vanilla turns every dropped item around its vertical axis all the time.
 * While an item is held, that spin is replaced by one fixed angle taken from
 * the camera, so the item keeps the same face toward the hand when you move
 * or turn. The angle follows the camera with a little lag (it feels like it
 * has weight), and fades in and out so picking up or letting go never snaps.
 *
 * Used from ItemEntityOrientationMixin; only the client render thread calls it.
 */
public final class ItemOrientationHandler {

    /** How fast the held look fades in and out (full fade takes 1 / this seconds). */
    private static final float FADE_PER_SECOND = 6f;
    /** How fast the held angle catches up with the camera. */
    private static final float FOLLOW_PER_SECOND = 14f;
    private static final float HOLD_Y_OFFSET = 0.15f;

    private static final class State {
        float weight;
        long lastMs;
    }

    private static final Map<Integer, State> STATES = new HashMap<>();
    private static float smoothedYaw;
    private static boolean hasYaw;
    private static long yawMs;

    private ItemOrientationHandler() {}

    /** Spin angle (radians) to use for this item this frame. {@code vanilla} is the normal one. */
    public static float spin(ItemEntity entity, float vanilla) {
        if (!DragThingsConfig.get().feel.holdOrientation) return vanilla;

        boolean held = (ItemDragHandler.isDragging() && entity == ItemDragHandler.getDraggedItem())
                || ItemDragHandler.isDraggingFollower(entity);
        State state = STATES.get(entity.getId());
        if (!held && state == null) return vanilla;

        long now = Util.getMillis();
        if (state == null) {
            if (STATES.size() > 64) STATES.clear();
            state = new State();
            state.lastMs = now;
            STATES.put(entity.getId(), state);
        }
        float dt = Math.min(0.1f, (now - state.lastMs) / 1000f);
        state.lastMs = now;
        state.weight = Math.max(0f, Math.min(1f, state.weight + (held ? 1f : -1f) * FADE_PER_SECOND * dt));
        if (!held && state.weight <= 0f) {
            STATES.remove(entity.getId());
            return vanilla;
        }

        float facing = followCamera(now);
        float t = state.weight * state.weight * (3f - 2f * state.weight); // smoothstep
        return vanilla + wrap(facing - vanilla) * t;
    }

    /**
     * Height (blocks) to subtract from the vanilla bob so a held item stays level.
     * Only the up-and-down wave is removed; the item keeps its average height.
     */
    public static float bobRemoval(ItemEntity entity, float partial) {
        if (!DragThingsConfig.get().feel.holdSteady) return 0f;
        State state = STATES.get(entity.getId());
        if (state == null) return 0f;
        float wave = (float) Math.sin((entity.getAge() + partial) / 10f + entity.bobOffs) * 0.1f;
        float t = state.weight * state.weight * (3f - 2f * state.weight);
        return (wave + HOLD_Y_OFFSET) * t;
    }

    /** Smoothed spin angle that turns the item's front toward the camera. */
    private static float followCamera(long now) {
        float cameraYaw = (float) Math.toRadians(Minecraft.getInstance().gameRenderer.getMainCamera().getYRot());
        float target = (float) Math.PI - cameraYaw;
        if (!hasYaw) {
            smoothedYaw = target;
            hasYaw = true;
        } else if (now != yawMs) {
            float dt = Math.min(0.1f, (now - yawMs) / 1000f);
            float k = 1f - (float) Math.exp(-FOLLOW_PER_SECOND * dt);
            smoothedYaw += wrap(target - smoothedYaw) * k;
        }
        yawMs = now;
        return smoothedYaw;
    }

    /** Wraps an angle difference into [-PI, PI] so it always takes the short way round. */
    private static float wrap(float angle) {
        float twoPi = (float) (Math.PI * 2);
        return angle - twoPi * (float) Math.floor((angle + Math.PI) / twoPi);
    }

    public static void clearAll() {
        STATES.clear();
        hasYaw = false;
    }
}
