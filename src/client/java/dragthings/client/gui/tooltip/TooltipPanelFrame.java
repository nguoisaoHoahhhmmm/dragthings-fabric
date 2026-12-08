package dragthings.client.gui.tooltip;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Rarity;
import org.joml.Matrix4f;

/**
 * Draws the tooltip frame for a world-space panel (map/painting/book, bundle)
 * with the same style and resource-pack colours as the real tooltip.
 * The caller supplies the whole panel rect; this class only draws its edge.
 */
public final class TooltipPanelFrame {

    private static final float Z_BG = 0f;
    private static final float Z_EDGE = 0.2f;

    private TooltipPanelFrame() {}

    /**
     * @param x1, y1, x2, y2  panel rect in GUI pixels (y down)
     * @param open            0..1 open/fade factor
     * @param rarity          ACCENT colour source; null = common
     */
    public static void draw(Minecraft mc, VertexConsumer vc, Matrix4f m,
                            float x1, float y1, float x2, float y2,
                            float open, Rarity rarity) {
        draw(mc, vc, m, x1, y1, x2, y2, open, rarity, Z_BG);
    }

    /**
     * Same frame, drawn at an explicit depth. Pass a z below the content that
     * sits on top of it (for example a container's inventory texture) so the
     * two never z-fight; the border keeps its usual 0.2 offset above the fill.
     */
    public static void draw(Minecraft mc, VertexConsumer vc, Matrix4f m,
                            float x1, float y1, float x2, float y2,
                            float open, Rarity rarity, float z) {
        if (x2 <= x1 || y2 <= y1) return;
        TooltipFrameColors.init();
        TooltipFrameColors.refresh(mc);

        if (TooltipSettings.style() == TooltipStyle.VANILLA) {
            vanillaBox(vc, m, x1, y1, x2, y2, open, z);
            return;
        }
        if (TooltipSettings.style() == TooltipStyle.MINIMAL) return;

        // LINES / ACCENT / CORNERS all keep the panel backdrop. The backdrop
        // gets no extra fade here: each caller already fades the whole panel.
        int bg = (Math.round(TooltipSettings.backdropAlpha() * open) << 24)
                | (TooltipSettings.style() == TooltipStyle.ACCENT
                    && TooltipSettings.accentBackdrop()
                        ? TooltipSettings.accentColor(rarity)
                        : TooltipSettings.backdropColor());
        rect(vc, m, x1, y1, x2, y2, z, bg, bg);

        if (TooltipSettings.style() == TooltipStyle.CORNERS) {
            corners(vc, m, x1, y1, x2, y2, open, z + Z_EDGE);
        } else {
            int rgb = TooltipSettings.style() == TooltipStyle.ACCENT
                    ? TooltipSettings.accentColor(rarity)
                    : TooltipSettings.lineColor();
            int alpha = Math.round(TooltipSettings.lineAlpha() * open);
            int t = TooltipSettings.lineThickness();
            int fade = TooltipSettings.lineFade();
            float edgeZ = z + Z_EDGE;
            line(vc, m, x1, x2, y1, t, rgb, alpha, fade, edgeZ);
            line(vc, m, x1, x2, y2 - t, t, rgb, alpha, fade, edgeZ);
        }
    }

    /**
     * Draws one of the long divider bars around a preview panel using the
     * tooltip's own line settings: colour, thickness, fade and line style.
     *
     * @param lineT 0..1 draw-out progress, same role as in the GUI tooltip
     * @param y     top edge of the bar; it grows downward by the line thickness
     */
    public static void divider(Minecraft mc, VertexConsumer vc, Matrix4f m,
                               float cx, float halfW, float y, float z,
                               float lineT, Rarity rarity) {
        if (halfW < 1f || lineT <= 0f) return;
        TooltipStyle style = TooltipSettings.style();
        if (style == TooltipStyle.MINIMAL) return;

        int rgb;
        if (style == TooltipStyle.VANILLA) {
            TooltipFrameColors.init();
            TooltipFrameColors.refresh(mc);
            rgb = TooltipFrameColors.top() & 0xFFFFFF;
        } else if (style == TooltipStyle.ACCENT) {
            rgb = TooltipSettings.accentColor(rarity);
        } else {
            rgb = TooltipSettings.lineColor();
        }

        int alpha = Math.round(TooltipSettings.lineAlpha() * Math.min(1f, lineT * 1.5f));
        if (alpha <= 0) return;
        line(vc, m, cx - halfW, cx + halfW, y, TooltipSettings.lineThickness(),
                rgb, alpha, TooltipSettings.lineFade(), z);
    }

    /** The resource-pack aware tooltip box: dark fill, 1px gradient border, cut corners. */
    private static void vanillaBox(VertexConsumer vc, Matrix4f m,
                                   float x1, float y1, float x2, float y2, float open, float z) {
        int bg = TooltipFrameColors.fade(TooltipFrameColors.background(), open);
        int top = TooltipFrameColors.fade(TooltipFrameColors.top(), open);
        int bottom = TooltipFrameColors.fade(TooltipFrameColors.bottom(), open);
        float edgeZ = z + Z_EDGE;
        rect(vc, m, x1 + 1, y1, x2 - 1, y2, z, bg, bg);
        rect(vc, m, x1, y1 + 1, x1 + 1, y2 - 1, z, bg, bg);
        rect(vc, m, x2 - 1, y1 + 1, x2, y2 - 1, z, bg, bg);
        rect(vc, m, x1 + 1, y1 + 1, x2 - 1, y1 + 2, edgeZ, top, top);
        rect(vc, m, x1 + 1, y2 - 2, x2 - 1, y2 - 1, edgeZ, bottom, bottom);
        rect(vc, m, x1 + 1, y1 + 2, x1 + 2, y2 - 2, edgeZ, top, bottom);
        rect(vc, m, x2 - 2, y1 + 2, x2 - 1, y2 - 2, edgeZ, top, bottom);
    }

    private static void corners(VertexConsumer vc, Matrix4f m,
                                float x1, float y1, float x2, float y2, float open, float z) {
        int alpha = Math.round(TooltipSettings.lineAlpha() * open);
        if (alpha <= 0) return;
        TooltipCornerRenderer.draw(vc, m, x1, y1, x2, y2, z,
                TooltipSettings.lineColor(), alpha, TooltipSettings.lineThickness(),
                TooltipSettings.cornerLength());
    }

    private static void line(VertexConsumer vc, Matrix4f m, float x1, float x2,
                             float y, float t, int rgb, int alpha, int fade, float z) {
        if (alpha <= 0) return;
        int color = (alpha << 24) | rgb;
        switch (TooltipSettings.lineStyle()) {
            case SOLID -> quad(vc, m, x1, x2, y, y + t, z, color);
            case GRADIENT -> gradient(vc, m, x1, x2, y, y + t, z,
                    color, (alpha << 24) | (TooltipSettings.lineColorEnd() & 0xFFFFFF));
            case BRACKET -> {
                float seg = Math.min(x2 - x1, Math.max(6f, fade));
                quad(vc, m, x1, x1 + seg, y, y + t, z, color);
                quad(vc, m, x2 - seg, x2, y, y + t, z, color);
            }
            case DASHED -> {
                float len = Math.max(2f, t * 3f), gap = Math.max(2f, t * 2f);
                for (float x = x1; x < x2; x += len + gap) {
                    quad(vc, m, x, Math.min(x2, x + len), y, y + t, z, color);
                }
            }
            case DOTTED -> {
                float dot = Math.max(1f, t), gap = Math.max(2f, t * 2f);
                for (float x = x1; x < x2; x += dot + gap) {
                    quad(vc, m, x, Math.min(x2, x + dot), y, y + t, z, color);
                }
            }
            case DASH_DOT -> {
                float dash = Math.max(3f, t * 3f), gap = Math.max(2f, t * 2f);
                float dot = Math.max(1f, t);
                float x = x1;
                while (x < x2) {
                    float end = Math.min(x2, x + dash);
                    quad(vc, m, x, end, y, y + t, z, color);
                    x = end + gap;
                    if (x >= x2) break;
                    end = Math.min(x2, x + dot);
                    quad(vc, m, x, end, y, y + t, z, color);
                    x = end + gap;
                }
            }
            default -> TooltipFrameRenderer.fadeBar(vc, m, (x1 + x2) / 2f, (x2 - x1) / 2f,
                    y, y + t, z, rgb, alpha, fade);
        }
    }

    /** Vertical gradient rectangle. */
    private static void rect(VertexConsumer vc, Matrix4f m, float x1, float y1, float x2, float y2,
                             float z, int top, int bottom) {
        vc.addVertex(m, x1, y1, z).setColor(top);
        vc.addVertex(m, x1, y2, z).setColor(bottom);
        vc.addVertex(m, x2, y2, z).setColor(bottom);
        vc.addVertex(m, x2, y1, z).setColor(top);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float x1, float x2,
                             float y1, float y2, float z, int color) {
        vc.addVertex(m, x1, y1, z).setColor(color);
        vc.addVertex(m, x1, y2, z).setColor(color);
        vc.addVertex(m, x2, y2, z).setColor(color);
        vc.addVertex(m, x2, y1, z).setColor(color);
    }

    /** One horizontal bar whose colour blends from left to right. */
    private static void gradient(VertexConsumer vc, Matrix4f m, float x1, float x2,
                                 float y1, float y2, float z, int left, int right) {
        vc.addVertex(m, x1, y1, z).setColor(left);
        vc.addVertex(m, x1, y2, z).setColor(left);
        vc.addVertex(m, x2, y2, z).setColor(right);
        vc.addVertex(m, x2, y1, z).setColor(right);
    }
}
