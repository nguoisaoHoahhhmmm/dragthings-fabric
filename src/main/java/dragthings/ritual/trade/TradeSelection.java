package dragthings.ritual.trade;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * One villager's remembered trade: which offer a player picked in the trade
 * screen, what it costs, and what the villager has absorbed so far.
 *
 * The costs are copied at selection time. The trade screen shows the price
 * with the player's discounts applied, and vanilla resets those discounts when
 * the screen closes, so reading the offer again later would show another price.
 */
public final class TradeSelection {

    public final UUID villager;
    public final ResourceKey<Level> dimension;
    public final UUID player;
    public final int offerIndex;

    /** Price the player saw. costB is empty for single-item trades. */
    public final ItemStack costA;
    public final ItemStack costB;
    /** What the offer produced when it was picked; used to detect a shifted offer list. */
    public final ItemStack result;

    /** Items absorbed so far. Our own copies, safe to shrink and grow. */
    public ItemStack depositA = ItemStack.EMPTY;
    public ItemStack depositB = ItemStack.EMPTY;

    public int idleTicks = 0;
    /** Last place the villager was seen, so a refund still has somewhere to go. */
    public Vec3 lastPos;

    public TradeSelection(UUID villager, ResourceKey<Level> dimension, UUID player, int offerIndex,
                          ItemStack costA, ItemStack costB, ItemStack result, Vec3 pos) {
        this.villager = villager;
        this.dimension = dimension;
        this.player = player;
        this.offerIndex = offerIndex;
        this.costA = costA;
        this.costB = costB;
        this.result = result;
        this.lastPos = pos;
    }

    public boolean hasSecondCost() {
        return !costB.isEmpty();
    }

    public boolean isPaid() {
        return depositA.getCount() >= costA.getCount()
                && (!hasSecondCost() || depositB.getCount() >= costB.getCount());
    }

    public boolean hasDeposit() {
        return !depositA.isEmpty() || !depositB.isEmpty();
    }
}
