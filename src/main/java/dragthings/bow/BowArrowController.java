package dragthings.bow;

import dragthings.network.BowStatePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

/** Draw / fire / overdraw logic for a regular bow. */
final class BowArrowController {

    private BowArrowController() {}

    static void startDraw(ServerPlayer player, ServerLevel level, ItemEntity bow, BowState st) {
        if (st.arrow == null || st.drawing) {
            BowSync.resync(player, bow, st);
            return;
        }
        st.drawing = true;
        st.drawStart = level.getGameTime();
        st.aim = Vec3.ZERO;
        level.playSound(null, bow.getX(), bow.getY(), bow.getZ(),
                SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.PLAYERS, 0.6f, 1.0f);
        BowSync.sendState(player, bow.getId(), BowStatePayload.DRAWING);
        BowSync.relay(player, bow.getId(), st);
    }

    static void fire(ServerPlayer player, ServerLevel level, ItemEntity bow, BowState st, Vec3 aimRaw) {
        var c = BowHandler.cfg();
        if (!st.drawing || st.arrow == null) {
            BowSync.resync(player, bow, st);
            return;
        }

        long now = level.getGameTime();
        if (BowHandler.fireOnCooldown(player, now, c)) return;

        if (!dragthings.server.DragValidation.finite(aimRaw) || aimRaw.lengthSqr() < 1.0e-6) return;
        Vec3 aim = aimRaw.normalize();
        // The camera is frozen while aiming, so a believable aim stays inside the view.
        if (player.getLookAngle().dot(aim) < Math.cos(Math.toRadians(c.maxAimAngle))) {
            BowSync.sendState(player, bow.getId(), BowStatePayload.DRAWING);
            return;
        }

        int drawTicks = (int) (now - st.drawStart);
        float power = BowItem.getPowerForTime(drawTicks);
        if (power < c.minPower) { // too short: ignore the click, keep drawing
            BowSync.sendState(player, bow.getId(), BowStatePayload.DRAWING);
            return;
        }

        ItemStack bowStack = bow.getItem();
        ItemStack ammo = st.arrow;
        ArrowItem arrowItem = ammo.getItem() instanceof ArrowItem a ? a : (ArrowItem) Items.ARROW;
        AbstractArrow arrow = arrowItem.createArrow(level, ammo, player, bowStack);

        Vec3 origin = bow.position().add(aim.scale(0.4));
        arrow.setPos(origin.x, origin.y, origin.z);
        if (power >= 1.0f) arrow.setCritArrow(true);

        int powerLevel = BowItems.enchLevel(level, bowStack, Enchantments.POWER);
        if (powerLevel > 0) arrow.setBaseDamage(arrow.getBaseDamage() + 0.5D * (double) powerLevel + 0.5D);
        int punch = BowItems.enchLevel(level, bowStack, Enchantments.PUNCH);
        if (punch > 0) setKnockback(arrow, punch);
        int flame = BowItems.enchLevel(level, bowStack, Enchantments.FLAME);
        if (flame > 0) arrow.igniteForSeconds(100.0F);

        boolean infinity = BowItems.enchLevel(level, bowStack, Enchantments.INFINITY) > 0 || player.hasInfiniteMaterials();
        if (infinity) arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;

        // Also runs the bow's enchantment effects (Flame and friends) and adds the entity.
        arrow.shoot(aim.x, aim.y, aim.z,
                power * 3.0f * (float) c.velocityMultiplier, (float) c.inaccuracy);
        level.addFreshEntity(arrow);

        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS, 1.0f,
                1.0f / (level.getRandom().nextFloat() * 0.4f + 1.2f) + power * 0.5f);

        st.drawing = false;
        st.nockBlockedUntil = now + 10;
        BowHandler.markFired(player, now);
        if (infinity) {
            // Infinity: first nock consumed one arrow from ground, but shots don't consume it.
            BowSync.sendState(player, bow.getId(), BowStatePayload.NOCKED);
        } else {
            st.arrow = null;
            BowSync.sendState(player, bow.getId(), BowStatePayload.EMPTY);
        }
        BowSync.relay(player, bow.getId(), st);

        if (c.damageBow) BowItems.wear(player, level, bow);
    }

    /** Held too long: the arrow slips out and the bow has to be nocked again. */
    static void pushOut(ServerPlayer player, ItemEntity bow, BowState st) {
        if (st.crossbow) return; // crossbows don't overdraw
        ItemStack arrow = st.arrow;
        st.arrow = null;
        st.drawing = false;
        st.nockBlockedUntil = st.level.getGameTime() + 40;
        if (arrow != null) BowItems.dropArrow(st.level, bow.position(), arrow, 0.12);

        st.level.playSound(null, bow.getX(), bow.getY(), bow.getZ(),
                SoundEvents.CROSSBOW_LOADING_START, SoundSource.PLAYERS, 0.8f, 0.7f);
        BowSync.sendState(player, bow.getId(), BowStatePayload.OVERDRAWN);
        BowSync.relay(player, bow.getId(), st);
    }

    static void cancel(ServerPlayer player, ItemEntity bow, BowState st) {
        if (!st.drawing) return;
        st.drawing = false;
        BowSync.sendState(player, bow.getId(), BowStatePayload.NOCKED);
        BowSync.relay(player, bow.getId(), st);
    }

    private static void setKnockback(AbstractArrow arrow, int knockback) {
        try {
            java.lang.reflect.Method m = AbstractArrow.class.getDeclaredMethod("setKnockback", int.class);
            m.setAccessible(true);
            m.invoke(arrow, knockback);
        } catch (ReflectiveOperationException ignored) {
            // no-op if mapping differs
        }
    }
}
