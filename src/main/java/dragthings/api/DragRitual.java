package dragthings.api;

import net.minecraft.resources.ResourceLocation;

/**
 * One addon behaviour attached to a dragged item or mob.
 *
 * Register an implementation once during mod initialisation:
 * <pre>{@code
 * DragThingsApi.registerRitual(new MyRitual());
 * }</pre>
 *
 * The ritual only starts when {@link #accepts(DragContext)} returns true. After
 * that, {@link #onTick(DragContext)} runs every server tick while the drag is
 * alive and {@link #onRelease(DragContext)} runs exactly once when it ends.
 */
public interface DragRitual {

    /** Namespaced id, unique across all addons. */
    ResourceLocation id();

    /** Return true to start this ritual for the current drag. */
    default boolean accepts(DragContext context) {
        return true;
    }

    /** Called once when the drag starts and this ritual accepted it. */
    default void onStart(DragContext context) {}

    /** Called every server tick while the drag is alive. */
    default void onTick(DragContext context) {}

    /** Called once when the drag ends, dies, disconnects or the server stops. */
    default void onRelease(DragContext context) {}
}
