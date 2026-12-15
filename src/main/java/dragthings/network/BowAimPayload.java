package dragthings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import static dragthings.Dragthings.MOD_ID;

/**
 * C2S packet: where the player is aiming the drawn bow, sent a few times a
 * second so the server can show the pose to other players. It carries no
 * authority: the shot itself is validated when the FIRE action arrives.
 */
public record BowAimPayload(int itemId, float aimX, float aimY, float aimZ)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<BowAimPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "bow_aim"));

    public static final StreamCodec<FriendlyByteBuf, BowAimPayload> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeInt(p.itemId);
                        buf.writeFloat(p.aimX);
                        buf.writeFloat(p.aimY);
                        buf.writeFloat(p.aimZ);
                    },
                    buf -> new BowAimPayload(buf.readInt(), buf.readFloat(), buf.readFloat(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
