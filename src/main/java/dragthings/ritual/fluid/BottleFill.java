package dragthings.ritual.fluid;

import dragthings.config.RitualConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

/** Glass bottle dragged through water becomes a Water Bottle. The water is not used up, like vanilla. */
public final class BottleFill implements FluidFiller {

    @Override
    public boolean enabled(RitualConfig.FluidFill cfg) {
        return cfg.bottle;
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.is(Items.GLASS_BOTTLE);
    }

    @Override
    public ItemStack fillOne(ServerLevel level, ServerPlayer player, ItemStack source, FluidHit hit) {
        if (hit.kind() != FluidKind.WATER) return ItemStack.EMPTY;
        return PotionContents.createItemStack(Items.POTION, Potions.WATER);
    }

    @Override
    public SoundEvent sound(FluidHit hit) {
        return SoundEvents.BOTTLE_FILL;
    }
}
