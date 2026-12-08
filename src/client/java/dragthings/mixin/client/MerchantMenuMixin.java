package dragthings.mixin.client;

import dragthings.ritual.VillagerTradeRitual;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.Merchant;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells the trade ritual which offer a player picked in the trade screen.
 *
 * setSelectionHint runs on the server when the client sends its "select
 * trade" packet, and also on the client when the button is pressed, so the
 * client side is filtered out here.
 */
@Mixin(MerchantMenu.class)
public abstract class MerchantMenuMixin {

    @Shadow @Final
    private Merchant trader;

    @Inject(method = "setSelectionHint", at = @At("HEAD"))
    private void dragthings$rememberPickedTrade(int index, CallbackInfo ci) {
        if (this.trader.isClientSide()) return;
        if (!(this.trader instanceof AbstractVillager villager)) return;
        if (!(this.trader.getTradingPlayer() instanceof ServerPlayer player)) return;
        VillagerTradeRitual.onSelect(villager, player, index);
    }
}