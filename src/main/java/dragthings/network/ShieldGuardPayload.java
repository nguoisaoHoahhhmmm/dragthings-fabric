package dragthings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import static dragthings.Dragthings.MOD_ID;

/**
 * C2S packet: the player raised or lowered the dragged shield (hold R).
 * The direction it blocks is always the player's own look direction, so
 * nothing about aim is sent.
 */
public record ShieldGuardPayload(int itemId, boolean up) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ShieldGuardPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "shield_guard"));

    public static final StreamCodec<FriendlyByteBuf, ShieldGuardPayload> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeInt(p.itemId);
                        buf.writeBoolean(p.up);
                    },
                    buf -> new ShieldGuardPayload(buf.readInt(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
