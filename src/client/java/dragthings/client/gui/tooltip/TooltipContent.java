package dragthings.client.gui.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;

/**
 * Decides WHAT the tooltip says for an item stack. Knows nothing about
 * animation or drawing. Every item gets at least its name.
 *
 * The result is split by how it is shown:
 *  - name, hint, footer: plain colored text, no animation
 *  - body: the hovered tooltip (what vanilla shows in an inventory), shown
 *    inside the animated dividers while Shift is held
 */
public final class TooltipContent {

    private TooltipContent() {}

    /**
     * @param name   item name (+ stack count), rarity colored
     * @param hint   "[Shift] for ..." prompt, or null when there is nothing to reveal
     *               or Shift is already held
     * @param body   lines for the animated frame; empty when the frame should stay closed
     * @param footer action prompt such as "[R] to eat", or null
     * @param rarity item rarity, used to tint the ACCENT frame
     */
    public record Parts(Component name, Component hint, List<Component> body, Component footer,
                        Rarity rarity) {}

    private static final int CONTAINER_SLOTS = 27;

    // The vanilla tooltip is needed every frame while an item is hovered (to
    // know whether the "[Shift]" hint applies), so cache it per stack
    // contents and per F3+H state.
    private static ItemStack cachedStack = ItemStack.EMPTY;
    private static boolean cachedAdvanced = false;
    private static List<Component> cachedVanillaLines = List.of();

    public static Parts build(Minecraft mc, ItemStack stack, boolean shiftPressed) {
        // Name + optional stack count, tinted by the item's rarity tier.
        Component name = stack.getHoverName().copy().withStyle(rarityColor(stack.getRarity()));
        if (stack.getCount() > 1) {
            name = Component.literal("")
                    .append(name)
                    .append(Component.literal(" x" + stack.getCount()).withStyle(ChatFormatting.GRAY));
        }

        // Things with a contents preview: chests, barrels, shulker boxes and bundles
        // (shown on hover or drag with Shift), and the ender chest (drag + Shift only,
        // its contents come from the server).
        boolean isContainer = dragthings.ContainerUtil.isContainerItem(stack)
                || stack.getItem() instanceof net.minecraft.world.item.BundleItem;
        boolean isEnderChest = stack.is(net.minecraft.world.item.Items.ENDER_CHEST);
        FoodProperties food = stack.get(DataComponents.FOOD);
        boolean isFood = food != null;
        // Potions, milk, honey and ominous bottles are drunk, not eaten (honey is also a FOOD).
        boolean isDrink = dragthings.client.EatDrinkHandler.isDrink(stack);

        // Line 0 of the vanilla tooltip is the name, which is shown
        // separately, so only the lines after it count.
        List<Component> vanilla = getVanillaLines(mc, stack);
        boolean hasExtra = vanilla.size() > 1;

        Component hint = null;
        List<Component> body = List.of();

        if (isContainer) {
            // Vanilla's own shulker tooltip only lists the first few stacks,
            // so the full slot list replaces it.
            // The contents are shown by the container billboard (Shift), not in the tooltip.
            if (!shiftPressed) hint = dim("[Shift] for contents");
        } else if (isEnderChest) {
            // No preview when only hovering: it needs the drag so the server can send the contents.
            if (!shiftPressed) hint = dim("Drag + [Shift] for contents");
        } else if (dragthings.client.preview.PreviewBillboardRenderer.isPreviewable(stack)) {
            // The picture is shown by the preview billboard (Shift), not in the tooltip.
            if (!shiftPressed && dragthings.client.preview.PreviewBillboardRenderer.requiresShift()) {
                hint = dim("[Shift] for preview");
            }
        } else if (isFood && !isDrink && FabricLoader.getInstance().isModLoaded("appleskin")) {
            // AppleSkin draws its hunger icons only in the vanilla tooltip, so the
            // panel shows its own row of icons (the game's food sprites) instead.
            List<Component> lines = new ArrayList<>(foodLines(food));
            if (hasExtra) lines.addAll(vanilla.subList(1, vanilla.size()));
            if (shiftPressed) body = lines;
            else hint = dim("[Shift] for food values");
        } else if (hasExtra) {
            if (shiftPressed) body = new ArrayList<>(vanilla.subList(1, vanilla.size()));
            else hint = dim("[Shift] for description");
        } else if (shiftPressed && !isFood && !isDrink) {
            body = List.of(dim("No description"));
        }

        if (TooltipSettings.compact()) body = withoutHiddenLines(mc, body);

        String key = dragthings.client.EatDrinkHandler.keyLabel();
        Component footer = isDrink ? dim("[" + key + "] to drink")
                : isFood ? dim("[" + key + "] to eat")
                : dragthings.client.EquipArmorHandler.isArmor(stack)
                ? dim("[" + dragthings.client.EquipArmorHandler.keyLabel() + "] to equip")
                : null;
        return new Parts(name, hint, body, footer, stack.getRarity());
    }

    private static final ResourceLocation ICON_FONT =
            ResourceLocation.fromNamespaceAndPath("dragthings", "icons");

    // Glyphs of the font dragthings:icons (assets/dragthings/font/icons.json)
    private static final char FOOD_FULL = '\ue000', FOOD_HALF = '\ue001', FOOD_SLOT = '\ue003';
    private static final char ROTTEN_FULL = '\ue005', ROTTEN_HALF = '\ue006', ROTTEN_EMPTY = '\ue007';
    // Negative/positive advances from the "space" provider: BACK_1 rewinds over
    // a slot so the icon can be drawn on top of it; the pads make each cell
    // exactly one slot (10 px) wide, so the row's measured width is its real
    // width. Food icons advance 9 px, saturation icons 8 px.
    private static final char BACK_1 = '\ue010', PAD_1 = '\ue012', PAD_2 = '\ue013';
    private static final char[] SATURATION = {'\ue020', '\ue021', '\ue022', '\ue023', '\ue024'};

    /**
     * The same two rows AppleSkin puts in the item tooltip, drawn here with text glyphs
     * (the game's own hunger sprites and AppleSkin's saturation icons): hunger on top of
     * dark slots with a white 1 px outline, saturation below. Both rows read right to left,
     * so a half icon is on the left. More than 10 icons are written as "xN".
     */
    private static List<Component> foodLines(FoodProperties food) {
        List<Component> lines = new ArrayList<>();
        lines.add(hungerRow(food));
        lines.add(saturationRow(food.saturation()));
        return lines;
    }

    private static boolean isRotten(FoodProperties food) {
        for (FoodProperties.PossibleEffect effect : food.effects()) {
            if (effect.effect().getEffect().equals(net.minecraft.world.effect.MobEffects.HUNGER)) return true;
        }
        return false;
    }

    private static Component hungerRow(FoodProperties food) {
        int nutrition = Math.abs(food.nutrition());
        int bars = (int) Math.ceil(nutrition / 2.0);
        String suffix = null;
        if (bars > 10) { suffix = "x" + bars; bars = 1; nutrition = 2; }
        if (bars == 0) return iconText("", "x0");

        boolean rotten = isRotten(food);
        char empty = rotten ? ROTTEN_EMPTY : FOOD_SLOT;   // white outline slot; rotten food keeps the vanilla one
        char full = rotten ? ROTTEN_FULL : FOOD_FULL;
        char half = rotten ? ROTTEN_HALF : FOOD_HALF;

        StringBuilder icons = new StringBuilder();
        // One cell at a time, left to right: slot outline, rewind over it,
        // icon on top, then pad back to a full 10 px slot advance. Doing it
        // per cell keeps the icons exactly on their outlines and makes the
        // measured width equal the drawn width.
        for (int i = 0; i < bars; i++) {
            icons.append(empty).append(BACK_1);
            icons.append(i == 0 && nutrition % 2 == 1 ? half : full);
            icons.append(PAD_1);
        }
        return iconText(icons.toString(), suffix);
    }

    private static Component saturationRow(float saturation) {
        float amount = Math.abs(saturation);
        int bars = (int) Math.ceil(amount / 2f);
        String suffix = null;
        if (bars > 10 || bars == 0) { suffix = "x" + bars; bars = 1; }

        StringBuilder icons = new StringBuilder();
        for (int bar = bars - 1; bar >= 0; bar--) {                          // right to left, so the fullest is on the right
            float effective = amount / 2f - bar;
            int level = effective >= 1f ? 4 : effective > 0.5f ? 3 : effective > 0.25f ? 2 : effective > 0f ? 1 : 0;
            // Pad each 7 px icon to the same 10 px cell as the hunger row,
            // so the two rows line up as columns.
            icons.append(SATURATION[level]).append(PAD_2);
        }
        return iconText(icons.toString(), suffix);
    }

    private static Component iconText(String icons, String suffix) {
        MutableComponent row = Component.literal(icons)
                .withStyle(style -> style.withFont(ICON_FONT).withColor(0xFFFFFF));
        if (suffix != null) {
            row = Component.literal("").append(row)
                    .append(Component.literal((icons.isEmpty() ? "" : " ") + suffix).withStyle(ChatFormatting.GRAY));
        }
        return row;
    }

    private static Component dim(String text) {
        return Component.literal(text).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC);
    }

    /**
     * The same lines vanilla shows when hovering the stack in an inventory,
     * honoring the F3+H "advanced tooltips" toggle. Line 0 is the name.
     */
    private static List<Component> getVanillaLines(Minecraft mc, ItemStack stack) {
        boolean advanced = mc.options.advancedItemTooltips;
        if (advanced != cachedAdvanced || !ItemStack.isSameItemSameComponents(cachedStack, stack)) {
            cachedStack = stack.copyWithCount(1);
            cachedAdvanced = advanced;
            cachedVanillaLines = withoutBlankLines(stack.getTooltipLines(
                    Item.TooltipContext.of(mc.level),
                    mc.player,
                    advanced ? TooltipFlag.ADVANCED : TooltipFlag.NORMAL));
        }
        return cachedVanillaLines;
    }

    /**
     * Some mods (AppleSkin, Enhanced Tooltips and similar) add empty lines to
     * make room for icons and bars that they draw themselves while the vanilla
     * tooltip is rendered. Drag Things draws its own panel, so those widgets
     * never appear and only an unexplained gap would be left. Line 0 is the
     * name; every blank line after it is dropped.
     */
    private static List<Component> withoutBlankLines(List<Component> lines) {
        if (lines.size() <= 1) return lines;
        List<Component> out = new ArrayList<>(lines.size());
        out.add(lines.get(0));
        for (int i = 1; i < lines.size(); i++) {
            if (!lines.get(i).getString().isBlank()) out.add(lines.get(i));
        }
        return out;
    }

    /**
     * Compact mode also drops lines that have no visible width. Resource packs
     * sometimes use private-use glyphs as standalone decoration, and if that
     * glyph is missing it renders as an empty line.
     */
    private static List<Component> withoutHiddenLines(Minecraft mc, List<Component> lines) {
        if (lines.isEmpty()) return lines;
        List<Component> out = new ArrayList<>(lines.size());
        for (Component line : lines) {
            if (line.getString().isBlank()) continue;
            if (mc.font.width(line) <= 0) continue;
            out.add(line);
        }
        return out;
    }

    /**
     * One line per occupied slot, in slot order, e.g. "#3  Diamond x12".
     * Reads the item's own CONTAINER component, which the client already has
     * through normal entity tracking.
     */
    private static List<Component> buildContainerContentLines(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        NonNullList<ItemStack> slots = NonNullList.withSize(CONTAINER_SLOTS, ItemStack.EMPTY);
        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents != null) contents.copyInto(slots);

        for (int i = 0; i < slots.size(); i++) {
            ItemStack s = slots.get(i);
            if (s.isEmpty()) continue;
            Component line = Component.literal("#" + i + "  ").withStyle(ChatFormatting.GRAY)
                    .copy()
                    .append(s.getHoverName().copy().withStyle(rarityColor(s.getRarity())))
                    .append(Component.literal(" x" + s.getCount()).withStyle(ChatFormatting.GRAY));
            lines.add(line);
        }
        if (lines.isEmpty()) {
            lines.add(dim("(empty)"));
        }
        return lines;
    }

    /**
     * Rarity has no style accessor in this mapping, and its 4 colors are
     * stable public constants, so they are mapped by hand.
     */
    private static ChatFormatting rarityColor(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> ChatFormatting.WHITE;
            case UNCOMMON -> ChatFormatting.YELLOW;
            case RARE -> ChatFormatting.AQUA;
            case EPIC -> ChatFormatting.LIGHT_PURPLE;
        };
    }
}