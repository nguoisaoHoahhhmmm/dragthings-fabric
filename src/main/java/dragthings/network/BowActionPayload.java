package dragthings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import static dragthings.Dragthings.MOD_ID;

/**
 * C2S packet: what the player does with a dragged bow.
 *
 * itemId : entity id of the dragged bow
 * action : START_DRAW, CANCEL_DRAW or FIRE
 * aim*   : unit vector the player is aiming along (only read for FIRE)
 */
public record BowActionPayload(int itemId, int action, float aimX, float aimY, float aimZ)
        implements CustomPacketPayload {

    public static final int START_DRAW = 0;
    public static final int CANCEL_DRAW = 1;
    public static final int FIRE = 2;

    public static final CustomPacketPayload.Type<BowActionPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "bow_action"));

    public static final StreamCodec<FriendlyByteBuf, BowActionPayload> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeInt(p.itemId);
                        buf.writeByte(p.action);
                        buf.writeFloat(p.aimX);
                        buf.writeFloat(p.aimY);
                        buf.writeFloat(p.aimZ);
                    },
                    buf -> new BowActionPayload(buf.readInt(), buf.readByte(),
                            buf.readFloat(), buf.readFloat(), buf.readFloat()));

    public static BowActionPayload simple(int itemId, int action) {
        return new BowActionPayload(itemId, action, 0f, 0f, 0f);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
