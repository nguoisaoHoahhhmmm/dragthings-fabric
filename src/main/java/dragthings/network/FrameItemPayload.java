package dragthings.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import static dragthings.Dragthings.MOD_ID;

/**
 * C2S packet: sent when the player releases a dragged item while aiming at an
 * empty item frame, to put one item into it.
 *
 * Fields:
 *   entityId       — the ItemEntity being released
 *   frameEntityId  — the item frame the player is aiming at
 */
public record FrameItemPayload(
        int entityId,
        int frameEntityId
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<FrameItemPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(MOD_ID, "frame_item"));

    public static final StreamCodec<FriendlyByteBuf, FrameItemPayload> CODEC =
            StreamCodec.of(FrameItemPayload::write, FrameItemPayload::read);

    private static void write(FriendlyByteBuf buf, FrameItemPayload p) {
        buf.writeInt(p.entityId);
        buf.writeInt(p.frameEntityId);
    }

    private static FrameItemPayload read(FriendlyByteBuf buf) {
        return new FrameItemPayload(buf.readInt(), buf.readInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
