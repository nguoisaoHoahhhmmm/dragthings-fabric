package dragthings.ritual;

import dragthings.config.GameplayConfig;
import dragthings.config.RitualConfig;
import dragthings.ritual.trade.TradeMemory;
import dragthings.ritual.trade.TradeSelection;
import dragthings.ritual.trade.TradeSlip;
import dragthings.server.DragSession;
import dragthings.server.DragSessionRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import dragthings.registry.ModParticles;

import java.util.List;
import java.util.UUID;

/**
 * Villager trade ritual.
 *
 * 1. The player picks a trade in the normal trade screen
 *    ({@link #onSelect}, called from MerchantMenuMixin). The villager
 *    remembers it and holds a slip of paper.
 * 2. The player drags the items the trade costs next to the villager. The
 *    villager absorbs them, up to what the trade needs.
 * 3. Once it has everything, the villager completes the trade (uses, XP and
 *    stock like a normal trade) and spits the result out toward the player.
 *
 * Only items that the remembering player is dragging are absorbed, so loose
 * items on the ground or items dragged by someone else are never touched.
 */
public final class VillagerTradeRitual {

    /** The player may wander this far from the villager before it forgets the trade. */
    private static final double MAX_PLAYER_DISTANCE_SQ = 48.0 * 48.0;

    private VillagerTradeRitual() {}

    // rituals.json, section "villagerTrade"
    private static RitualConfig.VillagerTrade cfg() { return GameplayConfig.rituals().villagerTrade; }

    // =========================================================================
    // SELECT: from the trade screen
    // =========================================================================

    public static void onSelect(AbstractVillager villager, ServerPlayer player, int index) {
        if (!cfg().enabled) return;
        if (!(villager.level() instanceof ServerLevel level)) return;

        MerchantOffers offers = villager.getOffers();
        if (index < 0 || index >= offers.size()) return;
        MerchantOffer offer = offers.get(index);
        if (offer == null) return;

        TradeSelection old = TradeMemory.get(villager.getUUID());
        boolean same = old != null && old.player.equals(player.getUUID()) && old.offerIndex == index;
        if (same) return;
        if (old != null) {
            // Somebody else's (or an earlier) pick: give back what it absorbed.
            refund(level, old, villager.position(), player);
        }

        TradeSelection selection = new TradeSelection(
                villager.getUUID(), level.dimension(), player.getUUID(), index,
                offer.getCostA().copy(), offer.getCostB().copy(), offer.getResult().copy(),
                villager.position());
        TradeMemory.put(selection);
        TradeSlip.show(villager, selection, cfg().heldItem);

        level.playSound(null, villager.blockPosition(),
                SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 0.6f, 1.1f);
    }

    // =========================================================================
    // TICK
    // =========================================================================

    public static void tick(MinecraftServer server) {
        List<TradeSelection> all = TradeMemory.snapshot();
        if (all.isEmpty()) return;

        for (TradeSelection sel : all) {
            ServerLevel level = server.getLevel(sel.dimension);
            if (level == null) {
                TradeMemory.remove(sel.villager);
                continue;
            }

            Entity found = level.getEntity(sel.villager);
            if (!(found instanceof AbstractVillager villager) || !villager.isAlive()) {
                // Gone (dead, unloaded): give the items back where it last stood.
                end(level, sel, null);
                continue;
            }
            sel.lastPos = villager.position();

            ServerPlayer player = server.getPlayerList().getPlayer(sel.player);
            boolean playerGone = player == null
                    || player.level() != level
                    || player.distanceToSqr(villager) > MAX_PLAYER_DISTANCE_SQ;
            if (!cfg().enabled || playerGone || ++sel.idleTicks > cfg().memoryTicks) {
                end(level, sel, villager);
                continue;
            }

            TradeSlip.keep(villager, sel, cfg().heldItem);

            // While the trade screen is open, or the villager is itself being
            // dragged, leave it alone.
            if (villager.getTradingPlayer() != null) continue;
            if (DragSessionRegistry.get(villager.getId()) != null) continue;

            absorbNearby(level, villager, player, sel);
            if (sel.isPaid()) complete(level, villager, player, sel);
        }
    }

    // =========================================================================
    // ABSORB
    // =========================================================================

    private static void absorbNearby(ServerLevel level, AbstractVillager villager,
                                     ServerPlayer player, TradeSelection sel) {
        AABB box = villager.getBoundingBox().inflate(cfg().radius);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, box,
                i -> i.isAlive() && !i.getItem().isEmpty());

        for (ItemEntity item : items) {
            DragSession drag = DragSessionRegistry.get(item.getId());
            if (drag == null || !drag.owner().equals(player.getUUID())) continue;

            ItemStack stack = item.getItem();
            int took = takeInto(sel, true, stack);
            if (took == 0 && sel.hasSecondCost()) took = takeInto(sel, false, stack);
            if (took <= 0) continue;

            RitualUtil.shrinkOrDiscard(item, took);
            sel.idleTicks = 0;

            level.playSound(null, villager.blockPosition(),
                    SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.5f, 0.7f);
            level.sendParticles(ModParticles.EMERALD_SHARD,
                    villager.getX(), villager.getY() + villager.getBbHeight() * 0.6, villager.getZ(),
                    3, 0.25, 0.2, 0.25, 0.0);
        }
    }

    /** Moves as much of the stack into the deposit as the trade still needs. Returns how many. */
    private static int takeInto(TradeSelection sel, boolean slotA, ItemStack stack) {
        ItemStack cost = slotA ? sel.costA : sel.costB;
        if (cost.isEmpty() || !ItemStack.isSameItem(stack, cost)) return 0;

        ItemStack deposit = slotA ? sel.depositA : sel.depositB;
        int need = cost.getCount() - deposit.getCount();
        int took = Math.min(need, stack.getCount());
        if (took <= 0) return 0;

        if (deposit.isEmpty()) {
            ItemStack fresh = stack.copyWithCount(took);
            if (slotA) sel.depositA = fresh; else sel.depositB = fresh;
        } else {
            deposit.grow(took);
        }
        return took;
    }

    // =========================================================================
    // COMPLETE
    // =========================================================================

    private static void complete(ServerLevel level, AbstractVillager villager,
                                 ServerPlayer player, TradeSelection sel) {
        MerchantOffers offers = villager.getOffers();
        MerchantOffer offer = sel.offerIndex < offers.size() ? offers.get(sel.offerIndex) : null;

        // The offer list changed under us, or the stock ran out: refuse and give everything back.
        if (offer == null || !ItemStack.isSameItem(offer.getResult(), sel.result) || offer.isOutOfStock()) {
            level.playSound(null, villager.blockPosition(),
                    SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1f, villager.getVoicePitch());
            end(level, sel, villager);
            return;
        }

        sel.depositA.shrink(sel.costA.getCount());
        if (sel.hasSecondCost()) sel.depositB.shrink(sel.costB.getCount());

        // Count it as a real trade: uses, villager XP and the XP orb. The
        // trading player is only set for the call so the villager is not
        // "busy" afterwards and its reputation reward still goes to this player.
        villager.setTradingPlayer(player);
        villager.notifyTrade(offer);
        villager.setTradingPlayer(null);

        Vec3 from = new Vec3(villager.getX(), villager.getY() + villager.getBbHeight() * 0.6, villager.getZ());
        spit(level, from, player.getEyePosition(), offer.getResult().copy());

        level.playSound(null, villager.blockPosition(),
                SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1f, villager.getVoicePitch());
        level.sendParticles(ModParticles.EMERALD_SHARD,
                from.x, from.y + 0.3, from.z, 8, 0.4, 0.3, 0.4, 0.0);

        sel.idleTicks = 0;

        // Keep the trade for repeat purchases while the villager still has stock.
        if (!cfg().keepAfterTrade || offer.isOutOfStock()) {
            end(level, sel, villager);
        } else if (sel.hasDeposit()) {
            // Leftover from an oversized pile: hand it back and keep the trade.
            spit(level, from, player.getEyePosition(), sel.depositA);
            if (!sel.depositB.isEmpty()) spit(level, from, player.getEyePosition(), sel.depositB);
            sel.depositA = ItemStack.EMPTY;
            sel.depositB = ItemStack.EMPTY;
        }
    }

    // =========================================================================
    // END / REFUND
    // =========================================================================

    /** Forgets the trade, removes the slip and gives back whatever was absorbed. */
    private static void end(ServerLevel level, TradeSelection sel, AbstractVillager villager) {
        TradeMemory.remove(sel.villager);
        Vec3 pos = sel.lastPos;
        if (villager != null) {
            TradeSlip.clear(villager);
            pos = villager.position();
        }
        refund(level, sel, pos, level.getServer().getPlayerList().getPlayer(sel.player));
    }

    private static void refund(ServerLevel level, TradeSelection sel, Vec3 villagerPos, ServerPlayer player) {
        if (!sel.hasDeposit()) return;
        Vec3 from = villagerPos.add(0, 1.0, 0);
        Vec3 toward = player != null ? player.getEyePosition() : from;
        if (!sel.depositA.isEmpty()) spit(level, from, toward, sel.depositA.copy());
        if (!sel.depositB.isEmpty()) spit(level, from, toward, sel.depositB.copy());
        sel.depositA = ItemStack.EMPTY;
        sel.depositB = ItemStack.EMPTY;
    }

    /** Throws a stack out of the villager toward a point, like a vending machine. */
    private static void spit(ServerLevel level, Vec3 from, Vec3 toward, ItemStack stack) {
        if (stack.isEmpty()) return;
        Vec3 dir = toward.subtract(from);
        Vec3 push = dir.lengthSqr() < 1.0e-4
                ? Vec3.ZERO
                : dir.normalize().scale(0.25);

        ItemEntity out = new ItemEntity(level, from.x, from.y, from.z, stack, push.x, push.y + 0.15, push.z);
        out.setPickUpDelay(10);
        level.addFreshEntity(out);
    }

    // =========================================================================
    // SHUTDOWN HOOKS (see TradeEvents)
    // =========================================================================

    public static void endAllFor(MinecraftServer server, UUID playerId) {
        for (TradeSelection sel : TradeMemory.snapshot()) {
            if (sel.player.equals(playerId)) endOne(server, sel);
        }
    }

    public static void endAll(MinecraftServer server) {
        for (TradeSelection sel : TradeMemory.snapshot()) {
            endOne(server, sel);
        }
    }

    private static void endOne(MinecraftServer server, TradeSelection sel) {
        ServerLevel level = server.getLevel(sel.dimension);
        if (level == null) {
            TradeMemory.remove(sel.villager);
            return;
        }
        Entity found = level.getEntity(sel.villager);
        end(level, sel, found instanceof AbstractVillager v ? v : null);
    }
}
