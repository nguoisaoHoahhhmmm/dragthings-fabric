package dragthings.client.gui.hud;

/**
 * Which set of crosshair sprites to use.
 *
 *  DEFAULT : crosshair/drag_hovering.png        and crosshair/drag_dragging.png
 *  SMALL   : crosshair/small/drag_hovering.png  and crosshair/small/drag_dragging.png
 *  CUSTOM  : crosshair/&lt;customStyle&gt;/drag_hovering.png and .../drag_dragging.png
 *            (folder name typed in the config; usually shipped by a resource pack)
 *
 * All paths are under assets/dragthings/textures/gui/sprites/. A missing
 * sprite falls back to DEFAULT.
 */
public enum CrosshairStyle { DEFAULT, SMALL, CUSTOM }
