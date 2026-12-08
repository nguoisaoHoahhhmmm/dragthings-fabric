package dragthings.mixin.client;

import dragthings.client.gui.hud.CrosshairHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips the vanilla crosshair (and its attack-indicator) while the Drag Things
 * crosshair is being shown, so the two are not drawn on top of each other.
 */
@Mixin(Gui.class)
public class CrosshairHideMixin {

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void dragthings$hideVanillaCrosshair(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (CrosshairHud.shouldHideVanillaCrosshair()) {
            ci.cancel();
        }
    }
}
