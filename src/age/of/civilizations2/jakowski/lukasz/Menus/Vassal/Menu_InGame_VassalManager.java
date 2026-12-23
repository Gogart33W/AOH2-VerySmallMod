package age.of.civilizations2.jakowski.lukasz.Menus.Vassal;

import age.of.civilizations2.jakowski.lukasz.Button.MenuElemUI;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Civilization;
import age.of.civilizations2.jakowski.lukasz.IMGManager;
import age.of.civilizations2.jakowski.lukasz.Images;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.MenuManager;
import age.of.civilizations2.jakowski.lukasz.Menus.Empire.Menu_InGame_EmpireStability;
import age.of.civilizations2.jakowski.lukasz.Province;
import age.of.civilizations2.jakowski.lukasz.Renderer;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Menu_InGame_VassalManager - floating, non-blocking side panel for full-freedom
 * vassal and territory management (R1-R3):
 * - Tab 0 (Territories): Take provinces, Transfer between vassals, Give own provinces (with map selection & Instant mode)
 * - Tab 1 (Merge): Multi-select absorbed vassals and merge into target vassal
 * - Tab 2 (Actions / New): Annex, Liberate, Sync (Religion/Ideology/Color), and Create New Vassal from selected provinces
 */
public class Menu_InGame_VassalManager extends Menu {

    public static final int TAB_TERRITORIES = 0;
    public static final int TAB_MERGE = 1;
    public static final int TAB_ACTIONS = 2;

    public static final int SUB_TAKE = 0;
    public static final int SUB_TRANSFER = 1;
    public static final int SUB_GIVE = 2;

    private static int menuID = -1;
    private static Menu_InGame_VassalManager instance = null;

    // Persistent UI state across rebuilds
    private int activeTab = TAB_TERRITORIES;
    private int territorySubMode = SUB_TAKE;
    private boolean instantClickMode = false;

    private int selectedTargetVassalID = -1;
    private final Set<Integer> selectedAbsorbedVassalIDs = new LinkedHashSet<Integer>();
    private int rosterPage = 0;

    private boolean syncReligion = true;
    private boolean syncIdeology = true;
    private boolean syncColor = true;

    private String createSearchQuery = "";
    private String selectedCreateTag = "ran";
    private int candidatePage = 0;

    private String lastActionMessage = "";
    private boolean lastActionSuccess = true;
    private int lastHoveredProvID = -999;

    // Overlay tracking to avoid wiping province selection on unrelated UI rebuilds
    private int overlayPlayerCivID = -1;
    private boolean executingInstant = false;

    // Cached panel bounds
    private int panelX = 0;
    private int panelY = 0;
    private int panelW = 0;
    private int panelH = 0;

    // Element IDs for action handling
    private int idCloseBtn = -1;
    private int idHoverInfoBtn = -1;
    private int idTabTerritories = -1;
    private int idTabMerge = -1;
    private int idTabActions = -1;

    private int idRosterPrev = -1;
    private int idRosterNext = -1;
    private final List<Integer> rosterRowBtnIDs = new ArrayList<Integer>();
    private final List<Integer> rosterRowCivIDs = new ArrayList<Integer>();
    private final List<Integer> rosterFocusBtnIDs = new ArrayList<Integer>();
    private final List<Integer> rosterFocusCivIDs = new ArrayList<Integer>();
    private final List<Integer> rosterTargetBtnIDs = new ArrayList<Integer>();
    private final List<Integer> rosterTargetCivIDs = new ArrayList<Integer>();

    // Tab 0 (Territories) IDs
    private int idSubTake = -1;
    private int idSubTransfer = -1;
    private int idSubGive = -1;
    private int idSelectedCountBtn = -1;
    private int idInstantToggleBtn = -1;
    private int idApplyTransferBtn = -1;
    private int idClearSelectionBtn = -1;

    // Tab 1 (Merge) IDs
    private int idExecuteMergeBtn = -1;
    private int idClearMergeBtn = -1;

    // Tab 2 (Actions & Create) IDs
    private int idAnnexBtn = -1;
    private int idLiberateBtn = -1;
    private int idToggleSyncRelBtn = -1;
    private int idToggleSyncIdeoBtn = -1;
    private int idToggleSyncColBtn = -1;
    private int idSyncOneBtn = -1;
    private int idSyncAllBtn = -1;
    private int idCreateHeaderBtn = -1;
    private int idCreateClearProvsBtn = -1;
    private int idCreateSearchBtn = -1;
    private int idCreateClearSearchBtn = -1;
    private int idCandPrev = -1;
    private int idCandNext = -1;
    private int idCandRandom = -1;
    private final List<Integer> candBtnIDs = new ArrayList<Integer>();
    private final List<String> candTags = new ArrayList<String>();
    private int idExecuteCreateBtn = -1;

    public Menu_InGame_VassalManager() {
        this.rebuild();
        super.setVisibleM(false);
    }

    public static void open() {
        openInternal(-1);
    }

    public static void openForVassal(int vassalCivID) {
        openInternal(vassalCivID);
    }

    private static void openInternal(int focusVassalCivID) {
        try {
            if (CFG.SPECTATOR_MODE) {
                showToastSafe(isUkrainian() ? "Недоступно в режимі спостерігача." : "Unavailable in Spectator Mode.", CFG.COLOR_NEGATIVE_2);
                return;
            }
            int pCiv = resolvePlayerCivID();
            if (pCiv <= 0) {
                return;
            }

            try {
                if (CFG.map != null && CFG.mapModesManager != null) {
                    Menu_InGame_EmpireStability.close();
                }
            } catch (Throwable ignored) {
            }
            try {
                if (CFG.core != null) {
                    CFG.core.resetChooseProvinceData();
                    CFG.core.resetRegroupArmy_Data();
                }
                if (CFG.LPHE != null) {
                    CFG.LPHE.clear();
                }
            } catch (Throwable ignored) {
            }
            try {
                if (CFG.menus != null && CFG.menus.getVisible_InGame_CivInfo()) {
                    CFG.menus.setVisible_InGame_CivInfo(false);
                }
            } catch (Throwable ignored) {
            }

            boolean needsRegister = (instance == null || menuID < 0);
            if (instance == null) {
                instance = new Menu_InGame_VassalManager();
            }
            if (CFG.menus != null) {
                try {
                    @SuppressWarnings("unchecked")
                    java.lang.reflect.Field fMenus = MenuManager.class.getDeclaredField("menus");
                    fMenus.setAccessible(true);
                    @SuppressWarnings("unchecked")
                    List<List<Menu>> allM = (List<List<Menu>>) fMenus.get(CFG.menus);
                    if (allM != null && CFG.menus.IN_GAME_MENU >= 0 && CFG.menus.IN_GAME_MENU < allM.size()) {
                        List<Menu> viewMenus = allM.get(CFG.menus.IN_GAME_MENU);
                        if (menuID < 0 || menuID >= viewMenus.size() || viewMenus.get(menuID) != instance) {
                            needsRegister = true;
                        }
                    }
                } catch (Throwable ignored) {
                }
                if (needsRegister) {
                    menuID = CFG.menus.addNewMenuToViewID(CFG.menus.IN_GAME_MENU, instance);
                }
            }

            if (focusVassalCivID > 0 && VassalReorgManager.isPlayerVassal(pCiv, focusVassalCivID)) {
                instance.selectedTargetVassalID = focusVassalCivID;
                instance.activeTab = TAB_TERRITORIES;
                instance.territorySubMode = SUB_TAKE;
                instance.ensureTargetVisibleInRoster(pCiv);
            }

            instance.lastHoveredProvID = -999;
            instance.overlayPlayerCivID = -1;
            instance.rebuild();
            instance.setVisibleM(true);
            if (CFG.menus != null && menuID >= 0) {
                CFG.menus.setOrderOfMenuID(menuID);
            }
        } catch (Throwable ex) {
            try {
                CFG.exceptionStack(ex);
            } catch (Throwable ignored) {
            }
        }
    }

    public static void closeIfOpen() {
        try {
            VassalMapOverlay.deactivate();
        } catch (Throwable ignored) {
        }
        try {
            if (CFG.menus != null && CFG.menus.getKeyboard() != null) {
                CFG.menus.getKeyboard().setVisibleM(false);
            }
        } catch (Throwable ignored) {
        }
        if (instance != null) {
            instance.selectedAbsorbedVassalIDs.clear();
            instance.createSearchQuery = "";
            instance.lastActionMessage = "";
            instance.overlayPlayerCivID = -1;
            instance.setVisibleM(false);
        }
    }

    public static boolean isOpen() {
        return instance != null && instance.getVisibleM();
    }

    public static int getMenuID() {
        return menuID;
    }

    // Accessors useful for testing and state inspection
    public int getActiveTab() {
        return this.activeTab;
    }

    public void setActiveTab(int tab) {
        if (tab >= TAB_TERRITORIES && tab <= TAB_ACTIONS) {
            this.activeTab = tab;
            this.rebuild();
        }
    }

    public int getTerritorySubMode() {
        return this.territorySubMode;
    }

    public void setTerritorySubMode(int subMode) {
        if (subMode >= SUB_TAKE && subMode <= SUB_GIVE) {
            this.territorySubMode = subMode;
            this.rebuild();
        }
    }

    public int getPanelX() {
        return this.panelX;
    }

    public int getPanelY() {
        return this.panelY;
    }

    public int getPanelW() {
        return this.panelW;
    }

    public int getPanelH() {
        return this.panelH;
    }

    public void rebuild() {
        resetElementTrackers();
        List<MenuElemUI> menuElements = new ArrayList<MenuElemUI>();

        boolean isUkr = isUkrainian();
        int playerCivID = resolvePlayerCivID();
        List<Integer> vassals = (playerCivID > 0)
                ? VassalReorgManager.getPlayerVassals(playerCivID)
                : new ArrayList<Integer>();

        reconcileSelections(vassals);
        syncMapOverlayState(playerCivID);

        int gw = Math.max(640, CFG.GAMEWIDTH);
        int gh = Math.max(480, CFG.GAMEHEIGHT);
        float scale = (CFG.GUI_SCALE > 0) ? Math.max(1.0f, CFG.GUI_SCALE / 2.0f) : 1.0f;
        int pad = Math.max(3, CFG.PADD > 0 ? CFG.PADD : 5);

        int topBarH = getTopBarHeightSafe();
        int panelStartY = topBarH + pad * 2;
        int bottomMargin = Math.max((CFG.BUTTON_H > 0 ? CFG.BUTTON_H : 40) + pad * 3, 76);
        int maxPanelH = Math.max(380, gh - panelStartY - bottomMargin);

        // Keep >= 60% of viewport width unobstructed
        int maxSideW = (int) (gw * 0.38f);
        int desiredW = Math.round(420.0f * scale);
        int pW = Math.max(300, Math.min(desiredW, maxSideW));
        pW = Math.min(pW, gw - pad * 4);
        int pX = gw - pW - pad * 2;

        boolean compact = (maxPanelH < 615 || pW < 370);
        int gap = compact ? 4 : 5;
        int titleH = compact ? 26 : 32;
        int rowH = compact ? 22 : 26;
        int btnH = compact ? 25 : 30;
        int innerW = pW - pad * 2;
        int fontID = resolveSafeFontID();
        int textPad = pad * 2;

        int curY = pad;

        // 1. Header: Title + Close [X]
        int closeW = Math.max(34, titleH + 8);
        int titleW = innerW - closeW - gap;
        String titleRaw = (isUkr ? "ВАСАЛИ (" : "VASSALS (") + vassals.size() + ")";
        if (pW >= 390) {
            titleRaw = (isUkr ? "УПРАВЛІННЯ ВАСАЛАМИ (" : "VASSAL MANAGEMENT (") + vassals.size() + ")";
        }
        menuElements.add(new TitleCell(fitText(titleRaw, titleW - textPad, fontID), fontID, pad, curY, titleW, titleH));

        PanelButton closeBtn = new PanelButton("X", fontID, pad + titleW + gap, curY, closeW, titleH, true, false,
                new Color(0.78f, 0.22f, 0.22f, 1.0f));
        menuElements.add(closeBtn);
        this.idCloseBtn = menuElements.size() - 1;
        curY += titleH + gap;

        // 2. Live Hover Province Readout
        String hoverStr = buildInitialHoverText(isUkr);
        InfoCell hoverCell = new InfoCell(fitText(hoverStr, innerW - textPad, fontID), fontID, pad, curY, innerW, rowH);
        hoverCell.setTextColor(CFG.COLOR_TEXT_NUM_OF_PROVINCES != null ? CFG.COLOR_TEXT_NUM_OF_PROVINCES : Color.CYAN);
        menuElements.add(hoverCell);
        this.idHoverInfoBtn = menuElements.size() - 1;
        curY += rowH + gap;

        // 3. Mode Tabs (Territories | Merge | Actions / New)
        int tabW1 = (innerW - gap * 2) / 3;
        int tabW2 = tabW1;
        int tabW3 = innerW - tabW1 - tabW2 - gap * 2;

        PanelButton tab0Btn = new PanelButton(
                fitText(isUkr ? "Території" : "Territories", tabW1 - textPad, fontID),
                fontID, pad, curY, tabW1, btnH, true, this.activeTab == TAB_TERRITORIES, CFG.COLOR_GOLD);
        menuElements.add(tab0Btn);
        this.idTabTerritories = menuElements.size() - 1;

        PanelButton tab1Btn = new PanelButton(
                fitText(isUkr ? "Об'єднати" : "Merge", tabW2 - textPad, fontID),
                fontID, pad + tabW1 + gap, curY, tabW2, btnH, true, this.activeTab == TAB_MERGE, CFG.COLOR_GOLD);
        menuElements.add(tab1Btn);
        this.idTabMerge = menuElements.size() - 1;

        PanelButton tab2Btn = new PanelButton(
                fitText(isUkr ? "Дії / Новий" : "Actions / New", tabW3 - textPad, fontID),
                fontID, pad + tabW1 + tabW2 + gap * 2, curY, tabW3, btnH, true, this.activeTab == TAB_ACTIONS, CFG.COLOR_GOLD);
        menuElements.add(tab2Btn);
        this.idTabActions = menuElements.size() - 1;
        curY += btnH + gap * 2;

        // 4. Compute adaptive page sizes so total panel height strictly <= maxPanelH
        int rosterPageSize;
        int candidatePageSize;
        if (this.activeTab == TAB_ACTIONS) {
            // Reserve height for actions (3 rows) + create section + footer status
            int fixedBodyH = (btnH + gap) * 3 + gap + rowH + gap + (btnH + gap) * 2 + rowH + gap + btnH + gap + rowH + pad;
            int availForLists = Math.max(120, maxPanelH - curY - fixedBodyH);
            int rowsCap = Math.max(3, availForLists / (rowH + gap));
            rosterPageSize = Math.min(4, Math.max(2, (rowsCap + 1) / 2));
            candidatePageSize = Math.min(4, Math.max(1, rowsCap - rosterPageSize));
        } else if (this.activeTab == TAB_TERRITORIES) {
            int fixedBodyH = (rowH + gap) + (btnH + gap) + (rowH + gap) + (btnH + gap) + (btnH + gap) + rowH + pad;
            int availForRoster = Math.max(60, maxPanelH - curY - fixedBodyH - rowH - gap);
            rosterPageSize = Math.max(2, Math.min(7, availForRoster / (btnH + gap)));
            candidatePageSize = 0;
        } else {
            int fixedBodyH = (rowH + gap) + (rowH + gap) + (btnH + gap) + rowH + pad;
            int availForRoster = Math.max(60, maxPanelH - curY - fixedBodyH - rowH - gap);
            rosterPageSize = Math.max(2, Math.min(8, availForRoster / (btnH + gap)));
            candidatePageSize = 0;
        }

        // 5. Vassal Roster (Paginated bounded list)
        curY = buildRosterSection(menuElements, vassals, playerCivID, pad, curY, innerW, rowH, btnH, gap, fontID, textPad, rosterPageSize, isUkr);
        curY += gap;

        // 6. Active Tab Body
        if (this.activeTab == TAB_TERRITORIES) {
            curY = buildTerritoriesTab(menuElements, vassals, playerCivID, pad, curY, innerW, rowH, btnH, gap, fontID, textPad, isUkr);
        } else if (this.activeTab == TAB_MERGE) {
            curY = buildMergeTab(menuElements, vassals, playerCivID, pad, curY, innerW, rowH, btnH, gap, fontID, textPad, isUkr);
        } else {
            curY = buildActionsAndCreateTab(menuElements, vassals, playerCivID, pad, curY, innerW, rowH, btnH, gap, fontID, textPad, candidatePageSize, isUkr);
        }

        // 7. Footer Status Message
        String footerText = (this.lastActionMessage != null && !this.lastActionMessage.isEmpty())
                ? this.lastActionMessage
                : getDefaultTabHint(vassals.size(), isUkr);
        InfoCell statusCell = new InfoCell(fitText(footerText, innerW - textPad, fontID), fontID, pad, curY, innerW, rowH);
        Color statusCol = (this.lastActionMessage != null && !this.lastActionMessage.isEmpty())
                ? (this.lastActionSuccess ? safeColor(CFG.COLOR_POSITIVE, Color.GREEN) : safeColor(CFG.COLOR_NEGATIVE_2, Color.SALMON))
                : Color.LIGHT_GRAY;
        statusCell.setTextColor(statusCol);
        menuElements.add(statusCell);
        curY += rowH + pad;

        this.panelX = pX;
        this.panelY = panelStartY;
        this.panelW = pW;
        this.panelH = curY;

        this.initMenu(null, pX, panelStartY, pW, curY, menuElements, this.getVisibleM(), false, false);
    }

    private int buildRosterSection(List<MenuElemUI> menuElements, List<Integer> vassals, int playerCivID,
                                   int pad, int curY, int innerW, int rowH, int btnH, int gap,
                                   int fontID, int textPad, int pageSize, boolean isUkr) {
        int totalPages = Math.max(1, (vassals.size() + pageSize - 1) / pageSize);
        if (this.rosterPage >= totalPages) {
            this.rosterPage = totalPages - 1;
        }
        if (this.rosterPage < 0) {
            this.rosterPage = 0;
        }

        int navBtnW = 30;
        int pageIndW = 54;
        int headerW = innerW - navBtnW * 2 - pageIndW - gap * 3;
        String rosterTitle = (isUkr ? "Васали: " : "Vassals: ") + vassals.size();
        menuElements.add(new TitleCell(fitText(rosterTitle, headerW - textPad, fontID), fontID, pad, curY, headerW, rowH));

        PanelButton prevBtn = new PanelButton("<", fontID, pad + headerW + gap, curY, navBtnW, rowH,
                this.rosterPage > 0, false, CFG.COLOR_GOLD);
        menuElements.add(prevBtn);
        this.idRosterPrev = menuElements.size() - 1;

        InfoCell pageCell = new InfoCell((this.rosterPage + 1) + "/" + totalPages, fontID,
                pad + headerW + gap * 2 + navBtnW, curY, pageIndW, rowH);
        menuElements.add(pageCell);

        PanelButton nextBtn = new PanelButton(">", fontID, pad + headerW + gap * 3 + navBtnW + pageIndW, curY, navBtnW, rowH,
                this.rosterPage + 1 < totalPages, false, CFG.COLOR_GOLD);
        menuElements.add(nextBtn);
        this.idRosterNext = menuElements.size() - 1;
        curY += rowH + gap;

        if (vassals.isEmpty()) {
            InfoCell emptyNotice = new InfoCell(
                    fitText(isUkr ? "У вас ще немає васалів" : "No vassals yet", innerW - textPad, fontID),
                    fontID, pad, curY, innerW, btnH);
            emptyNotice.setTextColor(safeColor(CFG.COLOR_GOLD, Color.YELLOW));
            menuElements.add(emptyNotice);
            curY += btnH + gap;
            return curY;
        }

        int startIdx = this.rosterPage * pageSize;
        int endIdx = Math.min(vassals.size(), startIdx + pageSize);

        for (int idx = startIdx; idx < endIdx; idx++) {
            int vID = vassals.get(idx).intValue();
            String vName = safeCivName(vID);
            int vProvs = getCivProvsSafe(vID);

            if (this.activeTab == TAB_MERGE) {
                int tgtBtnW = Math.max(66, Math.round(innerW * 0.25f));
                int absBtnW = innerW - tgtBtnW - gap;
                boolean isTarget = (vID == this.selectedTargetVassalID);
                boolean isAbsorbed = this.selectedAbsorbedVassalIDs.contains(vID);

                String tgtLabel = isTarget ? (isUkr ? "[Ціль]" : "[Tgt]") : (isUkr ? "Ціль" : "Target");
                PanelButton tgtBtn = new PanelButton(fitText(tgtLabel, tgtBtnW - pad, fontID), fontID,
                        pad, curY, tgtBtnW, btnH, !isTarget, isTarget,
                        isTarget ? safeColor(CFG.COLOR_POSITIVE, Color.GREEN) : CFG.COLOR_GOLD);
                menuElements.add(tgtBtn);
                this.rosterTargetBtnIDs.add(menuElements.size() - 1);
                this.rosterTargetCivIDs.add(vID);

                String absLabel = isTarget
                        ? ((isUkr ? "Ціль: " : "Target: ") + vName + " (" + vProvs + ")")
                        : ((isAbsorbed ? "[+] " : "[ ] ") + vName + " (" + vProvs + ")");
                PanelButton absBtn = new PanelButton(fitText(absLabel, absBtnW - textPad, fontID), fontID,
                        pad + tgtBtnW + gap, curY, absBtnW, btnH, !isTarget, isAbsorbed,
                        isTarget ? safeColor(CFG.COLOR_POSITIVE, Color.GREEN) : Color.ORANGE);
                menuElements.add(absBtn);
                this.rosterRowBtnIDs.add(menuElements.size() - 1);
                this.rosterRowCivIDs.add(vID);
            } else {
                int focusW = Math.max(38, btnH + 14);
                int rowW = innerW - focusW - gap;
                boolean isSelected = (vID == this.selectedTargetVassalID);
                String prefix = isSelected ? "[*] " : "    ";
                String rowLabel = prefix + vName + " (" + vProvs + ")";

                PanelButton rowBtn = new PanelButton(fitText(rowLabel, rowW - textPad, fontID), fontID,
                        pad, curY, rowW, btnH, true, isSelected,
                        isSelected ? safeColor(CFG.COLOR_POSITIVE, Color.GREEN) : CFG.COLOR_GOLD);
                menuElements.add(rowBtn);
                this.rosterRowBtnIDs.add(menuElements.size() - 1);
                this.rosterRowCivIDs.add(vID);

                PanelButton focusBtn = new PanelButton(fitText(isUkr ? "Мап" : "Map", focusW - textPad, fontID), fontID,
                        pad + rowW + gap, curY, focusW, btnH, true, false, CFG.COLOR_GOLD);
                menuElements.add(focusBtn);
                this.rosterFocusBtnIDs.add(menuElements.size() - 1);
                this.rosterFocusCivIDs.add(vID);
            }
            curY += btnH + gap;
        }
        return curY;
    }

    private int buildTerritoriesTab(List<MenuElemUI> menuElements, List<Integer> vassals, int playerCivID,
                                    int pad, int curY, int innerW, int rowH, int btnH, int gap,
                                    int fontID, int textPad, boolean isUkr) {
        menuElements.add(new TitleCell(
                fitText(isUkr ? "РЕОРГАНІЗАЦІЯ ТЕРИТОРІЙ" : "TERRITORY REORGANIZATION", innerW - textPad, fontID),
                fontID, pad, curY, innerW, rowH));
        curY += rowH + gap;

        int sw1 = (innerW - gap * 2) / 3;
        int sw2 = sw1;
        int sw3 = innerW - sw1 - sw2 - gap * 2;

        menuElements.add(new PanelButton(
                fitText(isUkr ? "Забрати собі" : "Take Provinces", sw1 - textPad, fontID),
                fontID, pad, curY, sw1, btnH, true, this.territorySubMode == SUB_TAKE, CFG.COLOR_GOLD));
        this.idSubTake = menuElements.size() - 1;

        menuElements.add(new PanelButton(
                fitText(isUkr ? "Між васалами" : "Transfer Vassal", sw2 - textPad, fontID),
                fontID, pad + sw1 + gap, curY, sw2, btnH, true, this.territorySubMode == SUB_TRANSFER, CFG.COLOR_GOLD));
        this.idSubTransfer = menuElements.size() - 1;

        menuElements.add(new PanelButton(
                fitText(isUkr ? "Віддати свої" : "Give Own", sw3 - textPad, fontID),
                fontID, pad + sw1 + sw2 + gap * 2, curY, sw3, btnH, true, this.territorySubMode == SUB_GIVE, CFG.COLOR_GOLD));
        this.idSubGive = menuElements.size() - 1;
        curY += btnH + gap;

        // Recipient summary
        String recipientLine;
        if (this.territorySubMode == SUB_TAKE) {
            recipientLine = (isUkr ? "Отримувач: " : "Recipient: ") + safeCivName(playerCivID);
        } else if (this.selectedTargetVassalID > 0) {
            recipientLine = (isUkr ? "Отримувач: " : "Recipient: ") + safeCivName(this.selectedTargetVassalID);
        } else {
            recipientLine = isUkr ? "Отримувач: (оберіть васала вище)" : "Recipient: (select a vassal above)";
        }
        menuElements.add(new InfoCell(fitText(recipientLine, innerW - textPad, fontID), fontID, pad, curY, innerW, rowH));
        curY += rowH + gap;

        // Selected count + Instant Click toggle
        int selCount = VassalMapOverlay.getSelectedProvinces().size();
        int cntW = (innerW - gap) / 2;
        int instW = innerW - cntW - gap;

        InfoCell cntCell = new InfoCell(
                fitText((isUkr ? "Обрано: " : "Selected: ") + selCount, cntW - textPad, fontID),
                fontID, pad, curY, cntW, btnH);
        cntCell.setTextColor(selCount > 0 ? safeColor(CFG.COLOR_POSITIVE, Color.GREEN) : Color.WHITE);
        menuElements.add(cntCell);
        this.idSelectedCountBtn = menuElements.size() - 1;

        String instText = (this.instantClickMode ? "[+] " : "[ ] ") + (isUkr ? "Миттєво" : "Instant");
        PanelButton instBtn = new PanelButton(fitText(instText, instW - textPad, fontID), fontID,
                pad + cntW + gap, curY, instW, btnH, true, this.instantClickMode,
                this.instantClickMode ? safeColor(CFG.COLOR_POSITIVE, Color.GREEN) : CFG.COLOR_GOLD);
        menuElements.add(instBtn);
        this.idInstantToggleBtn = menuElements.size() - 1;
        curY += btnH + gap;

        // Apply + Clear buttons
        boolean canApply = canApplyTerritoryMode(vassals, selCount);
        int applyW = Math.round(innerW * 0.62f);
        int clearW = innerW - applyW - gap;

        PanelButton applyBtn = new PanelButton(
                fitText(isUkr ? "Застосувати" : "Apply", applyW - textPad, fontID),
                fontID, pad, curY, applyW, btnH, canApply, false, safeColor(CFG.COLOR_POSITIVE, Color.GREEN));
        menuElements.add(applyBtn);
        this.idApplyTransferBtn = menuElements.size() - 1;

        PanelButton clearBtn = new PanelButton(
                fitText(isUkr ? "Скинути" : "Clear", clearW - textPad, fontID),
                fontID, pad + applyW + gap, curY, clearW, btnH, selCount > 0, false, CFG.COLOR_GOLD);
        menuElements.add(clearBtn);
        this.idClearSelectionBtn = menuElements.size() - 1;
        curY += btnH + gap;

        return curY;
    }

    private int buildMergeTab(List<MenuElemUI> menuElements, List<Integer> vassals, int playerCivID,
                              int pad, int curY, int innerW, int rowH, int btnH, int gap,
                              int fontID, int textPad, boolean isUkr) {
        menuElements.add(new TitleCell(
                fitText(isUkr ? "ОБ'ЄДНАННЯ ВАСАЛІВ" : "MERGE VASSALS", innerW - textPad, fontID),
                fontID, pad, curY, innerW, rowH));
        curY += rowH + gap;

        int totalAbsProvs = 0;
        for (Integer aID : this.selectedAbsorbedVassalIDs) {
            totalAbsProvs += getCivProvsSafe(aID);
        }
        String targetLabel = (this.selectedTargetVassalID > 0) ? safeCivName(this.selectedTargetVassalID) : "-";
        String summary = isUkr
                ? ("Ціль: " + targetLabel + " | Поглинути: " + this.selectedAbsorbedVassalIDs.size() + " (" + totalAbsProvs + " пр.)")
                : ("Target: " + targetLabel + " | Absorb: " + this.selectedAbsorbedVassalIDs.size() + " (" + totalAbsProvs + " pr.)");
        menuElements.add(new InfoCell(fitText(summary, innerW - textPad, fontID), fontID, pad, curY, innerW, rowH));
        curY += rowH + gap;

        boolean canMerge = vassals.size() >= 2 && this.selectedTargetVassalID > 0 && !this.selectedAbsorbedVassalIDs.isEmpty();
        int mergeW = Math.round(innerW * 0.65f);
        int clearW = innerW - mergeW - gap;

        menuElements.add(new PanelButton(
                fitText(isUkr ? "Об'єднати" : "Merge", mergeW - textPad, fontID),
                fontID, pad, curY, mergeW, btnH, canMerge, false, safeColor(CFG.COLOR_POSITIVE, Color.GREEN)));
        this.idExecuteMergeBtn = menuElements.size() - 1;

        menuElements.add(new PanelButton(
                fitText(isUkr ? "Очистити" : "Clear", clearW - textPad, fontID),
                fontID, pad + mergeW + gap, curY, clearW, btnH, !this.selectedAbsorbedVassalIDs.isEmpty(), false, CFG.COLOR_GOLD));
        this.idClearMergeBtn = menuElements.size() - 1;
        curY += btnH + gap;

        return curY;
    }

    private int buildActionsAndCreateTab(List<MenuElemUI> menuElements, List<Integer> vassals, int playerCivID,
                                         int pad, int curY, int innerW, int rowH, int btnH, int gap,
                                         int fontID, int textPad, int candidatePageSize, boolean isUkr) {
        boolean hasTarget = this.selectedTargetVassalID > 0 && VassalReorgManager.isPlayerVassal(playerCivID, this.selectedTargetVassalID);

        // Row 1: Annex | Liberate
        int halfW = (innerW - gap) / 2;
        int halfW2 = innerW - halfW - gap;

        menuElements.add(new PanelButton(
                fitText(isUkr ? "Анексувати" : "Annex", halfW - textPad, fontID),
                fontID, pad, curY, halfW, btnH, hasTarget, false, new Color(0.85f, 0.30f, 0.30f, 1.0f)));
        this.idAnnexBtn = menuElements.size() - 1;

        menuElements.add(new PanelButton(
                fitText(isUkr ? "Звільнити" : "Liberate", halfW2 - textPad, fontID),
                fontID, pad + halfW + gap, curY, halfW2, btnH, hasTarget, false, CFG.COLOR_GOLD));
        this.idLiberateBtn = menuElements.size() - 1;
        curY += btnH + gap;

        // Row 2: Sync toggles (Religion | Ideology | Color)
        int tw1 = (innerW - gap * 2) / 3;
        int tw2 = tw1;
        int tw3 = innerW - tw1 - tw2 - gap * 2;

        menuElements.add(new PanelButton(
                fitText((this.syncReligion ? "[+] " : "[ ] ") + (isUkr ? "Релігія" : "Religion"), tw1 - textPad, fontID),
                fontID, pad, curY, tw1, rowH, true, this.syncReligion, safeColor(CFG.COLOR_POSITIVE, Color.GREEN)));
        this.idToggleSyncRelBtn = menuElements.size() - 1;

        menuElements.add(new PanelButton(
                fitText((this.syncIdeology ? "[+] " : "[ ] ") + (isUkr ? "Ідеологія" : "Ideology"), tw2 - textPad, fontID),
                fontID, pad + tw1 + gap, curY, tw2, rowH, true, this.syncIdeology, safeColor(CFG.COLOR_POSITIVE, Color.GREEN)));
        this.idToggleSyncIdeoBtn = menuElements.size() - 1;

        menuElements.add(new PanelButton(
                fitText((this.syncColor ? "[+] " : "[ ] ") + (isUkr ? "Колір" : "Color"), tw3 - textPad, fontID),
                fontID, pad + tw1 + tw2 + gap * 2, curY, tw3, rowH, true, this.syncColor, safeColor(CFG.COLOR_POSITIVE, Color.GREEN)));
        this.idToggleSyncColBtn = menuElements.size() - 1;
        curY += rowH + gap;

        // Row 3: Sync Vassal | Sync All
        boolean anySyncOpt = this.syncReligion || this.syncIdeology || this.syncColor;
        menuElements.add(new PanelButton(
                fitText(isUkr ? "Синхр. васала" : "Sync Vassal", halfW - textPad, fontID),
                fontID, pad, curY, halfW, btnH, hasTarget && anySyncOpt, false, CFG.COLOR_GOLD));
        this.idSyncOneBtn = menuElements.size() - 1;

        menuElements.add(new PanelButton(
                fitText(isUkr ? "Синхр. всіх" : "Sync All", halfW2 - textPad, fontID),
                fontID, pad + halfW + gap, curY, halfW2, btnH, !vassals.isEmpty() && anySyncOpt, false, CFG.COLOR_GOLD));
        this.idSyncAllBtn = menuElements.size() - 1;
        curY += btnH + gap * 2;

        // Create New Vassal Section
        List<Integer> selProvs = VassalMapOverlay.getSelectedProvinces();
        String createHdr = (isUkr ? "СТВОРИТИ ВАСАЛА (пров.: " : "CREATE VASSAL (provs: ") + selProvs.size() + ")";
        InfoCell createHdrCell = new InfoCell(fitText(createHdr, innerW - textPad, fontID), fontID, pad, curY, innerW, rowH);
        createHdrCell.setTextColor(safeColor(CFG.COLOR_GOLD, Color.YELLOW));
        menuElements.add(createHdrCell);
        this.idCreateHeaderBtn = menuElements.size() - 1;
        curY += rowH + gap;

        // Search + Clear Search + Clear Provs row
        boolean hasQuery = this.createSearchQuery != null && !this.createSearchQuery.trim().isEmpty();
        int clearProvsW = Math.max(76, Math.round(innerW * 0.30f));
        int clearSearchW = hasQuery ? 30 : 0;
        int searchW = innerW - clearProvsW - gap - (hasQuery ? (clearSearchW + gap) : 0);

        String searchText = hasQuery
                ? ((isUkr ? "Пошук: " : "Find: ") + this.createSearchQuery)
                : (isUkr ? "Пошук держави..." : "Search civ...");
        menuElements.add(new PanelButton(fitText(searchText, searchW - textPad, fontID), fontID,
                pad, curY, searchW, btnH, true, hasQuery, CFG.COLOR_GOLD));
        this.idCreateSearchBtn = menuElements.size() - 1;

        int nextX = pad + searchW + gap;
        if (hasQuery) {
            menuElements.add(new PanelButton("X", fontID, nextX, curY, clearSearchW, btnH, true, false,
                    new Color(0.75f, 0.25f, 0.25f, 1.0f)));
            this.idCreateClearSearchBtn = menuElements.size() - 1;
            nextX += clearSearchW + gap;
        }

        menuElements.add(new PanelButton(
                fitText(isUkr ? "Скинути" : "Clear", clearProvsW - textPad, fontID),
                fontID, nextX, curY, clearProvsW, btnH, !selProvs.isEmpty(), false, CFG.COLOR_GOLD));
        this.idCreateClearProvsBtn = menuElements.size() - 1;
        curY += btnH + gap;

        // Candidate Pagination Header + Random Civ option
        List<VassalReorgManager.CivCandidate> candidates = VassalReorgManager.getAvailableVassalCandidates(
                selProvs, this.createSearchQuery, 200);
        int effPageSize = Math.max(1, candidatePageSize);
        int totalCandPages = Math.max(1, (candidates.size() + effPageSize - 1) / effPageSize);
        if (this.candidatePage >= totalCandPages) {
            this.candidatePage = totalCandPages - 1;
        }
        if (this.candidatePage < 0) {
            this.candidatePage = 0;
        }

        if ((this.selectedCreateTag == null || this.selectedCreateTag.isEmpty()) && !candidates.isEmpty()) {
            this.selectedCreateTag = candidates.get(0).tag;
        }

        int navW = 28;
        int pageW = 48;
        int randW = Math.max(82, Math.round(innerW * 0.34f));
        int candHdrW = innerW - randW - navW * 2 - pageW - gap * 4;

        boolean isRandSel = "ran".equalsIgnoreCase(this.selectedCreateTag);
        menuElements.add(new PanelButton(
                fitText((isRandSel ? "[*] " : "") + (isUkr ? "Випадкова" : "Random"), randW - textPad, fontID),
                fontID, pad, curY, randW, rowH, true, isRandSel, CFG.COLOR_GOLD));
        this.idCandRandom = menuElements.size() - 1;

        menuElements.add(new InfoCell(
                fitText((isUkr ? "Канд: " : "Cand: ") + candidates.size(), candHdrW - textPad, fontID),
                fontID, pad + randW + gap, curY, candHdrW, rowH));

        menuElements.add(new PanelButton("<", fontID, pad + randW + candHdrW + gap * 2, curY, navW, rowH,
                this.candidatePage > 0, false, CFG.COLOR_GOLD));
        this.idCandPrev = menuElements.size() - 1;

        menuElements.add(new InfoCell((this.candidatePage + 1) + "/" + totalCandPages, fontID,
                pad + randW + candHdrW + navW + gap * 3, curY, pageW, rowH));

        menuElements.add(new PanelButton(">", fontID, pad + randW + candHdrW + navW + pageW + gap * 4, curY, navW, rowH,
                this.candidatePage + 1 < totalCandPages, false, CFG.COLOR_GOLD));
        this.idCandNext = menuElements.size() - 1;
        curY += rowH + gap;

        int cStart = this.candidatePage * effPageSize;
        int cEnd = Math.min(candidates.size(), cStart + effPageSize);
        if (candidates.isEmpty()) {
            menuElements.add(new InfoCell(
                    fitText(isUkr ? "Немає збігів (оберіть Випадкова)" : "No matches (use Random)", innerW - textPad, fontID),
                    fontID, pad, curY, innerW, rowH));
            curY += rowH + gap;
        } else {
            for (int i = cStart; i < cEnd; i++) {
                VassalReorgManager.CivCandidate cand = candidates.get(i);
                boolean isSel = cand.tag.equals(this.selectedCreateTag);
                String prefix = (isSel ? "[*] " : "    ") + (cand.hasCoreInSelection ? (isUkr ? "[Ядро] " : "[Core] ") : "");
                menuElements.add(new PanelButton(
                        fitText(prefix + cand.displayName, innerW - textPad, fontID),
                        fontID, pad, curY, innerW, rowH, true, isSel,
                        cand.hasCoreInSelection ? safeColor(CFG.COLOR_POSITIVE, Color.GREEN) : CFG.COLOR_GOLD));
                this.candBtnIDs.add(menuElements.size() - 1);
                this.candTags.add(cand.tag);
                curY += rowH + gap;
            }
        }

        // Create Vassal Execute Button
        boolean canCreate = !selProvs.isEmpty() && canReleaseSelectionForNewVassal(playerCivID, selProvs);
        String createLabel = (isUkr ? "Створити: " : "Create: ") + resolveCreateTagDisplayName(candidates, isUkr);
        menuElements.add(new PanelButton(
                fitText(createLabel, innerW - textPad, fontID),
                fontID, pad, curY, innerW, btnH, canCreate, false, safeColor(CFG.COLOR_POSITIVE, Color.GREEN)));
        this.idExecuteCreateBtn = menuElements.size() - 1;
        curY += btnH + gap;

        return curY;
    }

    private void resetElementTrackers() {
        this.idCloseBtn = -1;
        this.idHoverInfoBtn = -1;
        this.idTabTerritories = -1;
        this.idTabMerge = -1;
        this.idTabActions = -1;
        this.idRosterPrev = -1;
        this.idRosterNext = -1;
        this.rosterRowBtnIDs.clear();
        this.rosterRowCivIDs.clear();
        this.rosterFocusBtnIDs.clear();
        this.rosterFocusCivIDs.clear();
        this.rosterTargetBtnIDs.clear();
        this.rosterTargetCivIDs.clear();

        this.idSubTake = -1;
        this.idSubTransfer = -1;
        this.idSubGive = -1;
        this.idSelectedCountBtn = -1;
        this.idInstantToggleBtn = -1;
        this.idApplyTransferBtn = -1;
        this.idClearSelectionBtn = -1;

        this.idExecuteMergeBtn = -1;
        this.idClearMergeBtn = -1;

        this.idAnnexBtn = -1;
        this.idLiberateBtn = -1;
        this.idToggleSyncRelBtn = -1;
        this.idToggleSyncIdeoBtn = -1;
        this.idToggleSyncColBtn = -1;
        this.idSyncOneBtn = -1;
        this.idSyncAllBtn = -1;
        this.idCreateHeaderBtn = -1;
        this.idCreateClearProvsBtn = -1;
        this.idCreateSearchBtn = -1;
        this.idCreateClearSearchBtn = -1;
        this.idCandPrev = -1;
        this.idCandNext = -1;
        this.idCandRandom = -1;
        this.candBtnIDs.clear();
        this.candTags.clear();
        this.idExecuteCreateBtn = -1;
    }

    private void reconcileSelections(List<Integer> vassals) {
        Set<Integer> validSet = new LinkedHashSet<Integer>(vassals);
        this.selectedAbsorbedVassalIDs.retainAll(validSet);
        if (!validSet.contains(this.selectedTargetVassalID)) {
            this.selectedTargetVassalID = vassals.isEmpty() ? -1 : vassals.get(0).intValue();
        }
        if (this.selectedTargetVassalID > 0) {
            this.selectedAbsorbedVassalIDs.remove(this.selectedTargetVassalID);
        }
    }

    private void ensureTargetVisibleInRoster(int playerCivID) {
        if (this.selectedTargetVassalID <= 0) {
            return;
        }
        List<Integer> vassals = VassalReorgManager.getPlayerVassals(playerCivID);
        int idx = vassals.indexOf(this.selectedTargetVassalID);
        if (idx >= 0) {
            this.rosterPage = idx / 4;
        }
    }

    private void syncMapOverlayState(int playerCivID) {
        VassalMapOverlay.SelectionMode desiredMode = VassalMapOverlay.SelectionMode.NONE;
        int desiredTarget = -1;

        if (playerCivID > 0) {
            if (this.activeTab == TAB_TERRITORIES) {
                if (this.territorySubMode == SUB_TAKE) {
                    desiredMode = VassalMapOverlay.SelectionMode.TAKE_PROVINCES;
                    desiredTarget = this.selectedTargetVassalID;
                } else if (this.territorySubMode == SUB_TRANSFER) {
                    desiredMode = VassalMapOverlay.SelectionMode.TRANSFER_TO_VASSAL;
                    desiredTarget = this.selectedTargetVassalID;
                } else {
                    desiredMode = VassalMapOverlay.SelectionMode.GIVE_TO_VASSAL;
                    desiredTarget = this.selectedTargetVassalID;
                }
            } else if (this.activeTab == TAB_ACTIONS) {
                desiredMode = VassalMapOverlay.SelectionMode.CREATE_VASSAL;
                desiredTarget = -1;
            }
        }

        if (desiredMode == VassalMapOverlay.SelectionMode.NONE) {
            if (VassalMapOverlay.isMapSelectionActive()) {
                VassalMapOverlay.deactivate();
            }
            this.overlayPlayerCivID = -1;
            return;
        }

        boolean changed = (VassalMapOverlay.getMode() != desiredMode
                || VassalMapOverlay.getTargetVassalID() != desiredTarget
                || this.overlayPlayerCivID != playerCivID);

        if (changed) {
            VassalMapOverlay.setMode(desiredMode, playerCivID, desiredTarget);
            this.overlayPlayerCivID = playerCivID;
        }
        VassalMapOverlay.setListener(new VassalMapOverlay.SelectionListener() {
            @Override
            public void onSelectionChanged(int selectedCount, int lastProvID, String statusMessage) {
                handleOverlaySelectionChanged(selectedCount, lastProvID, statusMessage);
            }
        });
        VassalMapOverlay.installOverlay();
    }

    private void handleOverlaySelectionChanged(int selectedCount, int lastProvID, String statusMessage) {
        if (this.executingInstant) {
            return;
        }
        if (this.activeTab == TAB_TERRITORIES && this.instantClickMode && selectedCount > 0 && lastProvID >= 0) {
            this.executingInstant = true;
            try {
                int pCiv = resolvePlayerCivID();
                VassalReorgManager.ActionResult res = executeTerritoryTransfer(pCiv);
                VassalMapOverlay.clearSelection();
                if (res != null) {
                    this.lastActionSuccess = res.success;
                    this.lastActionMessage = res.getMessage();
                    showToastSafe(res.getMessage(), res.success ? safeColor(CFG.COLOR_POSITIVE, Color.GREEN) : safeColor(CFG.COLOR_NEGATIVE_2, Color.RED));
                }
                this.rebuild();
                return;
            } finally {
                this.executingInstant = false;
            }
        }

        boolean isUkr = isUkrainian();
        int fontID = resolveSafeFontID();
        int textPad = Math.max(3, CFG.PADD > 0 ? CFG.PADD : 5) * 2;
        if (this.idSelectedCountBtn >= 0 && this.idSelectedCountBtn < this.getMenuElemsSize()) {
            MenuElemUI cntElem = this.getMenuElem(this.idSelectedCountBtn);
            cntElem.setTextE(fitText((isUkr ? "Обрано: " : "Selected: ") + selectedCount, cntElem.getWidthE() - textPad, fontID));
        }
        if (this.idApplyTransferBtn >= 0 && this.idApplyTransferBtn < this.getMenuElemsSize()) {
            int pCiv = resolvePlayerCivID();
            List<Integer> vassals = (pCiv > 0) ? VassalReorgManager.getPlayerVassals(pCiv) : new ArrayList<Integer>();
            this.getMenuElem(this.idApplyTransferBtn).setClickable(canApplyTerritoryMode(vassals, selectedCount));
        }
        if (this.idClearSelectionBtn >= 0 && this.idClearSelectionBtn < this.getMenuElemsSize()) {
            this.getMenuElem(this.idClearSelectionBtn).setClickable(selectedCount > 0);
        }
        if (this.idCreateHeaderBtn >= 0 && this.idCreateHeaderBtn < this.getMenuElemsSize()) {
            MenuElemUI hdr = this.getMenuElem(this.idCreateHeaderBtn);
            hdr.setTextE(fitText((isUkr ? "СТВОРИТИ ВАСАЛА (пров.: " : "CREATE VASSAL (provs: ") + selectedCount + ")",
                    hdr.getWidthE() - textPad, fontID));
        }
        if (this.idCreateClearProvsBtn >= 0 && this.idCreateClearProvsBtn < this.getMenuElemsSize()) {
            this.getMenuElem(this.idCreateClearProvsBtn).setClickable(selectedCount > 0);
        }
        if (this.idExecuteCreateBtn >= 0 && this.idExecuteCreateBtn < this.getMenuElemsSize()) {
            int pCiv = resolvePlayerCivID();
            this.getMenuElem(this.idExecuteCreateBtn).setClickable(
                    selectedCount > 0 && canReleaseSelectionForNewVassal(pCiv, VassalMapOverlay.getSelectedProvinces()));
        }
        if (statusMessage != null && !statusMessage.isEmpty()) {
            this.lastActionSuccess = true;
            this.lastActionMessage = statusMessage;
        }
    }

    private VassalReorgManager.ActionResult executeTerritoryTransfer(int playerCivID) {
        List<Integer> provs = VassalMapOverlay.getSelectedProvinces();
        if (this.territorySubMode == SUB_TAKE) {
            return VassalReorgManager.takeProvincesFromVassal(playerCivID, provs);
        }
        if (this.territorySubMode == SUB_TRANSFER) {
            return VassalReorgManager.transferProvincesBetweenVassals(playerCivID, this.selectedTargetVassalID, provs);
        }
        return VassalReorgManager.giveProvincesToVassal(playerCivID, this.selectedTargetVassalID, provs);
    }

    private boolean canApplyTerritoryMode(List<Integer> vassals, int selCount) {
        if (selCount <= 0) {
            return false;
        }
        if (this.territorySubMode == SUB_TAKE) {
            return !vassals.isEmpty();
        }
        if (this.territorySubMode == SUB_TRANSFER) {
            return vassals.size() >= 2 && this.selectedTargetVassalID > 0;
        }
        return !vassals.isEmpty() && this.selectedTargetVassalID > 0;
    }

    private boolean canReleaseSelectionForNewVassal(int playerCivID, List<Integer> selProvs) {
        if (playerCivID <= 0 || selProvs == null || selProvs.isEmpty() || CFG.core == null) {
            return false;
        }
        Civilization pCiv = CFG.core.getCiv(playerCivID);
        if (pCiv == null || pCiv.getNumOfProvs() <= 0) {
            return false;
        }
        int ownSelected = 0;
        int provSize = CFG.core.getProvinSize();
        for (Integer pID : selProvs) {
            if (pID != null && pID >= 0 && pID < provSize) {
                Province p = CFG.core.getProv(pID);
                if (p != null && p.getCivId() == playerCivID) {
                    ownSelected++;
                }
            }
        }
        return ownSelected < pCiv.getNumOfProvs();
    }

    @Override
    public void actionEL(int iID) {
        if (CFG.SPECTATOR_MODE) {
            closeIfOpen();
            return;
        }
        if (iID == this.idCloseBtn) {
            closeIfOpen();
            return;
        }
        if (iID == this.idTabTerritories) {
            if (this.activeTab != TAB_TERRITORIES) {
                this.activeTab = TAB_TERRITORIES;
                this.lastActionMessage = "";
                this.rebuild();
            }
            return;
        }
        if (iID == this.idTabMerge) {
            if (this.activeTab != TAB_MERGE) {
                this.activeTab = TAB_MERGE;
                this.lastActionMessage = "";
                this.rebuild();
            }
            return;
        }
        if (iID == this.idTabActions) {
            if (this.activeTab != TAB_ACTIONS) {
                this.activeTab = TAB_ACTIONS;
                this.lastActionMessage = "";
                this.rebuild();
            }
            return;
        }

        if (iID == this.idRosterPrev && this.rosterPage > 0) {
            this.rosterPage--;
            this.rebuild();
            return;
        }
        if (iID == this.idRosterNext) {
            this.rosterPage++;
            this.rebuild();
            return;
        }

        // Roster Target buttons (Merge tab)
        int tIdx = this.rosterTargetBtnIDs.indexOf(iID);
        if (tIdx >= 0 && tIdx < this.rosterTargetCivIDs.size()) {
            int newTarget = this.rosterTargetCivIDs.get(tIdx);
            this.selectedTargetVassalID = newTarget;
            this.selectedAbsorbedVassalIDs.remove(newTarget);
            this.rebuild();
            return;
        }

        // Roster Focus buttons (center camera on capital)
        int fIdx = this.rosterFocusBtnIDs.indexOf(iID);
        if (fIdx >= 0 && fIdx < this.rosterFocusCivIDs.size()) {
            int focusCiv = this.rosterFocusCivIDs.get(fIdx);
            centerCameraOnCivCapital(focusCiv);
            return;
        }

        // Roster Row clicks
        int rIdx = this.rosterRowBtnIDs.indexOf(iID);
        if (rIdx >= 0 && rIdx < this.rosterRowCivIDs.size()) {
            int clickedCiv = this.rosterRowCivIDs.get(rIdx);
            if (this.activeTab == TAB_MERGE) {
                if (clickedCiv != this.selectedTargetVassalID) {
                    if (this.selectedAbsorbedVassalIDs.contains(clickedCiv)) {
                        this.selectedAbsorbedVassalIDs.remove(clickedCiv);
                    } else {
                        this.selectedAbsorbedVassalIDs.add(clickedCiv);
                    }
                    this.rebuild();
                }
            } else {
                this.selectedTargetVassalID = clickedCiv;
                this.rebuild();
            }
            return;
        }

        int playerCivID = resolvePlayerCivID();
        if (playerCivID <= 0) {
            return;
        }

        // Tab 0 actions
        if (iID == this.idSubTake) {
            this.territorySubMode = SUB_TAKE;
            this.rebuild();
            return;
        }
        if (iID == this.idSubTransfer) {
            this.territorySubMode = SUB_TRANSFER;
            this.rebuild();
            return;
        }
        if (iID == this.idSubGive) {
            this.territorySubMode = SUB_GIVE;
            this.rebuild();
            return;
        }
        if (iID == this.idInstantToggleBtn) {
            this.instantClickMode = !this.instantClickMode;
            this.rebuild();
            return;
        }
        if (iID == this.idClearSelectionBtn) {
            VassalMapOverlay.clearSelection();
            this.rebuild();
            return;
        }
        if (iID == this.idApplyTransferBtn) {
            VassalReorgManager.ActionResult res = executeTerritoryTransfer(playerCivID);
            if (res != null) {
                this.lastActionSuccess = res.success;
                this.lastActionMessage = res.getMessage();
                showToastSafe(res.getMessage(), res.success ? safeColor(CFG.COLOR_POSITIVE, Color.GREEN) : safeColor(CFG.COLOR_NEGATIVE_2, Color.RED));
                if (res.success) {
                    VassalMapOverlay.clearSelection();
                }
            }
            this.rebuild();
            return;
        }

        // Tab 1 (Merge) actions
        if (iID == this.idClearMergeBtn) {
            this.selectedAbsorbedVassalIDs.clear();
            this.rebuild();
            return;
        }
        if (iID == this.idExecuteMergeBtn) {
            VassalReorgManager.ActionResult res = VassalReorgManager.mergeVassals(
                    playerCivID, this.selectedTargetVassalID, this.selectedAbsorbedVassalIDs);
            if (res != null) {
                this.lastActionSuccess = res.success;
                this.lastActionMessage = res.getMessage();
                showToastSafe(res.getMessage(), res.success ? safeColor(CFG.COLOR_POSITIVE, Color.GREEN) : safeColor(CFG.COLOR_NEGATIVE_2, Color.RED));
                if (res.success) {
                    this.selectedAbsorbedVassalIDs.clear();
                }
            }
            this.rebuild();
            return;
        }

        // Tab 2 (Actions & Create)
        if (iID == this.idAnnexBtn) {
            VassalReorgManager.ActionResult res = VassalReorgManager.annexVassalDirect(playerCivID, this.selectedTargetVassalID);
            applyActionResult(res);
            this.rebuild();
            return;
        }
        if (iID == this.idLiberateBtn) {
            VassalReorgManager.ActionResult res = VassalReorgManager.liberateVassal(playerCivID, this.selectedTargetVassalID);
            applyActionResult(res);
            this.rebuild();
            return;
        }
        if (iID == this.idToggleSyncRelBtn) {
            this.syncReligion = !this.syncReligion;
            this.rebuild();
            return;
        }
        if (iID == this.idToggleSyncIdeoBtn) {
            this.syncIdeology = !this.syncIdeology;
            this.rebuild();
            return;
        }
        if (iID == this.idToggleSyncColBtn) {
            this.syncColor = !this.syncColor;
            this.rebuild();
            return;
        }
        if (iID == this.idSyncOneBtn) {
            VassalReorgManager.ActionResult res = VassalReorgManager.syncVassalWithLord(
                    playerCivID, this.selectedTargetVassalID, this.syncReligion, this.syncIdeology, this.syncColor);
            applyActionResult(res);
            this.rebuild();
            return;
        }
        if (iID == this.idSyncAllBtn) {
            VassalReorgManager.ActionResult res = VassalReorgManager.syncAllVassalsWithLord(
                    playerCivID, this.syncReligion, this.syncIdeology, this.syncColor);
            applyActionResult(res);
            this.rebuild();
            return;
        }
        if (iID == this.idCreateClearProvsBtn) {
            VassalMapOverlay.clearSelection();
            this.rebuild();
            return;
        }
        if (iID == this.idCreateClearSearchBtn) {
            this.createSearchQuery = "";
            this.candidatePage = 0;
            this.rebuild();
            return;
        }
        if (iID == this.idCreateSearchBtn) {
            openSearchKeyboard();
            return;
        }
        if (iID == this.idCandPrev && this.candidatePage > 0) {
            this.candidatePage--;
            this.rebuild();
            return;
        }
        if (iID == this.idCandNext) {
            this.candidatePage++;
            this.rebuild();
            return;
        }
        if (iID == this.idCandRandom) {
            this.selectedCreateTag = "ran";
            this.rebuild();
            return;
        }
        int cIdx = this.candBtnIDs.indexOf(iID);
        if (cIdx >= 0 && cIdx < this.candTags.size()) {
            this.selectedCreateTag = this.candTags.get(cIdx);
            this.rebuild();
            return;
        }
        if (iID == this.idExecuteCreateBtn) {
            List<Integer> selProvs = VassalMapOverlay.getSelectedProvinces();
            String tagToUse = (this.selectedCreateTag != null && !this.selectedCreateTag.isEmpty())
                    ? this.selectedCreateTag : "ran";
            VassalReorgManager.ActionResult res = VassalReorgManager.createVassalFromProvinces(
                    playerCivID, tagToUse, selProvs, -1);
            applyActionResult(res);
            if (res != null && res.success) {
                VassalMapOverlay.clearSelection();
                if (res.createdCivID > 0) {
                    this.selectedTargetVassalID = res.createdCivID;
                }
                this.selectedCreateTag = "ran";
            }
            this.rebuild();
        }
    }

    private void applyActionResult(VassalReorgManager.ActionResult res) {
        if (res != null) {
            this.lastActionSuccess = res.success;
            this.lastActionMessage = res.getMessage();
            showToastSafe(res.getMessage(),
                    res.success ? safeColor(CFG.COLOR_POSITIVE, Color.GREEN) : safeColor(CFG.COLOR_NEGATIVE_2, Color.RED));
        }
    }

    private void openSearchKeyboard() {
        try {
            CFG.keybMess = (this.createSearchQuery != null) ? this.createSearchQuery : "";
            CFG.keyboardWrite = new CFG.Keyboard_Action_Write() {
                @Override
                public void action(String text) {
                    if (text != null) {
                        CFG.keybMess = ((CFG.keybMess != null) ? CFG.keybMess : "") + text;
                    }
                    createSearchQuery = (CFG.keybMess != null) ? CFG.keybMess : "";
                    candidatePage = 0;
                    if (isOpen()) {
                        rebuild();
                    }
                }
            };
            CFG.keyboardSave = new CFG.Keyboard_Action() {
                @Override
                public void action() {
                    createSearchQuery = (CFG.keybMess != null) ? CFG.keybMess.trim() : "";
                    candidatePage = 0;
                    try {
                        if (CFG.menus != null && CFG.menus.getKeyboard() != null) {
                            CFG.menus.getKeyboard().setVisibleM(false);
                        }
                    } catch (Throwable ignored) {
                    }
                    if (isOpen()) {
                        rebuild();
                    }
                }
            };
            CFG.keyboardDelete = new CFG.Keyboard_Action() {
                @Override
                public void action() {
                    if (CFG.keybMess != null && CFG.keybMess.length() > 0) {
                        CFG.keybMess = CFG.keybMess.substring(0, CFG.keybMess.length() - 1);
                    }
                    createSearchQuery = (CFG.keybMess != null) ? CFG.keybMess : "";
                    candidatePage = 0;
                    if (isOpen()) {
                        rebuild();
                    }
                }
            };
            CFG.showKeyboard();
        } catch (Throwable ignored) {
            try {
                if (CFG.menus != null && CFG.menus.getKeyboard() != null) {
                    CFG.menus.getKeyboard().setVisibleM(true);
                }
            } catch (Throwable ignored2) {
            }
        }
    }

    @Override
    public void onBackPressed() {
        closeIfOpen();
    }

    @Override
    public void actionCloseMenu() {
        closeIfOpen();
    }

    @Override
    public void draw(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean sliderMenuIsActive) {
        if (CFG.SPECTATOR_MODE) {
            closeIfOpen();
            return;
        }
        try {
            if (Gdx.input != null && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                boolean kbVisible = false;
                try {
                    kbVisible = (CFG.menus != null && CFG.menus.getKeyboard() != null && CFG.menus.getKeyboard().getVisibleM());
                } catch (Throwable ignored) {
                }
                if (kbVisible) {
                    CFG.menus.getKeyboard().setVisibleM(false);
                } else {
                    closeIfOpen();
                    return;
                }
            }
        } catch (Throwable ignored) {
        }

        if (this.activeTab == TAB_TERRITORIES || this.activeTab == TAB_ACTIONS) {
            VassalMapOverlay.installOverlay();
        }

        if (this.idHoverInfoBtn >= 0 && this.idHoverInfoBtn < this.getMenuElemsSize()) {
            try {
                int hov = MenuManager.iHoveredProvinceID;
                if (hov != this.lastHoveredProvID) {
                    this.lastHoveredProvID = hov;
                    boolean isUkr = isUkrainian();
                    String desc = (hov >= 0)
                            ? VassalMapOverlay.getHoverDescription(hov)
                            : buildInitialHoverText(isUkr);
                    if (desc == null || desc.isEmpty()) {
                        desc = buildInitialHoverText(isUkr);
                    }
                    MenuElemUI hoverElem = this.getMenuElem(this.idHoverInfoBtn);
                    int textPad = Math.max(3, CFG.PADD > 0 ? CFG.PADD : 5) * 2;
                    hoverElem.setTextE(fitText(desc, hoverElem.getWidthE() - textPad, resolveSafeFontID()));
                }
            } catch (Throwable ignored) {
            }
        }

        try {
            if (oSB != null && IMGManager.getIMG(Images.pix255) != null) {
                int bx = this.getPosX() + iTranslateX;
                int by = this.getPosY() + iTranslateY;
                int bw = this.getWidthM();
                int bh = this.getHeightM();
                oSB.setColor(new Color(0.05f, 0.07f, 0.11f, 0.92f));
                IMGManager.getIMG(Images.pix255).draw(oSB, bx, by, bw, bh);
                Color frame = safeColor(CFG.COLOR_FLAG_FRAME, new Color(0.55f, 0.65f, 0.80f, 1.0f));
                oSB.setColor(new Color(frame.r, frame.g, frame.b, 0.70f));
                IMGManager.getIMG(Images.pix255).draw(oSB, bx, by, bw, 1);
                IMGManager.getIMG(Images.pix255).draw(oSB, bx, by + bh - 1, bw, 1);
                IMGManager.getIMG(Images.pix255).draw(oSB, bx, by, 1, bh);
                IMGManager.getIMG(Images.pix255).draw(oSB, bx + bw - 1, by, 1, bh);
                oSB.setColor(Color.WHITE);
            }
        } catch (Throwable ignored) {
        }

        super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private String resolveCreateTagDisplayName(List<VassalReorgManager.CivCandidate> candidates, boolean isUkr) {
        if (this.selectedCreateTag == null || this.selectedCreateTag.isEmpty() || "ran".equalsIgnoreCase(this.selectedCreateTag)) {
            return isUkr ? "Випадкова держава" : "Random Civ";
        }
        if (candidates != null) {
            for (VassalReorgManager.CivCandidate c : candidates) {
                if (c.tag.equals(this.selectedCreateTag)) {
                    return c.displayName;
                }
            }
        }
        if (CFG.lang != null) {
            try {
                String n = CFG.lang.getCiv(this.selectedCreateTag);
                if (n != null && !n.isEmpty()) {
                    return n;
                }
            } catch (Throwable ignored) {
            }
        }
        return this.selectedCreateTag;
    }

    private String getDefaultTabHint(int vassalCount, boolean isUkr) {
        if (this.activeTab == TAB_TERRITORIES) {
            if (this.territorySubMode == SUB_TAKE) {
                return vassalCount == 0
                        ? (isUkr ? "Немає васалів - створіть у вкладці 'Дії / Новий'" : "No vassals - create one in 'Actions / New'")
                        : (isUkr ? "Клікайте по провінціях васалів на карті" : "Click vassal provinces on the map");
            }
            if (this.territorySubMode == SUB_TRANSFER) {
                return vassalCount < 2
                        ? (isUkr ? "Потрібно щонайменше 2 васали" : "Need at least 2 vassals to transfer")
                        : (isUkr ? "Клікайте по провінціях іншого васала на карті" : "Click another vassal's provinces on the map");
            }
            return vassalCount == 0
                    ? (isUkr ? "Немає васалів для передачі провінцій" : "No vassals to receive provinces")
                    : (isUkr ? "Клікайте по своїх провінціях на карті" : "Click your own provinces on the map");
        }
        if (this.activeTab == TAB_MERGE) {
            return vassalCount < 2
                    ? (isUkr ? "Для об'єднання потрібно 2+ васали" : "Need 2+ vassals to merge")
                    : (isUkr ? "Оберіть Ціль та позначте [+] кого поглинути" : "Pick Target and mark [+] vassals to absorb");
        }
        return isUkr ? "Клікайте провінції на карті для нового васала" : "Click map provinces to create a new vassal";
    }

    private String buildInitialHoverText(boolean isUkr) {
        return isUkr ? "Наведіть курсор на провінцію на карті" : "Hover a province on the map";
    }

    private static void centerCameraOnCivCapital(int civID) {
        try {
            if (CFG.core == null || CFG.map == null || CFG.map.getMpC() == null) {
                return;
            }
            if (civID <= 0 || civID >= CFG.core.getCivsSize() || CFG.core.getCiv(civID) == null) {
                return;
            }
            Civilization c = CFG.core.getCiv(civID);
            int cap = c.getCapitalProvID();
            if (cap >= 0 && cap < CFG.core.getProvinSize()) {
                CFG.map.getMpC().centerToProvID(cap);
            } else if (c.getNumOfProvs() > 0) {
                CFG.map.getMpC().centerToProvID(c.getProvID(0));
            }
        } catch (Throwable ignored) {
        }
    }

    private static int resolvePlayerCivID() {
        try {
            if (CFG.core != null && CFG.core.getPlayer(CFG.PLAYER_TURN_ID) != null) {
                return CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    private static String safeCivName(int civID) {
        try {
            if (CFG.core != null && civID > 0 && civID < CFG.core.getCivsSize() && CFG.core.getCiv(civID) != null) {
                String n = CFG.core.getCiv(civID).getCivName();
                if (n != null && !n.isEmpty()) {
                    return n;
                }
            }
        } catch (Throwable ignored) {
        }
        return "#" + civID;
    }

    private static int getCivProvsSafe(int civID) {
        try {
            if (CFG.core != null && civID > 0 && civID < CFG.core.getCivsSize() && CFG.core.getCiv(civID) != null) {
                return CFG.core.getCiv(civID).getNumOfProvs();
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static int getTopBarHeightSafe() {
        try {
            if (IMGManager.getIMG(Images.topBar) != null) {
                return IMGManager.getIMG(Images.topBar).getHeight();
            }
        } catch (Throwable ignored) {
        }
        return Math.max(48, CFG.BUTTON_H > 0 ? CFG.BUTTON_H : 54);
    }

    private static int resolveSafeFontID() {
        try {
            if (CFG.fontMain != null && !CFG.fontMain.isEmpty()) {
                int f = CFG.FONT_BOLD_SMALL;
                if (f >= 0 && f < CFG.fontMain.size() && CFG.fontMain.get(f) != null) {
                    return f;
                }
                if (CFG.fontMain.get(0) != null) {
                    return 0;
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    public static boolean isUkrainian() {
        try {
            return CFG.lang != null && "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Color safeColor(Color preferred, Color fallback) {
        return preferred != null ? preferred : fallback;
    }

    private static void showToastSafe(String msg, Color color) {
        if (msg == null || msg.isEmpty()) {
            return;
        }
        try {
            if (CFG.toastM != null) {
                CFG.toastM.addM(msg, color != null ? color : Color.WHITE);
            }
        } catch (Throwable ignored) {
        }
    }

    public static String fitText(String text, int maxWidthPx, int fontID) {
        if (text == null || text.isEmpty() || maxWidthPx <= 0) {
            return "";
        }
        try {
            if (CFG.glyphLay != null && CFG.fontMain != null && fontID >= 0 && fontID < CFG.fontMain.size() && CFG.fontMain.get(fontID) != null) {
                CFG.glyphLay.setText(CFG.fontMain.get(fontID), text);
                if (CFG.glyphLay.width <= (float) maxWidthPx) {
                    return text;
                }
                String ellipsis = "...";
                CFG.glyphLay.setText(CFG.fontMain.get(fontID), ellipsis);
                if (CFG.glyphLay.width >= (float) maxWidthPx) {
                    return "";
                }
                int low = 1;
                int high = text.length() - 1;
                String best = "";
                while (low <= high) {
                    int mid = (low + high) / 2;
                    String cand = text.substring(0, mid) + ellipsis;
                    CFG.glyphLay.setText(CFG.fontMain.get(fontID), cand);
                    if (CFG.glyphLay.width <= (float) maxWidthPx) {
                        best = cand;
                        low = mid + 1;
                    } else {
                        high = mid - 1;
                    }
                }
                return best.isEmpty() ? ellipsis : best;
            }
        } catch (Throwable ignored) {
        }
        int approxCharW = 10;
        int maxChars = maxWidthPx / approxCharW;
        if (text.length() <= maxChars) {
            return text;
        }
        if (maxChars <= 3) {
            return text.substring(0, Math.max(1, maxChars));
        }
        return text.substring(0, maxChars - 3) + "...";
    }

    private static int measureTextWidthSafe(String text, int fontID) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        try {
            if (CFG.glyphLay != null && CFG.fontMain != null && fontID >= 0 && fontID < CFG.fontMain.size() && CFG.fontMain.get(fontID) != null) {
                CFG.glyphLay.setText(CFG.fontMain.get(fontID), text);
                return (int) CFG.glyphLay.width;
            }
        } catch (Throwable ignored) {
        }
        return text.length() * 10;
    }

    // -------------------------------------------------------------------------
    // Headless-safe Custom UI Elements (strict [x, y, w, h] bounds)
    // -------------------------------------------------------------------------

    private static class TitleCell extends MenuElemUI {
        private String sText = "";
        private int iTextWidth = 0;
        private final int iTextHeight = Math.max(12, CFG.TEXT_HEIGHT_DEFAULT > 0 ? CFG.TEXT_HEIGHT_DEFAULT : 16);

        TitleCell(String text, int fontID, int iPosX, int iPosY, int iWidth, int iHeight) {
            this.typeOfMenuElemUI = MenuElemUI.TypeOfMenuElemUI.TEXT;
            this.fontID = fontID;
            this.setPosX(iPosX);
            this.setPosY(iPosY);
            this.setWidthE(iWidth);
            this.setHeightE(iHeight);
            this.setClickable(false);
            this.setVisibleE(true);
            this.setTextE(text);
        }

        @Override
        public void setTextE(String sText) {
            this.sText = (sText != null) ? sText : "";
            this.iTextWidth = measureTextWidthSafe(this.sText, this.fontID);
        }

        @Override
        public String getTextE() {
            return this.sText;
        }

        @Override
        public int getTextWidthU() {
            return this.iTextWidth;
        }

        @Override
        public int getTextHeight() {
            return this.iTextHeight;
        }

        @Override
        public void drawE(SpriteBatch oSB, int iTranslateX, int iTranslateY) {
            this.drawE(oSB, iTranslateX, iTranslateY, false, false);
        }

        @Override
        public void drawE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive, boolean scrollableY) {
            if (oSB == null || IMGManager.getIMG(Images.pix255) == null) {
                return;
            }
            int x = this.getPosXE() + iTranslateX;
            int y = this.getPosY() + iTranslateY;
            int w = this.getWidthE();
            int h = this.getHeightE();
            try {
                oSB.setColor(new Color(0.14f, 0.19f, 0.29f, 0.95f));
                IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, h);
                oSB.setColor(new Color(0.38f, 0.48f, 0.66f, 0.75f));
                IMGManager.getIMG(Images.pix255).draw(oSB, x, y + h - 1, w, 1);
                oSB.setColor(Color.WHITE);
                int textX = x + Math.max(4, (w - this.iTextWidth) / 2);
                int textY = y + (h - this.iTextHeight) / 2;
                Renderer.drawTextWithShadow(oSB, this.fontID, this.sText, textX, textY, Color.WHITE);
            } catch (Throwable ignored) {
            } finally {
                oSB.setColor(Color.WHITE);
            }
        }
    }

    private static class InfoCell extends MenuElemUI {
        private String sText = "";
        private int iTextWidth = 0;
        private final int iTextHeight = Math.max(12, CFG.TEXT_HEIGHT_DEFAULT > 0 ? CFG.TEXT_HEIGHT_DEFAULT : 16);
        private Color textColor = new Color(0.90f, 0.92f, 0.96f, 1.0f);

        InfoCell(String text, int fontID, int iPosX, int iPosY, int iWidth, int iHeight) {
            this.typeOfMenuElemUI = MenuElemUI.TypeOfMenuElemUI.TEXT;
            this.fontID = fontID;
            this.setPosX(iPosX);
            this.setPosY(iPosY);
            this.setWidthE(iWidth);
            this.setHeightE(iHeight);
            this.setClickable(false);
            this.setVisibleE(true);
            this.setTextE(text);
        }

        void setTextColor(Color c) {
            if (c != null) {
                this.textColor = c;
            }
        }

        @Override
        public void setTextE(String sText) {
            this.sText = (sText != null) ? sText : "";
            this.iTextWidth = measureTextWidthSafe(this.sText, this.fontID);
        }

        @Override
        public String getTextE() {
            return this.sText;
        }

        @Override
        public int getTextWidthU() {
            return this.iTextWidth;
        }

        @Override
        public int getTextHeight() {
            return this.iTextHeight;
        }

        @Override
        public void drawE(SpriteBatch oSB, int iTranslateX, int iTranslateY) {
            this.drawE(oSB, iTranslateX, iTranslateY, false, false);
        }

        @Override
        public void drawE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive, boolean scrollableY) {
            if (oSB == null || IMGManager.getIMG(Images.pix255) == null) {
                return;
            }
            int x = this.getPosXE() + iTranslateX;
            int y = this.getPosY() + iTranslateY;
            int w = this.getWidthE();
            int h = this.getHeightE();
            try {
                oSB.setColor(new Color(0.09f, 0.12f, 0.18f, 0.85f));
                IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, h);
                oSB.setColor(new Color(0.28f, 0.34f, 0.44f, 0.45f));
                IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, 1);
                IMGManager.getIMG(Images.pix255).draw(oSB, x, y + h - 1, w, 1);
                oSB.setColor(Color.WHITE);
                int textX = x + Math.max(4, (w - this.iTextWidth) / 2);
                int textY = y + (h - this.iTextHeight) / 2;
                Renderer.drawTextWithShadow(oSB, this.fontID, this.sText, textX, textY, this.textColor);
            } catch (Throwable ignored) {
            } finally {
                oSB.setColor(Color.WHITE);
            }
        }
    }

    private static class PanelButton extends MenuElemUI {
        private String sText = "";
        private int iTextWidth = 0;
        private final int iTextHeight = Math.max(12, CFG.TEXT_HEIGHT_DEFAULT > 0 ? CFG.TEXT_HEIGHT_DEFAULT : 16);
        private final boolean isChecked;
        private final Color accentColor;

        PanelButton(String text, int fontID, int iPosX, int iPosY, int iWidth, int iHeight,
                    boolean isClickable, boolean isChecked, Color accent) {
            this.typeOfMenuElemUI = MenuElemUI.TypeOfMenuElemUI.BUTTON;
            this.fontID = fontID;
            this.setPosX(iPosX);
            this.setPosY(iPosY);
            this.setWidthE(iWidth);
            this.setHeightE(iHeight);
            this.setClickable(isClickable);
            this.setVisibleE(true);
            this.isChecked = isChecked;
            this.accentColor = accent != null ? accent : Color.GOLD;
            this.setTextE(text);
        }

        @Override
        public void setTextE(String sText) {
            this.sText = (sText != null) ? sText : "";
            this.iTextWidth = measureTextWidthSafe(this.sText, this.fontID);
        }

        @Override
        public String getTextE() {
            return this.sText;
        }

        @Override
        public int getTextWidthU() {
            return this.iTextWidth;
        }

        @Override
        public int getTextHeight() {
            return this.iTextHeight;
        }

        @Override
        public boolean getCheckboxSt() {
            return this.isChecked;
        }

        @Override
        public int getSFXElem() {
            return SFXManager.SFX_CLICK2;
        }

        @Override
        public void drawE(SpriteBatch oSB, int iTranslateX, int iTranslateY) {
            this.drawE(oSB, iTranslateX, iTranslateY, false, false);
        }

        @Override
        public void drawE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive, boolean scrollableY) {
            if (oSB == null || IMGManager.getIMG(Images.pix255) == null) {
                return;
            }
            int x = this.getPosXE() + iTranslateX;
            int y = this.getPosY() + iTranslateY;
            int w = this.getWidthE();
            int h = this.getHeightE();
            boolean clickable = this.getIsClickable();
            boolean hovered = clickable && (this.getIsHovered() || isActive);
            try {
                Color bg;
                if (!clickable) {
                    bg = new Color(0.06f, 0.08f, 0.12f, 0.65f);
                } else if (this.isChecked) {
                    bg = new Color(0.14f, 0.25f, 0.39f, 0.95f);
                } else if (hovered) {
                    bg = new Color(0.16f, 0.21f, 0.30f, 0.95f);
                } else {
                    bg = new Color(0.09f, 0.12f, 0.18f, 0.92f);
                }
                oSB.setColor(bg);
                IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, h);

                oSB.setColor(clickable ? new Color(0.32f, 0.40f, 0.52f, 0.85f) : new Color(0.22f, 0.25f, 0.30f, 0.45f));
                IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, 1);
                IMGManager.getIMG(Images.pix255).draw(oSB, x, y + h - 1, w, 1);
                IMGManager.getIMG(Images.pix255).draw(oSB, x, y, 1, h);
                IMGManager.getIMG(Images.pix255).draw(oSB, x + w - 1, y, 1, h);

                if (clickable || this.isChecked) {
                    oSB.setColor(this.accentColor);
                    IMGManager.getIMG(Images.pix255).draw(oSB, x, y, 4, h);
                }
                oSB.setColor(Color.WHITE);

                Color textCol = !clickable
                        ? new Color(0.55f, 0.58f, 0.64f, 0.60f)
                        : (this.isChecked ? new Color(0.92f, 0.98f, 1.0f, 1.0f) : Color.WHITE);
                int textX = x + Math.max(4, (w - this.iTextWidth) / 2);
                int textY = y + (h - this.iTextHeight) / 2;
                Renderer.drawTextWithShadow(oSB, this.fontID, this.sText, textX, textY, textCol);
            } catch (Throwable ignored) {
            } finally {
                oSB.setColor(Color.WHITE);
            }
        }
    }
}
