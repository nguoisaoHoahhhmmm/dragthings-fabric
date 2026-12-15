package dragthings.api;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Spawns the projectile for a custom throwable item.
 *
 * Return true when something was thrown. Return false when it could not be
 * thrown; Drag Things will drop the item back on the ground instead.
 */
@FunctionalInterface
public interface ThrowableHandler {

    boolean throwOne(ServerLevel level, ServerPlayer player, ItemStack stack, Vec3 origin, Vec3 aim,
                     float velocityMultiplier, float inaccuracy);
}
