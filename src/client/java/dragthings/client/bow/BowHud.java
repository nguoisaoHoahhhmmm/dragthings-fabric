package dragthings.client.bow;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dragthings.client.ItemDragHandler;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BowItem;

/** The crosshair, power bar and hint text shown while holding a dragged weapon. */
final class BowHud {

    private BowHud() {}

    private static final ResourceLocation CURSOR_SPRITE = ResourceLocation.withDefaultNamespace("hud/crosshair");
    private static final int CURSOR_SIZE = 15;

    static void render(GuiGraphics g, DeltaTracker tracker) {
        Minecraft mc = Minecraft.getInstance();
        BowAimState s = BowAimHandler.state();
        if (s.boundId < 0 || mc.options.hideGui || mc.player == null) return;
        ItemEntity bow = ItemDragHandler.getDraggedItem();
        if (bow == null || bow.getId() != s.boundId) return;

        int w = g.guiWidth();
        int h = g.guiHeight();

        Component hint = hint(mc, s);
        g.drawCenteredString(mc.font, hint, w / 2, h - 66, 0xFFFFFFFF);

        if (s.crossbow && s.drawing && !s.charged) {
            // Loading: only the progress bar, in the middle of the screen below the hint.
            ArrowBarRenderer.draw(g, w / 2, h / 2 + 12,
                    Math.min(1f, s.drawTicks / (float) s.overdrawTicks), false, s.drawTicks);
            return;
        }
        if (!BowAimHandler.isAiming()) return;
        BowCursor.ensure();
        int x = (int) BowCursor.x();
        int y = (int) BowCursor.y();

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
        );
        g.blitSprite(CURSOR_SPRITE, x - CURSOR_SIZE / 2, y - CURSOR_SIZE / 2, CURSOR_SIZE, CURSOR_SIZE);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();

        float power = s.crossbow ? 1f
                : (s.trident || s.simpleThrowable) ? Math.min(1f, s.drawTicks / (float) BowAimState.TRIDENT_CHARGE)
                : s.fishing ? Math.min(1f, s.drawTicks / (float) s.fishingCharge)
                : BowItem.getPowerForTime(s.drawTicks);
        boolean slipping = !s.crossbow && !s.trident && !s.simpleThrowable && !s.fishing
                && s.drawTicks > s.overdrawTicks - 20;
        ArrowBarRenderer.draw(g, x, y + CURSOR_SIZE / 2 + 4, power, slipping, s.drawTicks);
    }

    private static Component hint(Minecraft mc, BowAimState s) {
        Component key = BowAimHandler.drawKey().getTranslatedKeyMessage();
        if (s.crossbow && s.drawing && !s.charged) {
            return Component.translatable("dragthings.bow.hint.loading");
        } else if (s.fishing && s.reeling) {
            return Component.translatable("dragthings.bow.hint.fishing_reeling", key);
        } else if (s.fishing && s.drawing) {
            return Component.translatable("dragthings.bow.hint.fishing_aim", key);
        } else if (s.drawing) {
            return Component.translatable("dragthings.bow.hint.aim", key);
        } else if (s.charged) {
            return Component.translatable("dragthings.bow.hint.loaded", key);
        } else if (s.fishing && s.hooked) {
            return Component.translatable("dragthings.bow.hint.fishing_reel", key);
        } else if (s.fishing) {
            return Component.translatable("dragthings.bow.hint.fishing_cast", key);
        } else if (s.nocked && s.simpleThrowable) {
            return Component.translatable("dragthings.bow.hint.throw", key);
        } else if (s.nocked && s.trident) {
            return Component.translatable("dragthings.bow.hint.windup", key);
        } else if (s.nocked && s.crossbow) {
            return Component.translatable("dragthings.bow.hint.load", key);
        } else if (s.nocked) {
            return Component.translatable("dragthings.bow.hint.draw", key);
        } else if (s.overdrawFlash > 0) {
            return Component.translatable("dragthings.bow.hint.overdrawn");
        } else if (s.crossbow) {
            return Component.translatable("dragthings.bow.hint.nock_crossbow");
        }
        return Component.translatable("dragthings.bow.hint.nock");
    }
}
