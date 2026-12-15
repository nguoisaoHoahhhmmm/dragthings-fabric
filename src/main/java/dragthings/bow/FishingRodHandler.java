package dragthings.bow;

import dragthings.config.GameplayConfig;
import dragthings.config.RitualConfig;
import dragthings.network.BowActionPayload;
import dragthings.network.BowPoseSyncPayload;
import dragthings.network.BowStatePayload;
import dragthings.server.DragSession;
import dragthings.server.DragSessionRegistry;
import dragthings.server.DragValidation;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server side of the dragged fishing rod.
 *
 * Flow mirrors the bow: hold the draw key to wind up, left-click to cast the
 * bobber in the aimed direction. A bobber that is already out is reeled back in
 * gradually while the key is held (release it to stop), and the line is fully
 * retrieved once the bobber reaches the player. This uses a real vanilla
 * {@link FishingHook}, so everything it normally does still works: it hooks
 * items and mobs, pulls them toward the player and can fish in water.
 *
 * Vanilla discards a bobber whose owner is not holding the rod item. While the
 * rod is being dragged it is an item entity, not a held stack, so
 * {@code FishingHookKeepMixin} keeps the bobber alive for the drag session.
 */
public final class FishingRodHandler {

    private FishingRodHandler() {}

    private static final Map<Integer, State> STATES = new ConcurrentHashMap<>();

    private static RitualConfig.Fishing cfg() { return GameplayConfig.rituals().fishing; }
    private static RitualConfig.Bow bowCfg() { return GameplayConfig.rituals().bow; }

    /** How close (blocks) the bobber gets before the line is fully retrieved. */
    private static final double REEL_FINISH_DISTANCE = 1.6;

    private static final class State {
        final ServerLevel level;
        final UUID owner;
        int hookId;
        boolean drawing;
        /** The key is held and an existing bobber is coming back in. */
        boolean reeling;
        long drawStart;
        long cooldownUntil;
        Vec3 lastPos;

        State(ServerLevel level, UUID owner, Vec3 pos) {
            this.level = level;
            this.owner = owner;
            this.lastPos = pos;
        }
    }

    public static boolean accepts(ItemStack stack) {
        return cfg().enabled && stack.is(Items.FISHING_ROD);
    }

    /** True while this player is dragging a fishing rod (used by the FishingHook mixin). */
    public static boolean isDraggingRod(Player player) {
        return player != null && DragSessionRegistry.hasRitual(player.getUUID(), "fishing");
    }

    public static void onStartDrag(DragSession session, ItemEntity rod) {
        STATES.put(session.entityId(), new State(session.level(), session.owner(), rod.position()));
    }

    /** The drag ended: the bobber must not stay behind. */
    public static void onRelease(DragSession session) {
        State st = STATES.remove(session.entityId());
        if (st != null) discardHook(st);
        relayRemove(session.player(), session.entityId());
    }

    /** Called every server tick; drops bobbers whose rod or player is gone. */
    public static void tick() {
        if (STATES.isEmpty()) return;
        RitualConfig.Fishing c = cfg();

        for (Map.Entry<Integer, State> entry : new ArrayList<>(STATES.entrySet())) {
            int id = entry.getKey();
            State st = entry.getValue();

            DragSession session = DragSessionRegistry.get(id);
            if (session == null) {
                STATES.remove(id);
                discardHook(st);
                continue;
            }
            if (!(st.level.getEntity(id) instanceof ItemEntity rod) || !rod.isAlive()) {
                STATES.remove(id);
                discardHook(st);
                continue;
            }
            st.lastPos = rod.position();

            ServerPlayer player = session.player();
            if (player == null || player.isRemoved()) continue;
            // Nothing to watch until a bobber has been cast.
            if (st.hookId <= 0) {
                st.reeling = false;
                continue;
            }

            Entity entity = st.level.getEntity(st.hookId);
            if (!(entity instanceof FishingHook hook) || !hook.isAlive()
                    || hook.distanceToSqr(player) > c.maxDistance * c.maxDistance) {
                if (entity instanceof FishingHook hook) hook.discard();
                st.hookId = 0;
                st.reeling = false;
                st.drawing = false;
                sendState(player, id, BowStatePayload.NOCKED, 0);
                relayRemove(player, id);
                continue;
            }

            // Holding the key drags the bobber toward the player a little every tick.
            if (st.reeling) {
                reelStep(player, rod, st, hook, c);
                // Other clients cannot see a bobber move through position packets, so tell
                // them which bobber is reeling and keep the crank animation ticking.
                if (st.reeling && st.level.getGameTime() % 2 == 0) {
                    int ticks = (int) Math.max(0, st.level.getGameTime() - st.drawStart);
                    relayPose(player, rod.getId(), BowPoseSyncPayload.REELING, ticks, hook.getId());
                }
            }
        }
    }

    /** Routed here by {@link BowHandler} when the item has no bow state (i.e. it is a fishing rod). */
    public static void onAction(ServerPlayer player, ServerLevel level, ItemEntity rod, BowActionPayload payload) {
        State st = STATES.get(payload.itemId());
        if (st == null || !st.owner.equals(player.getUUID())) return;

        switch (payload.action()) {
            case BowActionPayload.START_DRAW -> startWindup(player, rod, st);
            case BowActionPayload.CANCEL_DRAW -> cancel(player, rod, st);
            case BowActionPayload.FIRE -> fire(player, level, rod, st,
                    new Vec3(payload.aimX(), payload.aimY(), payload.aimZ()));
            default -> { }
        }
    }

    private static void startWindup(ServerPlayer player, ItemEntity rod, State st) {
        if (st.drawing) return;
        st.drawing = true;
        st.drawStart = st.level.getGameTime();

        // A bobber that is already out is reeled in while the key is held.
        FishingHook hook = liveHook(st);
        if (hook != null) {
            st.reeling = true;
            sendState(player, rod.getId(), BowStatePayload.REELING, 1);
            relayPose(player, rod.getId(), BowPoseSyncPayload.REELING, 0, hook.getId());
            return;
        }

        st.reeling = false;
        sendState(player, rod.getId(), BowStatePayload.DRAWING, cfg().windupTicks);
    }

    private static void cancel(ServerPlayer player, ItemEntity rod, State st) {
        if (!st.drawing && !st.reeling) return;
        st.drawing = false;
        st.reeling = false;
        sendState(player, rod.getId(), BowStatePayload.NOCKED, st.hookId > 0 ? 1 : 0);
        relayRemove(player, rod.getId());
    }

    private static void fire(ServerPlayer player, ServerLevel level, ItemEntity rod,
                             State st, Vec3 aimRaw) {
        // While a bobber is out the key alone reels; a click must not yank it in instantly.
        if (st.reeling || liveHook(st) != null) {
            sendState(player, rod.getId(), BowStatePayload.NOCKED, 1);
            return;
        }
        if (!st.drawing) {
            sendState(player, rod.getId(), BowStatePayload.NOCKED, 0);
            return;
        }
        RitualConfig.Fishing c = cfg();
        long now = level.getGameTime();
        if (now < st.cooldownUntil) {
            sendState(player, rod.getId(), BowStatePayload.DRAWING, c.windupTicks);
            return;
        }
        if (now - st.drawStart < c.windupTicks) {
            sendState(player, rod.getId(), BowStatePayload.DRAWING, c.windupTicks);
            return;
        }
        if (!DragValidation.finite(aimRaw) || aimRaw.lengthSqr() < 1.0e-6) return;
        Vec3 aim = aimRaw.normalize();
        if (player.getLookAngle().dot(aim) < Math.cos(Math.toRadians(bowCfg().maxAimAngle))) {
            sendState(player, rod.getId(), BowStatePayload.DRAWING, c.windupTicks);
            return;
        }

        st.drawing = false;
        st.reeling = false;
        st.cooldownUntil = now + c.cooldownTicks;

        cast(player, level, rod, st, aim);
        sendState(player, rod.getId(), BowStatePayload.NOCKED, st.hookId > 0 ? 1 : 0);
    }

    private static void cast(ServerPlayer player, ServerLevel level, ItemEntity rod, State st, Vec3 aim) {
        RitualConfig.Fishing c = cfg();
        ItemStack stack = rod.getItem();
        int luck = EnchantmentHelper.getFishingLuckBonus(level, stack, player);
        int speed = (int) (EnchantmentHelper.getFishingTimeReduction(level, stack, player) * 20.0f);

        FishingHook hook = new FishingHook(player, level, luck, speed);
        // spawn a little ahead of the rod (global frame) so the bobber cannot hook its own rod;
        // the rod's raw position may be far away if it lives in a sub-level.
        Vec3 rodGlobal = dragthings.api.DragSpaces.toGlobal(level, rod.position());
        Vec3 origin = rodGlobal.add(aim.scale(0.75));
        hook.setPos(origin.x, origin.y, origin.z);
        hook.shoot(aim.x, aim.y, aim.z, (float) c.castSpeed, (float) c.inaccuracy);
        level.addFreshEntity(hook);
        st.hookId = hook.getId();

        level.playSound(null, rod.getX(), rod.getY(), rod.getZ(), SoundEvents.FISHING_BOBBER_THROW,
                SoundSource.NEUTRAL, 0.5f, 0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));
    }

    /** One tick of reeling: the bobber (and whatever it holds) slides toward the player. */
    private static void reelStep(ServerPlayer player, ItemEntity rod, State st,
                                 FishingHook hook, RitualConfig.Fishing c) {
        Vec3 target = player.getEyePosition().subtract(0, 0.35, 0);
        Vec3 to = target.subtract(hook.position());
        double dist = to.length();
        double step = Math.max(0.05, c.reelSpeed);

        if (dist <= Math.max(REEL_FINISH_DISTANCE, step * 2.0)) {
            finishReel(player, rod, st, hook, c);
            return;
        }

        Vec3 next = hook.position().add(to.scale(step / dist));
        hook.setPos(next.x, next.y, next.z);
        hook.setDeltaMovement(Vec3.ZERO);
        hook.hurtMarked = true;
        // Fishing hooks only sync every few ticks by default; force a position packet per tick
        // so the client-side bobber follows the reel instead of jumping once in a while.
        hook.hasImpulse = true;

        // Whatever is on the hook comes along, so items and mobs are towed in too.
        Entity caught = hook.getHookedIn();
        if (caught != null && c.reelStrength > 0) {
            Vec3 toward = target.subtract(dragthings.api.DragSpaces.toGlobal(st.level, caught.position()));
            double len = toward.length();
            if (len > 1.0e-4) {
                caught.setDeltaMovement(caught.getDeltaMovement().add(toward.scale(c.reelStrength / len)));
                caught.hurtMarked = true;
            }
        }
    }

    /** The bobber reached the player: take the catch and put the rod away. */
    private static void finishReel(ServerPlayer player, ItemEntity rod, State st,
                                   FishingHook hook, RitualConfig.Fishing c) {
        st.reeling = false;
        st.drawing = false;
        st.hookId = 0;
        int result = hook.retrieve(rod.getItem());
        if (hook.isAlive()) hook.discard(); // never leave an untracked bobber behind
        if (c.damageRod && result > 0) wear(player, st.level, rod, result);

        st.level.playSound(null, rod.getX(), rod.getY(), rod.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE,
                SoundSource.NEUTRAL, 1.0f, 0.4f / (st.level.getRandom().nextFloat() * 0.4f + 0.8f));
        sendState(player, rod.getId(), BowStatePayload.NOCKED, 0);
        relayRemove(player, rod.getId());
    }

    private static void wear(ServerPlayer player, ServerLevel level, ItemEntity rod, int amount) {
        ItemStack worn = rod.getItem().copy();
        worn.hurtAndBreak(amount, level, player, broken -> { });
        if (worn.isEmpty()) {
            level.playSound(null, rod.getX(), rod.getY(), rod.getZ(), SoundEvents.ITEM_BREAK,
                    SoundSource.PLAYERS, 0.8f, 0.8f + level.getRandom().nextFloat() * 0.4f);
            rod.discard();
        } else {
            rod.setItem(worn);
        }
    }

    private static FishingHook liveHook(State st) {
        if (st.hookId > 0 && st.level.getEntity(st.hookId) instanceof FishingHook hook && hook.isAlive()) {
            return hook;
        }
        st.hookId = 0;
        return null;
    }

    private static void discardHook(State st) {
        if (st == null) return;
        if (st.hookId > 0 && st.level.getEntity(st.hookId) instanceof FishingHook hook) {
            hook.discard();
        }
        st.hookId = 0;
    }

    private static void sendState(ServerPlayer player, int itemId, int state, int param) {
        if (player != null && ServerPlayNetworking.canSend(player, BowStatePayload.TYPE)) {
            ServerPlayNetworking.send(player, new BowStatePayload(itemId, state, param));
        }
    }

    /** Shows the crank to everyone else who can see the owner. param = bobber id while reeling. */
    private static void relayPose(ServerPlayer owner, int itemId, int state, int ticks, int param) {
        if (owner == null || owner.isRemoved()) return;
        BowPoseSyncPayload payload = new BowPoseSyncPayload(owner.getId(), itemId, state, ticks, param,
                0f, 0f, 0f);
        for (ServerPlayer other : PlayerLookup.tracking(owner)) {
            if (other != owner && ServerPlayNetworking.canSend(other, BowPoseSyncPayload.TYPE)) {
                ServerPlayNetworking.send(other, payload);
            }
        }
    }

    private static void relayRemove(ServerPlayer owner, int itemId) {
        relayPose(owner, itemId, BowPoseSyncPayload.NONE, 0, 0);
    }
}
