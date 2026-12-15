package dragthings.bow;

import dragthings.config.GameplayConfig;
import dragthings.config.RitualConfig;
import dragthings.network.BowActionPayload;
import dragthings.network.BowAimPayload;
import dragthings.server.DragSession;
import dragthings.server.DragSessionRegistry;
import dragthings.server.DragValidation;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server side entry point for dragged weapons.
 *
 * It owns the per-weapon state and routes every client intention to one of
 * three controllers:
 *   - {@link BowArrowController} for a regular bow
 *   - {@link CrossbowController} for a crossbow
 *   - {@link ThrowableController} for a trident or a simple throwable item
 * Nocking/refunds live in {@link BowAmmoController}, packets in {@link BowSync}.
 *
 * A weapon is registered as the "bow" ritual of its drag session, so every way
 * a drag can end (release, death, disconnect, dimension change, server stop)
 * goes through {@link #onRelease} and the nocked arrow is given back.
 */
public final class BowHandler {

    private BowHandler() {}

    private static final Map<Integer, BowState> STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_FIRE = new ConcurrentHashMap<>();

    static RitualConfig.Bow cfg() { return GameplayConfig.rituals().bow; }

    static BowState state(int itemId) { return STATES.get(itemId); }

    static boolean fireOnCooldown(ServerPlayer player, long now, RitualConfig.Bow c) {
        Long last = LAST_FIRE.get(player.getUUID());
        return last != null && now - last < c.fireCooldownTicks;
    }

    static void markFired(ServerPlayer player, long now) {
        LAST_FIRE.put(player.getUUID(), now);
    }

    // ── Hooks used by DragRitualSupport / ServerTickHandler ────────────────

    public static boolean accepts(ItemStack stack) {
        return cfg().enabled && (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem
                || stack.getItem() instanceof TridentItem || ProjectileThrowHandler.accepts(stack));
    }

    public static void onStartDrag(DragSession session, ItemEntity item) {
        BowState st = new BowState(session.level(), session.owner(), item.position());
        st.crossbow = item.getItem().getItem() instanceof CrossbowItem;
        st.trident = item.getItem().getItem() instanceof TridentItem;
        st.simpleThrowable = ProjectileThrowHandler.accepts(item.getItem());
        st.charged = st.crossbow && CrossbowItem.isCharged(item.getItem());
        if (st.charged) {
            ChargedProjectiles charged = item.getItem().get(DataComponents.CHARGED_PROJECTILES);
            if (charged != null && !charged.isEmpty()) {
                st.arrow = charged.getItems().get(0).copyWithCount(1);
            }
        }
        STATES.put(session.entityId(), st);
    }

    /** Called whenever the drag ends: the nocked arrow goes back to the ground. */
    public static void onRelease(DragSession session) {
        BowState st = STATES.remove(session.entityId());
        if (st == null) return;
        BowAmmoController.recover(st, session.level().getEntity(session.entityId()));
        BowSync.relayRemove(session.player(), session.entityId());
    }

    public static void register() {
        registerAimReceiver();
        ServerPlayNetworking.registerGlobalReceiver(BowActionPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    if (player == null || !(player.level() instanceof ServerLevel level)) return;

                    DragSession session = DragSessionRegistry.getOwned(payload.itemId(), player);
                    BowState st = STATES.get(payload.itemId());
                    if (session == null) return;
                    if (!(level.getEntity(payload.itemId()) instanceof ItemEntity item) || !item.isAlive()) return;
                    if (st == null) {
                        // Not a bow: the same C2S flow also drives a dragged fishing rod.
                        FishingRodHandler.onAction(player, level, item, payload);
                        return;
                    }

                    switch (payload.action()) {
                        case BowActionPayload.START_DRAW -> startDraw(player, level, item, st);
                        case BowActionPayload.CANCEL_DRAW -> cancelDraw(player, item, st);
                        case BowActionPayload.FIRE -> fire(player, level, item, st,
                                new Vec3(payload.aimX(), payload.aimY(), payload.aimZ()));
                        default -> { }
                    }
                }));
    }

    private static void registerAimReceiver() {
        ServerPlayNetworking.registerGlobalReceiver(BowAimPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    if (player == null) return;
                    BowState st = STATES.get(payload.itemId());
                    if (st == null || !st.drawing || !st.owner.equals(player.getUUID())) return;

                    Vec3 aim = new Vec3(payload.aimX(), payload.aimY(), payload.aimZ());
                    if (!DragValidation.finite(aim) || aim.lengthSqr() < 1.0e-6) return;
                    st.aim = aim.normalize();

                    long now = st.level.getGameTime();
                    if (now - st.lastRelay >= 2) {
                        st.lastRelay = now;
                        BowSync.relay(player, payload.itemId(), st);
                    }
                }));
    }

    /** Called every server tick. */
    public static void tick() {
        if (STATES.isEmpty()) return;
        RitualConfig.Bow c = cfg();

        for (Map.Entry<Integer, BowState> entry : new ArrayList<>(STATES.entrySet())) {
            int id = entry.getKey();
            BowState st = entry.getValue();

            DragSession session = DragSessionRegistry.get(id);
            if (session == null) {
                // The drag ended without the ritual hook running: never lose the arrow.
                STATES.remove(id);
                BowAmmoController.recover(st, null);
                continue;
            }
            if (!(st.level.getEntity(id) instanceof ItemEntity item) || !item.isAlive()) continue;
            st.lastPos = item.position();
            long now = st.level.getGameTime();

            if ((st.trident || st.simpleThrowable) && st.throwAt > 0) {
                if (now >= st.throwAt) ThrowableController.completeThrow(session.player(), st.level, item, st);
                continue;
            }

            if (st.drawing) {
                if (st.crossbow) {
                    if (now - st.drawStart >= CrossbowController.loadTicks(st.level, item.getItem(), c)) {
                        CrossbowController.finishLoad(session.player(), item, st);
                    }
                } else if (!st.trident && now - st.drawStart > c.overdrawTicks) {
                    BowArrowController.pushOut(session.player(), item, st);
                }
            } else if (!st.trident && st.arrow == null && now >= st.nockBlockedUntil
                    && now % Math.max(1, c.nockCheckTicks) == 0) {
                BowAmmoController.tryNock(session.player(), item, st);
            }
        }
    }

    // ── Action routing ─────────────────────────────────────────────────────

    private static void startDraw(ServerPlayer player, ServerLevel level, ItemEntity item, BowState st) {
        if (st.trident || st.simpleThrowable) {
            ThrowableController.start(player, level, item, st);
        } else if (st.crossbow) {
            CrossbowController.startDraw(player, level, item, st);
        } else {
            BowArrowController.startDraw(player, level, item, st);
        }
    }

    private static void cancelDraw(ServerPlayer player, ItemEntity item, BowState st) {
        if (st.trident || st.simpleThrowable) {
            ThrowableController.cancel(player, item, st);
        } else if (st.crossbow) {
            CrossbowController.cancel(player, item, st);
        } else {
            BowArrowController.cancel(player, item, st);
        }
    }

    private static void fire(ServerPlayer player, ServerLevel level, ItemEntity item,
                             BowState st, Vec3 aim) {
        if (st.trident || st.simpleThrowable) {
            ThrowableController.fire(player, level, item, st, aim);
        } else if (st.crossbow) {
            CrossbowController.fire(player, level, item, st, aim);
        } else {
            BowArrowController.fire(player, level, item, st, aim);
        }
    }
}
