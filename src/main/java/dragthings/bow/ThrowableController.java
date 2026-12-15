package dragthings.bow;

import dragthings.network.BowStatePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;

/** Wind-up and throw logic for tridents and simple throwable items. */
final class ThrowableController {

    private ThrowableController() {}

    /** Ticks the trident must be wound up before a throw counts (vanilla uses 10). */
    static final int MIN_CHARGE = 10;
    /** Ticks between the click and the projectile leaving the hand: the arm swings forward meanwhile. */
    static final int THROW_DELAY = 3;
    private static final float TRIDENT_SPEED = 2.5f;

    static void start(ServerPlayer player, ServerLevel level, ItemEntity bow, BowState st) {
        // Riptide launches the thrower and needs water or rain: not supported while dragging.
        if (st.throwAt > 0 || st.drawing
                || (st.trident && EnchantmentHelper.getTridentSpinAttackStrength(bow.getItem(), player) > 0f)) {
            BowSync.resync(player, bow, st);
            return;
        }
        st.drawing = true;
        st.drawStart = level.getGameTime();
        st.aim = Vec3.ZERO;
        BowSync.sendState(player, bow.getId(), BowStatePayload.DRAWING);
        BowSync.relay(player, bow.getId(), st);
    }

    /** The click: start the swing. The projectile itself leaves a few ticks later (see tick). */
    static void fire(ServerPlayer player, ServerLevel level, ItemEntity bow, BowState st, Vec3 aimRaw) {
        var c = BowHandler.cfg();
        if (st.throwAt > 0) return;
        if (!st.drawing) {
            BowSync.resync(player, bow, st);
            return;
        }
        long now = level.getGameTime();
        if (BowHandler.fireOnCooldown(player, now, c)) return;

        if (!dragthings.server.DragValidation.finite(aimRaw) || aimRaw.lengthSqr() < 1.0e-6) return;
        Vec3 aim = aimRaw.normalize();
        if (player.getLookAngle().dot(aim) < Math.cos(Math.toRadians(c.maxAimAngle))
                || now - st.drawStart < MIN_CHARGE) {
            BowSync.sendState(player, bow.getId(), BowStatePayload.DRAWING); // too early: keep winding up
            return;
        }

        st.throwAt = now + THROW_DELAY;
        st.throwAim = aim;
        BowHandler.markFired(player, now);
        BowSync.relay(player, bow.getId(), st); // other players see the arm swing
    }

    /** The swing is over: the projectile flies. */
    static void completeThrow(ServerPlayer player, ServerLevel level, ItemEntity bow, BowState st) {
        var c = BowHandler.cfg();
        Vec3 aim = st.throwAim != null ? st.throwAim : player.getLookAngle();
        st.throwAt = 0;
        st.throwAim = null;
        st.drawing = false;

        ItemStack thrown = bow.getItem().copyWithCount(1);
        if (st.simpleThrowable) {
            ItemStack thrownStack = bow.getItem().copyWithCount(1);
            // consume one item from the dragged stack
            ItemStack remaining = bow.getItem().copy();
            remaining.shrink(1);
            if (remaining.isEmpty()) {
                bow.discard();
            } else {
                bow.setItem(remaining);
            }

            Vec3 origin = bow.position().add(aim.scale(0.4));
            boolean thrownOk = ProjectileThrowHandler.throwOne(level, player, thrownStack, origin, aim,
                    (float) c.velocityMultiplier, (float) c.inaccuracy);
            if (!thrownOk) {
                // refund item if throw couldn't happen (e.g. ender eye outside overworld / no stronghold)
                BowItems.dropArrow(level, origin, thrownStack, 0.0);
            }

            BowSync.sendState(player, bow.getId(), BowStatePayload.EMPTY);
            if (bow.isAlive() && !bow.getItem().isEmpty()) {
                BowSync.relay(player, bow.getId(), st);
            }
            return;
        }

        if (c.damageBow) thrown.hurtAndBreak(1, level, player, broken -> { });
        if (thrown.isEmpty()) {
            level.playSound(null, bow.getX(), bow.getY(), bow.getZ(), SoundEvents.ITEM_BREAK,
                    SoundSource.PLAYERS, 0.8f, 0.8f + level.getRandom().nextFloat() * 0.4f);
            bow.discard();
            return;
        }

        Vec3 origin = bow.position().add(aim.scale(0.4));
        ThrownTrident trident = new ThrownTrident(level, player, thrown);
        trident.setPos(origin.x, origin.y, origin.z);
        if (player.hasInfiniteMaterials()) trident.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        trident.shoot(aim.x, aim.y, aim.z, TRIDENT_SPEED * (float) c.velocityMultiplier, (float) c.inaccuracy);
        level.addFreshEntity(trident);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.TRIDENT_THROW.value(),
                SoundSource.PLAYERS, 1.0f, 1.0f);

        BowSync.sendState(player, bow.getId(), BowStatePayload.EMPTY);
        bow.discard(); // the trident is in the air now; the drag session cleans up by itself
    }

    static void cancel(ServerPlayer player, ItemEntity bow, BowState st) {
        if (st.throwAt > 0) return; // the swing cannot be taken back
        if (!st.drawing) return;
        st.drawing = false;
        BowSync.sendState(player, bow.getId(), BowStatePayload.NOCKED);
        BowSync.relay(player, bow.getId(), st);
    }
}
