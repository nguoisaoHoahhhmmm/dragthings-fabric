package dragthings.bow;

import dragthings.api.DragSpaces;
import dragthings.network.BowStatePayload;
import dragthings.server.DragSessionRegistry;
import dragthings.server.DragTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Nocking arrows and returning ammo to the ground when a drag ends. */
final class BowAmmoController {

    private BowAmmoController() {}

    /** Looks for the closest arrow (or crossbow rocket) around the dragged weapon. */
    static void tryNock(ServerPlayer player, ItemEntity bow, BowState st) {
        if (st.crossbow && st.charged) return;
        double nockRadius = BowHandler.cfg().nockRadius;
        ItemEntity best = null;
        double bestDist = Double.MAX_VALUE;
        Set<Integer> seen = new HashSet<>();
        // Raw space first (entities in the same sub-level), then global
        // space (entities in other sub-levels, visible only via pose).
        AABB box = bow.getBoundingBox().inflate(nockRadius);
        for (ItemEntity e : st.level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (seen.add(e.getId()) && isNockable(e, st)
                    && e != bow && e.isAlive()
                    && DragSessionRegistry.get(e.getId()) == null) {
                double d = e.distanceToSqr(bow);
                if (d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
        }
        Vec3 bowGlobal = DragSpaces.toGlobal(st.level, bow.position());
        AABB globalBox = new AABB(bowGlobal, bowGlobal).inflate(nockRadius);
        for (ItemEntity e : st.level.getEntitiesOfClass(ItemEntity.class, globalBox)) {
            if (seen.add(e.getId()) && isNockable(e, st)
                    && e != bow && e.isAlive()
                    && DragSessionRegistry.get(e.getId()) == null) {
                double d = e.distanceToSqr(bowGlobal);
                if (d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
        }
        if (best == null) return;
        ItemStack stack = best.getItem();
        st.arrow = stack.copyWithCount(1);
        ItemStack rest = stack.copy();
        rest.shrink(1);
        if (rest.isEmpty()) best.discard();
        else best.setItem(rest);

        st.level.playSound(null, bow.getX(), bow.getY(), bow.getZ(),
                SoundEvents.CROSSBOW_LOADING_END, SoundSource.PLAYERS, 0.8f, 1.2f);
        BowSync.sendState(player, bow.getId(), BowStatePayload.NOCKED);
        BowSync.relay(player, bow.getId(), st);
    }

    /** Whether the entity is a nockable arrow/rocket for this bow state. */
    private static boolean isNockable(ItemEntity e, BowState st) {
        ItemStack s = e.getItem();
        if (st.crossbow) {
            return s.is(ItemTags.ARROWS) || s.is(Items.FIREWORK_ROCKET);
        }
        return s.is(ItemTags.ARROWS) && !s.is(DragTags.UNDRAGGABLE_ITEMS);
    }

    /** Gives the nocked arrow back if its bow is gone or the drag ended without a hook. */
    static void recover(BowState st, Entity bow) {
        if (st.arrow == null) return;
        if (st.crossbow && st.charged) return;
        Vec3 pos = bow != null ? bow.position() : st.lastPos;
        BowItems.dropArrow(st.level, pos, st.arrow, 0.0);
        st.arrow = null;
        st.charged = false;
    }
}
