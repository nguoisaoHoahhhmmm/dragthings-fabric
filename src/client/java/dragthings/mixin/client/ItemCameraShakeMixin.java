package dragthings.mixin.client;

import dragthings.client.ItemCameraShakeHandler;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class ItemCameraShakeMixin {

    @Inject(
            method = "getFov(Lnet/minecraft/client/Camera;FZ)D",
            at = @At("RETURN"),
            cancellable = true
    )
    private void dragthings$fovKick(Camera camera, float partialTick, boolean useFovSetting,
                                    CallbackInfoReturnable<Double> cir) {
        float kick = ItemCameraShakeHandler.getFovKick(partialTick);
        if (kick != 0f) {
            cir.setReturnValue(cir.getReturnValueD() + kick);
        }
    }
}