package dragthings.client.gui.tooltip;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/**
 * The eight small segments that make up the CORNERS style. Shared by the GUI
 * tooltip and the world-space panels so the corner marks follow the same
 * line-style setting as the normal frame lines.
 */
final class TooltipCornerRenderer {

    private TooltipCornerRenderer() {}

    static void draw(VertexConsumer vc, Matrix4f m,
                     float x1, float y1, float x2, float y2, float z,
                     int rgb, int alpha, float thickness, float maxLength) {
        if (alpha <= 0 || x2 <= x1 || y2 <= y1) return;

        float t = thickness;
        float len = Math.min(maxLength,
                Math.min((x2 - x1) * 0.4f, (y2 - y1) * 0.6f));
        int color = (alpha << 24) | (rgb & 0xFFFFFF);
        int fade = TooltipSettings.lineFade();

        // Top-left: both arms start at the outer corner.
        arm(vc, m, x1, y1, x1 + len, y1 + t, z, color, fade, true);
        arm(vc, m, x1, y1, x1 + t, y1 + len, z, color, fade, true);
        // Top-right: horizontal ends at the corner, vertical starts at it.
        arm(vc, m, x2 - len, y1, x2, y1 + t, z, color, fade, false);
        arm(vc, m, x2 - t, y1, x2, y1 + len, z, color, fade, true);
        // Bottom-left: horizontal starts at the corner, vertical ends at it.
        arm(vc, m, x1, y2 - t, x1 + len, y2, z, color, fade, true);
        arm(vc, m, x1, y2 - len, x1 + t, y2, z, color, fade, false);
        // Bottom-right: both arms end at the outer corner.
        arm(vc, m, x2 - len, y2 - t, x2, y2, z, color, fade, false);
        arm(vc, m, x2 - t, y2 - len, x2, y2, z, color, fade, false);
    }

    /**
     * @param cornerAtStart true when the first coordinate is the outer corner;
     *                      only the fade direction depends on this
     */
    private static void arm(VertexConsumer vc, Matrix4f m,
                            float x1, float y1, float x2, float y2, float z,
                            int color, int fade, boolean cornerAtStart) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        boolean horizontal = dx >= dy;
        float length = horizontal ? dx : dy;
        if (length <= 0f) return;

        switch (TooltipSettings.lineStyle()) {
            case SOLID -> quad(vc, m, x1, y1, x2, y2, z, color);
            case FADE -> {
                int clear = color & 0x00FFFFFF;
                if (horizontal) {
                    gradient(vc, m, x1, y1, x2, y2, z,
                            cornerAtStart ? color : clear,
                            cornerAtStart ? clear : color, true);
                } else {
                    gradient(vc, m, x1, y1, x2, y2, z,
                            cornerAtStart ? color : clear,
                            cornerAtStart ? clear : color, false);
                }
            }
            case GRADIENT -> {
                int alpha = color >>> 24;
                int from = color;
                int to = (alpha << 24) | (TooltipSettings.lineColorEnd() & 0xFFFFFF);
                gradient(vc, m, x1, y1, x2, y2, z,
                        cornerAtStart ? from : to,
                        cornerAtStart ? to : from, horizontal);
            }
            case DASHED -> {
                float cross = Math.min(dx, dy);
                float dash = Math.max(2f, cross * 3f);
                float gap = Math.max(2f, cross * 2f);
                for (float p = 0f; p < length; p += dash + gap) {
                    float q = Math.min(length, p + dash);
                    if (horizontal) quad(vc, m, x1 + p, y1, x1 + q, y2, z, color);
                    else quad(vc, m, x1, y1 + p, x2, y1 + q, z, color);
                }
            }
            case DOTTED -> {
                float cross = Math.min(dx, dy);
                float dot = Math.max(1f, cross);
                float gap = Math.max(2f, cross * 2f);
                for (float p = 0f; p < length; p += dot + gap) {
                    float q = Math.min(length, p + dot);
                    if (horizontal) quad(vc, m, x1 + p, y1, x1 + q, y2, z, color);
                    else quad(vc, m, x1, y1 + p, x2, y1 + q, z, color);
                }
            }
            case DASH_DOT -> {
                float cross = Math.min(dx, dy);
                float dash = Math.max(3f, cross * 3f);
                float gap = Math.max(2f, cross * 2f);
                float dot = Math.max(1f, cross);
                float p = 0f;
                while (p < length) {
                    float q = Math.min(length, p + dash);
                    if (horizontal) quad(vc, m, x1 + p, y1, x1 + q, y2, z, color);
                    else quad(vc, m, x1, y1 + p, x2, y1 + q, z, color);
                    p = q + gap;
                    if (p >= length) break;
                    q = Math.min(length, p + dot);
                    if (horizontal) quad(vc, m, x1 + p, y1, x1 + q, y2, z, color);
                    else quad(vc, m, x1, y1 + p, x2, y1 + q, z, color);
                    p = q + gap;
                }
            }
            case BRACKET -> {
                float segment = Math.min(length, Math.max(6f, fade));
                if (horizontal) {
                    quad(vc, m, x1, y1, x1 + segment, y2, z, color);
                    quad(vc, m, x2 - segment, y1, x2, y2, z, color);
                } else {
                    quad(vc, m, x1, y1, x2, y1 + segment, z, color);
                    quad(vc, m, x1, y2 - segment, x2, y2, z, color);
                }
            }
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
                             float x1, float y1, float x2, float y2, float z, int color) {
        vc.addVertex(m, x1, y1, z).setColor(color);
        vc.addVertex(m, x1, y2, z).setColor(color);
        vc.addVertex(m, x2, y2, z).setColor(color);
        vc.addVertex(m, x2, y1, z).setColor(color);
    }

    private static void gradient(VertexConsumer vc, Matrix4f m,
                                 float x1, float y1, float x2, float y2, float z,
                                 int startColor, int endColor, boolean horizontal) {
        if (horizontal) {
            vc.addVertex(m, x1, y1, z).setColor(startColor);
            vc.addVertex(m, x1, y2, z).setColor(startColor);
            vc.addVertex(m, x2, y2, z).setColor(endColor);
            vc.addVertex(m, x2, y1, z).setColor(endColor);
        } else {
            vc.addVertex(m, x1, y1, z).setColor(startColor);
            vc.addVertex(m, x1, y2, z).setColor(endColor);
            vc.addVertex(m, x2, y2, z).setColor(endColor);
            vc.addVertex(m, x2, y1, z).setColor(startColor);
        }
    }
}
