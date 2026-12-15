package dragthings.server;

import dragthings.bow.BowHandler;
import dragthings.bow.FishingRodHandler;
import dragthings.ritual.*;
import dragthings.tool.DragToolHandler;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Per-tick server work: swing cooldowns, mining decay, and every ritual. */
public final class ServerTickHandler {

    private ServerTickHandler() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            DragItemHandler.tickCooldowns();

            // Drop stale drag sessions (dead entity / disconnected player).
            DragSessionRegistry.tick(DragRitualSupport::release);

            // Addon rituals attached to live drags.
            DragRitualSupport.tick();

            // Mining idle decay
            DragToolHandler.tickMiningDecay();

            // Rituals
            EnchantRitual.tick();
            SmithingRitual.tick();
            GrindstoneRitual.tick();
            FurnaceRitual.tick();
            AnvilRitual.tick();
            CraftingRitual.tick();
            ChestLootRitual.tick();
            EnderChestRitual.tick();
            BundleRitual.tick();
            VillagerTradeRitual.tick(server);
            DyeBlockRitual.tick();
            BowHandler.tick();
            FishingRodHandler.tick();
        });
    }
}