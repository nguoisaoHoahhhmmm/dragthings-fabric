package dragthings.bow;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;

/** Small item helpers shared by the bow, crossbow and throwable controllers. */
final class BowItems {

    private BowItems() {}

    static int enchLevel(ServerLevel level, ItemStack stack, ResourceKey<Enchantment> key) {
        var reg = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        return reg.getHolder(key).map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, stack)).orElse(0);
    }

    /** Applies one point of durability and drops the item entity if it breaks. */
    static void wear(ServerPlayer player, ServerLevel level, ItemEntity bow) {
        ItemStack worn = bow.getItem().copy();
        worn.hurtAndBreak(1, level, player, broken -> { });
        if (worn.isEmpty()) {
            level.playSound(null, bow.getX(), bow.getY(), bow.getZ(), SoundEvents.ITEM_BREAK,
                    SoundSource.PLAYERS, 0.8f, 0.8f + level.getRandom().nextFloat() * 0.4f);
            // The drag session notices the dead entity on its next tick and cleans up.
            bow.discard();
        } else {
            bow.setItem(worn); // setItem syncs the new damage to every client
        }
    }

    /** Drops a stack (an arrow, a refunded throwable, ...) at a position. */
    static void dropArrow(ServerLevel level, Vec3 pos, ItemStack arrow, double spread) {
        ItemEntity drop = new ItemEntity(level, pos.x, pos.y + 0.1, pos.z, arrow.copy());
        double rx = (level.getRandom().nextDouble() - 0.5) * spread;
        double rz = (level.getRandom().nextDouble() - 0.5) * spread;
        drop.setDeltaMovement(rx, spread > 0 ? 0.2 : 0.0, rz);
        drop.setPickUpDelay(20);
        level.addFreshEntity(drop);
    }
}
