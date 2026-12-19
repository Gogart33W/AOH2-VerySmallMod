package age.of.civilizations2.jakowski.lukasz.Menus.Empire;

import age.of.civilizations2.jakowski.lukasz.Button.Classic.Button_Classic;
import age.of.civilizations2.jakowski.lukasz.Button.MenuElemUI;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.IMGManager;
import age.of.civilizations2.jakowski.lukasz.Images;
import age.of.civilizations2.jakowski.lukasz.MapA.Mode.MapModesManager;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.MenuManager;
import age.of.civilizations2.jakowski.lukasz.TextB.Texts.TextTitleStyle;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;
import java.util.List;

/**
 * Menu_AIRecruitControl - компактна панель керування призовом ШІ гравця,
 * яка з'являється поруч із меню «Армія» або в режимі вибору заборонених провінцій на карті.
 */
public class Menu_AIRecruitControl extends Menu {
    private static int menuID = -1;
    private static Menu_AIRecruitControl instance = null;
    private static boolean lastBlockState = false;
    private static boolean lastSelectMode = false;
    private static int lastCount = -1;

    private int idBtn0 = -1;
    private int idBtn1 = -1;
    private int barX = 0;
    private int barY = 0;
    private int barW = 0;
    private int barH = 0;

    public Menu_AIRecruitControl() {
        this.rebuild();
    }

    public static void syncVisibility() {
        try {
            if (CFG.menus == null || CFG.mapModesManager == null || CFG.SPECTATOR_MODE) {
                if (instance != null && instance.getVisibleM()) {
                    instance.setVisibleM(false);
                }
                AIRecruitManager.selectForbiddenMode = false;
                return;
            }
            boolean armyView = (CFG.mapModesManager.getActiveMapModeID() == MapModesManager.VIEW_ARMY_MODE);
            boolean shouldShow = armyView || AIRecruitManager.selectForbiddenMode;
            if (!shouldShow) {
                if (instance != null && instance.getVisibleM()) {
                    instance.setVisibleM(false);
                }
                return;
            }

            if (instance == null || menuID < 0) {
                instance = new Menu_AIRecruitControl();
                menuID = CFG.menus.addNewMenuToViewID(CFG.menus.IN_GAME_MENU, instance);
            } else if (lastBlockState != AIRecruitManager.blockPlayerAIRecruit
                    || lastSelectMode != AIRecruitManager.selectForbiddenMode
                    || lastCount != AIRecruitManager.forbiddenRecruitProvs.size()) {
                instance.rebuild();
            }

            if (!instance.getVisibleM()) {
                instance.setVisibleM(true);
            }
        } catch (Exception ignored) {
        }
    }

    public static void close() {
        AIRecruitManager.selectForbiddenMode = false;
        if (instance != null) {
            instance.setVisibleM(false);
        }
    }

    public void rebuild() {
        lastBlockState = AIRecruitManager.blockPlayerAIRecruit;
        lastSelectMode = AIRecruitManager.selectForbiddenMode;
        lastCount = AIRecruitManager.forbiddenRecruitProvs.size();

        List<MenuElemUI> menuElements = new ArrayList<MenuElemUI>();
        boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));

        int leftMargin = CFG.CIV_INFO_MENU_WIDTH + CFG.PADD * 3;
        int topY = IMGManager.getIMG(Images.topBar).getHeight() + CFG.PADD * 2;
        int maxW = Math.max(260, CFG.GAMEWIDTH - leftMargin - CFG.PADD * 3);
        int panelW = Math.min(Math.round(440f * Math.max(1.0f, CFG.GUI_SCALE / 2.0f)), maxW);
        int btnH = Math.max(28, CFG.BUTTON_H * 7 / 10);
        int titleH = Math.max(24, CFG.BUTTON_H * 3 / 5);

        this.barX = leftMargin;
        this.barY = topY;
        this.barW = panelW;

        int curY = 0;
        if (AIRecruitManager.selectForbiddenMode) {
            String title = isUkr
                    ? ("ПРОВІНЦІЇ БЕЗ НАЙМУ ШІ (" + lastCount + ") — клік по карті")
                    : ("NO-RECRUIT PROVINCES (" + lastCount + ") — click map");
            menuElements.add(new TextTitleStyle(title, -1, 0, curY, panelW, titleH));
            curY += titleH + CFG.PADD;

            int halfW = (panelW - CFG.PADD) / 2;
            menuElements.add(new Button_Classic(
                    isUkr ? "Готово (Завершити)" : "Done (Finish)",
                    -1, 0, curY, halfW, btnH, true
            ));
            this.idBtn0 = menuElements.size() - 1;

            menuElements.add(new Button_Classic(
                    isUkr ? ("Очистити (" + lastCount + ")") : ("Clear (" + lastCount + ")"),
                    -1, halfW + CFG.PADD, curY, panelW - halfW - CFG.PADD, btnH, lastCount > 0
            ));
            this.idBtn1 = menuElements.size() - 1;
            curY += btnH;
        } else {
            String title = isUkr ? "КОНТРОЛЬ НАЙМУ ШІ" : "AI RECRUITMENT CONTROL";
            menuElements.add(new TextTitleStyle(title, -1, 0, curY, panelW, titleH));
            curY += titleH + CFG.PADD;

            String toggleLbl = AIRecruitManager.blockPlayerAIRecruit
                    ? (isUkr ? "ЗАБОРОНЕНО — ШІ не наймає військо" : "FORBIDDEN — AI Never Recruits")
                    : (isUkr ? "ДОЗВОЛЕНО — ШІ може наймати" : "ALLOWED — AI Can Recruit");
            menuElements.add(new Button_Classic(toggleLbl, -1, 0, curY, panelW, btnH, true));
            this.idBtn0 = menuElements.size() - 1;
            curY += btnH + CFG.PADD;

            String pickLbl = isUkr
                    ? ("Заборонити в окремих пров. (" + lastCount + ")")
                    : ("Select Forbidden Provinces (" + lastCount + ")");
            menuElements.add(new Button_Classic(pickLbl, -1, 0, curY, panelW, btnH, !AIRecruitManager.blockPlayerAIRecruit));
            this.idBtn1 = menuElements.size() - 1;
            curY += btnH;
        }

        this.barH = curY;
        this.initMenu(null, this.barX, this.barY, this.barW, this.barH, menuElements, false, false, false);
    }

    @Override
    public void actionEL(int iID) {
        if (AIRecruitManager.selectForbiddenMode) {
            if (iID == this.idBtn0) {
                AIRecruitManager.toggleSelectMode();
                this.rebuild();
                return;
            }
            if (iID == this.idBtn1) {
                AIRecruitManager.clearForbiddenProvinces();
                this.rebuild();
                return;
            }
        } else {
            if (iID == this.idBtn0) {
                AIRecruitManager.toggleGlobalBlock();
                this.rebuild();
                return;
            }
            if (iID == this.idBtn1) {
                AIRecruitManager.toggleSelectMode();
                this.rebuild();
                return;
            }
        }
    }

    @Override
    public void draw(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean sliderMenuIsActive) {
        if (AIRecruitManager.selectForbiddenMode) {
            try {
                if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                    AIRecruitManager.selectForbiddenMode = false;
                    this.rebuild();
                    return;
                }
                if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                    int mx = Gdx.input.getX();
                    int my = Gdx.input.getY();
                    boolean overBar = (mx >= this.barX - CFG.PADD && mx <= this.barX + this.barW + CFG.PADD
                            && my >= this.barY - CFG.PADD && my <= this.barY + this.barH + CFG.PADD);
                    boolean overLeftArmyMenu = (CFG.mapModesManager.getActiveMapModeID() == MapModesManager.VIEW_ARMY_MODE
                            && mx <= CFG.CIV_INFO_MENU_WIDTH + CFG.PADD);
                    boolean overTopBar = (my <= IMGManager.getIMG(Images.topBar).getHeight());
                    if (!overBar && !overLeftArmyMenu && !overTopBar) {
                        int hov = MenuManager.iHoveredProvinceID;
                        int pCiv = (CFG.core != null && CFG.core.getPlayer(CFG.PLAYER_TURN_ID) != null)
                                ? CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId() : -1;
                        if (hov >= 0 && pCiv > 0) {
                            AIRecruitManager.toggleForbiddenProvince(hov, pCiv);
                            this.rebuild();
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }

        oSB.setColor(new Color(0.05f, 0.07f, 0.11f, 0.88f));
        IMGManager.getIMG(Images.pix255).draw(oSB, this.barX - CFG.PADD + iTranslateX, this.barY - CFG.PADD + iTranslateY, this.barW + CFG.PADD * 2, this.barH + CFG.PADD * 2);
        oSB.setColor(AIRecruitManager.selectForbiddenMode ? new Color(0.92f, 0.25f, 0.25f, 0.9f) : new Color(0.30f, 0.55f, 0.85f, 0.7f));
        IMGManager.getIMG(Images.pix255).draw(oSB, this.barX - CFG.PADD + iTranslateX, this.barY - CFG.PADD + iTranslateY, this.barW + CFG.PADD * 2, 2);
        oSB.setColor(Color.WHITE);

        super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
    }
}
