package dragthings.client.gui.tooltip;

import dragthings.client.DragThingsConfig;
import net.minecraft.world.item.Rarity;

/** Tooltip visual settings, read live from the Cloth config (tooltip section). */
public final class TooltipSettings {
    private TooltipSettings() {}
    public static TooltipStyle style() { return DragThingsConfig.get().tooltip.style;}

    /** Extra horizontal room around the body text that each style needs. */
    public static int layoutPaddingX() {
        return style() == TooltipStyle.MINIMAL
                ? 2 : DragThingsConfig.get().tooltip.text.paddingX;
    }

    /** Extra vertical room above/below the body text that each style needs. */
    public static int layoutPaddingY() {
        return style() == TooltipStyle.MINIMAL
                ? 2 : DragThingsConfig.get().tooltip.text.paddingY;
    }

    /** Default colour for body lines that do not set their own. */
    public static int textColor() {
        return DragThingsConfig.get().tooltip.text.color;
    }

    /** Drop shadow behind the body text. */
    public static boolean textShadow() {
        return DragThingsConfig.get().tooltip.text.shadow;
    }

    /** ACCENT also tints the backdrop with the item's rarity colour. */
    public static boolean accentBackdrop() {
        return DragThingsConfig.get().tooltip.lines.accentBackdrop;
    }

    /** Length of one corner mark in the CORNERS style, in pixels. */
    public static int cornerLength() {
        return DragThingsConfig.get().tooltip.lines.cornerLength;
    }

    /** Opacity of the CORNERS backdrop, as a percent of the normal backdrop. */
    public static int cornerBackdropPercent() {
        return DragThingsConfig.get().tooltip.lines.cornerBackdrop;
    }

    /** ACCENT frame colour: white, yellow, aqua or violet by item rarity. */
    public static int accentColor(Rarity rarity) {
        return switch (rarity == null ? Rarity.COMMON : rarity) {
            case COMMON -> 0xFFFFFF;
            case UNCOMMON -> 0xFFFF55;
            case RARE -> 0x55FFFF;
            case EPIC -> 0xFF55FF;
        };
    }

    public static TooltipMode mode() { return DragThingsConfig.get().tooltip.mode; }

    /** LEFT: lines share a left edge. CENTER: each line is centered. */
    public static TooltipAlignment alignment() { return DragThingsConfig.get().tooltip.alignment; }

    /** Drop spacer lines and use tighter frame padding (third-party tooltip mods). */
    public static boolean compact() { return DragThingsConfig.get().tooltip.compact; }

    /** How the two frame lines are drawn (LINES and ACCENT). */
    public static TooltipLineStyle lineStyle() { return DragThingsConfig.get().tooltip.lines.lineStyle; }

    /** Thickness of the frame lines and corner marks, in pixels. */
    public static int lineThickness() { return DragThingsConfig.get().tooltip.lines.lineThickness; }

    /** Thickness that actually affects layout: VANILLA and MINIMAL have no drawn border. */
    public static int frameLineThickness() {
        return switch (style()) {
            case LINES, ACCENT, CORNERS -> lineThickness();
            default -> 1;
        };
    }

    /** RGB of the frame lines. */
    public static int lineColor() { return DragThingsConfig.get().tooltip.lines.lineColor; }

    /** Right/end RGB used by the GRADIENT line style. */
    public static int lineColorEnd() { return DragThingsConfig.get().tooltip.lines.lineColorEnd; }

    /** Frame-line opacity as 0..255. */
    public static int lineAlpha() {
        return Math.round(DragThingsConfig.get().tooltip.lines.lineAlpha * 255f / 100f);
    }

    /** Length of the soft fade at each end of a line, in pixels. */
    public static int lineFade() { return DragThingsConfig.get().tooltip.lines.lineFade; }

    /** Backdrop opacity as 0..255. */
    public static int backdropAlpha() {
        return Math.round(DragThingsConfig.get().tooltip.lines.backdropAlpha * 255f / 100f);
    }

    /** RGB of the backdrop between the lines. */
    public static int backdropColor() { return DragThingsConfig.get().tooltip.lines.backdropColor; }

    /** Gap in GUI pixels between the item and the panel (SIDE). */
    public static int sideGap() { return DragThingsConfig.get().tooltip.sideGap; }

    /** Distance in blocks from the item to the panel (BILLBOARD). */
    public static float billboardGap() { return DragThingsConfig.get().tooltip.billboardDistance / 100f; }

    /** World size of one GUI pixel at 2.5 blocks away (BILLBOARD). */
    public static float billboardPixelSize() { return 0.011f * DragThingsConfig.get().tooltip.billboardSize / 100f; }
}