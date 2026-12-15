package dragthings.bow;

import dragthings.config.RitualConfig;
import dragthings.network.BowStatePayload;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Loading and firing logic for a dragged crossbow. */
final class CrossbowController {

    private CrossbowController() {}

    static int loadTicks(ServerLevel level, ItemStack crossbow, RitualConfig.Bow c) {
        int quick = BowItems.enchLevel(level, crossbow, Enchantments.QUICK_CHARGE);
        return Math.max(5, c.crossbowLoadTicks - 5 * quick);
    }

    static void startDraw(ServerPlayer player, ServerLevel level, ItemEntity bow, BowState st) {
        if (st.charged) {
            if (st.drawing) return;
            st.drawing = true;
            st.aim = Vec3.ZERO;
            BowSync.sendState(player, bow.getId(), BowStatePayload.AIMING);
            BowSync.relay(player, bow.getId(), st);
            return;
        }
        if (st.arrow == null || st.drawing) {
            BowSync.resync(player, bow, st);
            return;
        }
        st.drawing = true;
        st.drawStart = level.getGameTime();
        st.aim = Vec3.ZERO;
        level.playSound(null, bow.getX(), bow.getY(), bow.getZ(),
                SoundEvents.CROSSBOW_LOADING_START, SoundSource.PLAYERS, 0.6f, 1.0f);
        BowSync.sendState(player, bow.getId(), BowStatePayload.DRAWING,
                loadTicks(level, bow.getItem(), BowHandler.cfg()));
        BowSync.relay(player, bow.getId(), st);
    }

    static void finishLoad(ServerPlayer player, ItemEntity bow, BowState st) {
        if (!st.crossbow || !st.drawing || st.charged || st.arrow == null) return;
        ItemStack loaded = bow.getItem().copy();
        loaded.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(List.of(st.arrow.copyWithCount(1))));
        bow.setItem(loaded);
        st.charged = true;
        st.drawing = false;
        st.level.playSound(null, bow.getX(), bow.getY(), bow.getZ(),
                SoundEvents.CROSSBOW_LOADING_END, SoundSource.PLAYERS, 1.0f, 1.0f);
        BowSync.sendState(player, bow.getId(), BowStatePayload.CHARGED);
        BowSync.relay(player, bow.getId(), st);
    }

    static void fire(ServerPlayer player, ServerLevel level, ItemEntity bow, BowState st, Vec3 aimRaw) {
        var c = BowHandler.cfg();
        if (!st.charged || st.arrow == null) {
            BowSync.resync(player, bow, st);
            return;
        }
        long now = level.getGameTime();
        if (BowHandler.fireOnCooldown(player, now, c)) return;
        if (!dragthings.server.DragValidation.finite(aimRaw) || aimRaw.lengthSqr() < 1.0e-6) return;
        Vec3 aim = aimRaw.normalize();
        if (player.getLookAngle().dot(aim) < Math.cos(Math.toRadians(c.maxAimAngle))) {
            BowSync.sendState(player, bow.getId(), BowStatePayload.AIMING);
            return;
        }

        ItemStack bowStack = bow.getItem();
        ItemStack ammo = st.arrow;
        Vec3 origin = bow.position().add(aim.scale(0.4));
        int multishot = BowItems.enchLevel(level, bowStack, Enchantments.MULTISHOT);
        int shots = (!ammo.is(Items.FIREWORK_ROCKET) && multishot > 0) ? 3 : 1;
        for (int i = 0; i < shots; i++) {
            float angle = shots == 1 ? 0f : (i == 0 ? -10f : (i == 1 ? 0f : 10f));
            Vec3 dir = shots == 1 ? aim : rotateY(aim, angle);
            if (ammo.is(Items.FIREWORK_ROCKET)) {
                net.minecraft.world.entity.projectile.FireworkRocketEntity rocket =
                        new net.minecraft.world.entity.projectile.FireworkRocketEntity(level,
                                ammo.copyWithCount(1), origin.x, origin.y, origin.z, true);
                rocket.shoot(dir.x, dir.y, dir.z, 1.6f * (float) c.velocityMultiplier, (float) c.inaccuracy);
                level.addFreshEntity(rocket);
            } else {
                ArrowItem arrowItem = ammo.getItem() instanceof ArrowItem a ? a : (ArrowItem) Items.ARROW;
                AbstractArrow arrow = arrowItem.createArrow(level, ammo.copyWithCount(1), player, bowStack);
                arrow.setPos(origin.x, origin.y, origin.z);
                int pierce = BowItems.enchLevel(level, bowStack, Enchantments.PIERCING);
                if (pierce > 0) setPierceLevel(arrow, (byte) pierce);
                if (player.hasInfiniteMaterials() || shots > 1) arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
                arrow.shoot(dir.x, dir.y, dir.z, 3.15f * (float) c.velocityMultiplier, (float) c.inaccuracy);
                level.addFreshEntity(arrow);
            }
        }
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.CROSSBOW_SHOOT,
                SoundSource.PLAYERS, 1.0f, 1.0f / (level.getRandom().nextFloat() * 0.4f + 1.2f) + 0.5f);

        ItemStack unloaded = bow.getItem().copy();
        unloaded.remove(DataComponents.CHARGED_PROJECTILES);
        bow.setItem(unloaded);
        st.arrow = null;
        st.charged = false;
        st.drawing = false;
        st.aiming = false;
        st.nockBlockedUntil = now + 10;
        BowHandler.markFired(player, now);
        BowSync.sendState(player, bow.getId(), BowStatePayload.EMPTY);
        BowSync.relay(player, bow.getId(), st);

        if (c.damageBow) BowItems.wear(player, level, bow);
    }

    static void cancel(ServerPlayer player, ItemEntity bow, BowState st) {
        if (!st.drawing) return;
        st.drawing = false;
        if (st.charged) {
            st.aiming = false;
            BowSync.sendState(player, bow.getId(), BowStatePayload.CHARGED);
        } else {
            // loading cancelled: give the captured ammo back
            if (st.arrow != null) {
                BowItems.dropArrow(st.level, bow.position(), st.arrow, 0.0);
                st.arrow = null;
            }
            BowSync.sendState(player, bow.getId(), BowStatePayload.EMPTY);
        }
        BowSync.relay(player, bow.getId(), st);
    }

    private static Vec3 rotateY(Vec3 v, float degrees) {
        double rad = Math.toRadians(degrees);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        return new Vec3(v.x * cos - v.z * sin, v.y, v.x * sin + v.z * cos).normalize();
    }

    private static void setPierceLevel(AbstractArrow arrow, byte pierce) {
        try {
            java.lang.reflect.Method m = AbstractArrow.class.getDeclaredMethod("setPierceLevel", byte.class);
            m.setAccessible(true);
            m.invoke(arrow, pierce);
        } catch (ReflectiveOperationException ignored) {
            // no-op if mapping differs
        }
    }
}
