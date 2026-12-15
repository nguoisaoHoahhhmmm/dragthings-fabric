package dragthings.api;

import dragthings.server.DragSession;
import dragthings.server.DragSessionRegistry;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.function.Predicate;

/**
 * Public entry point for Drag Things addons.
 *
 * Call these methods from your mod initializer after Fabric has loaded the
 * Drag Things classes. Everything is optional; addons can register only the
 * hooks they need.
 */
public final class DragThingsApi {

    /** Bumped whenever the addon API changes in a backwards-incompatible way. */
    public static final int API_VERSION = 2;

    private DragThingsApi() {}

    /** Adds a behaviour that starts/ticks/stops with an individual drag. */
    public static void registerRitual(DragRitual ritual) {
        DragRitualRegistry.register(ritual);
    }

    /** Registers a space (sub-level) adapter, e.g. for Sable sub-levels. */
    public static void registerDragSpace(DragSpaceAdapter adapter) {
        DragSpaces.register(adapter);
    }

    /**
     * Makes a custom item throwable with the mod's drag aim flow.
     *
     * @param accepts  item predicate, also used by the client for animations
     * @param handler  spawns the projectile; return false to refund the item
     */
    public static void registerThrowable(Predicate<ItemStack> accepts, ThrowableHandler handler) {
        ThrowableRegistry.register(accepts, handler);
    }

    /** Snapshot of every drag currently active on this server. */
    public static Collection<DragSession> activeDrags() {
        return DragSessionRegistry.activeSessions();
    }
}
