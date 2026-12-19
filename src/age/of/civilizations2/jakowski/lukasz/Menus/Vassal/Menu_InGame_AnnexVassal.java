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
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.*;
import age.of.civilizations2.jakowski.lukasz.TextB.Texts.TextStyle;
import age.of.civilizations2.jakowski.lukasz.TextB.Texts.TextTitleStyle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;
import java.util.List;

/**
 * Menu_InGame_AnnexVassal - діалогове вікно мирного приєднання васала
 * з перевіркою всіх необхідних вимог (стосунки, термін васалітету, бажання свободи, мир).
 */
public class Menu_InGame_AnnexVassal extends Menu {
    private static int annexMenuID = -1;
    private static Menu_InGame_AnnexVassal instance = null;

    private int vassalCivID = -1;
    private int idConfirmBtn = -1;
    private int idCancelBtn = -1;
    private int idCatchAll = -1;
    private VassalManager.AnnexationStatus currentStatus = null;

    private int dialogX = 0;
    private int dialogY = 0;
    private int dialogW = 0;
    private int dialogH = 0;

    public Menu_InGame_AnnexVassal(int vassalCivID) {
        this.rebuild(vassalCivID);
        super.setVisibleM(false);
    }

    public static void open(int vassalCivID) {
        try {
            int playerCiv = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
            VassalManager.syncVassalsWithLord(playerCiv);

            if (instance == null || annexMenuID < 0) {
                instance = new Menu_InGame_AnnexVassal(vassalCivID);
                annexMenuID = CFG.menus.addNewMenuToViewID(CFG.menus.IN_GAME_MENU, instance);
            } else {
                instance.rebuild(vassalCivID);
            }

            instance.setVisibleM(true);
            CFG.menus.setOrderOfMenuID(annexMenuID);
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    public static void close() {
        if (instance != null) {
            instance.setVisibleM(false);
        }
    }

    public void rebuild(int vassalCivID) {
        this.vassalCivID = vassalCivID;
        int lordCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
        List<MenuElemUI> menuElements = new ArrayList<MenuElemUI>();

        boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
        int gw = CFG.GAMEWIDTH;
        int gh = CFG.GAMEHEIGHT;

        this.dialogW = Math.min((int)(CFG.CIV_INFO_MENU_WIDTH * 1.9f), gw - CFG.PADD * 4);
        int elemW = this.dialogW - CFG.PADD * 4;
        int btnH = CFG.BUTTON_H;
        int textH = (int)(CFG.TEXT_HEIGHT_DEFAULT * 1.25f);
        int titleH = btnH * 3 / 4;

        ButtonN_Civs civsBanner = new ButtonN_Civs(vassalCivID, lordCivID, 0, 0, elemW);
        int bannerH = civsBanner.getHeightE();

        this.dialogH = CFG.PADD
                + titleH + CFG.PADD * 2
                + bannerH + CFG.PADD * 2
                + (textH + CFG.PADD) * 2 + CFG.PADD
                + (textH + CFG.PADD) * 5 + CFG.PADD
                + btnH + CFG.PADD * 2;

        this.dialogX = gw / 2 - this.dialogW / 2;
        this.dialogY = gh / 2 - this.dialogH / 2;

        int elemX = this.dialogX + CFG.PADD * 2;
        int curY = this.dialogY + CFG.PADD;

        // 1. Заголовок
        String title = isUkr ? "МИРНЕ ПРИЄДНАННЯ ВАСАЛА" : "PEACEFUL VASSAL ANNEXATION";
        TextTitleStyle titleElem = new TextTitleStyle(title, -1, elemX, curY, elemW, titleH);
        menuElements.add(titleElem);
        curY += titleH + CFG.PADD * 2;

        // 2. Прапори обох держав
        civsBanner = new ButtonN_Civs(vassalCivID, lordCivID, elemX, curY, elemW);
        menuElements.add(civsBanner);
        curY += bannerH + CFG.PADD * 2;

        // 3. Інформація про васала
        String vassalName = CFG.core.getCiv(vassalCivID).getCivName();
        int numProvs = CFG.core.getCiv(vassalCivID).getNumOfProvs();
        long numPop = CFG.core.getCiv(vassalCivID).countPop();
        int numArmy = CFG.core.getCiv(vassalCivID).getNumberOfUnits();

        String line1 = isUkr
                ? ("Держава: " + vassalName + "  |  Провінцій: " + numProvs)
                : ("Civilization: " + vassalName + "  |  Provinces: " + numProvs);
        menuElements.add(new TextStyle(line1, -1, elemX, curY, elemW, textH));
        curY += textH + CFG.PADD;

        String line2 = isUkr
                ? ("Населення: " + CFG.getNumberWthSpaces("" + numPop) + "  |  Армія: " + CFG.getNumberWthSpaces("" + numArmy))
                : ("Population: " + CFG.getNumberWthSpaces("" + numPop) + "  |  Army: " + CFG.getNumberWthSpaces("" + numArmy));
        menuElements.add(new TextStyle(line2, -1, elemX, curY, elemW, textH));
        curY += textH + CFG.PADD * 2;

        // 4. Перевірка та відображення вимог анексії
        this.currentStatus = VassalManager.checkAnnexation(lordCivID, vassalCivID);

        String reqTitle = isUkr ? "--- ВИМОГИ ДЛЯ ПРИЄДНАННЯ ---" : "--- ANNEXATION REQUIREMENTS ---";
        menuElements.add(new TextStyle(reqTitle, -1, elemX, curY, elemW, textH));
        curY += textH + CFG.PADD;

        String relStr = (this.currentStatus.relationOk ? "[+] " : "[-] ") +
                (isUkr ? "Стосунки з васалом: " : "Relations: ") +
                CFG.getPrecision2(this.currentStatus.relation, 10) + " / +" + (int)this.currentStatus.reqRelation;
        menuElements.add(new TextStyle(relStr, -1, elemX, curY, elemW, textH));
        curY += textH + CFG.PADD;

        String yearsStr = (this.currentStatus.yearsOk ? "[+] " : "[-] ") +
                (isUkr ? "Термін васалітету: " : "Vassal duration: ") +
                this.currentStatus.yearsAsVassal + " / " + this.currentStatus.reqYears + (isUkr ? " р. (" : " yrs (") +
                this.currentStatus.turnsAsVassal + " / " + this.currentStatus.reqTurns + (isUkr ? " х.)" : " turns)");
        menuElements.add(new TextStyle(yearsStr, -1, elemX, curY, elemW, textH));
        curY += textH + CFG.PADD;

        String libStr = (this.currentStatus.libertyDesireOk ? "[+] " : "[-] ") +
                (isUkr ? "Бажання свободи: " : "Liberty desire: ") +
                CFG.getPrecision2(this.currentStatus.libertyDesire, 10) + "% / <" + (int)this.currentStatus.maxLibertyDesire + "%";
        menuElements.add(new TextStyle(libStr, -1, elemX, curY, elemW, textH));
        curY += textH + CFG.PADD;

        String peaceStr = (this.currentStatus.peaceOk ? "[+] " : "[-] ") +
                (isUkr ? "Стан миру: " : "Peace status: ") +
                (this.currentStatus.peaceOk ? (isUkr ? "Мирний" : "Peace") : (isUkr ? "У стані війни" : "At War"));
        menuElements.add(new TextStyle(peaceStr, -1, elemX, curY, elemW, textH));
        curY += textH + CFG.PADD * 2;

        // 5. Кнопки підтвердження та скасування
        int halfBtnW = (elemW - CFG.PADD * 2) / 2;
        String confirmText = isUkr ? "Приєднати васала" : "Annex Vassal";
        Button_Classic confirmBtn = new Button_Classic(confirmText, -1, elemX, curY, halfBtnW, btnH, this.currentStatus.canAnnex) {
            @Override
            public boolean getIsClickable() {
                return currentStatus != null && currentStatus.canAnnex;
            }

            @Override
            public void buildElemHover() {
                ArrayList<MEHover_2E> nElements = new ArrayList<>();
                List<ME_Hover_2Type> nData = new ArrayList<>();
                boolean ukr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                boolean ok = (currentStatus != null && currentStatus.canAnnex);
                nData.add(new ME_Hover_2Type_Text(
                        ok ? (ukr ? "Усі умови виконано: землі васала увійдуть до вашої держави як національні."
                                  : "All requirements met: vassal provinces will integrate as your cores.")
                           : (ukr ? "Заблоковано: виконайте всі умови вище, щоб приєднати васала мирно."
                                  : "Locked: fulfill all requirements above to annex this vassal."),
                        ok ? CFG.COLOR_POSITIVE : CFG.COLOR_NEGATIVE_2
                ));
                nElements.add(new MEHover_2E(nData));
                this.menuElemHover = new ME_Hover_v2(nElements);
            }
        };
        menuElements.add(confirmBtn);
        this.idConfirmBtn = menuElements.size() - 1;

        String cancelText = isUkr ? "Скасувати" : "Cancel";
        Button_Classic cancelBtn = new Button_Classic(cancelText, -1, elemX + halfBtnW + CFG.PADD * 2, curY, halfBtnW, btnH, true);
        menuElements.add(cancelBtn);
        this.idCancelBtn = menuElements.size() - 1;

        // Поглинач кліків поза діалогом (останнім у списку, щоб не перекривати кнопки)
        this.idCatchAll = menuElements.size();
        menuElements.add(new Button_Transparent(0, 0, gw, gh, true));

        this.initMenu(null, 0, 0, gw, gh, menuElements);
    }

    @Override
    public void actionEL(int iID) {
        if (iID == this.idConfirmBtn) {
            try {
                if (this.currentStatus != null && this.currentStatus.canAnnex) {
                    int playerCiv = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
                    int targetCiv = this.vassalCivID;
                    this.currentStatus.canAnnex = false;
                    close();
                    VassalManager.performAnnexation(playerCiv, targetCiv);
                } else {
                    boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                    CFG.toastM.addM(isUkr ? "Не всі вимоги виконано для мирного приєднання!" : "Requirements not met!", CFG.COLOR_NEGATIVE_2);
                    close();
                }
            } catch (Exception ex) {
                CFG.exceptionStack(ex);
                close();
            }
            return;
        }
        if (iID == this.idCancelBtn) {
            close();
            return;
        }
        if (iID == this.idCatchAll) {
            return;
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
        oSB.setColor(new Color(0.0f, 0.0f, 0.0f, 0.65f));
        IMGManager.getIMG(Images.pix255).draw(oSB, 0, 0, CFG.GAMEWIDTH, CFG.GAMEHEIGHT);
        oSB.setColor(Color.WHITE);

        Core.drawMenuBG(oSB, this.dialogX + iTranslateX, this.dialogY + iTranslateY, this.dialogW, this.dialogH);
        super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
    }
}
