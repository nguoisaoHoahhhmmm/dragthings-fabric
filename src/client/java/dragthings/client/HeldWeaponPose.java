package dragthings.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragthings.client.bow.BowPose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;

/**
 * Extra hand-held pose for dragged sword/trident (when not using BowPose aim/windup).
 * Edit the three axis angles to taste.
 */
public final class HeldWeaponPose {

    private HeldWeaponPose() {}

    // Hand-tuned: rotation applied in item-local axes after the item faces camera.
    // 0,0,0 = keep vanilla/straight held orientation (like holding in hotbar/hand).
    public static float X_DEG = -90f;
    public static float Y_DEG = 0f;
    public static float Z_DEG = 45f;

    // Visual offset (blocks) in local axes after camera-facing spin. Use to align model with hitbox center.
    public static float TX = 0.03f;
    public static float TY = 0f;
    public static float TZ = 0f;

    public static void apply(ItemEntity entity, PoseStack poseStack) {
        if (!DragThingsConfig.get().feel.holdOrientation) return;
        if (BowPose.orientation(entity) != null) return; // BowPose owns pose (aim/windup/throwing)

        boolean held = (ItemDragHandler.isDragging() && entity == ItemDragHandler.getDraggedItem())
                || ItemDragHandler.isDraggingFollower(entity);
        if (!held) return;

        ItemStack s = entity.getItem();
        boolean swordOrTrident = s.getItem() instanceof SwordItem || s.getItem() instanceof TridentItem;
        if (!swordOrTrident) return;

        if (TX != 0f || TY != 0f || TZ != 0f) poseStack.translate(TX, TY, TZ);
        if (X_DEG != 0f) poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(X_DEG));
        if (Y_DEG != 0f) poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(Y_DEG));
        if (Z_DEG != 0f) poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(Z_DEG));
    }
}