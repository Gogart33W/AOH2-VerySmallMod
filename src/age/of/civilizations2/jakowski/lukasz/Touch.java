package age.of.civilizations2.jakowski.lukasz;

import age.of.civilizations2.jakowski.lukasz.Map3D.MapCamera;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalMapOverlay;

/**
 * Mod override of vanilla Touch.class.
 * Reproduces all vanilla fields/methods identically and adds clean
 * non-drag left-click routing for VassalMapOverlay when map selection is active.
 * Contains 0 inner classes.
 */
public class Touch {
    public static int mousePosX = 0;
    public static int mousePosY = 0;
    public static boolean sAMD = false;

    private int downX = 0;
    private int downY = 0;
    private boolean hasDown = false;

    public Touch() {
    }

    public static final void setMousePosXY(int nMousePosX, int nMousePosY) {
        if (CFG.menus != null && CFG.menus.isSomethingHovered()) {
            CFG.setRenderO(true);
        }
        mousePosX = nMousePosX;
        mousePosY = nMousePosY;
    }

    public static final int getMousePosX() {
        return mousePosX;
    }

    public static final int getMousePosY() {
        return mousePosY;
    }

    public final void actionDown(int nPosX, int nPosY, int pointer, int button) {
        if (pointer == 0) {
            this.downX = nPosX;
            this.downY = nPosY;
            this.hasDown = true;

            if (CFG.menus != null) {
                CFG.menus.resetMobileHover();
                if (CFG.menus.actionDown(nPosX, nPosY)) {
                    return;
                }
            }

            if (CFG.map != null && CFG.map.getTouchMgr() != null) {
                if (sAMD) {
                    CFG.map.getTouchMgr().iSBXX = nPosX;
                    CFG.map.getTouchMgr().iSBXY = nPosY;
                    CFG.map.getTouchMgr().iSBXW = 1;
                    CFG.map.getTouchMgr().iSBXH = 1;
                    TouchManager.bSMD = true;
                    CFG.brushMode = false;
                    sAMD = false;
                } else {
                    CFG.map.getTouchMgr().actionDown(nPosX, nPosY, pointer, button);
                }
            }
        }
    }

    public final void actionMove(int nPosX, int nPosY, int nPosX2, int nPosY2) {
        if (CFG.map != null && CFG.map.getTouchMgr() != null) {
            CFG.map.getTouchMgr().actionMove(nPosX, nPosY, nPosX2, nPosY2);
        }
    }

    public final void actionMove(int nPosX, int nPosY, int pointer) {
        if (pointer == 0
                && (CFG.map == null || CFG.map.getMpS() == null || !CFG.map.getMpS().getScaleMode())
                && (CFG.menus == null || !CFG.menus.actionMove(nPosX, nPosY))) {
            if (CFG.map != null && CFG.map.getTouchMgr() != null) {
                CFG.map.getTouchMgr().actionMove(nPosX, nPosY);
            }
        }
    }

    public final void actionUp(int nPosX, int nPosY, int pointer, int button) {
        if (pointer == 0) {
            boolean withinDragThreshold = !this.hasDown
                    || (Math.abs(nPosX - this.downX) <= CFG.PADD * CFG.DENSITY
                    && Math.abs(nPosY - this.downY) <= CFG.PADD * CFG.DENSITY);
            this.hasDown = false;

            if (CFG.menus != null && CFG.menus.actionUp(nPosX, nPosY, pointer, button)) {
                resetAllModes();
                return;
            }

            boolean notScaling = (CFG.map == null || CFG.map.getMpS() == null || !CFG.map.getMpS().getScaleMode());
            if (button == 0 && VassalMapOverlay.isMapSelectionActive() && withinDragThreshold && notScaling) {
                int provID = resolveMapProvinceID(nPosX, nPosY);
                VassalMapOverlay.onMapProvinceClicked(provID);
                resetAllModes();
                return;
            }

            if (CFG.map != null && CFG.map.getTouchMgr() != null) {
                CFG.map.getTouchMgr().actionUp(nPosX, nPosY, pointer, button);
            }
            resetAllModes();
        } else if (CFG.map != null && CFG.map.getMpS() != null && CFG.map.getMpS().getScaleMode()) {
            resetAllModes();
        }
    }

    private static int resolveMapProvinceID(int screenX, int screenY) {
        if (CFG.core == null) {
            return -1;
        }
        if (CFG.map != null && CFG.map.getMpC() != null && CFG.map.getMpS() != null) {
            try {
                int viewX = (int) MapCamera.screenToViewX((float) screenX, (float) screenY);
                int viewY = (int) MapCamera.screenToViewY((float) screenX, (float) screenY);
                return CFG.core.setProvinceID_HoverAProvince(viewX, viewY);
            } catch (Throwable ignored) {
            }
        }
        return MenuManager.iHoveredProvinceID;
    }

    public final void actionMove_Hover(int nPosX, int nPosY) {
        if (CFG.menus != null && CFG.menus.getFromViewID() < 0) {
            CFG.menus.actionMove_Hover(nPosX, nPosY);
            CFG.menus.updateHoveredMenuElement_Hover(nPosX, nPosY);
            CFG.menus.updateHoveredProvince_Hover(nPosX, nPosY);
            if (CFG.menus.get_MenuElementHover_IsInView()) {
                CFG.setRenderO(true);
            }
        }
    }

    public static final void resetAllModes() {
        if (CFG.menus != null) {
            CFG.menus.setActiveMenuID(-1);
            CFG.menus.setActiveMenuElemeID(-1);
            CFG.menus.setSliderMenuMode(false);
            CFG.menus.setSliderMenuTitleMode(false);
            CFG.menus.setSliderMenuResizeMode(false);
            CFG.menus.setSliderMode(false);
            CFG.menus.setSlideMapMode(false);
            CFG.menus.setTextSliderMode(false);
            CFG.menus.setSliderMenuCloseMode(false);
            CFG.menus.setKeyboardMode(false);
            CFG.menus.setFlagEditorMode(false);
            CFG.menus.setGraphMode(false);
            CFG.menus.setGraphButtonMode(false);
            CFG.menus.setGraphButtonModeX(false);
            CFG.menus.setGraphButtonMode2(false);
            CFG.menus.setColorPickerMode(false);
        }
        if (CFG.map != null) {
            if (CFG.map.getTouchMgr() != null) {
                CFG.map.getTouchMgr().setActionMap(false);
            }
            if (CFG.map.getMpS() != null) {
                CFG.map.getMpS().resetScaleInfo();
            }
            if (CFG.map.getMpSl() != null) {
                CFG.map.getMpSl().resetScrollInfo();
            }
        }
    }
}
