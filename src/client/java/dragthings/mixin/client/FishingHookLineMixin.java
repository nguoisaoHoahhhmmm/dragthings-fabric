package dragthings.mixin.client;

import dragthings.client.ItemDragHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The fishing line starts at the rod, not the player's hand, while the rod is
 * being dragged. Vanilla only knows about a held rod, so its hand position
 * would be the player's body while our rod floats at the end of the drag arm.
 */
@Mixin(FishingHookRenderer.class)
public abstract class FishingHookLineMixin {

    @Inject(method = "getPlayerHandPos", at = @At("HEAD"), cancellable = true)
    private void dragthings$lineFromDraggedRod(Player player, float xRot, float partialTick,
                                                CallbackInfoReturnable<Vec3> cir) {
        if (player != Minecraft.getInstance().player) return;
        ItemEntity dragged = ItemDragHandler.getDraggedItem();
        if (dragged != null && dragged.getItem().is(Items.FISHING_ROD)) {
            cir.setReturnValue(dragged.position());
        }
    }
}
