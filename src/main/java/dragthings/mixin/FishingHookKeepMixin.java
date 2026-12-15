package dragthings.mixin;

import dragthings.bow.FishingRodHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps a bobber alive while its fishing rod is being dragged.
 *
 * Vanilla discards a bobber whose owner is not holding a fishing rod in either
 * hand. A dragged rod is an item entity on the ground, so without this mixin a
 * cast bobber would disappear on its very next tick. FishingRodHandler ends the
 * bobber itself when the drag ends or the bobber gets too far away.
 */
@Mixin(FishingHook.class)
public abstract class FishingHookKeepMixin {

    @Inject(method = "shouldStopFishing", at = @At("HEAD"), cancellable = true)
    private void dragthings$keepHookForDraggedRod(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (FishingRodHandler.isDraggingRod(player)) cir.setReturnValue(false);
    }
}
