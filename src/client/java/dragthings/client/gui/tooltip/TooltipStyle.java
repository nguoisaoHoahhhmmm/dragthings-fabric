package dragthings.client.gui.tooltip;

/** How the body frame looks. */
public enum TooltipStyle {
    /** Two thin white lines and a dark backdrop. */
    LINES,
    /** No frame and no backdrop: just the text with its drop shadow. */
    MINIMAL,
    /** The LINES frame, with the lines and backdrop tinted by the item's rarity. */
    ACCENT,
    /** Only four corner marks, like a scope, over a very faint backdrop. */
    CORNERS,
    /** The game's own tooltip background and frame. */
    VANILLA
}
