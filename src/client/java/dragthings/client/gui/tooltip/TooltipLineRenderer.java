package dragthings.client.gui.tooltip;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/**
 * Draws the animated frame using the current style and line settings. Shared
 * by the GUI and the world-space billboard so both look the same.
 */
final class TooltipLineRenderer {

    private TooltipLineRenderer() {}

    /**
     * Draws the backdrop and/or frame between the animated edges.
     *
     * @param topY       top edge of the box (the top frame line starts here)
     * @param bottomY    bottom frame line starts here and extends down by thickness
     * @param accentRgb  ACCENT colour, taken from the item's rarity
     * @param lineZ      depth for the lines
     * @param backdropZ  depth for the fill behind the lines
     */
    static void draw(VertexConsumer vc, Matrix4f m,
                     float cx, float halfW, float topY, float bottomY,
                     float lineT, float openT, float lineZ, float backdropZ,
                     int accentRgb) {
        float x1 = cx - halfW;
        float x2 = cx + halfW;
        if (x2 <= x1) return;

        int thickness = TooltipSettings.lineThickness();
        int fade = TooltipSettings.lineFade();
        int lineAlpha = Math.round(TooltipSettings.lineAlpha() * Math.min(1f, lineT * 1.5f));
        int backdropAlpha = Math.round(TooltipSettings.backdropAlpha() * openT);

        switch (TooltipSettings.style()) {
            case MINIMAL -> { /* no frame, no backdrop: only the text */ }
            case CORNERS -> corners(vc, m, x1, x2, topY, bottomY + thickness,
                    openT, lineZ, backdropZ, thickness, lineAlpha, backdropAlpha, fade);
            case ACCENT -> {
                int backdropRgb = TooltipSettings.accentBackdrop()
                        ? accentRgb : TooltipSettings.backdropColor();
                int backdropPeak = TooltipSettings.accentBackdrop()
                        ? Math.round(backdropAlpha * 0.55f) : backdropAlpha;
                backdrop(vc, m, cx, halfW, topY, bottomY, backdropZ,
                        backdropRgb, backdropPeak, fade, thickness);
                lines(vc, m, cx, halfW, topY, bottomY, lineZ, accentRgb, lineAlpha, thickness, fade);
            }
            default -> { // LINES (VANILLA is drawn by the caller)
                backdrop(vc, m, cx, halfW, topY, bottomY, backdropZ,
                        TooltipSettings.backdropColor(), backdropAlpha, fade, thickness);
                lines(vc, m, cx, halfW, topY, bottomY, lineZ,
                        TooltipSettings.lineColor(), lineAlpha, thickness, fade);
            }
        }
    }

    // ── LINES / ACCENT ──────────────────────────────────────────────────────

    private static void backdrop(VertexConsumer vc, Matrix4f m, float cx, float halfW,
                                 float topY, float bottomY, float z, int rgb, int alpha,
                                 int fade, int thickness) {
        if (alpha > 0 && bottomY > topY + thickness && halfW > 0.5f) {
            TooltipFrameRenderer.fadeBar(vc, m, cx, halfW, topY + thickness, bottomY,
                    z, rgb, alpha, fade);
        }
    }

    private static void lines(VertexConsumer vc, Matrix4f m, float cx, float halfW,
                              float topY, float bottomY, float z, int rgb, int alpha,
                              int thickness, int fade) {
        if (alpha <= 0 || halfW <= 0f) return;
        line(vc, m, cx, halfW, topY, thickness, z, rgb, alpha, fade);
        if (bottomY > topY) {
            line(vc, m, cx, halfW, bottomY, thickness, z, rgb, alpha, fade);
        }
    }

    private static void line(VertexConsumer vc, Matrix4f m,
                             float cx, float halfW, float y, float thickness,
                             float z, int rgb, int alpha, int fade) {
        float x1 = cx - halfW;
        float x2 = cx + halfW;
        int solid = (alpha << 24) | (rgb & 0xFFFFFF);

        switch (TooltipSettings.lineStyle()) {
            case SOLID -> quad(vc, m, x1, x2, y, y + thickness, z, solid);
            case GRADIENT -> gradient(vc, m, x1, x2, y, y + thickness, z,
                    solid, (alpha << 24) | (TooltipSettings.lineColorEnd() & 0xFFFFFF));
            case DASHED -> dashed(vc, m, x1, x2, y, thickness, z, solid);
            case DOTTED -> dotted(vc, m, x1, x2, y, thickness, z, solid);
            case DASH_DOT -> dashDot(vc, m, x1, x2, y, thickness, z, solid);
            case BRACKET -> {
                float segment = Math.min(halfW, Math.max(6f, fade));
                quad(vc, m, x1, x1 + segment, y, y + thickness, z, solid);
                quad(vc, m, x2 - segment, x2, y, y + thickness, z, solid);
            }
            default -> TooltipFrameRenderer.fadeBar(vc, m, cx, halfW, y, y + thickness,
                    z, rgb, alpha, fade);
        }
    }

    private static void dashed(VertexConsumer vc, Matrix4f m,
                               float x1, float x2, float y, float thickness,
                               float z, int solid) {
        float length = Math.max(2f, thickness * 3f);
        float gap = Math.max(2f, thickness * 2f);
        float x = x1;
        while (x < x2) {
            float end = Math.min(x2, x + length);
            quad(vc, m, x, end, y, y + thickness, z, solid);
            x = end + gap;
        }
    }

    private static void dotted(VertexConsumer vc, Matrix4f m,
                               float x1, float x2, float y, float thickness,
                               float z, int solid) {
        float dot = Math.max(1f, thickness);
        float gap = Math.max(2f, thickness * 2f);
        float x = x1;
        while (x < x2) {
            float end = Math.min(x2, x + dot);
            quad(vc, m, x, end, y, y + thickness, z, solid);
            x = end + gap;
        }
    }

    private static void dashDot(VertexConsumer vc, Matrix4f m,
                                float x1, float x2, float y, float thickness,
                                float z, int solid) {
        float dash = Math.max(3f, thickness * 3f);
        float gap = Math.max(2f, thickness * 2f);
        float dot = Math.max(1f, thickness);
        float x = x1;
        while (x < x2) {
            float end = Math.min(x2, x + dash);
            quad(vc, m, x, end, y, y + thickness, z, solid);
            x = end + gap;
            if (x >= x2) break;
            end = Math.min(x2, x + dot);
            quad(vc, m, x, end, y, y + thickness, z, solid);
            x = end + gap;
        }
    }

    // ── CORNERS ─────────────────────────────────────────────────────────────

    private static void corners(VertexConsumer vc, Matrix4f m,
                                float x1, float x2, float topY, float bottomY,
                                float openT, float lineZ, float backdropZ,
                                int thickness, int lineAlpha, int backdropAlpha, int fade) {
        if (openT <= 0f) return;

        // Very faint panel behind the marks.
        int bgAlpha = Math.round(backdropAlpha * TooltipSettings.cornerBackdropPercent() / 100f);
        if (bgAlpha > 0 && bottomY > topY && x2 > x1) {
            TooltipFrameRenderer.fadeBar(vc, m, (x1 + x2) / 2f, (x2 - x1) / 2f,
                    topY, bottomY, backdropZ, TooltipSettings.backdropColor(), bgAlpha, fade);
        }

        int alpha = Math.round(lineAlpha * Math.min(1f, openT * 1.5f));
        if (alpha <= 0 || x2 <= x1 || bottomY <= topY) return;

        TooltipCornerRenderer.draw(vc, m, x1, topY, x2, bottomY, lineZ,
                TooltipSettings.lineColor(), alpha, thickness, TooltipSettings.cornerLength());
    }

    // ── Geometry helpers ────────────────────────────────────────────────────

    private static void quad(VertexConsumer vc, Matrix4f m,
                             float x1, float x2, float y1, float y2, float z, int color) {
        vc.addVertex(m, x1, y1, z).setColor(color);
        vc.addVertex(m, x1, y2, z).setColor(color);
        vc.addVertex(m, x2, y2, z).setColor(color);
        vc.addVertex(m, x2, y1, z).setColor(color);
    }

    /** One horizontal bar whose colour blends from left to right. */
    private static void gradient(VertexConsumer vc, Matrix4f m,
                                 float x1, float x2, float y1, float y2, float z,
                                 int left, int right) {
        vc.addVertex(m, x1, y1, z).setColor(left);
        vc.addVertex(m, x1, y2, z).setColor(left);
        vc.addVertex(m, x2, y2, z).setColor(right);
        vc.addVertex(m, x2, y1, z).setColor(right);
    }
}
