package dragthings.api;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Converts between the raw entity coordinates used by Drag Things and the
 * global (world/render) coordinates used by the client raycasts, pickup and
 * projectile spawn.
 *
 * An adapter returns {@code null} from a method to say "I do not handle this"
 * (the core then falls back to the raw/global value unchanged). Without any
 * registered adapter, all conversions are identity.
 */
public interface DragSpaceAdapter {

    /**
     * Raw → global. Return null if this adapter cannot handle the raw position.
     */
    Vec3 toGlobal(Level level, Vec3 raw);

    /**
     * Global → raw for a drag target. {@code anchorRaw} is the entity's
     * current raw position; it is used to find the sub-level. Return null if
     * no conversion is needed.
     */
    Vec3 toRaw(Level level, Vec3 global, Vec3 anchorRaw);

    /**
     * Global vector (velocity, direction) → raw vector at {@code anchorRaw}.
     * Return null if no conversion is needed.
     */
    Vec3 toRawVector(Level level, Vec3 global, Vec3 anchorRaw);

    /**
     * Extra items the default raw AABB pickup search would miss (entities
     * living inside a sub-level plot).
     */
    default List<ItemEntity> extraItems(Level level, Vec3 eye, Vec3 end, double range) {
        return List.of();
    }

    /**
     * Extra living entities the default raw AABB pickup search would miss.
     */
    default List<LivingEntity> extraMobs(Level level, Vec3 eye, Vec3 end, double range) {
        return List.of();
    }
}
