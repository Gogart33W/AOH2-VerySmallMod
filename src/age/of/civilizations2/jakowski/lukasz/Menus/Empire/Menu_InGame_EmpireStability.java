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
import age.of.civilizations2.jakowski.lukasz.MenuManager;
import age.of.civilizations2.jakowski.lukasz.Province;
import age.of.civilizations2.jakowski.lukasz.Render;
import age.of.civilizations2.jakowski.lukasz.RenderProvince;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import age.of.civilizations2.jakowski.lukasz.TextB.Texts.TextTitleStyle;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Menu_InGame_EmpireStability - спеціальна панель внутрішньої стабільності лише для власної держави гравця.
 * Має два режими:
 * 1) Панель рішень та зведення з чистим UI.
 * 2) Режим карти стабільності: приховує інші країни, підсвічуючи кожну провінцію гравця
 *    (зелений/жовтий/червоний) з миттєвою підказкою під курсором.
 */
public class Menu_InGame_EmpireStability extends Menu {
    private static int menuID = -1;
    private static Menu_InGame_EmpireStability instance = null;
    private static boolean showOnlyTroubled = true;
    private static boolean stabilityMapMode = false;
    private static int cachedCivID = -1;

    private int idCloseBtnTop = -1;
    private int idCloseBtnBottom = -1;
    private int idMapModeBtn = -1;
    private int idFilterBtn = -1;
    private int idModeToggleBtn = -1;
    private int idHoverInfoBtn = -1;
    private final int[] idDecBtns = new int[]{-1, -1, -1, -1};
    private final List<Integer> lProvIDs = new ArrayList<Integer>();
    private final List<Integer> lProvBtnIDs = new ArrayList<Integer>();

    public Menu_InGame_EmpireStability() {
        this.rebuild();
    }

    public static void open() {
        try {
            stabilityMapMode = false;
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
        stabilityMapMode = false;
        restoreDefaultRenderer();
        if (instance != null) {
            instance.setVisibleM(false);
        }
    }

    public void rebuild() {
        this.lProvIDs.clear();
        this.lProvBtnIDs.clear();
        this.idCloseBtnTop = -1;
        this.idCloseBtnBottom = -1;
        this.idMapModeBtn = -1;
        this.idFilterBtn = -1;
        this.idHoverInfoBtn = -1;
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
        cachedCivID = pCiv;

        boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
        int btnH = CFG.BUTTON_H;
        int titleH = CFG.BUTTON_H * 4 / 5;

        if (stabilityMapMode) {
            // Компактна верхня панель у режимі карти стабільності (карта світу повністю вільна для кліків і зуму!)
            int panelW = Math.min((int)(CFG.CIV_INFO_MENU_WIDTH * 2.4f), CFG.GAMEWIDTH - CFG.PADD * 4);
            int panelX = CFG.GAMEWIDTH / 2 - panelW / 2;
            int y = CFG.PADD * 2;

            String civName = (pCiv > 0 && CFG.core.getCiv(pCiv) != null) ? CFG.core.getCiv(pCiv).getCivName() : "";
            String mapTitle = (isUkr ? "КАРТА СТАБІЛЬНОСТІ: " : "STABILITY MAP: ") + civName
                    + (isUkr ? "  [Зелений: ОК | Жовтий: Нестабільна | Червоний: Бунт]"
                             : "  [Green: OK | Yellow: Unstable | Red: Revolt]");
            menuElements.add(new TextTitleStyle(mapTitle, -1, panelX, y, panelW, titleH));
            y += titleH + CFG.PADD;

            int halfW = (panelW - CFG.PADD) / 2;
            PanelButton backToMenuBtn = new PanelButton(
                    isUkr ? "Назад до меню рішень" : "Back to Decisions Menu",
                    -1, panelX, y, halfW, btnH * 4 / 5, true, new Color(0.20f, 0.45f, 0.75f, 1.0f)
            );
            menuElements.add(backToMenuBtn);
            this.idMapModeBtn = menuElements.size() - 1;

            PanelButton closeBtn = new PanelButton(
                    isUkr ? "Закрити (ESC)" : "Close (ESC)",
                    -1, panelX + halfW + CFG.PADD, y, halfW, btnH * 4 / 5, true, new Color(0.65f, 0.22f, 0.22f, 1.0f)
            );
            menuElements.add(closeBtn);
            this.idCloseBtnTop = menuElements.size() - 1;
            y += btnH * 4 / 5 + CFG.PADD;

            PanelButton hoverBar = new PanelButton(
                    isUkr ? "Наведіть курсор на будь-яку вашу провінцію на карті..." : "Hover over any of your provinces on the map...",
                    -1, panelX, y, panelW, btnH * 4 / 5, false, CFG.COLOR_GOLD
            );
            menuElements.add(hoverBar);
            this.idHoverInfoBtn = menuElements.size() - 1;
            y += btnH * 4 / 5 + CFG.PADD * 2;

            this.initMenu(null, 0, 0, CFG.GAMEWIDTH, y, menuElements, true, false, false);
            ensureStabilityMapRenderer(pCiv);
            return;
        }

        // Звичайне вікно управління стабільністю (чіткі плашки, без прозорого кашоподібного списку)
        restoreDefaultRenderer();
        int btnW = Math.min((int)(CFG.CIV_INFO_MENU_WIDTH * 2.1f), CFG.GAMEWIDTH - CFG.PADD * 6);
        int btnX = CFG.GAMEWIDTH / 2 - btnW / 2;
        int curY = CFG.PADD * 3;

        String civName = (pCiv > 0 && CFG.core.getCiv(pCiv) != null) ? CFG.core.getCiv(pCiv).getCivName() : "";
        String titleText = (isUkr ? "ВНУТРІШНЯ СТАБІЛЬНІСТЬ: " : "INTERNAL STABILITY: ") + civName;
        menuElements.add(new TextTitleStyle(titleText, -1, btnX, curY, btnW, titleH));
        curY += titleH + CFG.PADD * 2;

        // Головні кнопки зверху: Карта стабільності + Закрити
        int halfW = (btnW - CFG.PADD) / 2;
        PanelButton mapModeBtn = new PanelButton(
                isUkr ? "ПОКАЗАТИ НА КАРТІ (Тільки моя країна)" : "SHOW ON MAP (My Country Only)",
                -1, btnX, curY, halfW, btnH, true, new Color(0.18f, 0.72f, 0.30f, 1.0f)
        );
        menuElements.add(mapModeBtn);
        this.idMapModeBtn = menuElements.size() - 1;

        PanelButton closeTop = new PanelButton(
                isUkr ? "Повернутися до гри (Закрити)" : "Return to Game (Close)",
                -1, btnX + halfW + CFG.PADD, curY, halfW, btnH, true, new Color(0.60f, 0.24f, 0.24f, 1.0f)
        );
        menuElements.add(closeTop);
        this.idCloseBtnTop = menuElements.size() - 1;
        curY += btnH + CFG.PADD;

        boolean wild = EmpireStabilityManager.wildChaosMode;
        PanelButton modeBtn = new PanelButton(
                isUkr
                        ? (wild ? "[ВКЛ] Дикий режим (максимум воєн і хардкорних бунтів)" : "[ВИКЛ] Дикий режим (Реалістичний баланс)")
                        : (wild ? "[ON] Wild Chaos Mode (Max Wars & Hardcore Unrest)" : "[OFF] Wild Chaos Mode (Realistic Balance)"),
                -1, btnX, curY, btnW, btnH * 4 / 5, true,
                wild ? CFG.COLOR_NEGATIVE_2 : CFG.COLOR_POSITIVE
        );
        menuElements.add(modeBtn);
        this.idModeToggleBtn = menuElements.size() - 1;
        curY += btnH * 4 / 5 + CFG.PADD * 2;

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
            menuElements.add(new PanelButton(summary1, -1, btnX, curY, btnW, btnH * 4 / 5, false,
                    stats.isOverextended ? CFG.COLOR_NEGATIVE_2 : CFG.COLOR_POSITIVE));
            curY += btnH * 4 / 5 + CFG.PADD;

            String summary2 = isUkr
                    ? ("Податки: " + taxPct + "% | Втома від війни: " + weariness
                            + " | Проблемних провінцій: " + stats.highUnrestProvs
                            + " | Макс. ризик: " + stats.maxRevRiskPct + "%")
                    : ("Taxes: " + taxPct + "% | War Weariness: " + weariness
                            + " | Troubled provs: " + stats.highUnrestProvs
                            + " | Max risk: " + stats.maxRevRiskPct + "%");
            menuElements.add(new PanelButton(summary2, -1, btnX, curY, btnW, btnH * 4 / 5, false, CFG.COLOR_GOLD));
            curY += btnH * 4 / 5 + CFG.PADD * 2;

            // Секція рішень
            menuElements.add(new TextTitleStyle(
                    isUkr ? "РІШЕННЯ ДЛЯ СТАБІЛІЗАЦІЇ КРАЇНИ" : "COUNTRY STABILIZATION DECISIONS",
                    -1, btnX, curY, btnW, titleH
            ));
            curY += titleH + CFG.PADD;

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

                PanelButton decBtn = new PanelButton(label, -1, dx, dy, halfW, btnH, canAfford,
                        canAfford ? CFG.COLOR_POSITIVE : new Color(0.45f, 0.45f, 0.50f, 1.0f)) {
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
                                    (ukr ? "Вартість: " : "Cost: ") + gc + (ukr ? " зол., " : " gold, ") + CFG.getPrecision2((float)dc / 10.0f, 10) + (ukr ? " дипл." : " diplo"),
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
            PanelButton filterBtn = new PanelButton(filterText, -1, btnX, curY, btnW, btnH * 4 / 5, true, CFG.COLOR_GOLD) {
                @Override
                public void buildElemHover() {
                    ArrayList<MEHover_2E> nElements = new ArrayList<>();
                    List<ME_Hover_2Type> nData = new ArrayList<>();
                    boolean ukr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                    nData.add(new ME_Hover_2Type_Text(
                            ukr ? "Перемикає список між усіма вашими провінціями та лише тими, де падає стабільність або росте ризик бунту."
                                : "Toggles between all your provinces and only those with low stability, low happiness, or rising revolt risk.",
                            CFG.COLOR_HOVER_TITLE
                    ));
                    nElements.add(new MEHover_2E(nData));
                    this.menuElemHover = new ME_Hover_v2(nElements);
                }
            };
            menuElements.add(filterBtn);
            this.idFilterBtn = menuElements.size() - 1;
            curY += btnH * 4 / 5 + CFG.PADD * 2;

            // Компактний список найпроблемніших провінцій (до 20 шт.) із чіткими плашками
            menuElements.add(new TextTitleStyle(
                    isUkr ? "ТОП ПРОБЛЕМНИХ ПРОВІНЦІЙ (або відкрийте КАРТУ вище)" : "TOP TROUBLED PROVINCES (or open MAP above)",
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
                menuElements.add(new PanelButton(
                        isUkr ? "Усі провінції спокійні та стабільні!" : "All provinces are calm and stable!",
                        -1, btnX, curY, btnW, btnH, false, CFG.COLOR_POSITIVE
                ));
                curY += btnH + CFG.PADD;
            } else {
                int maxDisplay = Math.min(myProvs.size(), 25);
                for (int i = 0; i < maxDisplay; i++) {
                    int pID = myProvs.get(i);
                    String pName = CFG.core.getProv(pID).getName();
                    int stabPct = Math.round(CFG.core.getProv(pID).getProviStability() * 100.0f);
                    int happiPct = Math.round(CFG.core.getProv(pID).getHappi() * 100.0f);
                    int revPct = Math.round(CFG.core.getProv(pID).getRevRisk() * 100.0f);
                    String info = EmpireStabilityManager.getProvinceUnrestInfo(civID, pID, isUkr);

                    Color accent = (revPct >= 40 || stabPct < 60)
                            ? CFG.COLOR_NEGATIVE_2
                            : ((stabPct < 90 || revPct >= 15) ? CFG.COLOR_GOLD : CFG.COLOR_POSITIVE);
                    String prefix = (revPct >= 40) ? "[!!] " : ((stabPct < 90 || revPct >= 15) ? "[!] " : "[OK] ");
                    String row = prefix + pName
                            + " | " + (isUkr ? "Стаб:" : "Stab:") + stabPct + "%"
                            + " | " + (isUkr ? "Щастя:" : "Hap:") + happiPct + "%"
                            + " | " + (isUkr ? "Бунт:" : "Rev:") + revPct + "%"
                            + " | " + info;

                    PanelButton provBtn = new PanelButton(row, -1, btnX, curY, btnW, btnH * 4 / 5, true, accent);
                    menuElements.add(provBtn);
                    this.lProvIDs.add(pID);
                    this.lProvBtnIDs.add(menuElements.size() - 1);
                    curY += btnH * 4 / 5 + CFG.PADD;
                }
            }
        }

        curY += CFG.PADD;
        PanelButton closeBottom = new PanelButton(
                isUkr ? "Повернутися до гри (Закрити)" : "Return to Game (Close)",
                -1, btnX, curY, btnW, btnH, true, new Color(0.60f, 0.24f, 0.24f, 1.0f)
        );
        menuElements.add(closeBottom);
        this.idCloseBtnBottom = menuElements.size() - 1;
        curY += btnH + CFG.PADD * 3;

        int totalHeight = Math.max(CFG.GAMEHEIGHT, curY);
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
        catchAll.typeOfMenuElemUI = MenuElemUI.TypeOfMenuElemUI.BUTTON_TRANSPARENT;
        catchAll.setPosX(0);
        catchAll.setPosY(0);
        catchAll.setWidthE(CFG.GAMEWIDTH);
        catchAll.setHeightE(totalHeight);
        menuElements.add(catchAll);

        this.initMenu(null, 0, 0, CFG.GAMEWIDTH, CFG.GAMEHEIGHT, menuElements, true, false, false);
    }

    private static void ensureStabilityMapRenderer(final int pCivID) {
        try {
            Field f = Render.class.getDeclaredField("oRenderer");
            f.setAccessible(true);
            final Object orig = f.get(null);
            if (orig == null || Proxy.isProxyClass(orig.getClass())) {
                return;
            }
            Class<?> rendererIface = Class.forName("age.of.civilizations2.jakowski.lukasz.Render$Renderer");
            Object proxy = Proxy.newProxyInstance(
                    rendererIface.getClassLoader(),
                    new Class<?>[] { rendererIface },
                    new InvocationHandler() {
                        @Override
                        public Object invoke(Object p, Method method, Object[] args) throws Throwable {
                            String mName = method.getName();
                            if ("drawRenderer".equals(mName) && args != null && args.length == 1 && args[0] instanceof SpriteBatch) {
                                if (stabilityMapMode) {
                                    drawStabilityOnlyCountryMap((SpriteBatch) args[0], cachedCivID);
                                    return null;
                                }
                            }
                            return method.invoke(orig, args);
                        }
                    }
            );
            f.set(null, proxy);
        } catch (Throwable ignored) {
        }
    }

    private static void restoreDefaultRenderer() {
        try {
            Render.updateRenderer();
        } catch (Throwable ignored) {
        }
    }

    private static void drawStabilityOnlyCountryMap(SpriteBatch oSB, int pCivID) {
        try {
            if (CFG.core == null) return;
            CFG.core.updateProvincesInView();
            float alpha = CFG.settingsGD.PROV_ALPHA / 255.0f * 0.88f;

            Color cOther = new Color(0.08f, 0.09f, 0.12f, 0.92f);
            Color cGreen = new Color(0.16f, 0.75f, 0.30f, alpha);
            Color cYellow = new Color(0.95f, 0.72f, 0.14f, alpha);
            Color cRed = new Color(0.90f, 0.18f, 0.18f, alpha);

            for (int i = 0; i < CFG.NUM_OF_PROVINCES_IN_VIEW; i++) {
                int pID = CFG.core.getPIV(i);
                if (pID < 0) continue;
                Province prov = CFG.core.getProv(pID);
                if (prov == null || prov.getSeaProv() || prov.getWastelandLvl() >= 0) continue;

                if (prov.getCivId() != pCivID) {
                    oSB.setColor(cOther);
                    prov.drawLandProv(oSB);
                } else {
                    float stab = prov.getProviStability();
                    float happi = prov.getHappi();
                    float rev = prov.getRevRisk();
                    if (rev >= 0.40f || stab < 0.60f) {
                        oSB.setColor(cRed);
                    } else if (stab < 0.90f || rev >= 0.15f || happi < 0.65f) {
                        oSB.setColor(cYellow);
                    } else {
                        oSB.setColor(cGreen);
                    }
                    prov.drawLandProv(oSB);
                }
            }

            try {
                int hov = MenuManager.iHoveredProvinceID;
                if (hov >= 0 && CFG.core.getProv(hov) != null && CFG.core.getProv(hov).getCivId() == pCivID) {
                    CFG.core.drawActiveProvince_HoverJust_WithoutDrawingActiveProvince(oSB);
                }
            } catch (Throwable ignored) {
            }

            RenderProvince.drawProvincesBorder_NextPlayer(oSB);
            oSB.setColor(Color.WHITE);
        } catch (Throwable ignored) {
        }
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
        if (iID == this.idMapModeBtn) {
            stabilityMapMode = !stabilityMapMode;
            CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
            this.rebuild();
            return;
        }
        if (iID == this.idModeToggleBtn) {
            EmpireStabilityManager.toggleWildChaosMode();
            this.rebuild();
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
                stabilityMapMode = true;
                this.rebuild();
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

    private int lastHoveredProvID = -999;

    @Override
    public void draw(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean sliderMenuIsActive) {
        try {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                close();
                return;
            }
        } catch (Exception ignored) {
        }

        if (stabilityMapMode) {
            ensureStabilityMapRenderer(cachedCivID);
            if (this.idHoverInfoBtn >= 0 && cachedCivID > 0) {
                try {
                    int hov = MenuManager.iHoveredProvinceID;
                    if (hov != lastHoveredProvID) {
                        lastHoveredProvID = hov;
                        boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                        if (hov >= 0 && CFG.core.getProv(hov) != null && !CFG.core.getProv(hov).getSeaProv()) {
                            Province hp = CFG.core.getProv(hov);
                            if (hp.getCivId() == cachedCivID) {
                                int st = Math.round(hp.getProviStability() * 100.0f);
                                int ha = Math.round(hp.getHappi() * 100.0f);
                                int rv = Math.round(hp.getRevRisk() * 100.0f);
                                String info = EmpireStabilityManager.getProvinceUnrestInfo(cachedCivID, hov, isUkr);
                                this.getMenuElem(this.idHoverInfoBtn).setTextE(
                                        hp.getName()
                                        + " | " + (isUkr ? "Стаб: " : "Stab: ") + st + "%"
                                        + " | " + (isUkr ? "Щастя: " : "Hap: ") + ha + "%"
                                        + " | " + (isUkr ? "Бунт: " : "Rev: ") + rv + "%"
                                        + " | " + info
                                );
                            } else {
                                this.getMenuElem(this.idHoverInfoBtn).setTextE(
                                        isUkr ? "Інша держава (наведіть на вашу провінцію)" : "Foreign territory (hover your province)"
                                );
                            }
                        } else {
                            this.getMenuElem(this.idHoverInfoBtn).setTextE(
                                    isUkr ? "Наведіть курсор на вашу провінцію на карті" : "Hover over your province on the map"
                            );
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        } else {
            try {
                if (this.getMenuElemsSize() > 0) {
                    MenuElemUI last = this.getMenuElem(this.getMenuElemsSize() - 1);
                    if (last != null && last.typeOfMenuElemUI == MenuElemUI.TypeOfMenuElemUI.BUTTON_TRANSPARENT) {
                        last.setPosY(-this.getMenuPosY());
                        last.setHeightE(CFG.GAMEHEIGHT);
                    }
                }
            } catch (Exception ignored) {
            }
            oSB.setColor(new Color(0.04f, 0.06f, 0.09f, 0.94f));
            IMGManager.getIMG(Images.pix255).draw(oSB, 0, 0, CFG.GAMEWIDTH, CFG.GAMEHEIGHT);
            oSB.setColor(Color.WHITE);
        }

        super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
    }

    /**
     * Кнопка з чіткою темною плашкою, рамкою та кольоровим акцентом зліва,
     * щоб текст ніколи не зливався з прозорим фоном.
     */
    private static class PanelButton extends Button_Classic {
        private final Color accentColor;

        PanelButton(String text, int fontID, int iPosX, int iPosY, int iWidth, int iHeight, boolean isClickable, Color accent) {
            super(text, fontID, iPosX, iPosY, iWidth, iHeight, isClickable);
            this.accentColor = accent != null ? accent : CFG.COLOR_GOLD;
        }

        @Override
        public void drawButtonBGE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive) {
            int x = this.getPosXE() + iTranslateX;
            int y = this.getPosY() + iTranslateY;
            int w = this.getWidthE();
            int h = this.getHeightE();

            // Темна підкладка картки
            if (isActive && this.getIsClickable()) {
                oSB.setColor(new Color(0.16f, 0.21f, 0.30f, 0.96f));
            } else {
                oSB.setColor(new Color(0.08f, 0.11f, 0.16f, 0.94f));
            }
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, h);

            // Тонка рамка
            oSB.setColor(new Color(0.28f, 0.34f, 0.44f, 0.85f));
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, 1);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y + h - 1, w, 1);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, 1, h);
            IMGManager.getIMG(Images.pix255).draw(oSB, x + w - 1, y, 1, h);

            // Кольорова смужка-індикатор зліва
            oSB.setColor(this.accentColor);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, 5, h);
            oSB.setColor(Color.WHITE);
        }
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
