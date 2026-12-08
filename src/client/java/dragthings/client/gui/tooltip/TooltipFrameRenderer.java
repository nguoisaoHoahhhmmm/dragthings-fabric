package dragthings.client.gui.tooltip;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Rarity;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Draws the animated frame: two thin white lines that fade out toward both
 * ends, which draw out and then move apart, with the body text revealed in
 * the gap between them. Timing and size come from {@link TooltipAnimator};
 * the lines of text from {@link TooltipContent}. The name, hint and footer
 * are NOT drawn here; they are plain text.
 */
public final class TooltipFrameRenderer {

    private TooltipFrameRenderer() {}

    // ── Tuning (visual only) ──────────────────────────────────────────────
    /**
     * false: both lines start together at the top edge, the lower one drops
     * down. true: both start in the middle of the box and move apart.
     */
    private static final ResourceLocation VANILLA_BACKGROUND =
            ResourceLocation.withDefaultNamespace("tooltip/background");
    private static final ResourceLocation VANILLA_FRAME =
            ResourceLocation.withDefaultNamespace("tooltip/frame");
    private static final boolean OPEN_FROM_CENTER = false;
    /** Default fade when a caller does not pass one. */
    private static final int DEFAULT_END_FADE = 40;

    /** Frame centered on the screen, as long as it needs to be, never past the bottom. */
    public static int render(GuiGraphics g, Minecraft mc, TooltipAnimator anim,
                             List<Component> body, int top) {
        int screenH = mc.getWindow().getGuiScaledHeight();
        return renderAt(g, mc, anim, body, mc.getWindow().getGuiScaledWidth() / 2f, top,
                Math.max(40, screenH - top - 40), Rarity.COMMON);
    }

    /**
     * Draws one frame centered on {@code cx} with its upper edge at {@code top}.
     * Taller than {@code maxHeight} turns into several columns. Returns the Y
     * just below the lower line, so text under the frame can follow it as it
     * opens and closes.
     */
    public static int renderAt(GuiGraphics g, Minecraft mc, TooltipAnimator anim,
                               List<Component> body, float cx, int top, int maxHeight) {
        return renderAt(g, mc, anim, body, cx, top, maxHeight, Rarity.COMMON);
    }

    /** Same as above, with the item rarity used by the ACCENT style. */
    public static int renderAt(GuiGraphics g, Minecraft mc, TooltipAnimator anim,
                               List<Component> body, float cx, int top, int maxHeight,
                               Rarity rarity) {
        if (body.isEmpty()) return top;

        TooltipLayout layout = TooltipLayout.of(mc.font, body, maxHeight);
        anim.setTargetSize(layout.width, layout.height);

        float w = anim.width();
        float h = anim.height();
        float lineT = anim.lineT();
        float openT = anim.openT();

        float bottom = top + h;
        float anchor = OPEN_FROM_CENTER ? top + h / 2f : top;

        // Both lines start at the anchor and move out to the box edges.
        int topY = Math.round(anchor - openT * (anchor - top));
        int bottomY = Math.round(anchor + openT * (bottom - anchor));
        float lineHalfW = w * lineT / 2f;
        int thickness = TooltipSettings.frameLineThickness();

        if (TooltipSettings.style() == TooltipStyle.VANILLA) {
            // The game's own tooltip: the box grows with the same animation.
            int halfW = Math.round(lineHalfW);
            int boxX = Math.round(cx) - halfW;
            int boxW = halfW * 2;
            int boxH = bottomY - topY + 1;
            if (boxW >= 8 && boxH >= 8) {
                g.blitSprite(VANILLA_BACKGROUND, boxX, topY, boxW, boxH);
                g.blitSprite(VANILLA_FRAME, boxX, topY, boxW, boxH);
            }
        } else {
            TooltipLineRenderer.draw(g.bufferSource().getBuffer(RenderType.gui()),
                    g.pose().last().pose(), cx, lineHalfW, topY, bottomY,
                    lineT, openT, 0f, 0f, TooltipSettings.accentColor(rarity));
        }
        g.flush(); // quads must be on screen before the scissor changes

        // Text, clipped to the gap between the lines so it is revealed as
        // they move apart.
        int textAlpha = Math.round(255f * openT);
        if (textAlpha >= 8 && bottomY - topY > thickness) {
            g.enableScissor(
                    (int) Math.floor(cx - w / 2f), topY + thickness,
                    (int) Math.ceil(cx + w / 2f), bottomY);
            int color = (textAlpha << 24) | TooltipSettings.textColor();
            boolean shadow = TooltipSettings.textShadow();
            float left = cx - layout.width / 2f;
            boolean centered = TooltipSettings.alignment() == TooltipAlignment.CENTER;
            for (int c = 0; c < layout.columns.size(); c++) {
                int y = top + layout.paddingY;
                for (Component line : layout.columns.get(c)) {
                    int x = Math.round(centered
                            ? left + layout.columnX[c] + (layout.columnWidth[c] - mc.font.width(line)) / 2f
                            : left + layout.columnX[c]);
                    g.drawString(mc.font, line, x, y, color, shadow);
                    y += layout.lineHeight;
                }
            }
            g.disableScissor();
        }

        return bottomY + thickness;
    }

    /**
     * A horizontal bar centered on cx that is fully opaque in the middle and
     * fades to transparent at both ends, drawn as three vertex-colored quads.
     */
    public static void fadeBar(GuiGraphics g, float cx, float halfW, float y1, float y2,
                               int rgb, int peakAlpha) {
        fadeBar(g.bufferSource().getBuffer(RenderType.gui()), g.pose().last().pose(),
                cx, halfW, y1, y2, 0f, rgb, peakAlpha);
    }

    /** Same bar into any vertex consumer / matrix (used by the world-space billboard). */
    public static void fadeBar(VertexConsumer vc, Matrix4f m, float cx, float halfW, float y1, float y2,
                               float z, int rgb, int peakAlpha) {
        fadeBar(vc, m, cx, halfW, y1, y2, z, rgb, peakAlpha, DEFAULT_END_FADE);
    }

    /** Fading bar with a custom fade length at each end (0 = hard ends). */
    public static void fadeBar(VertexConsumer vc, Matrix4f m, float cx, float halfW, float y1, float y2,
                               float z, int rgb, int peakAlpha, int fadeLength) {
        if (halfW < 1f || peakAlpha <= 0 || y2 <= y1) return;

        float fade = Math.min(Math.max(0, fadeLength), halfW * 0.5f);
        float xl = cx - halfW;
        float xr = cx + halfW;

        int clear = rgb & 0xFFFFFF;
        int solid = (Math.min(peakAlpha, 255) << 24) | (rgb & 0xFFFFFF);

        quad(vc, m, xl, xl + fade, y1, y2, z, clear, solid);
        quad(vc, m, xl + fade, xr - fade, y1, y2, z, solid, solid);
        quad(vc, m, xr - fade, xr, y1, y2, z, solid, clear);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float x1, float x2, float y1, float y2, float z,
                             int colorLeft, int colorRight) {
        vc.addVertex(m, x1, y1, z).setColor(colorLeft);
        vc.addVertex(m, x1, y2, z).setColor(colorLeft);
        vc.addVertex(m, x2, y2, z).setColor(colorRight);
        vc.addVertex(m, x2, y1, z).setColor(colorRight);
    }
}