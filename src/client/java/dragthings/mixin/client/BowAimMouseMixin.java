package dragthings.mixin.client;

import dragthings.client.bow.BowAimHandler;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While a bow is drawn, mouse movement moves the aiming cursor instead of
 * turning the camera. The movement is taken from the same accumulators the
 * camera would have used, then cleared so nothing is applied afterwards.
 */
@Mixin(MouseHandler.class)
public abstract class BowAimMouseMixin {

    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void dragthings$aimInsteadOfTurn(CallbackInfo ci) {
        if (!BowAimHandler.isAiming()) return;
        BowAimHandler.addMouseDelta(accumulatedDX, accumulatedDY);
        accumulatedDX = 0.0;
        accumulatedDY = 0.0;
        ci.cancel();
    }
}
