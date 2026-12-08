package dragthings.server;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * Leaves a note on an entity while it is being dragged, using ordinary entity
 * tags (which are saved with the entity).
 *
 * A drag changes flags that are SAVED to disk (no AI, no gravity, invulnerable,
 * unlimited item lifetime). If the server crashes or the chunk unloads mid-drag,
 * nothing runs the normal release, so the mob or item would stay frozen forever.
 * The note records the original values, and {@link #recover} puts them back
 * the next time the entity loads.
 */
public final class HeldMarker {

    private static final String PREFIX = "dragthings_";
    private static final String HELD = PREFIX + "held";
    private static final String NO_GRAVITY = PREFIX + "o_nograv";
    private static final String NO_AI = PREFIX + "o_noai";
    private static final String INVULNERABLE = PREFIX + "o_invuln";
    private static final String AGE = PREFIX + "o_age:";

    private HeldMarker() {}

    public static void mark(Entity entity, boolean noGravity, boolean noAi,
                            boolean invulnerable, int itemAge) {
        entity.addTag(HELD);
        if (noGravity) entity.addTag(NO_GRAVITY);
        if (noAi) entity.addTag(NO_AI);
        if (invulnerable) entity.addTag(INVULNERABLE);
        if (entity instanceof ItemEntity) entity.addTag(AGE + itemAge);
    }

    /** Removes the note without touching the entity's flags (a normal release did that). */
    public static void clear(Entity entity) {
        if (!entity.getTags().contains(HELD)) return;
        // getTags() is a live view: copy it first, or removing while looping throws
        // ConcurrentModificationException and aborts the release halfway.
        for (String tag : new java.util.ArrayList<>(entity.getTags())) {
            if (tag.startsWith(PREFIX)) entity.removeTag(tag);
        }
    }

    /** Puts the original flags back on an entity that was saved mid-drag. */
    public static void recover(Entity entity) {
        if (!entity.getTags().contains(HELD)) return;

        boolean noGravity = entity.getTags().contains(NO_GRAVITY);
        boolean noAi = entity.getTags().contains(NO_AI);
        boolean invulnerable = entity.getTags().contains(INVULNERABLE);
        Integer age = null;
        for (String tag : new java.util.ArrayList<>(entity.getTags())) {
            if (tag.startsWith(AGE)) {
                try { age = Integer.parseInt(tag.substring(AGE.length())); }
                catch (NumberFormatException ignored) { }
            }
        }

        entity.setNoGravity(noGravity);
        entity.noPhysics = false;
        if (entity instanceof Mob mob) mob.setNoAi(noAi);
        if (entity instanceof net.minecraft.world.entity.LivingEntity) entity.setInvulnerable(invulnerable);
        if (entity instanceof ItemEntity item && age != null) item.age = age;

        clear(entity);
    }
}
