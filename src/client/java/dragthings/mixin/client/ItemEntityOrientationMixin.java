package dragthings.mixin.client;

import dragthings.client.ItemOrientationHandler;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Swaps the vanilla spin angle of a held item for a fixed one that faces the
 * player (see ItemOrientationHandler). Every other item keeps its normal spin.
 */
@Mixin(ItemEntityRenderer.class)
public class ItemEntityOrientationMixin {
    private static final float Y_OFFSET = 0.15f;

    // The vanilla bob is applied in the same render call, so remember which
    // item and frame are being drawn (the render thread draws one at a time).
    private static ItemEntity dragthings$current;
    private static float dragthings$partial;

    @Inject(
            method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD")
    )
    private void dragthings$remember(ItemEntity entity, float yaw, float partial,
                                     com.mojang.blaze3d.vertex.PoseStack ps,
                                     net.minecraft.client.renderer.MultiBufferSource buf, int light, CallbackInfo ci) {
        dragthings$current = entity;
        dragthings$partial = partial;
    }

    /** The first translate in render() is the vanilla up-and-down bob (y argument). */
    @ModifyArg(
            method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V",
                    ordinal = 0
            ),
            index = 1
    )
    private float dragthings$steadyHeight(float y) {
        if (dragthings$current == null) return y;
        return y - ItemOrientationHandler.bobRemoval(dragthings$current, dragthings$partial);
    }

    @Redirect(
            method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(F)F"
            )
    )
    private float dragthings$heldSpin(ItemEntity entity, float partial) {
        return ItemOrientationHandler.spin(entity, entity.getSpin(partial));
    }
}
