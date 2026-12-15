package dragthings.mixin.client;

import dragthings.client.bow.BowAimHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While a bow is drawn, the left mouse button shoots instead of attacking or
 * breaking blocks.
 */
@Mixin(Minecraft.class)
public abstract class BowAimInputMixin {

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void dragthings$shootInsteadOfAttack(CallbackInfoReturnable<Boolean> cir) {
        if (!BowAimHandler.isAiming()) return;
        BowAimHandler.onAttackClick();
        cir.setReturnValue(false);
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void dragthings$noMiningWhileAiming(boolean leftClick, CallbackInfo ci) {
        if (BowAimHandler.isAiming()) ci.cancel();
    }
}
