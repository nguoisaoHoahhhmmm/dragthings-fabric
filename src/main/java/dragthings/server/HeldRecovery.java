package dragthings.server;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/**
 * Makes sure nothing stays frozen by a drag that never got to finish:
 *  - when the server stops, every active drag is released normally
 *  - an entity that loads with a {@link HeldMarker} note is put back to normal
 *    (it was saved mid-drag by a crash or a chunk unload)
 */
public final class HeldRecovery {

    private HeldRecovery() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STOPPING.register(server ->
                DragSessionRegistry.releaseEverything(DragRitualSupport::release));

        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> HeldMarker.recover(entity));
    }
}
