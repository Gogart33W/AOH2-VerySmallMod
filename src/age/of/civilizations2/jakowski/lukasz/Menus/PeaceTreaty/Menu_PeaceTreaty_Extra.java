package age.of.civilizations2.jakowski.lukasz.Menus.PeaceTreaty;

import age.of.civilizations2.jakowski.lukasz.Button.Classic.Button_Classic;
import age.of.civilizations2.jakowski.lukasz.Button.MenuElemUI;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Data;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Demands;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.Vassal.PeaceTreaty_ReleaseableVassals;
import age.of.civilizations2.jakowski.lukasz.IMGManager;
import age.of.civilizations2.jakowski.lukasz.Images;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.MEHover_2E;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Text;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_v2;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import age.of.civilizations2.jakowski.lukasz.TextB.Texts.TextTitleStyle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Menu_PeaceTreaty_Extra - додаткова панель мирного договору:
 * 1) Звільнення народів у незалежність (у 2 рази дешевше за васалізацію)
 * 2) Звільнення існуючих васалів ворога на волю
 * 3) Повернення національних провінцій третім країнам (навіть неокупованих)
 */
public class Menu_PeaceTreaty_Extra extends Menu {
    private static int extraMenuID = -1;
    private static Menu_PeaceTreaty_Extra instance = null;

    private int idCloseBtn = -1;
    private final List<ExtraAction> actions = new ArrayList<ExtraAction>();
    private final List<Integer> actionBtnIDs = new ArrayList<Integer>();

    private static class ExtraAction {
        final int type; // 0 = release independent, 1 = free vassal, 2 = return cores
        final int targetCivID;
        final int fromCivID;
        final int cost;
        final List<Integer> provs;

        ExtraAction(int t, int target, int from, int cost, List<Integer> provs) {
            this.type = t;
            this.targetCivID = target;
            this.fromCivID = from;
            this.cost = cost;
            this.provs = provs;
        }
    }

    public Menu_PeaceTreaty_Extra() {
        this.rebuild();
    }

    public static void toggle() {
        if (instance != null && instance.getVisibleM()) {
            close();
        } else {
            open();
        }
    }

    public static void open() {
        try {
            if (instance == null || extraMenuID < 0) {
                instance = new Menu_PeaceTreaty_Extra();
                extraMenuID = CFG.menus.addNewMenuToViewID(CFG.menus.INGAME_PEACE_TREATY, instance);
            } else {
                instance.rebuild();
            }
            instance.setVisibleM(true);
            CFG.menus.setOrderOfMenuID(extraMenuID);
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    public static void close() {
        if (instance != null) {
            instance.setVisibleM(false);
        }
    }

    public void rebuild() {
        this.actions.clear();
        this.actionBtnIDs.clear();
        this.idCloseBtn = -1;
        List<MenuElemUI> menuElements = new ArrayList<MenuElemUI>();

        boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
        float scale = (CFG.GUI_SCALE > 0) ? Math.max(1.0f, CFG.GUI_SCALE / 2.0f) : 1.0f;
        int panelW = Math.min(Math.round(420f * scale), CFG.GAMEWIDTH - CFG.PADD * 4);
        int topOffset = CFG.BUTTON_H + CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 6;
        int panelX = CFG.GAMEWIDTH - panelW - CFG.PADD * 2;
        int panelY = topOffset;
        int maxPanelH = Math.max(220, CFG.GAMEHEIGHT - topOffset - CFG.BUTTON_H * 2);

        int titleH = Math.max(24, CFG.BUTTON_H * 7 / 10);
        int btnH = Math.max(28, CFG.BUTTON_H * 3 / 4);
        int pad = CFG.PADD;
        int curY = 0;

        menuElements.add(new TextTitleStyle(
                isUkr ? "ДОДАТКОВІ УМОВИ МИРУ" : "EXTRA PEACE DEMANDS",
                -1, 0, curY, panelW, titleH
        ));
        curY += titleH + pad;

        PeaceTreaty_Data pt = CFG.peaceTreatyData;
        int playerCivID = (CFG.core != null && CFG.core.getPlayer(CFG.PLAYER_TURN_ID) != null)
                ? CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId() : -1;
        int vpLeft = (pt != null && playerCivID > 0) ? pt.getCivVictoryPointsLeftPublic(playerCivID) : 0;

        if (pt != null && playerCivID > 0) {
            List<PeaceTreaty_Demands> opp = pt.getOpposingDemandsListPublic(playerCivID);
            if (opp != null) {
                // 1. Звільнити народ як незалежну державу (50% ціни)
                for (PeaceTreaty_Demands ld : opp) {
                    if (ld == null || ld.lReleasableCivs == null) continue;
                    for (PeaceTreaty_ReleaseableVassals rv : ld.lReleasableCivs) {
                        if (rv == null || rv.iReleasesToCivID > 0 || rv.lProvinces == null || rv.lProvinces.isEmpty()) continue;
                        int cost = Math.max(1, rv.getScoreValue() / 2);
                        String name = CFG.core.getCiv(rv.iCivID) != null ? CFG.core.getCiv(rv.iCivID).getCivName() : ("Civ " + rv.iCivID);
                        String lbl = (isUkr ? "Звільнити (вільно): " : "Liberate (Free): ") + name + " (" + cost + ")";
                        boolean ok = vpLeft >= cost && (curY + btnH + pad < maxPanelH - btnH);
                        if (curY + btnH + pad >= maxPanelH - btnH) break;

                        final String hoverTxt = isUkr
                                ? "Створює незалежну державу (не ваш васал) у 2 рази дешевше за васалізацію."
                                : "Releases as an independent state (not your vassal) at 50% cost.";
                        menuElements.add(new ExtraButton(lbl, 0, curY, panelW, btnH, vpLeft >= cost, CFG.COLOR_POSITIVE, hoverTxt));
                        this.actions.add(new ExtraAction(0, rv.iCivID, ld.iCivID, cost, rv.lProvinces));
                        this.actionBtnIDs.add(menuElements.size() - 1);
                        curY += btnH + pad;
                        if (!ok && this.actions.size() > 10) break;
                    }
                }

                // 2. Звільнити існуючого васала ворога
                for (PeaceTreaty_Demands ld : opp) {
                    if (ld == null || ld.iCivID <= 0) continue;
                    for (int c = 1; c < CFG.core.getCivsSize(); c++) {
                        if (CFG.core.getCiv(c) == null || CFG.core.getCiv(c).getNumOfProvs() <= 0) continue;
                        if (CFG.core.getCiv(c).getPuppetOfCiv() != ld.iCivID) continue;
                        if (curY + btnH + pad >= maxPanelH - btnH) break;
                        int cost = Math.max(2, pt.getVassalization_Cost(c) / 2);
                        String name = CFG.core.getCiv(c).getCivName();
                        String lbl = (isUkr ? "Розірвати васалітет: " : "Free Vassal: ") + name + " (" + cost + ")";
                        final String hoverTxt = isUkr
                                ? "Звільняє васала з-під влади ворога на волю (не робить вашим васалом)."
                                : "Frees enemy's vassal into independence (does not make it your vassal).";
                        menuElements.add(new ExtraButton(lbl, 0, curY, panelW, btnH, vpLeft >= cost, CFG.COLOR_GOLD, hoverTxt));
                        this.actions.add(new ExtraAction(1, c, ld.iCivID, cost, new ArrayList<Integer>()));
                        this.actionBtnIDs.add(menuElements.size() - 1);
                        curY += btnH + pad;
                    }
                }

                // 3. Повернути національні ядра третім країнам
                Map<Integer, List<Integer>> thirdPartyCores = new HashMap<Integer, List<Integer>>();
                Map<Integer, Integer> thirdPartyCost = new HashMap<Integer, Integer>();
                for (int i = 0; i < pt.provsLeftToTake.size(); i++) {
                    int pID = pt.provsLeftToTake.get(i);
                    if (pID < 0 || pID >= pt.drawProvOwners.size() || CFG.core.getProv(pID) == null) continue;
                    if (pt.drawProvOwners.get(pID).isTaken > 0) continue;
                    int trueOwner = CFG.core.getProv(pID).getTrueOwnerOfProv();
                    if (!pt.isOpposingSide(playerCivID, trueOwner) || CFG.core.getProv(pID).getCores() == null) continue;
                    int cSize = CFG.core.getProv(pID).getCores().getCivsSize();
                    for (int k = 0; k < cSize; k++) {
                        int third = CFG.core.getProv(pID).getCores().getCivID(k);
                        if (third <= 0 || third == playerCivID || third == trueOwner || pt.isOpposingSide(playerCivID, third)) continue;
                        if (third >= CFG.core.getCivsSize() || CFG.core.getCiv(third) == null || CFG.core.getCiv(third).getNumOfProvs() <= 0) continue;
                        List<Integer> list = thirdPartyCores.get(third);
                        if (list == null) {
                            list = new ArrayList<Integer>();
                            thirdPartyCores.put(third, list);
                            thirdPartyCost.put(third, 0);
                        }
                        if (!list.contains(pID)) {
                            list.add(pID);
                            thirdPartyCost.put(third, thirdPartyCost.get(third) + pt.drawProvOwners.get(pID).iProvinceValue);
                        }
                    }
                }

                for (Map.Entry<Integer, List<Integer>> e : thirdPartyCores.entrySet()) {
                    if (curY + btnH + pad >= maxPanelH - btnH) break;
                    int third = e.getKey();
                    List<Integer> provs = e.getValue();
                    int totalCost = thirdPartyCost.get(third);
                    String name = CFG.core.getCiv(third).getCivName();
                    String lbl = (isUkr ? "Повернути ядра: " : "Return Cores: ") + name + " (" + provs.size() + " | " + totalCost + ")";
                    final String hoverTxt = isUkr
                            ? "Повертає національні провінції цій країні (за ціною провінцій, навіть без окупації)."
                            : "Returns cored provinces to this country (province score cost, even if unoccupied).";
                    menuElements.add(new ExtraButton(lbl, 0, curY, panelW, btnH, vpLeft >= 1, CFG.COLOR_TEXT_NUM_OF_PROVINCES, hoverTxt));
                    this.actions.add(new ExtraAction(2, third, -1, totalCost, provs));
                    this.actionBtnIDs.add(menuElements.size() - 1);
                    curY += btnH + pad;
                }
            }
        }

        if (this.actions.isEmpty()) {
            menuElements.add(new ExtraButton(
                    isUkr ? "Немає доступних країн для звільнення чи повернення" : "No countries available to liberate or return cores",
                    0, curY, panelW, btnH, false, CFG.COLOR_GOLD, ""
            ));
            curY += btnH + pad;
        }

        menuElements.add(new ExtraButton(
                isUkr ? "Закрити панель" : "Close Panel",
                0, curY, panelW, btnH, true, new Color(0.65f, 0.22f, 0.22f, 1.0f), ""
        ));
        this.idCloseBtn = menuElements.size() - 1;
        curY += btnH;

        this.initMenu(null, panelX, panelY, panelW, curY, menuElements, true, false, false);
    }

    @Override
    public void actionEL(int iID) {
        if (iID == this.idCloseBtn) {
            close();
            return;
        }
        PeaceTreaty_Data pt = CFG.peaceTreatyData;
        int playerCivID = (CFG.core != null && CFG.core.getPlayer(CFG.PLAYER_TURN_ID) != null)
                ? CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId() : -1;
        if (pt == null || playerCivID <= 0) return;
        boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));

        for (int i = 0; i < this.actionBtnIDs.size(); i++) {
            if (this.actionBtnIDs.get(i).intValue() == iID) {
                ExtraAction act = this.actions.get(i);
                int vpLeft = pt.getCivVictoryPointsLeftPublic(playerCivID);
                if (act.type == 0) {
                    if (vpLeft < act.cost) {
                        CFG.toastM.addM(isUkr ? "Недостатньо очок перемоги!" : "Not enough victory points!", CFG.COLOR_NEGATIVE_2);
                        return;
                    }
                    pt.adjustCivVictoryPoints(playerCivID, -act.cost);
                    for (Integer pID : act.provs) {
                        if (pID >= 0 && pID < pt.drawProvOwners.size()) {
                            pt.drawProvOwners.get(pID).isTaken = playerCivID;
                            pt.drawProvOwners.get(pID).iCivID = act.targetCivID;
                            pt.removeProvincesLeftToTake(pID);
                        }
                    }
                    PeaceTreaty_Data.queueIndependentRelease(act.targetCivID, act.fromCivID, playerCivID, act.provs);
                    CFG.toastM.addM(isUkr ? "Державу буде звільнено як незалежну!" : "Country will be liberated as independent!", CFG.COLOR_POSITIVE);
                } else if (act.type == 1) {
                    if (vpLeft < act.cost) {
                        CFG.toastM.addM(isUkr ? "Недостатньо очок перемоги!" : "Not enough victory points!", CFG.COLOR_NEGATIVE_2);
                        return;
                    }
                    pt.adjustCivVictoryPoints(playerCivID, -act.cost);
                    PeaceTreaty_Data.queueFreeVassal(act.targetCivID, act.fromCivID, playerCivID);
                    CFG.toastM.addM(isUkr ? "Васал отримає повну незалежність після миру!" : "Vassal will gain full independence!", CFG.COLOR_POSITIVE);
                } else if (act.type == 2) {
                    int returned = 0;
                    for (Integer pID : act.provs) {
                        if (pID < 0 || pID >= pt.drawProvOwners.size()) continue;
                        int pCost = pt.drawProvOwners.get(pID).iProvinceValue;
                        if (pt.getCivVictoryPointsLeftPublic(playerCivID) < pCost) break;
                        int loser = CFG.core.getProv(pID).getTrueOwnerOfProv();
                        pt.adjustCivVictoryPoints(playerCivID, -pCost);
                        pt.drawProvOwners.get(pID).isTaken = playerCivID;
                        pt.drawProvOwners.get(pID).iCivID = act.targetCivID;
                        pt.removeProvincesLeftToTake(pID);
                        PeaceTreaty_Data.queueThirdPartyCoreReturn(pID, loser, act.targetCivID, playerCivID);
                        returned++;
                    }
                    CFG.toastM.addM(isUkr ? ("Призначено до повернення провінцій: " + returned) : ("Queued core returns: " + returned),
                            returned > 0 ? CFG.COLOR_POSITIVE : CFG.COLOR_GOLD);
                }
                CFG.toastM.setTimeInView(3500);
                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                this.rebuild();
                return;
            }
        }
    }

    @Override
    public void draw(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean sliderMenuIsActive) {
        oSB.setColor(new Color(0.05f, 0.07f, 0.11f, 0.92f));
        IMGManager.getIMG(Images.pix255).draw(oSB, this.getPosX() - CFG.PADD, this.getPosY() - CFG.PADD, this.getWidthM() + CFG.PADD * 2, this.getHeightM() + CFG.PADD * 2);
        oSB.setColor(new Color(CFG.COLOR_FLAG_FRAME.r, CFG.COLOR_FLAG_FRAME.g, CFG.COLOR_FLAG_FRAME.b, 0.65f));
        IMGManager.getIMG(Images.pix255).draw(oSB, this.getPosX() - CFG.PADD, this.getPosY() - CFG.PADD, this.getWidthM() + CFG.PADD * 2, 1);
        IMGManager.getIMG(Images.pix255).draw(oSB, this.getPosX() - CFG.PADD, this.getPosY() + this.getHeightM() + CFG.PADD - 1, this.getWidthM() + CFG.PADD * 2, 1);
        IMGManager.getIMG(Images.pix255).draw(oSB, this.getPosX() - CFG.PADD, this.getPosY() - CFG.PADD, 1, this.getHeightM() + CFG.PADD * 2);
        IMGManager.getIMG(Images.pix255).draw(oSB, this.getPosX() + this.getWidthM() + CFG.PADD - 1, this.getPosY() - CFG.PADD, 1, this.getHeightM() + CFG.PADD * 2);
        oSB.setColor(Color.WHITE);
        super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
    }

    private static class ExtraButton extends Button_Classic {
        private final Color accent;
        private final String hoverDesc;

        ExtraButton(String text, int x, int y, int w, int h, boolean clickable, Color accent, String hoverDesc) {
            super(text, -1, x, y, w, h, clickable);
            this.accent = accent != null ? accent : CFG.COLOR_GOLD;
            this.hoverDesc = hoverDesc != null ? hoverDesc : "";
        }

        @Override
        public void buildElemHover() {
            if (hoverDesc.isEmpty()) {
                this.menuElemHover = null;
                return;
            }
            ArrayList<MEHover_2E> nElements = new ArrayList<MEHover_2E>();
            ArrayList<ME_Hover_2Type> nData = new ArrayList<ME_Hover_2Type>();
            nData.add(new ME_Hover_2Type_Text(hoverDesc, Color.WHITE));
            nElements.add(new MEHover_2E(nData));
            this.menuElemHover = new ME_Hover_v2(nElements);
        }

        @Override
        public void drawButtonBGE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive) {
            int x = this.getPosXE() + iTranslateX;
            int y = this.getPosY() + iTranslateY;
            int w = this.getWidthE();
            int h = this.getHeightE();
            oSB.setColor(isActive && this.getIsClickable() ? new Color(0.16f, 0.21f, 0.30f, 0.96f) : new Color(0.08f, 0.11f, 0.16f, 0.94f));
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, h);
            oSB.setColor(this.accent);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, 4, h);
            oSB.setColor(Color.WHITE);
        }
    }
}
