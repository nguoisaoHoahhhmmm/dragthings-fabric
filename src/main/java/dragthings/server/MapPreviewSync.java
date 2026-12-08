package dragthings.server;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * A client only knows a map's pixels once the server has sent them, and the
 * server only does that for maps in an inventory or a frame. A map lying on the
 * ground would therefore preview as empty, so when a player starts dragging
 * one, send them its data once.
 */
public final class MapPreviewSync {

    private MapPreviewSync() {}

    public static void send(ServerPlayer player, ServerLevel level, ItemStack stack) {
        MapId id = stack.get(DataComponents.MAP_ID);
        if (id == null) return;

        MapItemSavedData data = level.getMapData(id);
        if (data == null) return;

        // Registers the player as someone "carrying" the map, which marks the
        // whole map as needing to be sent. The packet then holds all of it.
        data.tickCarriedBy(player, stack);
        Packet<?> packet = data.getUpdatePacket(id, player);
        if (packet != null) player.connection.send(packet);
    }
}
