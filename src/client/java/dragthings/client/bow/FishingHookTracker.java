package dragthings.client.bow;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Bobbers whose server position the client should accept.
 * Vanilla fishing hooks ignore position packets while bobbing, so the reel mixin
 * asks this tracker before following the server's reel movement.
 */
final class FishingHookTracker {

    private FishingHookTracker() {}

    private static final Set<Integer> REELED_HOOKS = new HashSet<>();
    /** Other players' rods that are reeling: rod item id -> bobber id. */
    private static final Map<Integer, Integer> REMOTE_REELS = new HashMap<>();

    static boolean contains(int hookId) {
        return REELED_HOOKS.contains(hookId);
    }

    /** Another player's rod is reeling; follow its bobber as it slides in. */
    static void followRemote(int itemId, int hookId) {
        Integer old = REMOTE_REELS.put(itemId, hookId);
        if (old != null && old != hookId) REELED_HOOKS.remove(old);
        if (hookId > 0) REELED_HOOKS.add(hookId);
    }

    /** That rod stopped reeling (or is gone); simulate its bobber normally again. */
    static void stopRemote(int itemId) {
        Integer old = REMOTE_REELS.remove(itemId);
        if (old != null) REELED_HOOKS.remove(old);
    }

    static void clear() {
        REELED_HOOKS.clear();
        REMOTE_REELS.clear();
    }
}
