package dragthings.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import static dragthings.Dragthings.MOD_ID;

/**
 * C2S packet: sent when the player releases a painting, item frame or glow
 * item frame while aiming at a wall. The server uses the item's own
 * {@code useOn} so the whole vanilla placement rules (variant choice, custom
 * entity data, survival checks) still apply.
 *
 * Fields:
 *   entityId  — the ItemEntity being released
 *   blockPos  — the clicked support block (the wall)
 *   face      — the clicked face; the hanging entity goes in the air block
 *               adjacent to it
 */
public record PlaceHangingPayload(
        int       entityId,
        BlockPos  blockPos,
        Direction face
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PlaceHangingPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(MOD_ID, "place_hanging"));

    public static final StreamCodec<FriendlyByteBuf, PlaceHangingPayload> CODEC =
            StreamCodec.of(PlaceHangingPayload::write, PlaceHangingPayload::read);

    private static void write(FriendlyByteBuf buf, PlaceHangingPayload p) {
        buf.writeInt(p.entityId);
        buf.writeBlockPos(p.blockPos);
        buf.writeByte(p.face.ordinal());
    }

    private static PlaceHangingPayload read(FriendlyByteBuf buf) {
        int       entityId = buf.readInt();
        BlockPos  blockPos = buf.readBlockPos();
        int faceIndex      = buf.readByte() & 0xFF;
        Direction[] faces  = Direction.values();
        Direction face     = faceIndex < faces.length ? faces[faceIndex] : Direction.UP;
        return new PlaceHangingPayload(entityId, blockPos, face);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
