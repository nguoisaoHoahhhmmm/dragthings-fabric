package dragthings.ritual.trade;

import dragthings.ritual.VillagerTradeRitual;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.entity.npc.AbstractVillager;

/** Cleanup hooks so a remembered trade never leaves a slip or absorbed items behind. */
public final class TradeEvents {

    private TradeEvents() {}

    public static void register() {
        // A villager saved while holding a slip (crash, stop mid-trade) loses it on load.
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof AbstractVillager villager
                    && TradeSlip.isSlip(villager.getMainHandItem())
                    && TradeMemory.get(villager.getUUID()) == null) {
                TradeSlip.clear(villager);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                VillagerTradeRitual.endAllFor(server, handler.player.getUUID()));

        ServerLifecycleEvents.SERVER_STOPPING.register(server ->
                VillagerTradeRitual.endAll(server));
    }
}
