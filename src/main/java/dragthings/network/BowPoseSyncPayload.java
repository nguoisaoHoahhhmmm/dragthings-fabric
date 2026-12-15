package dragthings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import static dragthings.Dragthings.MOD_ID;

/**
 * S2C packet: how another player's dragged bow looks right now.
 *
 * state     : NONE (forget this weapon), EMPTY, NOCKED (arrow on the string), DRAWING (bow drawn /
 *             crossbow loading), CHARGED (crossbow loaded), AIMING (loaded crossbow raised),
 *             THROWING (trident swing) or REELING (fishing rod crank)
 * drawTicks : how long the string has been drawn (only for DRAWING)
 * param     : ticks that count as a full draw (20 for a bow, the load time for a crossbow);
 *             for REELING it is the bobber entity id, so clients can follow the bobber in
 * aim*      : unit vector the bow points along (zero when not known yet)
 */
public record BowPoseSyncPayload(int playerId, int itemId, int state, int drawTicks, int param,
                                 float aimX, float aimY, float aimZ)
        implements CustomPacketPayload {

    public static final int NONE = -1;
    public static final int EMPTY = 0;
    public static final int NOCKED = 1;
    public static final int DRAWING = 2;
    public static final int CHARGED = 4;
    public static final int AIMING = 5;
    public static final int THROWING = 6;
    public static final int REELING = 7;

    public static final CustomPacketPayload.Type<BowPoseSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "bow_pose"));

    public static final StreamCodec<FriendlyByteBuf, BowPoseSyncPayload> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeInt(p.playerId);
                        buf.writeInt(p.itemId);
                        buf.writeByte(p.state);
                        buf.writeShort(Math.min(p.drawTicks, Short.MAX_VALUE));
                        buf.writeShort(Math.min(p.param, Short.MAX_VALUE));
                        buf.writeFloat(p.aimX);
                        buf.writeFloat(p.aimY);
                        buf.writeFloat(p.aimZ);
                    },
                    buf -> new BowPoseSyncPayload(buf.readInt(), buf.readInt(), buf.readByte(),
                            buf.readShort(), buf.readShort(), buf.readFloat(), buf.readFloat(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
