package dragthings.server;

import dragthings.ContainerUtil;
import dragthings.Dragthings;
import dragthings.api.DragContext;
import dragthings.api.DragRitual;
import dragthings.api.DragRitualRegistry;
import dragthings.bow.BowHandler;
import dragthings.bow.FishingRodHandler;
import dragthings.ritual.AnvilRitual;
import dragthings.ritual.BundleRitual;
import dragthings.ritual.ChestLootRitual;
import dragthings.ritual.CraftingRitual;
import dragthings.ritual.DyeBlockRitual;
import dragthings.ritual.EnchantRitual;
import dragthings.ritual.EnderChestRitual;
import dragthings.ritual.FluidFillRitual;
import dragthings.ritual.FurnaceRitual;
import dragthings.ritual.GrindstoneRitual;
import dragthings.ritual.SmithingRitual;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Starts and stops rituals for a {@link DragSession}.
 *
 * Ritual start is called once per session and ritual release is called only
 * for rituals that were actually started for that session.
 */
public final class DragRitualSupport {

    private DragRitualSupport() {}

    public static void register(DragSession session, ServerPlayer player,
                                ServerLevel level, ItemEntity item, boolean sneaking) {
        int id = item.getId();
        if (item.getItem().is(Items.FILLED_MAP)) {
            MapPreviewSync.send(player, level, item.getItem());
        }
        if (BundleRitual.isBundle(item.getItem())) {
            BundleRitual.onStartDrag(id, level, player, sneaking);
            session.addRitual("bundle");
        }
        if (item.getItem().is(Items.ENCHANTING_TABLE)) {
            EnchantRitual.onStartDrag(id, level, player);
            session.addRitual("enchant");
        }
        if (item.getItem().is(Items.SMITHING_TABLE)) {
            SmithingRitual.onStartDrag(id, level, player);
            session.addRitual("smithing");
        }
        if (item.getItem().is(Items.GRINDSTONE)) {
            GrindstoneRitual.onStartDrag(id, level, player);
            session.addRitual("grindstone");
        }
        if (item.getItem().is(Items.FURNACE) || item.getItem().is(Items.BLAST_FURNACE)
                || item.getItem().is(Items.SMOKER)) {
            FurnaceRitual.onStartDrag(id, level, player);
            session.addRitual("furnace");
        }
        if (item.getItem().is(Items.ANVIL) || item.getItem().is(Items.CHIPPED_ANVIL)
                || item.getItem().is(Items.DAMAGED_ANVIL)) {
            AnvilRitual.onStartDrag(id, level, player);
            session.addRitual("anvil");
        }
        if (item.getItem().is(Items.CRAFTING_TABLE)) {
            CraftingRitual.onStartDrag(id, level, player);
            session.addRitual("crafting");
        }
        if (ContainerUtil.isContainerItem(item.getItem())) {
            ChestLootRitual.onStartDrag(id, level, player, sneaking);
            session.addRitual("chestLoot");
        }
        if (item.getItem().is(Items.ENDER_CHEST)) {
            EnderChestRitual.onStartDrag(id, level, player);
            session.addRitual("enderChest");
        }
        if (FluidFillRitual.accepts(item.getItem())) {
            FluidFillRitual.onStartDrag(id, level, player);
            session.addRitual("fluidFill");
        }
        if (DyeBlockRitual.accepts(item.getItem())) {
            DyeBlockRitual.onStartDrag(id, level, player);
            session.addRitual("dyeBlock");
        }
        if (BowHandler.accepts(item.getItem())) {
            BowHandler.onStartDrag(session, item);
            session.addRitual("bow");
        }
        if (FishingRodHandler.accepts(item.getItem())) {
            FishingRodHandler.onStartDrag(session, item);
            session.addRitual("fishing");
        }
        startAddons(session, item, sneaking);
    }

    /** Ticks addon rituals. Built-in rituals keep their own tick methods. */
    public static void tick() {
        if (DragRitualRegistry.isEmpty()) return;
        for (DragSession session : DragSessionRegistry.activeSessions()) {
            if (session.rituals().isEmpty()) continue;
            DragContext context = context(session);
            for (String id : new java.util.ArrayList<>(session.rituals())) {
                DragRitual ritual = DragRitualRegistry.find(id);
                if (ritual == null) continue; // built-in ritual
                try {
                    ritual.onTick(context);
                } catch (RuntimeException e) {
                    Dragthings.LOGGER.error("DragThings ritual {} failed while ticking", id, e);
                }
            }
        }
    }

    /** Stops only the rituals this session started. Safe to call more than once. */
    public static void release(DragSession session) {
        if (session.rituals().isEmpty()) return;
        int id = session.entityId();
        ServerPlayer player = session.player();

        if (session.hasRitual("bundle")) BundleRitual.onRelease(id);
        if (session.hasRitual("enchant") && player != null && !player.isRemoved()) {
            EnchantRitual.onRelease(id, player);
        }
        if (session.hasRitual("smithing")) SmithingRitual.onRelease(id);
        if (session.hasRitual("grindstone")) GrindstoneRitual.onRelease(id);
        if (session.hasRitual("furnace")) FurnaceRitual.onRelease(id);
        if (session.hasRitual("anvil")) AnvilRitual.onRelease(id);
        if (session.hasRitual("crafting")) CraftingRitual.onRelease(id);
        if (session.hasRitual("chestLoot")) ChestLootRitual.onRelease(id);
        if (session.hasRitual("enderChest")) EnderChestRitual.onRelease(id);
        if (session.hasRitual("fluidFill")) FluidFillRitual.onRelease(id);
        if (session.hasRitual("dyeBlock")) DyeBlockRitual.onRelease(id);
        if (session.hasRitual("bow")) BowHandler.onRelease(session);
        if (session.hasRitual("fishing")) FishingRodHandler.onRelease(session);
        releaseAddonRituals(session);

        session.clearRituals();
    }

    private static DragContext context(DragSession session) {
        Entity entity = session.level().getEntity(session.entityId());
        ItemStack stack = entity instanceof ItemEntity item ? item.getItem() : ItemStack.EMPTY;
        boolean sneaking = session.player() != null && session.player().isShiftKeyDown();
        return new DragContext(session, entity, stack, sneaking);
    }

    /**
     * Starts addon rituals for any drag (item or mob). Item drags call this
     * from {@link #register}; mob drags call it after the session is created.
     */
    public static void startAddons(DragSession session, Entity dragged, boolean sneaking) {
        if (DragRitualRegistry.isEmpty()) return;
        ItemStack stack = dragged instanceof ItemEntity item ? item.getItem() : ItemStack.EMPTY;
        DragContext context = new DragContext(session, dragged, stack, sneaking);
        for (DragRitual ritual : DragRitualRegistry.all()) {
            try {
                if (!ritual.accepts(context)) continue;
                ritual.onStart(context);
                session.addRitual(ritual.id().toString());
            } catch (RuntimeException e) {
                Dragthings.LOGGER.error("DragThings ritual {} failed to start", ritual.id(), e);
            }
        }
    }

    private static void releaseAddonRituals(DragSession session) {
        if (DragRitualRegistry.isEmpty()) return;
        DragContext context = context(session);
        for (String id : new java.util.ArrayList<>(session.rituals())) {
            DragRitual ritual = DragRitualRegistry.find(id);
            if (ritual == null) continue; // built-in ritual
            try {
                ritual.onRelease(context);
            } catch (RuntimeException e) {
                Dragthings.LOGGER.error("DragThings ritual {} failed to release", id, e);
            }
        }
    }
}
