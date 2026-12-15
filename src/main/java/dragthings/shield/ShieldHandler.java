package dragthings.shield;

import dragthings.network.ShieldGuardPayload;
import dragthings.server.DragSessionRegistry;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server side of the dragged shield.
 *
 * Hold the key and the shield goes up in front of the player's face. While it
 * is up, any hit that comes from inside a cone around the player's look
 * direction is blocked and costs the shield durability. Hits from behind or
 * from the side still land.
 */
public final class ShieldHandler {

    private ShieldHandler() {}

    /** Half angle of the blocking cone, in degrees. */
    private static final double CONE_DEGREES = 60.0;
    private static final double CONE_COS = Math.cos(Math.toRadians(CONE_DEGREES));

    /** Player -> item entity id of the shield they hold up. */
    private static final Map<UUID, Integer> GUARD = new ConcurrentHashMap<>();
    /** Player -> game tick until which shield guard is disabled (axe hit). */
    private static final Map<UUID, Long> DISABLED_UNTIL = new ConcurrentHashMap<>();
    private static final int AXE_DISABLE_TICKS = 100; // 5 seconds, like vanilla

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ShieldGuardPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    if (player == null) return;
                    if (!payload.up()) {
                        GUARD.remove(player.getUUID(), payload.itemId());
                        return;
                    }
                    Long until = DISABLED_UNTIL.get(player.getUUID());
                    if (until != null && player.level().getGameTime() < until) return;
                    if (DragSessionRegistry.getOwned(payload.itemId(), player) == null) return;
                    if (!(player.level() instanceof ServerLevel level)) return;
                    if (!(level.getEntity(payload.itemId()) instanceof ItemEntity item)
                            || !(item.getItem().getItem() instanceof ShieldItem)) return;
                    GUARD.put(player.getUUID(), payload.itemId());
                }));

        ServerLivingEntityEvents.ALLOW_DAMAGE.register(ShieldHandler::allowDamage);
    }

    private static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer player)) return true;
        Integer id = GUARD.get(player.getUUID());
        if (id == null) return true;
        if (!(player.level() instanceof ServerLevel level)) return true;

        // The guard only counts while the shield is still dragged by this player.
        if (DragSessionRegistry.getOwned(id, player) == null
                || !(level.getEntity(id) instanceof ItemEntity item) || !item.isAlive()
                || !(item.getItem().getItem() instanceof ShieldItem)) {
            GUARD.remove(player.getUUID());
            return true;
        }

        if (source.is(DamageTypeTags.BYPASSES_SHIELD) || amount <= 0f) return true;
        Vec3 from = source.getSourcePosition();
        if (from == null) return true;

        Vec3 toSource = from.subtract(player.getEyePosition());
        if (toSource.lengthSqr() < 1.0e-6) return true;
        if (player.getLookAngle().dot(toSource.normalize()) < CONE_COS) return true;

        // Axe disables the raised dragged shield (vanilla-like): drop guard and apply cooldown.
        Entity attacker = source.getEntity();
        if (attacker instanceof LivingEntity living && living.getMainHandItem().getItem() instanceof AxeItem) {
            GUARD.remove(player.getUUID());
            DISABLED_UNTIL.put(player.getUUID(), level.getGameTime() + AXE_DISABLE_TICKS);
            level.playSound(null, item.getX(), item.getY(), item.getZ(),
                    SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1.0f, 0.8f + level.getRandom().nextFloat() * 0.4f);
            // Tell client to lower the visual guard.
            ServerPlayNetworking.send(player, new ShieldGuardPayload(id, false));
            // Let the hit go through (shield was disabled), like vanilla.
            return true;
        }

        level.playSound(null, item.getX(), item.getY(), item.getZ(),
                SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 0.8f + level.getRandom().nextFloat() * 0.4f);

        ItemStack worn = item.getItem().copy();
        worn.hurtAndBreak(Math.max(1, (int) Math.ceil(amount)), level, player, broken -> { });
        if (worn.isEmpty()) item.discard();
        else item.setItem(worn);
        return false;
    }
}
