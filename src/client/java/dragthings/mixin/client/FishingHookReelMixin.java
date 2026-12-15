package dragthings.mixin.client;

import dragthings.client.bow.BowAimHandler;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fishing hooks ignore position packets in vanilla: the client re-simulates the
 * bobber from its spawn point, so {@code lerpTo} is an empty method. A dragged
 * rod reels its bobber by moving it on the server, which means without this
 * mixin the bobber would appear to stay in the water while the reel is cranked.
 *
 * While that bobber is being reeled, accept the server position instead.
 */
@Mixin(FishingHook.class)
public abstract class FishingHookReelMixin {

    @Inject(method = "lerpTo", at = @At("HEAD"), cancellable = true)
    private void dragthings$followReeledPositions(double x, double y, double z, float yRot, float xRot,
                                                  int lerpSteps, CallbackInfo ci) {
        FishingHook hook = (FishingHook) (Object) this;
        if (BowAimHandler.isReelingHook(hook)) {
            hook.setPos(x, y, z);
            ci.cancel();
        }
    }
}
