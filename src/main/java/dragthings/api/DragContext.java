package dragthings.api;

import dragthings.server.DragSession;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A snapshot of one drag, passed to {@link DragRitual} callbacks.
 *
 * {@code entity} may be null when a release/tick happens after the dragged
 * entity disappeared; {@link #position()} then falls back to the last position
 * the server accepted.
 */
public record DragContext(DragSession session, Entity entity, ItemStack stack, boolean sneaking) {

    public DragContext {
        stack = stack == null ? ItemStack.EMPTY : stack;
    }

    public ServerPlayer player() { return session.player(); }

    public ServerLevel level() { return session.level(); }

    public int entityId() { return session.entityId(); }

    public boolean isItem() { return entity instanceof ItemEntity; }

    /** The dragged item entity, or null when this drag is a mob. */
    public ItemEntity item() { return entity instanceof ItemEntity item ? item : null; }

    public Vec3 position() {
        return entity != null ? entity.position() : session.lastServerPos();
    }

    /**
     * The position in global (world) space. Correct even when the drag
     * lives inside a sub-level (raw coordinates would be extreme there).
     */
    public Vec3 globalPosition() {
        return dragthings.api.DragSpaces.toGlobal(level(), position());
    }
}
