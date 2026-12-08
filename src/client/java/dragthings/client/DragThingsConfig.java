package dragthings.client;

import dragthings.client.arm.DragArmRenderer.ArmMode;
import dragthings.client.gui.hud.CrosshairStyle;
import dragthings.client.gui.tooltip.TooltipAlignment;
import dragthings.client.gui.tooltip.TooltipLineStyle;
import dragthings.client.gui.tooltip.TooltipMode;
import dragthings.client.gui.tooltip.TooltipStyle;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;

/**
 * VISUAL settings only (Cloth Config screen). Anything that changes how the
 * game plays (speeds, weight, which mobs, rituals) is in the JSON files in
 * config/dragthings/, see dragthings.config.GameplayConfig.
 */
@Config(name = "dragthings")
public class DragThingsConfig implements ConfigData {

    // =========================================================================
    // VISUAL
    // =========================================================================

    @ConfigEntry.Category("visual")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 10)
    public int bobbingAmount = 3;

    @ConfigEntry.Category("visual")
    @ConfigEntry.Gui.Tooltip
    public boolean emissionGlow = true;

    @ConfigEntry.Category("visual")
    @ConfigEntry.Gui.Tooltip
    public boolean showTooltip = true;

    @ConfigEntry.Category("visual")
    @ConfigEntry.Gui.Tooltip
    public boolean raiseArm = true;

    @ConfigEntry.Category("visual")
    @ConfigEntry.Gui.Tooltip
    public boolean enableParticles = true;

    @ConfigEntry.Category("visual")
    @ConfigEntry.Gui.Tooltip
    public boolean showOutline = true;

    @ConfigEntry.Category("visual")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.ColorPicker
    public int outlineColor = 0x55FFFF;

    @ConfigEntry.Category("visual")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 50, max = 300)
    public int itemScale = 130;

    // =========================================================================
    // SOUND
    // =========================================================================

    @ConfigEntry.Category("sound")
    @ConfigEntry.Gui.Tooltip
    public boolean enableSound = true;

    /** Volume of all Drag Things sounds, in percent. */
    @ConfigEntry.Category("sound")
    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 0, max = 200)
    public int soundVolume = 100;

    // =========================================================================
    // TOOLTIP
    // =========================================================================

    @ConfigEntry.Category("tooltip")
    @ConfigEntry.Gui.TransitiveObject
    public TooltipConfig tooltip = new TooltipConfig();
    public static class TooltipConfig {

        /** Pixels between the crosshair and the CENTER panel (negative = above it). */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = -100, max = 200)
        public int centerOffsetY = 15;

        /** CENTER under the crosshair, SIDE beside the item on screen, or BILLBOARD in the world. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
        public TooltipMode mode = TooltipMode.SIDE;

        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
        public TooltipStyle style = TooltipStyle.LINES;

        /** LEFT: every line shares the left edge. CENTER: each line is centered. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
        public TooltipAlignment alignment = TooltipAlignment.LEFT;

        /**
         * Tighter body: drops blank/spacer lines and shrinks the frame padding.
         * Useful when another tooltip mod or a resource pack adds rows that it
         * would normally draw itself.
         */
        @ConfigEntry.Gui.Tooltip
        public boolean compact = false;

        /** Body text and frame padding, folded away to keep the screen short. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.Gui.CollapsibleObject(startExpanded = false)
        public TextConfig text = new TextConfig();

        public static class TextConfig {

            /** Default colour for body lines that do not set their own. */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.ColorPicker
            public int color = 0xFFFFFF;

            /** Drop shadow behind the body text. */
            @ConfigEntry.Gui.Tooltip
            public boolean shadow = true;

            /** Horizontal padding inside the frame, in pixels (MINIMAL stays compact). */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.BoundedDiscrete(min = 0, max = 40)
            public int paddingX = 12;

            /** Vertical padding inside the frame, in pixels (MINIMAL stays compact). */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.BoundedDiscrete(min = 0, max = 30)
            public int paddingY = 6;
        }

        /** Line and backdrop tuning, folded away to keep the screen short. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.Gui.CollapsibleObject(startExpanded = false)
        public LineConfig lines = new LineConfig();

        public static class LineConfig {

            /** How the two frame lines are drawn (LINES and ACCENT). */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
            public TooltipLineStyle lineStyle = TooltipLineStyle.FADE;

            /** Thickness of the frame lines, in pixels. */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.BoundedDiscrete(min = 1, max = 4)
            public int lineThickness = 1;

            /** Colour of the frame lines (ACCENT uses item rarity instead). */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.ColorPicker
            public int lineColor = 0xFFFFFF;

            /** Right/end colour used by the GRADIENT line style. */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.ColorPicker
            public int lineColorEnd = 0x55FFFF;

            /** Opacity of the frame lines, in percent. */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.BoundedDiscrete(min = 0, max = 100)
            public int lineAlpha = 100;

            /** How far the ends of a line fade out, in pixels (0 = hard ends). */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.BoundedDiscrete(min = 0, max = 80)
            public int lineFade = 40;

            /** Opacity of the dark backdrop between the lines, in percent. */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.BoundedDiscrete(min = 0, max = 100)
            public int backdropAlpha = 40;

            /** Colour of the backdrop between the lines. */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.ColorPicker
            public int backdropColor = 0x000000;

            /** ACCENT also tints the backdrop with the item's rarity colour. */
            @ConfigEntry.Gui.Tooltip
            public boolean accentBackdrop = false;

            /** Length of each corner mark, in pixels (CORNERS). */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.BoundedDiscrete(min = 4, max = 32)
            public int cornerLength = 14;

            /** Backdrop opacity behind the corner marks, as a percent of Backdrop Opacity. */
            @ConfigEntry.Gui.Tooltip
            @ConfigEntry.BoundedDiscrete(min = 0, max = 100)
            public int cornerBackdrop = 45;
        }

        /** Gap in GUI pixels between the item and the panel (SIDE). */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 8, max = 60)
        public int sideGap = 22;

        /** Distance of the panel from the item, in hundredths of a block (BILLBOARD). */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 20, max = 150)
        public int billboardDistance = 50;

        /** Size of the billboard, in percent (BILLBOARD). */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 50, max = 200)
        public int billboardSize = 100;
    }

    // =========================================================================
    // ARM  (the stretched arm toward the dragged item or mob)
    // =========================================================================

    @ConfigEntry.Category("arm")
    @ConfigEntry.Gui.TransitiveObject
    public ArmConfig arm = new ArmConfig();

    public static class ArmConfig {

        /** BEZIER: bendy arm in several segments. RIGID: stiff straight arm. NONE: no stretched arm. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
        public ArmMode mode = ArmMode.BEZIER;

        /** How far the hand holding nothing lifts while dragging, in percent (0 = stays down). */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 0, max = 150)
        public int raiseAmount = 100;
    }

    // =========================================================================
    // CROSSHAIR
    // =========================================================================

    @ConfigEntry.Category("crosshair")
    @ConfigEntry.Gui.TransitiveObject
    public CrosshairConfig crosshair = new CrosshairConfig();

    public static class CrosshairConfig {

        /** Show the drag_hovering / drag_dragging crosshair sprites. */
        @ConfigEntry.Gui.Tooltip
        public boolean enabled = true;

        /** Hide the vanilla crosshair while a Drag Things crosshair is shown. */
        @ConfigEntry.Gui.Tooltip
        public boolean hideVanilla = true;

        /** DEFAULT, SMALL, or CUSTOM (sprites from a resource pack, folder name in customStyle). */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.Gui.EnumHandler(option = ConfigEntry.Gui.EnumHandler.EnumDisplayOption.BUTTON)
        public CrosshairStyle style = CrosshairStyle.DEFAULT;

        /** Folder under textures/gui/sprites/crosshair/ used when style is CUSTOM. */
        @ConfigEntry.Gui.Tooltip
        public String customStyle = "custom";

        /** Size multiplier in percent, on top of the sprite's own pixel size. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 50, max = 300)
        public int scale = 100;
    }

    // =========================================================================
    // CONTAINER PREVIEW
    // =========================================================================

    @ConfigEntry.Category("preview")
    @ConfigEntry.Gui.CollapsibleObject(startExpanded = true)
    public ContainerPreviewConfig containerPreview = new ContainerPreviewConfig();

    public static class ContainerPreviewConfig {

        /** Show the contents of a chest / barrel / shulker box above it. */
        @ConfigEntry.Gui.Tooltip
        public boolean enabled = true;

        /** Also show it when you only look at the container, not just when dragging it. */
        @ConfigEntry.Gui.Tooltip
        public boolean showOnHover = true;

        /** Only while Shift is held. */
        @ConfigEntry.Gui.Tooltip
        public boolean requireShift = true;

        /** Size of the world panel, in percent. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 50, max = 200)
        public int scale = 100;

        /** Height of the panel above the item, in hundredths of a block. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = -50, max = 150)
        public int heightAbove = 50;
    }

    // =========================================================================
    // OTHER PREVIEWS (map, painting, book) - same "preview" tab as the container preview
    // =========================================================================

    @ConfigEntry.Category("preview")
    @ConfigEntry.Gui.CollapsibleObject(startExpanded = true)
    public PreviewConfig preview = new PreviewConfig();

    public static class PreviewConfig {

        /** Show the picture of a filled map or a painting above it. */
        @ConfigEntry.Gui.Tooltip
        public boolean enabled = true;

        /** Preview filled maps. */
        @ConfigEntry.Gui.Tooltip
        public boolean maps = true;

        /** Preview paintings. */
        @ConfigEntry.Gui.Tooltip
        public boolean paintings = true;

        /** Preview written books and books and quills (the pages turn by themselves). */
        @ConfigEntry.Gui.Tooltip
        public boolean books = true;

        /** Also show it when you only look at the item, not just when dragging it. */
        @ConfigEntry.Gui.Tooltip
        public boolean showOnHover = true;

        /** Only while Shift is held. */
        @ConfigEntry.Gui.Tooltip
        public boolean requireShift = true;

        /** Size of the world panel, in percent. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 50, max = 200)
        public int scale = 100;

        /** Height of the panel above the item, in hundredths of a block. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = -50, max = 150)
        public int heightAbove = 50;
    }

    // =========================================================================
    // FEEL  (visual part only; the movement feel is in physics.json)
    // =========================================================================

    @ConfigEntry.Category("visual")
    @ConfigEntry.Gui.CollapsibleObject(startExpanded = false)
    public FeelConfig feel = new FeelConfig();

    public static class FeelConfig {

        /** Bobbing amplitude shrinks the faster the item moves. */
        @ConfigEntry.Gui.Tooltip
        public boolean adaptiveBobbing = true;

        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 0, max = 20)
        public int bobbingSpeedDamping = 6;

        /** Items elongate along their direction of travel and flatten on impact. */
        @ConfigEntry.Gui.Tooltip
        public boolean enableSquashStretch = true;

        /** 100 = default, 0 = off, 200 = exaggerated. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 0, max = 200)
        public int squashStretchIntensity = 100;

        /** A held item keeps facing you instead of spinning on its own. */
        @ConfigEntry.Gui.Tooltip
        public boolean holdOrientation = true;

        /** How quickly a held item turns to follow your view (higher = snappier, lower = more lag). */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 1, max = 30)
        public int orientationFollow = 14;

        /** A held item stays at one height instead of bobbing up and down. */
        @ConfigEntry.Gui.Tooltip
        public boolean holdSteady = true;

        /** A small FOV punch-in when a dragged item slams into something. Never affects aim. */
        @ConfigEntry.Gui.Tooltip
        public boolean enableCameraShake = true;

        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 0, max = 200)
        public int cameraShakeIntensity = 100;

        public float getBobbingSpeedDamping()    { return adaptiveBobbing ? bobbingSpeedDamping : 0f; }
        public float getSquashStretchIntensity() { return enableSquashStretch ? squashStretchIntensity / 100f : 0f; }
        public float getCameraShakeIntensity()   { return enableCameraShake ? cameraShakeIntensity / 100f : 0f; }
    }

    // =========================================================================
    // MOB DRAG  (visual part only; what can be carried is in mob_drag.json)
    // =========================================================================

    @ConfigEntry.Category("mobDrag")
    @ConfigEntry.Gui.TransitiveObject
    public MobConfig mobDrag = new MobConfig();

    public static class MobConfig {

        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 50, max = 1000)
        public int shrinkDurationMs = 220;

        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 50, max = 1000)
        public int growDurationMs = 260;

        /** How small the mob shrinks to (percentage of normal size). */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 5, max = 60)
        public int minScalePercent = 16;

        /** Once fully shrunk, show the spawn egg icon instead of a tiny 3D model (when the mob has one). */
        @ConfigEntry.Gui.Tooltip
        public boolean useEggIconWhenAvailable = true;

        public float getShrinkSeconds() { return shrinkDurationMs / 1000f; }
        public float getGrowSeconds()   { return growDurationMs / 1000f; }
        public float getMinScale()      { return minScalePercent / 100f; }
    }
    @ConfigEntry.Category("visual")
    @ConfigEntry.Gui.CollapsibleObject(startExpanded = false)
    public TrailConfig trail = new TrailConfig();

    public static class TrailConfig {

        @ConfigEntry.Gui.Tooltip
        public boolean enableTrail = true;

        /** Position samples kept per item: more = longer, smoother trail. */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 8, max = 48)
        public int trailLength = 24;

        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 10, max = 100)
        public int trailAlpha = 80;

        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.ColorPicker
        public int trailColor = 0xFFFFFF;

        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 1, max = 30)
        public int trailFadeSpeed = 18;

        /** Width of the trail ribbon (world units x 100). */
        @ConfigEntry.Gui.Tooltip
        @ConfigEntry.BoundedDiscrete(min = 5, max = 40)
        public int trailWidth = 12;

        public float getHeadAlpha()  { return trailAlpha / 100f; }
        public float getFadeSpeed()  { return trailFadeSpeed / 100f; }
        public float getHalfWidth()  { return trailWidth / 200f; }
        public float getColorR() { return ((trailColor >> 16) & 0xFF) / 255f; }
        public float getColorG() { return ((trailColor >>  8) & 0xFF) / 255f; }
        public float getColorB() { return ( trailColor        & 0xFF) / 255f; }
    }
    // =========================================================================
    // GETTERS + REGISTRATION
    // =========================================================================

    public float getBobbingAmount() { return bobbingAmount / 100f; }
    public float getItemScale()     { return itemScale / 100f; }
    public float getSoundVolume()   { return soundVolume / 100f; }

    public static DragThingsConfig get() {
        return AutoConfig.getConfigHolder(DragThingsConfig.class).getConfig();
    }

    public static void register() {
        AutoConfig.register(DragThingsConfig.class, GsonConfigSerializer::new);
    }
}