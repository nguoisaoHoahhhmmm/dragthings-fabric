package dragthings.server;

import dragthings.Dragthings;
import dragthings.api.DragSpaces;
import dragthings.config.PhysicsConfig;
import dragthings.config.GameplayConfig;
import dragthings.network.DragItemPayload;
import dragthings.tool.DragToolHandler;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server handling for DragItemPayload: position sync while dragging, ritual
 * registration, weapon-swing damage, tool interaction, and release.
 */
public final class DragItemHandler {

    private DragItemHandler() {}

    private static final Map<Integer, Integer> hitCooldown = new ConcurrentHashMap<>();

    private static PhysicsConfig.Combat combat() { return GameplayConfig.physics().combat; }

    private static boolean isWeapon(ItemStack s) {
        return s.getItem() instanceof SwordItem
                || s.getItem() instanceof AxeItem
                || s.getItem() instanceof TridentItem;
    }

    /** Called every server tick by ServerTickHandler. */
    public static void tickCooldowns() {
        hitCooldown.replaceAll((id, ticks) -> ticks - 1);
        hitCooldown.values().removeIf(ticks -> ticks <= 0);
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(DragItemPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    if (player == null || !(player.level() instanceof ServerLevel level)) return;

                    Entity entity = level.getEntity(payload.entityId());
                    if (!(entity instanceof ItemEntity item)) return;

                    if (payload.isDragging()) handleDrag(player, level, item, payload);
                    else handleRelease(player, item, payload);
                }));

        // A disconnect never sends the release packet. Drop every session
        // owned by that player before their items are left floating.
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                DragSessionRegistry.releaseAll(handler.player.getUUID(), DragRitualSupport::release));
    }

    private static void handleDrag(ServerPlayer player, ServerLevel level,
                                   ItemEntity item, DragItemPayload payload) {
        int id = payload.entityId();
        Vec3 requested = new Vec3(payload.x(), payload.y(), payload.z());
        DragSession session = DragSessionRegistry.getOwned(id, player);

        if (session == null) {
            // Somebody else is already dragging this entity: never take it.
            if (DragSessionRegistry.get(id) != null) return;

            double itemDistSq = player.distanceToSqr(item.position());
            if (itemDistSq > DragConstants.maxDragDistanceSq()) {
                Dragthings.LOGGER.warn("Player {} tried to drag item too far ({} blocks²)",
                        player.getName().getString(), (int) itemDistSq);
                return;
            }

            // Datapack / server tag: this item cannot be grabbed at all.
            if (item.getItem().is(DragTags.UNDRAGGABLE_ITEMS)) return;

            session = DragSessionRegistry.start(player, id, DragSession.Kind.ITEM, level, item);
            if (session == null) return;

            // The first packet carries a (0,0,0) placeholder, so keep the
            // item at its server position and only remember original state.
            item.setUnlimitedLifetime();
            DragRitualSupport.register(session, player, level, item, payload.isSneaking());
            return;
        }

        if (!DragValidation.validMove(player, requested, session)) {
            Dragthings.LOGGER.warn("Rejected invalid drag packet from {} for item #{}",
                    player.getName().getString(), id);
            return;
        }
        session.setLastServerPos(requested);

        item.setPos(requested.x, requested.y, requested.z);
        item.setNoGravity(true);
        item.noPhysics = true;
        item.setDeltaMovement(0, 0, 0);
        item.setPickUpDelay(5);

        // Weapon swing damage
        Vec3 newPos = item.position();
        Vec3 prevPos = session.takeSwingPos(newPos);
        if (prevPos != null && combat().enabled && isWeapon(item.getItem())) {
            swingDamage(level, player, newPos, prevPos);
        }

        // Tool interaction: per-tool mining speed, sneak-gated actions, etc.
        DragToolHandler.handle(level, player, item, newPos, prevPos, payload.isSneaking());
    }

    private static void swingDamage(ServerLevel sl, ServerPlayer player, Vec3 newPos, Vec3 prevPos) {
        double moved = newPos.distanceTo(prevPos);
        if (moved < combat().minSwingDistance) return;

        Vec3 dir = newPos.subtract(prevPos).normalize();
        for (LivingEntity target : swingTargets(sl, newPos)) {
            // A dragged weapon can hit mobs AND other players. Only the owner
            // is exempt, so you cannot damage yourself with your own swing.
            if (target == player || hitCooldown.containsKey(target.getId())) continue;
            // Claim mods protect pets and villagers through this event.
            if (net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.invoker().interact(
                    player, sl, net.minecraft.world.InteractionHand.MAIN_HAND, target, null)
                    != net.minecraft.world.InteractionResult.PASS) continue;

            float dmg = combat().baseDamage * (float) Math.min(combat().maxMultiplier, moved / combat().minSwingDistance);
            target.hurt(player.damageSources().playerAttack(player), dmg);
            target.knockback(0.4, -dir.x, -dir.z);
            hitCooldown.put(target.getId(), combat().hitCooldownTicks);
            sl.sendParticles(ParticleTypes.CRIT, target.getX(),
                    target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    8, 0.2, 0.2, 0.2, 0.05);
            sl.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG,
                    SoundSource.PLAYERS, 0.8f, 1f);
        }
    }

    /**
     * Targets near the swung position, in both raw (same sub-level) and
     * global space, deduped by entity id.
     */
    private static List<LivingEntity> swingTargets(ServerLevel sl, Vec3 pos) {
        List<LivingEntity> targets = new ArrayList<>(sl.getEntitiesOfClass(LivingEntity.class,
                new AABB(pos, pos).inflate(combat().hitRadius)));

        Vec3 globalPos = DragSpaces.toGlobal(sl, pos);
        AABB globalBox = new AABB(globalPos, globalPos).inflate(combat().hitRadius);
        Set<Integer> seen = new HashSet<>();
        for (LivingEntity target : targets) seen.add(target.getId());
        for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, globalBox)) {
            if (seen.add(target.getId())) targets.add(target);
        }
        return targets;
    }

    private static void handleRelease(ServerPlayer player, ItemEntity item, DragItemPayload payload) {
        int id = payload.entityId();
        DragSession session = DragSessionRegistry.getOwned(id, player);
        if (session == null) return;

        try {
            DragRitualSupport.release(session);
            // Restores noGravity/noPhysics and the item's original lifetime.
            DragSessionRegistry.release(id);
        } finally {
            // Even if a cleanup step fails, the throw itself must still happen.
            item.setDeltaMovement(DragValidation.clampThrow(
                    new Vec3(payload.vx(), payload.vy(), payload.vz())));
            item.hurtMarked = true;
            item.setPickUpDelay(10);
        }
    }

    /** Used by placement/eating when the item disappears without a release packet. */
    public static void cleanupWithoutThrow(ServerPlayer player, int entityId) {
        DragSession session = DragSessionRegistry.getOwned(entityId, player);
        if (session == null) return;
        DragRitualSupport.release(session);
        DragSessionRegistry.release(entityId);
    }
}
