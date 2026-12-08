package dragthings.ritual.fluid;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * The "this cauldron item is full" mark.
 *
 * A filled cauldron item carries:
 *  - custom_data {dragthings_fill: "water" | "lava" | "powder_snow"}  (the real state)
 *  - custom_model_data 7401 / 7402 / 7403  (picks the icon, see assets/minecraft/models/item/cauldron.json)
 *  - a lore line saying what it holds
 *
 * Only drag-placing ({@code PlaceBlockHandler}) reads the mark; normal
 * right-click placement still puts down an empty cauldron.
 */
public final class FilledCauldron {

    public static final String KEY = "dragthings_fill";

    private FilledCauldron() {}

    /** @return what this cauldron item is filled with, or null when it is empty / not a cauldron */
    public static FluidKind kindOf(ItemStack stack) {
        if (!stack.is(Items.CAULDRON)) return null;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        return FluidKind.byId(data.copyTag().getString(KEY));
    }

    /** @return a copy of ONE cauldron from {@code stack}, marked as filled with {@code kind} */
    public static ItemStack mark(ItemStack stack, FluidKind kind) {
        ItemStack out = stack.copyWithCount(1);
        CustomData.update(DataComponents.CUSTOM_DATA, out, tag -> tag.putString(KEY, kind.id));
        out.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(modelData(kind)));
        out.set(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("item.dragthings.filled_cauldron." + kind.id)
                        .withStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY)))));
        return out;
    }

    /**
     * Called when a block is placed from a dragged item: turns the plain
     * cauldron state into the matching full one when the item is marked.
     * Any other state is returned unchanged.
     */
    public static BlockState applyOnPlacement(ItemStack stack, BlockState state) {
        FluidKind kind = kindOf(stack);
        if (kind == null || !state.is(Blocks.CAULDRON)) return state;
        return switch (kind) {
            case WATER -> Blocks.WATER_CAULDRON.defaultBlockState()
                    .setValue(LayeredCauldronBlock.LEVEL, 3);
            case LAVA -> Blocks.LAVA_CAULDRON.defaultBlockState();
            case POWDER_SNOW -> Blocks.POWDER_SNOW_CAULDRON.defaultBlockState()
                    .setValue(LayeredCauldronBlock.LEVEL, 3);
        };
    }

    private static int modelData(FluidKind kind) {
        return switch (kind) {
            case WATER -> 7401;
            case LAVA -> 7402;
            case POWDER_SNOW -> 7403;
        };
    }
}
