package age.of.civilizations2.jakowski.lukasz.Menus.Empire;

import age.of.civilizations2.jakowski.lukasz.Button.Classic.Button_Classic;
import age.of.civilizations2.jakowski.lukasz.Button.MenuElemUI;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.IMGManager;
import age.of.civilizations2.jakowski.lukasz.Images;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.MEHover_2E;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Space;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Text;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Text_Big;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_v2;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import age.of.civilizations2.jakowski.lukasz.TextB.Texts.TextTitleStyle;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Menu_InGame_EmpireStability - спеціальна панель внутрішньої стабільності лише для власної держави гравця.
 * Показує настрій у кожній провінції, потенційних повстанців та державні рішення для стабілізації країни.
 */
public class Menu_InGame_EmpireStability extends Menu {
    private static int menuID = -1;
    private static Menu_InGame_EmpireStability instance = null;
    private static boolean showOnlyTroubled = false;

    private int idCloseBtnTop = -1;
    private int idCloseBtnBottom = -1;
    private int idFilterBtn = -1;
    private final int[] idDecBtns = new int[]{-1, -1, -1, -1};
    private final List<Integer> lProvIDs = new ArrayList<Integer>();
    private final List<Integer> lProvBtnIDs = new ArrayList<Integer>();

    public Menu_InGame_EmpireStability() {
        this.rebuild();
    }

    public static void open() {
        try {
            if (instance == null || menuID < 0) {
                instance = new Menu_InGame_EmpireStability();
                menuID = CFG.menus.addNewMenuToViewID(CFG.menus.IN_GAME_MENU, instance);
            } else {
                instance.rebuild();
            }
            instance.setVisibleM(true);
            CFG.menus.setOrderOfMenuID(menuID);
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
        this.lProvIDs.clear();
        this.lProvBtnIDs.clear();
        for (int i = 0; i < 4; i++) {
            this.idDecBtns[i] = -1;
        }
        List<MenuElemUI> menuElements = new ArrayList<MenuElemUI>();

        int pCiv = -1;
        try {
            if (CFG.core != null && CFG.core.getPlayer(CFG.PLAYER_TURN_ID) != null) {
                pCiv = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
            }
        } catch (Exception ignored) {
        }

        boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
        int btnW = Math.min((int)(CFG.CIV_INFO_MENU_WIDTH * 2.1f), CFG.GAMEWIDTH - CFG.PADD * 6);
        int btnX = CFG.GAMEWIDTH / 2 - btnW / 2;
        int btnH = CFG.BUTTON_H;
        int titleH = CFG.BUTTON_H * 4 / 5;
        int curY = CFG.PADD * 3;

        String civName = (pCiv > 0 && CFG.core.getCiv(pCiv) != null) ? CFG.core.getCiv(pCiv).getCivName() : "";
        String titleText = (isUkr ? "ВНУТРІШНЯ СТАБІЛЬНІСТЬ: " : "INTERNAL STABILITY: ") + civName;
        menuElements.add(new TextTitleStyle(titleText, -1, btnX, curY, btnW, titleH));
        curY += titleH + CFG.PADD * 2;

        // Кнопка закриття
        Button_Classic closeTop = new Button_Classic(
                isUkr ? "Повернутися до гри (Закрити)" : "Return to Game (Close)",
                -1, btnX, curY, btnW, btnH, true
        );
        menuElements.add(closeTop);
        this.idCloseBtnTop = menuElements.size() - 1;
        curY += btnH + CFG.PADD * 2;

        if (pCiv > 0 && CFG.core.getCiv(pCiv) != null) {
            final int civID = pCiv;
            EmpireStabilityManager.EmpireStats stats = EmpireStabilityManager.getStats(civID);
            int taxPct = Math.round(CFG.core.getCiv(civID).getTaxationLvl() * 100.0f);
            int weariness = EmpireStabilityManager.getWarWeariness(civID);

            String summary1 = isUkr
                    ? ("Управління: " + stats.govLoad + "/" + stats.capacity
                            + (stats.isOverextended ? (" (+" + stats.overPct + "%)") : " (OK)")
                            + " | Поневолені: " + stats.subjugatedPct + "%"
                            + " | Щастя: " + stats.avgHappiPct + "%")
                    : ("Governance: " + stats.govLoad + "/" + stats.capacity
                            + (stats.isOverextended ? (" (+" + stats.overPct + "%)") : " (OK)")
                            + " | Subjugated: " + stats.subjugatedPct + "%"
                            + " | Happiness: " + stats.avgHappiPct + "%");
            menuElements.add(new Button_Classic(summary1, -1, btnX, curY, btnW, btnH * 4 / 5, false));
            curY += btnH * 4 / 5 + CFG.PADD;

            String summary2 = isUkr
                    ? ("Податки: " + taxPct + "% | Втома від війни: " + weariness
                            + " | Проблемних провінцій: " + stats.highUnrestProvs
                            + " | Макс. ризик: " + stats.maxRevRiskPct + "%")
                    : ("Taxes: " + taxPct + "% | War Weariness: " + weariness
                            + " | Troubled provs: " + stats.highUnrestProvs
                            + " | Max risk: " + stats.maxRevRiskPct + "%");
            menuElements.add(new Button_Classic(summary2, -1, btnX, curY, btnW, btnH * 4 / 5, false));
            curY += btnH * 4 / 5 + CFG.PADD * 2;

            // Секція рішень
            menuElements.add(new TextTitleStyle(
                    isUkr ? "РІШЕННЯ ДЛЯ СТАБІЛІЗАЦІЇ КРАЇНИ" : "COUNTRY STABILIZATION DECISIONS",
                    -1, btnX, curY, btnW, titleH
            ));
            curY += titleH + CFG.PADD;

            int halfW = (btnW - CFG.PADD) / 2;
            for (int d = 0; d < 4; d++) {
                final int decID = d;
                int dx = (d % 2 == 0) ? btnX : (btnX + halfW + CFG.PADD);
                int dy = curY + (d / 2) * (btnH + CFG.PADD);

                int gCost = EmpireStabilityManager.getDecisionGoldCost(civID, decID);
                int dCost = EmpireStabilityManager.getDecisionDiploCost(decID);
                int cdLeft = EmpireStabilityManager.getDecisionCooldownLeft(civID, decID);
                boolean canAfford = CFG.core.getCiv(civID).getGold() >= gCost
                        && CFG.core.getCiv(civID).getDiploPoints() >= dCost
                        && cdLeft == 0;

                String label = getDecisionTitle(decID, isUkr)
                        + (cdLeft > 0 ? (" [" + cdLeft + (isUkr ? "х]" : "t]")) : (" (" + gCost + "g)"));

                Button_Classic decBtn = new Button_Classic(label, -1, dx, dy, halfW, btnH, canAfford) {
                    @Override
                    public void buildElemHover() {
                        if (!CFG.getIsDesktop()) {
                            this.menuElemHover = null;
                            return;
                        }
                        try {
                            ArrayList<MEHover_2E> nElements = new ArrayList<MEHover_2E>();
                            ArrayList<ME_Hover_2Type> nData = new ArrayList<ME_Hover_2Type>();
                            boolean ukr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));

                            nData.add(new ME_Hover_2Type_Text_Big(getDecisionTitle(decID, ukr), CFG.COLOR_HOVER_TITLE));
                            nElements.add(new MEHover_2E(nData));
                            nData.clear();

                            nData.add(new ME_Hover_2Type_Text(getDecisionDesc(decID, ukr), Color.WHITE));
                            nElements.add(new MEHover_2E(nData));
                            nData.clear();

                            nData.add(new ME_Hover_2Type_Space());
                            nElements.add(new MEHover_2E(nData));
                            nData.clear();

                            int gc = EmpireStabilityManager.getDecisionGoldCost(civID, decID);
                            int dc = EmpireStabilityManager.getDecisionDiploCost(decID);
                            int cd = EmpireStabilityManager.getDecisionCooldownLeft(civID, decID);

                            nData.add(new ME_Hover_2Type_Text(
                                    (ukr ? "Вартість: " : "Cost: ") + gc + (ukr ? " золота, " : " gold, ") + dc + (ukr ? " дипл." : " diplo"),
                                    (CFG.core.getCiv(civID).getGold() >= gc && CFG.core.getCiv(civID).getDiploPoints() >= dc)
                                            ? CFG.COLOR_POSITIVE : CFG.COLOR_NEGATIVE_2
                            ));
                            nElements.add(new MEHover_2E(nData));
                            nData.clear();

                            if (cd > 0) {
                                nData.add(new ME_Hover_2Type_Text(
                                        (ukr ? "Перезарядка: " : "Cooldown: ") + cd + (ukr ? " ходів" : " turns"),
                                        CFG.COLOR_GOLD
                                ));
                                nElements.add(new MEHover_2E(nData));
                                nData.clear();
                            }

                            this.menuElemHover = new ME_Hover_v2(nElements);
                        } catch (Exception ignored) {
                            this.menuElemHover = null;
                        }
                    }

                    @Override
                    public void drawMEH2(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive) {
                        if (this.menuElemHover != null) {
                            this.menuElemHover.drawAlwaysBelowMEH(oSB, TouchPosHelper.getMouseX(), TouchPosHelper.getMouseY() + CFG.PADD * 2);
                        }
                    }
                };
                menuElements.add(decBtn);
                this.idDecBtns[d] = menuElements.size() - 1;
            }
            curY += 2 * (btnH + CFG.PADD) + CFG.PADD;

            // Кнопка фільтру провінцій
            String filterText = showOnlyTroubled
                    ? (isUkr ? "Фільтр: ЛИШЕ ПРОБЛЕМНІ (натисніть, щоб показати всі)" : "Filter: TROUBLED ONLY (click for all)")
                    : (isUkr ? "Фільтр: УСІ МОЇ ПРОВІНЦІЇ (натисніть для проблемних)" : "Filter: ALL MY PROVINCES (click for troubled)");
            Button_Classic filterBtn = new Button_Classic(filterText, -1, btnX, curY, btnW, btnH * 4 / 5, true);
            menuElements.add(filterBtn);
            this.idFilterBtn = menuElements.size() - 1;
            curY += btnH * 4 / 5 + CFG.PADD * 2;

            // Секція списку провінцій (тільки свої провінції!)
            menuElements.add(new TextTitleStyle(
                    isUkr ? "НАСТРОЇ В ПРОВІНЦІЯХ (натисніть для переходу на карту)" : "PROVINCE MOODS (click to jump on map)",
                    -1, btnX, curY, btnW, titleH
            ));
            curY += titleH + CFG.PADD;

            final Map<Integer, Float> sortScore = new HashMap<Integer, Float>();
            List<Integer> myProvs = new ArrayList<Integer>();
            int numProvs = CFG.core.getCiv(civID).getNumOfProvs();
            for (int i = 0; i < numProvs; i++) {
                int pID = CFG.core.getCiv(civID).getProvID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;

                float stab = CFG.core.getProv(pID).getProviStability();
                float happi = CFG.core.getProv(pID).getHappi();
                float rev = CFG.core.getProv(pID).getRevRisk();
                boolean troubled = (stab < 0.90f || rev > 0.05f || happi < 0.65f);
                if (showOnlyTroubled && !troubled) continue;

                float s = rev * 3.0f + (1.0f - stab) * 2.0f + (1.0f - happi);
                sortScore.put(pID, s);
                myProvs.add(pID);
            }

            Collections.sort(myProvs, new Comparator<Integer>() {
                @Override
                public int compare(Integer a, Integer b) {
                    return Float.compare(sortScore.get(b), sortScore.get(a));
                }
            });

            if (myProvs.isEmpty()) {
                menuElements.add(new Button_Classic(
                        isUkr ? "Усі провінції спокійні та стабільні!" : "All provinces are calm and stable!",
                        -1, btnX, curY, btnW, btnH, false
                ));
                curY += btnH + CFG.PADD;
            } else {
                int maxDisplay = Math.min(myProvs.size(), 150);
                for (int i = 0; i < maxDisplay; i++) {
                    int pID = myProvs.get(i);
                    String pName = CFG.core.getProv(pID).getName();
                    int stabPct = Math.round(CFG.core.getProv(pID).getProviStability() * 100.0f);
                    int happiPct = Math.round(CFG.core.getProv(pID).getHappi() * 100.0f);
                    int revPct = Math.round(CFG.core.getProv(pID).getRevRisk() * 100.0f);
                    String info = EmpireStabilityManager.getProvinceUnrestInfo(civID, pID, isUkr);

                    String prefix = (revPct >= 40) ? "[!!] " : ((stabPct < 90 || revPct >= 15) ? "[!] " : "[OK] ");
                    String row = prefix + pName
                            + " | " + (isUkr ? "Стаб:" : "Stab:") + stabPct + "%"
                            + " | " + (isUkr ? "Щастя:" : "Hap:") + happiPct + "%"
                            + " | " + (isUkr ? "Бунт:" : "Rev:") + revPct + "%"
                            + " | " + info;

                    Button_Classic provBtn = new Button_Classic(row, -1, btnX, curY, btnW, btnH * 4 / 5, true);
                    menuElements.add(provBtn);
                    this.lProvIDs.add(pID);
                    this.lProvBtnIDs.add(menuElements.size() - 1);
                    curY += btnH * 4 / 5 + CFG.PADD;
                }
            }
        }

        curY += CFG.PADD;
        Button_Classic closeBottom = new Button_Classic(
                isUkr ? "Повернутися до гри (Закрити)" : "Return to Game (Close)",
                -1, btnX, curY, btnW, btnH, true
        );
        menuElements.add(closeBottom);
        this.idCloseBtnBottom = menuElements.size() - 1;
        curY += btnH + CFG.PADD * 3;

        int totalHeight = Math.max(CFG.GAMEHEIGHT * 2, curY + CFG.GAMEHEIGHT);
        MenuElemUI catchAll = new MenuElemUI() {
            @Override
            public void drawE(SpriteBatch oSB, int iTranslateX, int iTranslateY) {}
            @Override
            public void drawE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive, boolean scrollableY) {}
            @Override
            public void actionElem(int iID) {}
            @Override
            public boolean getIsClickable() { return true; }
        };
        catchAll.typeOfMenuElemUI = MenuElemUI.TypeOfMenuElemUI.BUTTON;
        catchAll.setPosX(0);
        catchAll.setPosY(0);
        catchAll.setWidthE(CFG.GAMEWIDTH);
        catchAll.setHeightE(totalHeight);
        menuElements.add(catchAll);

        this.initMenu(null, 0, 0, CFG.GAMEWIDTH, CFG.GAMEHEIGHT, menuElements, true, true, false);
    }

    private static String getDecisionTitle(int decID, boolean isUkr) {
        switch (decID) {
            case EmpireStabilityManager.DEC_TAX_RELIEF:
                return isUkr ? "Податкова амністія" : "Tax Relief";
            case EmpireStabilityManager.DEC_INTEGRATION:
                return isUkr ? "Кампанія інтеграції" : "Integration Campaign";
            case EmpireStabilityManager.DEC_PACIFICATION:
                return isUkr ? "Військове придушення" : "Military Pacification";
            case EmpireStabilityManager.DEC_CONCESSIONS:
                return isUkr ? "Поступки меншинам" : "Minority Concessions";
            default:
                return "";
        }
    }

    private static String getDecisionDesc(int decID, boolean isUkr) {
        switch (decID) {
            case EmpireStabilityManager.DEC_TAX_RELIEF:
                return isUkr
                        ? "Знижує податковий тиск, +10% щастя по країні та -8% ризику бунтів."
                        : "Lowers taxes, +10% happiness countrywide, -8% revolt risk.";
            case EmpireStabilityManager.DEC_INTEGRATION:
                return isUkr
                        ? "Укріплює 15 найнестабільніших провінцій: +6% стабільності, +7% щастя, -12% бунту."
                        : "Stabilizes up to 15 troubled provinces: +6% stability, +7% happiness, -12% revolt risk.";
            case EmpireStabilityManager.DEC_PACIFICATION:
                return isUkr
                        ? "Жорстке придушення в 12 провінціях: -25% ризику бунту, але -4% щастя."
                        : "Crackdown in 12 provinces: -25% revolt risk, -4% happiness.";
            case EmpireStabilityManager.DEC_CONCESSIONS:
                return isUkr
                        ? "Автономія для 15 неінтегрованих земель: +14% щастя, -18% бунту та 20 ходів імунітету."
                        : "Autonomy for 15 foreign provinces: +14% happiness, -18% revolt risk & 20-turn immunity.";
            default:
                return "";
        }
    }

    @Override
    public void actionEL(int iID) {
        if (iID == this.idCloseBtnTop || iID == this.idCloseBtnBottom) {
            close();
            return;
        }
        if (iID == this.idFilterBtn) {
            showOnlyTroubled = !showOnlyTroubled;
            CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
            this.rebuild();
            return;
        }
        int pCiv = -1;
        try {
            if (CFG.core != null && CFG.core.getPlayer(CFG.PLAYER_TURN_ID) != null) {
                pCiv = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
            }
        } catch (Exception ignored) {
        }
        for (int d = 0; d < 4; d++) {
            if (iID == this.idDecBtns[d] && pCiv > 0) {
                if (EmpireStabilityManager.executeDecision(pCiv, d, false)) {
                    this.rebuild();
                }
                return;
            }
        }
        for (int i = 0; i < this.lProvBtnIDs.size(); i++) {
            if (this.lProvBtnIDs.get(i).intValue() == iID) {
                int pID = this.lProvIDs.get(i);
                close();
                try {
                    CFG.core.setActiveProvID(pID);
                    CFG.map.getMpC().centerToProvID(pID);
                    CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                } catch (Exception ignored) {
                }
                return;
            }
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
        try {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                close();
                return;
            }
        } catch (Exception ignored) {
        }

        oSB.setColor(new Color(0.05f, 0.07f, 0.10f, 0.96f));
        IMGManager.getIMG(Images.pix255).draw(oSB, 0, 0, CFG.GAMEWIDTH, CFG.GAMEHEIGHT);
        oSB.setColor(Color.WHITE);

        super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
    }

    private static class TouchPosHelper {
        static int getMouseX() {
            return Gdx.input.getX();
        }
        static int getMouseY() {
            return Gdx.input.getY();
        }
    }
}
