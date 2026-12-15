package dragthings.client.bow;

import dragthings.client.EatDrinkHandler;
import dragthings.client.ItemDragHandler;
import dragthings.network.BowActionPayload;
import dragthings.network.BowAimPayload;
import dragthings.network.BowStatePayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.Vec3;

/**
 * Client side of the dragged weapons.
 *
 * Flow: drag a weapon, bring ammo close if needed (the server nocks it and tells
 * us), press the draw key (shared with eat/drink, R by default), move the free
 * cursor to aim, left-click to shoot/throw/cast, let go of the key to relax.
 *
 * While aiming the camera is frozen and mouse movement moves a virtual cursor
 * instead (see BowAimMouseMixin). The shot direction is the camera ray through
 * that cursor, aimed at whatever the ray hits.
 *
 * The server owns the truth (nocked / drawing / power); this class mirrors it
 * from BowStatePayload and sends the player's intentions. The cursor lives in
 * {@link BowCursor}, the HUD in {@link BowHud} and the bobber tracking in
 * {@link FishingHookTracker}.
 */
public final class BowAimHandler {

    private BowAimHandler() {}

    /** Wind-up: the dragged weapon ends up at this fraction of its normal distance. */
    private static final double TRIDENT_PULL_RATIO = 0.35;
    /** Fishing rod: only a slight pull, so the rod never pokes into the player's face. */
    private static final double FISHING_PULL_RATIO = 0.82;
    /** Throw: the weapon is pushed out to this fraction of its normal distance before it leaves. */
    private static final double TRIDENT_THRUST_RATIO = 1.15;

    private static KeyMapping drawKey;
    private static final BowAimState STATE = new BowAimState();

    static BowAimState state() { return STATE; }

    static KeyMapping drawKey() { return drawKey; }

    public static void init() {
        // Same key as eating and drinking (R by default). Two bindings on one
        // key would block each other, and the two actions never overlap: eating
        // stops while anything is dragged, and drawing only works on a dragged weapon.
        drawKey = EatDrinkHandler.key();

        ClientPlayNetworking.registerGlobalReceiver(BowStatePayload.TYPE, (payload, context) ->
                context.client().execute(() -> onState(payload)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            reset();
            FishingHookTracker.clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(BowAimHandler::tick);
        HudRenderCallback.EVENT.register(BowHud::render);
    }

    // ── Queries used by the mixins ─────────────────────────────────────────

    /** True while the string is drawn: the camera is frozen and the cursor is free. */
    public static boolean isAiming() {
        // Cranking a fishing reel needs no cursor and must not freeze the camera.
        return STATE.drawing && !STATE.reeling && STATE.boundId >= 0 && (!STATE.crossbow || STATE.charged);
    }

    /**
     * True while this bobber is being reeled by a dragged rod. Vanilla fishing
     * hooks ignore position packets, so {@code FishingHookReelMixin} asks this
     * before following the server's reel movement.
     */
    public static boolean isReelingHook(FishingHook hook) {
        if (hook == null) return false;
        if (FishingHookTracker.contains(hook.getId())) return true;
        Minecraft mc = Minecraft.getInstance();
        return STATE.reeling && mc.player != null && hook.getPlayerOwner() == mc.player;
    }

    /** Another player's rod is reeling; follow its bobber as it slides in. */
    public static void followRemoteReel(int itemId, int hookId) {
        FishingHookTracker.followRemote(itemId, hookId);
    }

    /** That rod stopped reeling (or is gone); simulate its bobber normally again. */
    public static void stopRemoteReel(int itemId) {
        FishingHookTracker.stopRemote(itemId);
    }

    /**
     * How far from the player a dragged throw-weapon should be, as a multiple of its normal drag
     * distance: 1 normally, shorter while winding up, pushed out during the throwing swing.
     * Used for trident, simple throwables and the fishing rod (spring-like compress/release).
     */
    public static double throwReachScale(int itemId) {
        if ((!STATE.trident && !STATE.simpleThrowable && !STATE.fishing)
                || STATE.boundId < 0 || itemId != STATE.boundId) return 1.0;
        double pull = STATE.fishing ? FISHING_PULL_RATIO : TRIDENT_PULL_RATIO;
        if (STATE.swingTicks > 0) {
            double s = (BowAimState.TRIDENT_SWING - STATE.swingTicks + 1) / (double) BowAimState.TRIDENT_SWING;
            return pull + (TRIDENT_THRUST_RATIO - pull) * s;
        }
        if (!STATE.drawing) return 1.0;
        // Reeling keeps the rod at its normal distance; only a tiny tug on the line.
        if (STATE.fishing && STATE.reeling) return 1.0 + 0.015 * Math.sin(STATE.drawTicks * 0.6);
        double w = Math.min(1.0, STATE.drawTicks / (double) (STATE.fishing ? STATE.fishingCharge : BowAimState.TRIDENT_CHARGE));
        w = w * w * (3.0 - 2.0 * w); // ease-in-out: compress like a spring
        return 1.0 + (pull - 1.0) * w;
    }

    public static double tridentReachScale() { // compat
        return throwReachScale(STATE.boundId);
    }

    /** Mouse movement (raw pixels) that would have turned the camera. */
    public static void addMouseDelta(double dx, double dy) {
        BowCursor.addDelta(dx, dy);
    }

    /** The left mouse button was pressed while aiming: shoot (or cast a fishing bobber). */
    public static void onAttackClick() {
        if (!isAiming()) return;
        Minecraft mc = Minecraft.getInstance();
        ItemEntity bow = ItemDragHandler.getDraggedItem();
        if (bow == null || bow.getId() != STATE.boundId) return;
        // Reeling is key-hold based; a click would only make it jump.
        if (STATE.fishing && STATE.hooked) return;

        Vec3 aim = BowCursor.aimDirection(mc, bow.position());
        if ((STATE.trident || STATE.simpleThrowable) && STATE.drawTicks >= BowAimState.TRIDENT_CHARGE) {
            STATE.swingTicks = BowAimState.TRIDENT_SWING;
        }
        if (STATE.fishing && STATE.drawTicks >= STATE.fishingCharge) STATE.swingTicks = BowAimState.TRIDENT_SWING;
        if (ClientPlayNetworking.canSend(BowActionPayload.TYPE)) {
            ClientPlayNetworking.send(new BowActionPayload(STATE.boundId, BowActionPayload.FIRE,
                    (float) aim.x, (float) aim.y, (float) aim.z));
        }
        // The state stays "drawing" until the server answers, so a refused shot never desyncs.
    }

    // ── Server → client ────────────────────────────────────────────────────

    private static void onState(BowStatePayload p) {
        ItemEntity bow = ItemDragHandler.getDraggedItem();
        if (bow == null || bow.getId() != p.itemId()) return;
        STATE.boundId = p.itemId();

        switch (p.state()) {
            case BowStatePayload.EMPTY -> {
                STATE.nocked = false;
                STATE.drawing = false;
                STATE.hooked = false;
                STATE.reeling = false;
            }
            case BowStatePayload.NOCKED -> {
                STATE.nocked = true;
                STATE.drawing = false;
                STATE.hooked = p.param() > 0;
                STATE.reeling = false;
            }
            case BowStatePayload.DRAWING -> {
                if (!STATE.drawing) STATE.drawTicks = 0;
                STATE.nocked = true;
                STATE.drawing = true;
                STATE.reeling = false;
                if (p.param() > 0) {
                    if (bow.getItem().is(Items.FISHING_ROD)) STATE.fishingCharge = p.param();
                    else STATE.overdrawTicks = p.param();
                }
            }
            case BowStatePayload.REELING -> {
                if (!STATE.drawing) STATE.drawTicks = 0;
                STATE.nocked = true;
                STATE.hooked = true;
                STATE.drawing = true;
                STATE.reeling = true;
                BowCursor.reset();
            }
            case BowStatePayload.CHARGED -> {
                // Loaded. A key that is still held raises the crossbow right away (see tick).
                STATE.nocked = false;
                STATE.drawing = false;
                STATE.wasKeyDown = false;
            }
            case BowStatePayload.AIMING -> {
                STATE.nocked = false;
                STATE.drawing = true;
                // The cursor keeps its previous ready flag; it is created on first use.
            }
            case BowStatePayload.OVERDRAWN -> {
                STATE.nocked = false;
                STATE.drawing = false;
                STATE.overdrawFlash = 50;
            }
            default -> { }
        }
    }

    // ── Per tick ───────────────────────────────────────────────────────────

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            reset();
            return;
        }

        ItemEntity bow = ItemDragHandler.getDraggedItem();
        boolean down = drawKey.isDown();
        if (bow == null || !(bow.getItem().getItem() instanceof BowItem
                || bow.getItem().getItem() instanceof CrossbowItem
                || bow.getItem().getItem() instanceof TridentItem
                || bow.getItem().is(Items.FISHING_ROD)
                || ThrowableWeaponsClient.isSimpleThrowable(bow.getItem()))) {
            reset();
            STATE.wasKeyDown = down;
            return;
        }
        if (bow.getId() != STATE.boundId) {
            reset();
            STATE.boundId = bow.getId();
        }

        STATE.crossbow = bow.getItem().getItem() instanceof CrossbowItem;
        STATE.trident = bow.getItem().getItem() instanceof TridentItem;
        STATE.simpleThrowable = ThrowableWeaponsClient.isSimpleThrowable(bow.getItem());
        STATE.fishing = bow.getItem().is(Items.FISHING_ROD);
        if (STATE.trident || STATE.simpleThrowable || STATE.fishing) STATE.nocked = true; // no ammo pickup needed
        STATE.charged = STATE.crossbow && CrossbowItem.isCharged(bow.getItem());
        if (STATE.crossbow && !STATE.charged && STATE.drawing && STATE.drawTicks >= STATE.overdrawTicks) {
            // Loading finished on the server; wait for its CHARGED answer without restarting.
            STATE.drawing = false;
        }

        boolean canStart = STATE.charged ? !STATE.drawing : STATE.nocked && !STATE.drawing;
        if (down && (!STATE.wasKeyDown || STATE.charged) && canStart) {
            STATE.drawing = true;
            STATE.drawTicks = 0;
            BowCursor.reset();
            send(BowActionPayload.START_DRAW);
        } else if (!down && STATE.drawing) {
            STATE.drawing = false;
            STATE.reeling = false;
            send(BowActionPayload.CANCEL_DRAW);
        }

        if (STATE.drawing) STATE.drawTicks++;
        if (STATE.overdrawFlash > 0) STATE.overdrawFlash--;
        STATE.wasKeyDown = down;

        // Show the pose on the weapon itself, and tell the server so other players see it too.
        Vec3 aim = isAiming() && !STATE.fishing ? BowCursor.aimDirection(mc, bow.position()) : null;
        int poseState = STATE.reeling ? BowPose.REELING
                : STATE.drawing ? (STATE.charged ? BowPose.AIMING : BowPose.DRAWING)
                : STATE.nocked ? BowPose.NOCKED : STATE.charged ? BowPose.CHARGED : BowPose.EMPTY;
        int poseTicks = STATE.drawTicks;
        if (STATE.swingTicks > 0) {
            // The throwing swing: the arm snaps forward for a few ticks.
            poseState = BowPose.THROWING;
            poseTicks = BowAimState.TRIDENT_SWING - STATE.swingTicks;
            STATE.swingTicks--;
        }
        BowPose.setLocal(STATE.boundId, poseState, poseTicks,
                STATE.crossbow ? STATE.overdrawTicks : (STATE.trident || STATE.simpleThrowable)
                        ? BowAimState.TRIDENT_CHARGE : STATE.fishing ? STATE.fishingCharge : 20, aim);
        if (aim != null && STATE.drawTicks % 2 == 0 && ClientPlayNetworking.canSend(BowAimPayload.TYPE)) {
            ClientPlayNetworking.send(new BowAimPayload(STATE.boundId,
                    (float) aim.x, (float) aim.y, (float) aim.z));
        }
    }

    private static void send(int action) {
        if (STATE.boundId >= 0 && ClientPlayNetworking.canSend(BowActionPayload.TYPE)) {
            ClientPlayNetworking.send(BowActionPayload.simple(STATE.boundId, action));
        }
    }

    private static void reset() {
        if (STATE.boundId >= 0) BowPose.remove(STATE.boundId);
        STATE.reset();
        BowCursor.reset();
    }
}
