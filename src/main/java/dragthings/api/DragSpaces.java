package dragthings.api;

import dragthings.Dragthings;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Routes position/raycast conversions through the registered
 * {@link DragSpaceAdapter}s.
 *
 * Public API: core client & server call these helpers. Without any
 * registered adapter every method returns the input unchanged
 * (identity).
 */
public final class DragSpaces {

    private DragSpaces() {}

    private static final List<DragSpaceAdapter> ADAPTERS = new ArrayList<>();

    public static void register(DragSpaceAdapter adapter) {
        if (adapter != null && !ADAPTERS.contains(adapter)) {
            ADAPTERS.add(adapter);
        }
    }

    public static boolean isEmpty() {
        return ADAPTERS.isEmpty();
    }

    /**
     * Raw → global. Returns the raw position when no adapter handles it.
     */
    public static Vec3 toGlobal(Level level, Vec3 raw) {
        for (DragSpaceAdapter adapter : ADAPTERS) {
            try {
                Vec3 global = adapter.toGlobal(level, raw);
                if (global != null) return global;
            } catch (RuntimeException e) {
                Dragthings.LOGGER.warn("DragSpaceAdapter threw while converting {} to global", raw, e);
            }
        }
        return raw;
    }

    /**
     * Global → raw for a drag target. Returns the global position when no
     * adapter handles it.
     */
    public static Vec3 toRaw(Level level, Vec3 global, Vec3 anchorRaw) {
        for (DragSpaceAdapter adapter : ADAPTERS) {
            try {
                Vec3 raw = adapter.toRaw(level, global, anchorRaw);
                if (raw != null) return raw;
            } catch (RuntimeException e) {
                Dragthings.LOGGER.warn("DragSpaceAdapter threw while converting {} to raw", global, e);
            }
        }
        return global;
    }

    /**
     * Global vector (velocity, direction) → raw vector at the anchor.
     */
    public static Vec3 toRawVector(Level level, Vec3 global, Vec3 anchorRaw) {
        for (DragSpaceAdapter adapter : ADAPTERS) {
            try {
                Vec3 raw = adapter.toRawVector(level, global, anchorRaw);
                if (raw != null) return raw;
            } catch (RuntimeException e) {
                Dragthings.LOGGER.warn("DragSpaceAdapter threw while converting vector {} to raw", global, e);
            }
        }
        return global;
    }

    /**
     * Extra items the raw AABB pickup search would miss.
     */
    public static List<ItemEntity> extraItems(Level level, Vec3 eye, Vec3 end, double range) {
        Set<Entity> seen = new LinkedHashSet<>();
        List<ItemEntity> out = new ArrayList<>();
        for (DragSpaceAdapter adapter : ADAPTERS) {
            try {
                for (ItemEntity item : adapter.extraItems(level, eye, end, range)) {
                    if (seen.add(item)) out.add(item);
                }
            } catch (RuntimeException e) {
                Dragthings.LOGGER.warn("DragSpaceAdapter threw while collecting extra items", e);
            }
        }
        return out;
    }

    /**
     * Extra living entities the raw AABB pickup search would miss.
     */
    public static List<LivingEntity> extraMobs(Level level, Vec3 eye, Vec3 end, double range) {
        Set<Entity> seen = new LinkedHashSet<>();
        List<LivingEntity> out = new ArrayList<>();
        for (DragSpaceAdapter adapter : ADAPTERS) {
            try {
                for (LivingEntity mob : adapter.extraMobs(level, eye, end, range)) {
                    if (seen.add(mob)) out.add(mob);
                }
            } catch (RuntimeException e) {
                Dragthings.LOGGER.warn("DragSpaceAdapter threw while collecting extra mobs", e);
            }
        }
        return out;
    }
}
