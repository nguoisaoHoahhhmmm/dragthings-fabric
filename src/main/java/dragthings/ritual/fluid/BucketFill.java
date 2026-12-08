package dragthings.ritual.fluid;

import dragthings.config.GameplayConfig;
import dragthings.config.RitualConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BucketPickup;

/**
 * Empty bucket dragged into a fluid source becomes a water, lava or powder
 * snow bucket. The source block is removed the way vanilla does it (through
 * {@link BucketPickup}, so waterlogged blocks work too), except water when
 * "infiniteWater" is on.
 */
public final class BucketFill implements FluidFiller {

    @Override
    public boolean enabled(RitualConfig.FluidFill cfg) {
        return cfg.bucket;
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.is(Items.BUCKET);
    }

    @Override
    public ItemStack fillOne(ServerLevel level, ServerPlayer player, ItemStack source, FluidHit hit) {
        // Flowing fluid cannot be bucketed.
        if (!hit.source()) return ItemStack.EMPTY;

        // Taking the source changes the world: respect adventure mode and spawn protection.
        if (!player.mayBuild() || !level.mayInteract(player, hit.pos())) return ItemStack.EMPTY;

        if (hit.kind() == FluidKind.WATER && GameplayConfig.rituals().fluidFill.infiniteWater) {
            return new ItemStack(hit.kind().bucket);
        }

        if (hit.state().getBlock() instanceof BucketPickup pickup) {
            ItemStack filled = pickup.pickupBlock(player, level, hit.pos(), hit.state());
            if (!filled.isEmpty()) return filled;
        }
        return ItemStack.EMPTY;
    }
}
