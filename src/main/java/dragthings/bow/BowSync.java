package dragthings.bow;

import dragthings.network.BowPoseSyncPayload;
import dragthings.network.BowStatePayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** Owns every state/pose packet the dragged weapons send. */
final class BowSync {

    private BowSync() {}

    static void sendState(ServerPlayer player, int itemId, int state) {
        sendState(player, itemId, state, state == BowStatePayload.DRAWING ? BowHandler.cfg().overdrawTicks : 0);
    }

    static void sendState(ServerPlayer player, int itemId, int state, int param) {
        if (player != null && ServerPlayNetworking.canSend(player, BowStatePayload.TYPE)) {
            ServerPlayNetworking.send(player, new BowStatePayload(itemId, state, param));
        }
    }

    /** Re-sends the weapon's current state when an action was refused. */
    static void resync(ServerPlayer player, ItemEntity bow, BowState st) {
        int state;
        int param = 0;
        if (st.crossbow) {
            if (st.charged && st.drawing) { state = BowStatePayload.AIMING; }
            else if (st.charged) { state = BowStatePayload.CHARGED; }
            else if (st.drawing) {
                state = BowStatePayload.DRAWING;
                param = CrossbowController.loadTicks(st.level, bow.getItem(), BowHandler.cfg());
            }
            else if (st.arrow != null) { state = BowStatePayload.NOCKED; }
            else { state = BowStatePayload.EMPTY; }
        } else {
            state = st.drawing ? BowStatePayload.DRAWING
                    : st.arrow != null ? BowStatePayload.NOCKED : BowStatePayload.EMPTY;
            if (state == BowStatePayload.DRAWING) param = BowHandler.cfg().overdrawTicks;
        }
        sendState(player, bow.getId(), state, param);
    }

    /** Tells every other player who can see the owner how the weapon looks now. */
    static void relay(ServerPlayer owner, int itemId, BowState st) {
        int state;
        int ticks = 0;
        int denom = 20;
        if (st.crossbow) {
            ItemStack stack = st.level.getEntity(itemId) instanceof ItemEntity item
                    ? item.getItem() : ItemStack.EMPTY;
            denom = CrossbowController.loadTicks(st.level, stack, BowHandler.cfg());
            if (st.charged && st.drawing) state = BowPoseSyncPayload.AIMING;
            else if (st.charged) state = BowPoseSyncPayload.CHARGED;
            else if (st.drawing) {
                state = BowPoseSyncPayload.DRAWING;
                ticks = (int) Math.max(0, st.level.getGameTime() - st.drawStart);
            }
            else if (st.arrow != null) state = BowPoseSyncPayload.NOCKED;
            else state = BowPoseSyncPayload.EMPTY;
        } else {
            state = st.drawing ? BowPoseSyncPayload.DRAWING
                    : st.arrow != null ? BowPoseSyncPayload.NOCKED : BowPoseSyncPayload.EMPTY;
            ticks = st.drawing ? (int) Math.max(0, st.level.getGameTime() - st.drawStart) : 0;
        }
        if ((st.trident || st.simpleThrowable) && st.throwAt > 0) {
            state = BowPoseSyncPayload.THROWING;
            ticks = (int) Math.max(0, st.level.getGameTime() - (st.throwAt - ThrowableController.THROW_DELAY));
        }
        broadcast(owner, new BowPoseSyncPayload(owner.getId(), itemId, state, ticks, denom,
                (float) st.aim.x, (float) st.aim.y, (float) st.aim.z));
    }

    static void relayRemove(ServerPlayer owner, int itemId) {
        if (owner == null || owner.isRemoved()) return;
        broadcast(owner, new BowPoseSyncPayload(owner.getId(), itemId, BowPoseSyncPayload.NONE, 0, 0, 0f, 0f, 0f));
    }

    private static void broadcast(ServerPlayer owner, BowPoseSyncPayload payload) {
        if (owner == null) return;
        for (ServerPlayer other : PlayerLookup.tracking(owner)) {
            if (other != owner && ServerPlayNetworking.canSend(other, BowPoseSyncPayload.TYPE)) {
                ServerPlayNetworking.send(other, payload);
            }
        }
    }
}
