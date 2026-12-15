package dragthings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import static dragthings.Dragthings.MOD_ID;

/**
 * S2C packet: the server's truth about a dragged bow, sent to its owner only.
 *
 * state : EMPTY (no arrow), NOCKED, DRAWING (bow drawn / crossbow loading), OVERDRAWN (arrow was
 *         pushed out), CHARGED (crossbow loaded), AIMING (loaded crossbow raised) or REELING
 *         (fishing rod: the bobber is coming back in while the key is held)
 * param : for DRAWING, the number of ticks the bow takes to slip, the crossbow to load or the rod
 *         to wind up (0 otherwise); for NOCKED, 1 while a fishing bobber is out
 */
public record BowStatePayload(int itemId, int state, int param) implements CustomPacketPayload {

    public static final int EMPTY = 0;
    public static final int NOCKED = 1;
    public static final int DRAWING = 2;
    public static final int OVERDRAWN = 3;
    public static final int CHARGED = 4;
    public static final int AIMING = 5;
    /** Fishing rod only: the bobber is being reeled in. */
    public static final int REELING = 6;

    public static final CustomPacketPayload.Type<BowStatePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "bow_state"));

    public static final StreamCodec<FriendlyByteBuf, BowStatePayload> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeInt(p.itemId);
                        buf.writeByte(p.state);
                        buf.writeInt(p.param);
                    },
                    buf -> new BowStatePayload(buf.readInt(), buf.readByte(), buf.readInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
