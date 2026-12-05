package age.of.civilizations2.jakowski.lukasz.Menus.Vassal;

import age.of.civilizations2.jakowski.lukasz.Button.Button_Transparent;
import age.of.civilizations2.jakowski.lukasz.Button.Classic.Button_Classic;
import age.of.civilizations2.jakowski.lukasz.Button.GameN.ButtonN_Civs;
import age.of.civilizations2.jakowski.lukasz.Button.MenuElemUI;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Core.Core;
import age.of.civilizations2.jakowski.lukasz.IMGManager;
import age.of.civilizations2.jakowski.lukasz.Images;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import age.of.civilizations2.jakowski.lukasz.TextB.Texts.TextStyle;
import age.of.civilizations2.jakowski.lukasz.TextB.Texts.TextTitleStyle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;
import java.util.List;

/**
 * Menu_VassalRequest - діалогове вікно, коли слабша сусідня держава
 * сама проситься стати вашим васалом через ваше економічне процвітання та хороші стосунки.
 */
public class Menu_VassalRequest extends Menu {
    private static int reqMenuID = -1;
    private static int reqBgMenuID = -1;
    private static Menu_VassalRequest instance = null;
    private static Menu_VassalRequest_BG bgInstance = null;

    private int targetCivID = -1;
    private int idAcceptBtn = -1;
    private int idDeclineBtn = -1;

    public Menu_VassalRequest(int targetCivID) {
        this.rebuild(targetCivID);
    }

    public static class Menu_VassalRequest_BG extends Menu {
        public Menu_VassalRequest_BG() {
            List<MenuElemUI> elems = new ArrayList<MenuElemUI>();
            elems.add(new Button_Transparent(0, 0, CFG.GAMEWIDTH, CFG.GAMEHEIGHT, true) {
                @Override
                public void actionElem(int iID) {
                    Menu_VassalRequest.close();
                }
            });
            this.initMenu(null, 0, 0, CFG.GAMEWIDTH, CFG.GAMEHEIGHT, elems);
        }

        @Override
        public void actionEL(int iID) {
        }

        @Override
        public void onBackPressed() {
            Menu_VassalRequest.close();
        }

        @Override
        public void draw(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean sliderMenuIsActive) {
            oSB.setColor(new Color(0.0f, 0.0f, 0.0f, 0.65f));
            IMGManager.getIMG(Images.pix255).draw(oSB, 0, 0, CFG.GAMEWIDTH, CFG.GAMEHEIGHT);
            oSB.setColor(Color.WHITE);
            super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
        }
    }

    public static void open(int targetCivID) {
        try {
            if (CFG.core == null || targetCivID <= 0 || targetCivID >= CFG.core.getCivsSize()) {
                return;
            }
            if (bgInstance == null || reqBgMenuID < 0) {
                bgInstance = new Menu_VassalRequest_BG();
                reqBgMenuID = CFG.menus.addNewMenuToViewID(CFG.menus.IN_GAME_MENU, bgInstance);
            }
            if (instance == null || reqMenuID < 0) {
                instance = new Menu_VassalRequest(targetCivID);
                reqMenuID = CFG.menus.addNewMenuToViewID(CFG.menus.IN_GAME_MENU, instance);
            } else {
                instance.rebuild(targetCivID);
            }

            bgInstance.setVisibleM(true);
            instance.setVisibleM(true);

            CFG.menus.setOrderOfMenuID(reqBgMenuID);
            CFG.menus.setOrderOfMenuID(reqMenuID);
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    public static void close() {
        if (bgInstance != null) {
            bgInstance.setVisibleM(false);
        }
        if (instance != null) {
            instance.setVisibleM(false);
        }
    }

    public void rebuild(int targetCivID) {
        this.targetCivID = targetCivID;
        int playerCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
        List<MenuElemUI> menuElements = new ArrayList<MenuElemUI>();

        boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
        int menuWidth = Math.min((int)(CFG.CIV_INFO_MENU_WIDTH * 1.9f), CFG.GAMEWIDTH - CFG.PADD * 4);
        int elemW = menuWidth - CFG.PADD * 4;
        int elemX = CFG.PADD * 2;
        int btnH = CFG.BUTTON_H;
        int textH = (int)(CFG.TEXT_HEIGHT_DEFAULT * 1.25f);
        int curY = CFG.PADD;

        String title = isUkr ? "ДОБРОВІЛЬНИЙ ВАСАЛІТЕТ" : "VOLUNTARY VASSALAGE REQUEST";
        TextTitleStyle titleElem = new TextTitleStyle(title, -1, elemX, curY, elemW, btnH * 3 / 4);
        menuElements.add(titleElem);
        curY += titleElem.getHeightE() + CFG.PADD * 2;

        ButtonN_Civs civsBanner = new ButtonN_Civs(targetCivID, playerCivID, elemX, curY, elemW);
        menuElements.add(civsBanner);
        curY += civsBanner.getHeightE() + CFG.PADD * 2;

        String civName = CFG.core.getCiv(targetCivID).getCivName();
        int numProvs = CFG.core.getCiv(targetCivID).getNumOfProvs();
        long eco = CFG.core.getCiv(targetCivID).countEco_WithoutOccupied();
        float rel = CFG.core.getCiv(targetCivID).getRelationD(playerCivID);

        String line1 = isUkr
                ? (civName + " прагне увійти під ваш протекторат!")
                : (civName + " wishes to become your vassal!");
        menuElements.add(new TextStyle(line1, -1, elemX, curY, elemW, textH));
        curY += textH + CFG.PADD;

        String line2 = isUkr
                ? ("Провінцій: " + numProvs + "  |  Економіка: " + CFG.getNumberWthSpaces("" + eco) + "  |  Стосунки: +" + Math.round(rel))
                : ("Provinces: " + numProvs + "  |  Economy: " + CFG.getNumberWthSpaces("" + eco) + "  |  Relations: +" + Math.round(rel));
        menuElements.add(new TextStyle(line2, -1, elemX, curY, elemW, textH));
        curY += textH + CFG.PADD;

        String line3 = isUkr
                ? "Наше економічне процвітання та дружні відносини привабили сусіда."
                : "Your economic prosperity and good relations convinced this neighbor.";
        menuElements.add(new TextStyle(line3, -1, elemX, curY, elemW, textH));
        curY += textH + CFG.PADD * 2;

        int halfBtnW = (elemW - CFG.PADD * 2) / 2;
        String acceptText = isUkr ? "Прийняти васала" : "Accept Vassal";
        menuElements.add(new Button_Classic(acceptText, -1, elemX, curY, halfBtnW, btnH, true));
        this.idAcceptBtn = menuElements.size() - 1;

        String declineText = isUkr ? "Відхилити" : "Decline";
        menuElements.add(new Button_Classic(declineText, -1, elemX + halfBtnW + CFG.PADD * 2, curY, halfBtnW, btnH, true));
        this.idDeclineBtn = menuElements.size() - 1;
        curY += btnH + CFG.PADD * 2;

        int menuHeight = curY;
        int menuX = CFG.GAMEWIDTH / 2 - menuWidth / 2;
        int menuY = CFG.GAMEHEIGHT / 2 - menuHeight / 2;

        this.initMenu(null, menuX, menuY, menuWidth, menuHeight, menuElements, true, false, true);
    }

    @Override
    public void actionEL(int iID) {
        try {
            int playerCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
            boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));

            if (iID == this.idAcceptBtn) {
                if (this.targetCivID > 0 && this.targetCivID < CFG.core.getCivsSize()
                        && CFG.core.getCiv(this.targetCivID).getNumOfProvs() > 0) {
                    CFG.core.getCiv(this.targetCivID).setPuppetOfCivId(playerCivID);
                    VassalManager.registerVassalStart(this.targetCivID, playerCivID);
                    VassalManager.syncVassalWithLord(playerCivID, this.targetCivID);

                    float curRel = CFG.core.getCiv(this.targetCivID).getRelationD(playerCivID);
                    CFG.core.getCiv(this.targetCivID).setRelationD(playerCivID, Math.min(100.0f, curRel + 25.0f));
                    CFG.menus.updateInGameTopAll(playerCivID);
                    CFG.map.getMpB().updateWorldMap_Shaders();
                    CFG.SFXManager.playSound(SFXManager.SFX_CLICK3);

                    String civName = CFG.core.getCiv(this.targetCivID).getCivName();
                    CFG.toastM.addM(isUkr ? (civName + " став вашим васалом!") : (civName + " is now your vassal!"), CFG.COLOR_POSITIVE);
                    CFG.toastM.setTimeInView(4000);
                }
                close();
                return;
            }
            if (iID == this.idDeclineBtn) {
                if (this.targetCivID > 0 && this.targetCivID < CFG.core.getCivsSize()) {
                    float curRel = CFG.core.getCiv(this.targetCivID).getRelationD(playerCivID);
                    CFG.core.getCiv(this.targetCivID).setRelationD(playerCivID, Math.max(-100.0f, curRel - 10.0f));
                }
                close();
            }
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
            close();
        }
    }

    @Override
    public void onBackPressed() {
        close();
    }

    @Override
    public void actionCloseMenu() {
        close();
    }

    @Override
    public void draw(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean sliderMenuIsActive) {
        Core.drawMenuBG(oSB, this.getPosX() + iTranslateX, this.getPosY() + iTranslateY, this.getWidthM(), this.getHeightM());
        super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
    }
}
