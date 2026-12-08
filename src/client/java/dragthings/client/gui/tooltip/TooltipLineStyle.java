package dragthings.client.gui.tooltip;

/** How the two horizontal frame lines are drawn. */
public enum TooltipLineStyle {
    /** Soft fade at both ends. */
    FADE,
    /** Solid bar that fades from Line Colour to Line End Colour, left to right. */
    GRADIENT,
    /** One solid bar. */
    SOLID,
    /** Broken into dashes. */
    DASHED,
    /** A row of small square dots. */
    DOTTED,
    /** Long dash, short gap, dot, short gap. */
    DASH_DOT,
    /** Only the two ends are drawn, like corner brackets. */
    BRACKET
}
