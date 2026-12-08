package dragthings.ritual.fluid;

import dragthings.config.RitualConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A cauldron item has no "full" state of its own, so dragging one through a
 * fluid marks it as filled (see {@link FilledCauldron}). The mark shows as an
 * icon on the item and makes drag-placing it produce a full cauldron. Flowing
 * fluid counts too, because nothing is taken from the world.
 */
public final class CauldronFill implements FluidFiller {

    @Override
    public boolean enabled(RitualConfig.FluidFill cfg) {
        return cfg.cauldron;
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.is(Items.CAULDRON) && FilledCauldron.kindOf(stack) == null;
    }

    @Override
    public ItemStack fillOne(ServerLevel level, ServerPlayer player, ItemStack source, FluidHit hit) {
        return FilledCauldron.mark(source, hit.kind());
    }
}
