package dragthings.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragthings.client.HeldWeaponPose;
import dragthings.client.bow.BowPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.item.ItemEntity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Turns a drawn bow in the plane of the screen so it points along its aim.
 *
 * Runs right after the spin rotation of ItemEntityRenderer.render, so the item
 * already faces the camera; the turn (roll, tilt and twist, see BowPose) is applied in its own frame.
 */
@Mixin(ItemEntityRenderer.class)
public class BowAimRollMixin {

    @Inject(
            method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V",
                    shift = At.Shift.AFTER,
                    ordinal = 0
            )
    )
    private void dragthings$rollBow(ItemEntity entity, float yaw, float partial,
                                    PoseStack poseStack, MultiBufferSource buffer, int light,
                                    CallbackInfo ci) {
        Quaternionf turn = BowPose.orientation(entity);
        if (turn != null) {
            poseStack.mulPose(turn);
        } else {
            HeldWeaponPose.apply(entity, poseStack);
        }
        // A raised shield grows toward the screen.
        float size = dragthings.client.shield.ShieldGuard.scale(entity, partial);
        if (size != 1f) poseStack.scale(size, size, size);
        float flip = dragthings.client.shield.ShieldGuard.flipDegrees(entity, partial);
        if (flip != 0f) poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(flip));
    }
}
