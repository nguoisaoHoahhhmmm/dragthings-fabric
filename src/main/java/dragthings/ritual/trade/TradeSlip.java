package dragthings.ritual.trade;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/**
 * The item a villager holds while it remembers a trade (a sheet of paper by
 * default). It carries a marker so it can always be told apart from anything
 * the villager really holds, and swept away after a crash or restart.
 */
public final class TradeSlip {

    public static final String KEY = "dragthings_trade_slip";

    private TradeSlip() {}

    public static ItemStack create(TradeSelection selection, String mode) {
        ItemStack slip;
        if ("result".equals(mode) && !selection.result.isEmpty()) {
            slip = selection.result.copyWithCount(1);
        } else {
            slip = new ItemStack(Items.PAPER);
        }
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(KEY, true);
        slip.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return slip;
    }

    public static boolean isSlip(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(KEY);
    }

    /** Puts the slip in the villager's hand unless it is already holding something real. */
    public static void show(AbstractVillager villager, TradeSelection selection, String mode) {
        if ("none".equals(mode)) return;
        ItemStack current = villager.getMainHandItem();
        if (!current.isEmpty() && !isSlip(current)) return;
        villager.setItemSlot(EquipmentSlot.MAINHAND, create(selection, mode));
        villager.setDropChance(EquipmentSlot.MAINHAND, 0f);
    }

    /** Re-applies the slip if something (vanilla "show trades" behaviour) cleared it. */
    public static void keep(AbstractVillager villager, TradeSelection selection, String mode) {
        if (!"none".equals(mode) && villager.getMainHandItem().isEmpty()) {
            show(villager, selection, mode);
        }
    }

    public static void clear(AbstractVillager villager) {
        if (isSlip(villager.getMainHandItem())) {
            villager.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }
}
