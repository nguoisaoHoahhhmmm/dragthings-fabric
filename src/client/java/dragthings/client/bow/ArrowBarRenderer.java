package dragthings.client.bow;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dragthings.Dragthings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class ArrowBarRenderer {

    private ArrowBarRenderer() {}

    private static final ResourceLocation SPRITE =
            ResourceLocation.fromNamespaceAndPath(Dragthings.MOD_ID, "bow/arrow_bar");

    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(Dragthings.MOD_ID, "bow/arrow_bar_background");

    /** Used only if the sprite size cannot be read. */
    private static final int FALLBACK_W = 16;
    private static final int FALLBACK_H = 16;

    /** Brightness of the bar while the arrow is about to slip out (it blinks between 1 and this). */
    private static final float WARNING_DIM = 0.3f;

    /** Height in GUI pixels, so callers can place things below it. */
    public static int height() {
        try {
            return Minecraft.getInstance().getGuiSprites().getSprite(SPRITE).contents().height();
        } catch (Throwable ignored) {
            return FALLBACK_H;
        }
    }

    private static int width() {
        try {
            return Minecraft.getInstance().getGuiSprites().getSprite(SPRITE).contents().width();
        } catch (Throwable ignored) {
            return FALLBACK_W;
        }
    }

    /** The plate's own size; it should be the arrow plus a 1 pixel margin all around. */
    private static int backgroundWidth() {
        try {
            return Minecraft.getInstance().getGuiSprites().getSprite(BACKGROUND).contents().width();
        } catch (Throwable ignored) {
            return width() + 2;
        }
    }

    private static int backgroundHeight() {
        try {
            return Minecraft.getInstance().getGuiSprites().getSprite(BACKGROUND).contents().height();
        } catch (Throwable ignored) {
            return height() + 2;
        }
    }

    /**
     * @param centerX   horizontal centre of the bar
     * @param topY      top edge of the bar
     * @param progress  0 (nothing) to 1 (full power)
     * @param warning   true while the arrow is about to slip: the bar blinks
     * @param ticks     draw time in ticks, drives the blinking
     */
    public static void draw(GuiGraphics g, int centerX, int topY, float progress,
                            boolean warning, int ticks) {
        int w = width();
        int h = height();
        int x0 = centerX - w / 2;

        // The plate shows as soon as drawing starts, so you can see where the bar is.
        int bw = backgroundWidth();
        int bh = backgroundHeight();
        g.blitSprite(BACKGROUND, x0 - (bw - w) / 2, topY - (bh - h) / 2, bw, bh);

        if (progress <= 0f) return;
        // Always show at least one pixel once drawing has started, and never more than the full width.
        int filled = Math.max(1, Math.min(w, Math.round(w * progress)));

        // The blend ignores the alpha of the vertex colour, so dimming has to scale the colour itself.
        float v = warning && (ticks / 3) % 2 == 0 ? WARNING_DIM : 1f;

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
        );
        g.setColor(v, v, v, 1f);

        // Reveal the sprite from the left up to the progress, instead of squeezing it.
        g.enableScissor(x0, topY, x0 + filled, topY + h);
        g.blitSprite(SPRITE, x0, topY, w, h);
        g.disableScissor();

        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
