package dragthings.client.bow;

import dragthings.api.ThrowableRegistry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;

public final class ThrowableWeaponsClient {
    private ThrowableWeaponsClient() {}

    public static boolean isSimpleThrowable(ItemStack stack) {
        return ThrowableRegistry.accepts(stack)
                || stack.is(Items.WIND_CHARGE)
                || stack.is(Items.ENDER_PEARL)
                || stack.is(Items.SNOWBALL)
                || stack.is(Items.EGG)
                || stack.is(Items.SPLASH_POTION)
                || stack.is(Items.LINGERING_POTION)
                || stack.is(Items.ENDER_EYE)
                || stack.is(Items.EXPERIENCE_BOTTLE)
                || stack.getItem() instanceof SpawnEggItem;
    }
}