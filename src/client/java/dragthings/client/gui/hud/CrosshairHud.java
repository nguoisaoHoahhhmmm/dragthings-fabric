package dragthings.client.gui.hud;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dragthings.Dragthings;
import dragthings.client.DragThingsConfig;
import dragthings.client.ItemDragHandler;
import dragthings.mobdrag.MobDragHandler;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;

import java.util.Locale;

/**
 * Replaces the vanilla crosshair with a custom sprite while the player is
 * looking at something draggable or is dragging it.
 *
 * Sprites live in the GUI atlas, so any size works and the file is picked up
 * automatically (add a .png.mcmeta next to it for animation / nine-slice):
 *
 *   assets/dragthings/textures/gui/sprites/crosshair/drag_hovering.png
 *   assets/dragthings/textures/gui/sprites/crosshair/drag_dragging.png
 *
 * Styles ({@link CrosshairStyle}): DEFAULT uses the files above, SMALL uses the
 * same names under crosshair/small/, and CUSTOM uses crosshair/&lt;name&gt;/ where
 * the name is typed in the config, so a resource pack can ship its own set (or
 * simply replace the default files). A missing sprite falls back to DEFAULT.
 *
 * The sprite is drawn at its own pixel size (x the "scale" option), centred
 * on the screen.
 */
public final class CrosshairHud {

    public enum State { NONE, HOVERING, DRAGGING }

    private static final ResourceLocation DEFAULT_HOVERING =
            ResourceLocation.fromNamespaceAndPath(Dragthings.MOD_ID, "crosshair/drag_hovering");
    private static final ResourceLocation DEFAULT_DRAGGING =
            ResourceLocation.fromNamespaceAndPath(Dragthings.MOD_ID, "crosshair/drag_dragging");

    /** Used only if the sprite size cannot be read (vanilla crosshair size). */
    private static final int FALLBACK_SIZE = 15;
    /** Pop-in animation when the state changes: grows from POP_FROM to 1 and fades in. */
    private static final float POP_SECONDS = 0.12f;
    private static final float POP_FROM = 0.7f;

    private static State shown = State.NONE;
    private static long changedAtNanos = 0L;

    private CrosshairHud() {}

    public static void init() {
        HudRenderCallback.EVENT.register(CrosshairHud::render);
    }

    // ── State ─────────────────────────────────────────────────────────────

    /** What the crosshair should currently show. */
    public static State currentState() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return State.NONE;
        if (mc.screen != null || mc.options.hideGui) return State.NONE;
        if (!mc.options.getCameraType().isFirstPerson()) return State.NONE;
        if (!DragThingsConfig.get().crosshair.enabled) return State.NONE;

        if (dragthings.client.bow.BowAimHandler.isAiming()) return State.NONE;
        if (ItemDragHandler.isDragging() || MobDragHandler.isDragging()) return State.DRAGGING;
        if (ItemDragHandler.getHoveredItem() != null) return State.HOVERING;

        // Mobs are only grabbable with sneak + an empty main hand, so only
        // promise a grab when it would actually work.
        if (MobDragHandler.getHoveredMob() != null
                && mc.player.isShiftKeyDown()
                && mc.player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
            return State.HOVERING;
        }
        return State.NONE;
    }

    /** Read by CrosshairHideMixin: true while the vanilla crosshair should not be drawn. */
    public static boolean shouldHideVanillaCrosshair() {
        if (dragthings.client.bow.BowAimHandler.isAiming()) return true;
        return DragThingsConfig.get().crosshair.hideVanilla && currentState() != State.NONE;
    }

    // ── Render ────────────────────────────────────────────────────────────

    private static void render(GuiGraphics gfx, DeltaTracker tickDelta) {
        State state = currentState();

        long now = System.nanoTime();
        if (state != shown) {
            shown = state;
            changedAtNanos = now;
        }
        if (state == State.NONE) return;

        ResourceLocation sprite = resolveSprite(state == State.DRAGGING);
        int w = spriteWidth(sprite);
        int h = spriteHeight(sprite);

        float t = Mth.clamp((now - changedAtNanos) / 1_000_000_000f / POP_SECONDS, 0f, 1f);
        float ease = 1f - (1f - t) * (1f - t); // ease-out
        float scale = DragThingsConfig.get().crosshair.scale / 100f * Mth.lerp(ease, POP_FROM, 1f);

        // Same placement as the vanilla crosshair: integer top-left, then scale around the centre.
        int x0 = (gfx.guiWidth() - w) / 2;
        int y0 = (gfx.guiHeight() - h) / 2;

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
        );
        gfx.setColor(1f, 1f, 1f, ease);

        gfx.pose().pushPose();
        gfx.pose().translate(x0 + w / 2f, y0 + h / 2f, 0f);
        gfx.pose().scale(scale, scale, 1f);
        gfx.pose().translate(-w / 2f, -h / 2f, 0f);
        gfx.blitSprite(sprite, 0, 0, w, h);
        gfx.pose().popPose();

        gfx.setColor(1f, 1f, 1f, 1f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    // ── Sprite lookup ─────────────────────────────────────────────────────

    /** Sprite for the configured style, or the default one if that style has no such sprite. */
    private static ResourceLocation resolveSprite(boolean dragging) {
        DragThingsConfig.CrosshairConfig cfg = DragThingsConfig.get().crosshair;
        CrosshairStyle style = cfg.style == null ? CrosshairStyle.DEFAULT : cfg.style;

        String folder = switch (style) {
            case DEFAULT -> "";
            case SMALL -> "small/";
            case CUSTOM -> {
                String name = cleanName(cfg.customStyle);
                yield name.isEmpty() ? "" : name + "/";
            }
        };

        if (!folder.isEmpty()) {
            ResourceLocation id = styled(folder, dragging);
            if (id != null && !isMissing(id)) return id;
        }
        return dragging ? DEFAULT_DRAGGING : DEFAULT_HOVERING;
    }

    private static ResourceLocation styled(String folder, boolean dragging) {
        try {
            return ResourceLocation.fromNamespaceAndPath(Dragthings.MOD_ID,
                    "crosshair/" + folder + (dragging ? "drag_dragging" : "drag_hovering"));
        } catch (RuntimeException invalidPath) {
            return null; // typed name has characters a resource path cannot contain
        }
    }

    private static String cleanName(String raw) {
        if (raw == null) return "";
        String s = raw.trim().toLowerCase(Locale.ROOT);
        while (s.startsWith("/")) s = s.substring(1);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    private static boolean isMissing(ResourceLocation id) {
        try {
            return Minecraft.getInstance().getGuiSprites().getSprite(id)
                    .contents().name().equals(MissingTextureAtlasSprite.getLocation());
        } catch (Throwable ignored) {
            return false;
        }
    }

    // ── Sprite size ───────────────────────────────────────────────────────

    private static int spriteWidth(ResourceLocation id) {
        try {
            return Minecraft.getInstance().getGuiSprites().getSprite(id).contents().width();
        } catch (Throwable ignored) {
            return FALLBACK_SIZE;
        }
    }

    private static int spriteHeight(ResourceLocation id) {
        try {
            return Minecraft.getInstance().getGuiSprites().getSprite(id).contents().height();
        } catch (Throwable ignored) {
            return FALLBACK_SIZE;
        }
    }
}
