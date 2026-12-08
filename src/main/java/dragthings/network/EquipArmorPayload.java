package dragthings.network;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client -> server: wear the armor piece lying in the world as this item entity. */
public record EquipArmorPayload(int entityId) implements CustomPacketPayload {

    public static final Type<EquipArmorPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("dragthings", "equip_armor"));

    public static final StreamCodec<io.netty.buffer.ByteBuf, EquipArmorPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(EquipArmorPayload::new, EquipArmorPayload::entityId);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
