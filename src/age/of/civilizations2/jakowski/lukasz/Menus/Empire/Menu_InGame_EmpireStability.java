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
import java.util.List;

/**
 * Menu_InGame_EmpireStability - мапова панель внутрішньої стабільності держави гравця.
 * Відкривається одразу в режимі карти стабільності (зелений/жовтий/червоний для власних провінцій)
 * з компактною бічною панеллю діагностики причин невдоволення та державних рішень.
 */
public class Menu_InGame_EmpireStability extends Menu {
    private static int menuID = -1;
    private static Menu_InGame_EmpireStability instance = null;
    private static volatile boolean stabilityMapMode = false;
    private static volatile int cachedCivID = -1;

    private int idCloseBtn = -1;
    private int idModeToggleBtn = -1;
    private int idHoverInfoBtn = -1;
    private final int[] idDecBtns = new int[]{-1, -1, -1, -1};
    private int lastHoveredProvID = -999;

    public Menu_InGame_EmpireStability() {
        this.rebuild();
    }

    public static void open() {
        try {
            stabilityMapMode = true;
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

    public static void refreshIfOpen() {
        try {
            if (instance != null && instance.getVisibleM() && stabilityMapMode) {
                instance.lastHoveredProvID = -999;
                instance.rebuild();
            }
        } catch (Exception ignored) {
        }
    }

    public void rebuild() {
        this.idCloseBtn = -1;
        this.idModeToggleBtn = -1;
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
        float scale = (CFG.GUI_SCALE > 0) ? Math.max(1.0f, CFG.GUI_SCALE / 2.0f) : 1.0f;

        int topBarH = IMGManager.getIMG(Images.topBar).getHeight();
        int panelW = Math.min(Math.round(430f * scale), CFG.GAMEWIDTH - CFG.PADD * 4);
        int panelX = CFG.GAMEWIDTH - panelW - CFG.PADD * 2;
        int panelY = topBarH + CFG.PADD * 2;

        int titleH = Math.max(24, CFG.BUTTON_H * 7 / 10);
        int rowH = Math.max(28, CFG.BUTTON_H * 3 / 4);
        int decH = Math.max(32, CFG.BUTTON_H * 4 / 5);
        int pad = CFG.PADD;
        int curY = 0;

        String civName = (pCiv > 0 && CFG.core.getCiv(pCiv) != null) ? CFG.core.getCiv(pCiv).getCivName() : "";
        menuElements.add(new TextTitleStyle(
                (isUkr ? "СТАБІЛЬНІСТЬ: " : "STABILITY: ") + civName,
                -1, 0, curY, panelW, titleH
        ));
        curY += titleH + pad;

        if (pCiv > 0 && CFG.core.getCiv(pCiv) != null) {
            final int civID = pCiv;
            EmpireStabilityManager.EmpireStats stats = EmpireStabilityManager.getStats(civID);
            EmpireStabilityManager.EmpireDiagnosis diag = EmpireStabilityManager.getDiagnosis(civID);
            int taxPct = Math.round(CFG.core.getCiv(civID).getTaxationLvl() * 100.0f);
            int weariness = EmpireStabilityManager.getWarWeariness(civID);

            // 1. Управління та перенапруження
            String govStr = isUkr
                    ? ("Управління: " + stats.govLoad + " / " + stats.capacity
                            + (stats.isOverextended ? (" (+" + stats.overPct + "%)") : " (Норма)"))
                    : ("Governance: " + stats.govLoad + " / " + stats.capacity
                            + (stats.isOverextended ? (" (+" + stats.overPct + "%)") : " (OK)"));
            menuElements.add(new PanelButton(
                    govStr, -1, 0, curY, panelW, rowH, false,
                    stats.isOverextended ? CFG.COLOR_NEGATIVE_2 : CFG.COLOR_POSITIVE
            ));
            curY += rowH + pad;

            // 2. Підсумок по регіонах (без довгого списку провінцій)
            String regStr = isUkr
                    ? ("Регіони: Спокійні " + diag.calmProvs + " | Напруж. " + diag.tenseProvs + " | Бунтівні " + diag.revoltProvs)
                    : ("Regions: Calm " + diag.calmProvs + " | Tense " + diag.tenseProvs + " | Revolt " + diag.revoltProvs);
            Color regColor = (diag.revoltProvs > 0)
                    ? CFG.COLOR_NEGATIVE_2
                    : (diag.tenseProvs > 0 ? CFG.COLOR_GOLD : CFG.COLOR_POSITIVE);
            menuElements.add(new PanelButton(regStr, -1, 0, curY, panelW, rowH, false, regColor));
            curY += rowH + pad;

            // 3. Що турбує населення (головні причини)
            String causesStr = buildCausesSummary(stats, diag, taxPct, weariness, isUkr);
            menuElements.add(new PanelButton(
                    causesStr, -1, 0, curY, panelW, rowH, false,
                    (diag.unassimilatedProvs > 0 || diag.foreignCoreProvs > 0 || diag.lowHappiProvs > 0)
                            ? CFG.COLOR_GOLD : CFG.COLOR_POSITIVE
            ));
            curY += rowH + pad;

            // 4. Живий індикатор провінції під курсором на карті
            PanelButton hoverBar = new PanelButton(
                    isUkr ? "Наведіть курсор на вашу провінцію на карті" : "Hover your province on the map",
                    -1, 0, curY, panelW, rowH, false, CFG.COLOR_TEXT_NUM_OF_PROVINCES
            );
            menuElements.add(hoverBar);
            this.idHoverInfoBtn = menuElements.size() - 1;
            curY += rowH + pad * 2;

            // 5. Державні рішення врегулювання
            menuElements.add(new TextTitleStyle(
                    isUkr ? "ЗАХОДИ ВРЕГУЛЮВАННЯ" : "STABILIZATION POLICIES",
                    -1, 0, curY, panelW, titleH
            ));
            curY += titleH + pad;

            for (int d = 0; d < 4; d++) {
                final int decID = d;
                int gCost = EmpireStabilityManager.getDecisionGoldCost(civID, decID);
                int cdLeft = EmpireStabilityManager.getDecisionCooldownLeft(civID, decID);
                boolean canAfford = EmpireStabilityManager.canExecuteDecision(civID, decID);

                String label = getDecisionTitle(decID, isUkr)
                        + (cdLeft > 0 ? (" [" + cdLeft + (isUkr ? " х.]" : " t.]")) : (" (" + CFG.getNumberWthSpaces("" + gCost) + " зол.)"));

                PanelButton decBtn = new PanelButton(
                        label, -1, 0, curY, panelW, decH, canAfford,
                        canAfford ? CFG.COLOR_POSITIVE : new Color(0.45f, 0.45f, 0.50f, 1.0f)
                ) {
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
                            int mc = EmpireStabilityManager.getDecisionMoveCost(decID);
                            int cd = EmpireStabilityManager.getDecisionCooldownLeft(civID, decID);

                            StringBuilder costSb = new StringBuilder();
                            costSb.append(ukr ? "Вартість: " : "Cost: ")
                                    .append(CFG.getNumberWthSpaces("" + gc)).append(ukr ? " зол., " : " gold, ")
                                    .append(CFG.getPrecision2((float)dc / 10.0f, 10)).append(ukr ? " дипл." : " diplo");
                            if (mc > 0) {
                                costSb.append(", ").append(CFG.getPrecision2((float)mc / 10.0f, 10)).append(ukr ? " руху" : " mov.");
                            }
                            boolean resOk = CFG.core.getCiv(civID).getGold() >= gc
                                    && CFG.core.getCiv(civID).getDiploPoints() >= dc
                                    && CFG.core.getCiv(civID).getMovemPoints() >= mc;
                            nData.add(new ME_Hover_2Type_Text(costSb.toString(), resOk ? CFG.COLOR_POSITIVE : CFG.COLOR_NEGATIVE_2));
                            nElements.add(new MEHover_2E(nData));
                            nData.clear();

                            if (decID == EmpireStabilityManager.DEC_PACIFICATION && CFG.core.getCiv(civID).getNumberOfUnits() < 800) {
                                nData.add(new ME_Hover_2Type_Text(
                                        ukr ? "Потрібно щонайменше 800 вояків у війську." : "Requires at least 800 troops.",
                                        CFG.COLOR_NEGATIVE_2
                                ));
                                nElements.add(new MEHover_2E(nData));
                                nData.clear();
                            }

                            if (cd > 0) {
                                nData.add(new ME_Hover_2Type_Text(
                                        (ukr ? "Перезарядка: " : "Cooldown: ") + cd + (ukr ? " х." : " turns"),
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
                            this.menuElemHover.drawAlwaysBelowMEH(
                                    oSB,
                                    Math.max(CFG.PADD, Menu_InGame_EmpireStability.this.getPosX() - 340),
                                    TouchPosHelper.getMouseY()
                            );
                        }
                    }
                };
                menuElements.add(decBtn);
                this.idDecBtns[d] = menuElements.size() - 1;
                curY += decH + pad;
            }
        }

        curY += pad;
        int halfW = (panelW - pad) / 2;
        boolean wild = EmpireStabilityManager.wildChaosMode;
        PanelButton modeBtn = new PanelButton(
                isUkr ? (wild ? "Хаос: УВІМК." : "Режим: Реалізм") : (wild ? "Chaos: ON" : "Mode: Realistic"),
                -1, 0, curY, halfW, rowH, true,
                wild ? CFG.COLOR_NEGATIVE_2 : CFG.COLOR_POSITIVE
        );
        menuElements.add(modeBtn);
        this.idModeToggleBtn = menuElements.size() - 1;

        PanelButton closeBtn = new PanelButton(
                isUkr ? "Закрити (ESC)" : "Close (ESC)",
                -1, halfW + pad, curY, panelW - halfW - pad, rowH, true,
                new Color(0.65f, 0.22f, 0.22f, 1.0f)
        );
        menuElements.add(closeBtn);
        this.idCloseBtn = menuElements.size() - 1;
        curY += rowH;

        this.initMenu(null, panelX, panelY, panelW, curY, menuElements, true, false, false);
        ensureStabilityMapRenderer(pCiv);
    }

    private static String buildCausesSummary(
            EmpireStabilityManager.EmpireStats stats,
            EmpireStabilityManager.EmpireDiagnosis diag,
            int taxPct,
            int weariness,
            boolean isUkr
    ) {
        List<String> parts = new ArrayList<String>();
        if (diag.unassimilatedProvs > 0) {
            parts.add((isUkr ? "Неасим. (" : "Unassim. (") + diag.unassimilatedProvs + ")");
        }
        if (diag.foreignCoreProvs > 0) {
            parts.add((isUkr ? "Чужі ядра (" : "Foreign cores (") + diag.foreignCoreProvs + ")");
        }
        if (diag.diffReligionProvs > 0) {
            parts.add((isUkr ? "Релігія (" : "Religion (") + diag.diffReligionProvs + ")");
        }
        if (diag.lowHappiProvs > 0 && parts.size() < 3) {
            parts.add((isUkr ? "Низьке щастя (" : "Low hap. (") + diag.lowHappiProvs + ")");
        }
        if (weariness >= 20 && parts.size() < 3) {
            parts.add((isUkr ? "Втома війни (" : "Weariness (") + weariness + ")");
        }
        if (taxPct >= 75 && parts.size() < 3) {
            parts.add((isUkr ? "Податки " : "Taxes ") + taxPct + "%");
        }
        if (parts.isEmpty()) {
            return isUkr ? "Настрої: У країні панує спокій" : "Mood: Country is calm";
        }
        StringBuilder sb = new StringBuilder(isUkr ? "Турбує: " : "Issues: ");
        int lim = Math.min(3, parts.size());
        for (int i = 0; i < lim; i++) {
            if (i > 0) sb.append(", ");
            sb.append(parts.get(i));
        }
        return sb.toString();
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
                return isUkr ? "Податкові пільги" : "Tax Relief";
            case EmpireStabilityManager.DEC_INTEGRATION:
                return isUkr ? "Інтеграція земель" : "Admin Integration";
            case EmpireStabilityManager.DEC_PACIFICATION:
                return isUkr ? "Військове вгамування" : "Garrison Pacification";
            case EmpireStabilityManager.DEC_CONCESSIONS:
                return isUkr ? "Місцева автономія" : "Regional Autonomy";
            default:
                return "";
        }
    }

    private static String getDecisionDesc(int decID, boolean isUkr) {
        switch (decID) {
            case EmpireStabilityManager.DEC_TAX_RELIEF:
                return isUkr
                        ? "Знижує податки (-12%), зменшує втому від війни (-8), додає +9% щастя і -6% бунту."
                        : "Cuts taxes (-12%), eases war weariness (-8), adds +9% happiness & -6% revolt risk.";
            case EmpireStabilityManager.DEC_INTEGRATION:
                return isUkr
                        ? "Укріплює до 12 провінцій (+8% стаб., -10% бунту). При 92%+ стабільності закріплює ваше ядро."
                        : "Integrates up to 12 provinces (+8% stab, -10% revolt). Grants your core at 92%+ stability.";
            case EmpireStabilityManager.DEC_PACIFICATION:
                return isUkr
                        ? "Війська гасять заворушення в 10 провінціях (-24% бунту, 12 х. імунітету), але -7% щастя."
                        : "Troops quell up to 10 provinces (-24% revolt, 12t immunity), at the cost of -7% happiness.";
            case EmpireStabilityManager.DEC_CONCESSIONS:
                return isUkr
                        ? "Автономія 12 чужим регіонам: +15% щастя, -18% бунту і 25 х. імунітету, але -3% місц. економіки."
                        : "Autonomy for 12 regions: +15% happiness, -18% revolt & 25t immunity, but -3% local economy.";
            default:
                return "";
        }
    }

    @Override
    public void actionEL(int iID) {
        if (iID == this.idCloseBtn) {
            close();
            return;
        }
        if (iID == this.idModeToggleBtn) {
            EmpireStabilityManager.toggleWildChaosMode();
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
                                        hp.getName() + ": " + st + "% | " + ha + "% | " + rv + "% (" + info + ")"
                                );
                            } else {
                                this.getMenuElem(this.idHoverInfoBtn).setTextE(
                                        isUkr ? "Інша держава (наведіть на свою)" : "Foreign territory (hover yours)"
                                );
                            }
                        } else {
                            this.getMenuElem(this.idHoverInfoBtn).setTextE(
                                    isUkr ? "Наведіть курсор на свою провінцію" : "Hover your province on the map"
                            );
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }

        // Темна напівпрозора підкладка лише під бічною панеллю
        oSB.setColor(new Color(0.05f, 0.07f, 0.11f, 0.90f));
        IMGManager.getIMG(Images.pix255).draw(oSB, this.getPosX() - CFG.PADD, this.getPosY() - CFG.PADD, this.getWidthM() + CFG.PADD * 2, this.getHeightM() + CFG.PADD * 2);
        oSB.setColor(new Color(CFG.COLOR_FLAG_FRAME.r, CFG.COLOR_FLAG_FRAME.g, CFG.COLOR_FLAG_FRAME.b, 0.65f));
        IMGManager.getIMG(Images.pix255).draw(oSB, this.getPosX() - CFG.PADD, this.getPosY() - CFG.PADD, this.getWidthM() + CFG.PADD * 2, 1);
        IMGManager.getIMG(Images.pix255).draw(oSB, this.getPosX() - CFG.PADD, this.getPosY() + this.getHeightM() + CFG.PADD - 1, this.getWidthM() + CFG.PADD * 2, 1);
        IMGManager.getIMG(Images.pix255).draw(oSB, this.getPosX() - CFG.PADD, this.getPosY() - CFG.PADD, 1, this.getHeightM() + CFG.PADD * 2);
        IMGManager.getIMG(Images.pix255).draw(oSB, this.getPosX() + this.getWidthM() + CFG.PADD - 1, this.getPosY() - CFG.PADD, 1, this.getHeightM() + CFG.PADD * 2);
        oSB.setColor(Color.WHITE);

        super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
    }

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

            if (isActive && this.getIsClickable()) {
                oSB.setColor(new Color(0.16f, 0.21f, 0.30f, 0.96f));
            } else {
                oSB.setColor(new Color(0.08f, 0.11f, 0.16f, 0.94f));
            }
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, h);

            oSB.setColor(new Color(0.28f, 0.34f, 0.44f, 0.85f));
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, 1);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y + h - 1, w, 1);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, 1, h);
            IMGManager.getIMG(Images.pix255).draw(oSB, x + w - 1, y, 1, h);

            oSB.setColor(this.accentColor);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, 5, h);
            oSB.setColor(Color.WHITE);
        }
    }

    private static class TouchPosHelper {
        static int getMouseY() {
            return Gdx.input.getY();
        }
    }
}
