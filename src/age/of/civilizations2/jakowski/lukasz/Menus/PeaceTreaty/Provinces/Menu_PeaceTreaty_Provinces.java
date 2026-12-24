package age.of.civilizations2.jakowski.lukasz.Menus.PeaceTreaty.Provinces;

import age.of.civilizations2.jakowski.lukasz.Button.Classic.Button_Classic;
import age.of.civilizations2.jakowski.lukasz.Button.MenuElemUI;
import age.of.civilizations2.jakowski.lukasz.Button.Peace.Button_PeaceTreaty_Demands_Government;
import age.of.civilizations2.jakowski.lukasz.Button.Peace.Button_PeaceTreaty_Demands_Province;
import age.of.civilizations2.jakowski.lukasz.Button.Peace.Button_PeaceTreaty_Demands_ReleaseVassal;
import age.of.civilizations2.jakowski.lukasz.Button.Peace.Button_PeaceTreaty_Demands_Religion;
import age.of.civilizations2.jakowski.lukasz.Button.Peace.Button_PeaceTreaty_Demands_TakeAll;
import age.of.civilizations2.jakowski.lukasz.Button.Peace.Button_PeaceTreaty_Demands_TakeAll_VicPoints;
import age.of.civilizations2.jakowski.lukasz.Button.Peace.Button_PeaceTreaty_Demands_Vassalize;
import age.of.civilizations2.jakowski.lukasz.Button.Peace.Button_PeaceTreaty_Demands_WarReparations;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Civs;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Data;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Demands;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.Vassal.PeaceTreaty_ReleaseableVassals;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.GameValues.GameValues;
import age.of.civilizations2.jakowski.lukasz.IMGManager;
import age.of.civilizations2.jakowski.lukasz.Images;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.MEHover_2E;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Text;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_v2;
import age.of.civilizations2.jakowski.lukasz.Menus.CivInfo.Menu_Civilization_Info;
import age.of.civilizations2.jakowski.lukasz.Renderer;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import age.of.civilizations2.jakowski.lukasz.Sliders.InGame.Slider_InGame_Date;
import age.of.civilizations2.jakowski.lukasz.Title.TitleM_TextSmall;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Menu_PeaceTreaty_Provinces - права панель "Зробити вимоги" з нативним стилем AoH2:
 * вкладки "Вороги" та "Союзники", вбудоване звільнення народів/васалів і повернення ядер.
 */
public class Menu_PeaceTreaty_Provinces extends Menu {
    private static int activeTab = 0; // 0 = Вороги, 1 = Союзники

    public Menu_PeaceTreaty_Provinces() {
        final int tempW = (int)((float)CFG.CIV_INFO_MENU_WIDTH * 1.2f);
        List<MenuElemUI> menuElements = new ArrayList<MenuElemUI>();
        int tPosY = 0;
        final boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));

        // 0. Повзунок тривалості перемир'я
        int truceH = Math.max(CFG.BUTTON_H * 4 / 5, CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 6);
        menuElements.add(new Slider_InGame_Date(
                CFG.lang.get("Truce"),
                CFG.PADD,
                tPosY,
                tempW - CFG.PADD * 2,
                truceH,
                GameValues.gvPeaceTreaty.PEACE_TREATY_MIN_DURATION,
                GameValues.gvPeaceTreaty.PEACE_TREATY_MAX_DURATION,
                CFG.peaceTreatyData.peaceTreatyGD.TRUCE_LENGTH,
                0.65f
        ) {
            @Override
            public String getDrawText() {
                return super.getDrawText() + " " + CFG.lang.get("TurnsX", this.getCurr());
            }

            @Override
            public int getSliderHeight() {
                return CFG.PADD * 2;
            }

            @Override
            public void actionElem(int iID) {
                CFG.peaceTreatyData.peaceTreatyGD.TRUCE_LENGTH = this.getCurr();
            }

            @Override
            public Color getColorLEFT() {
                return new Color(0.18f, 0.42f, 0.72f, 0.85f);
            }
        });
        tPosY += menuElements.get(menuElements.size() - 1).getHeightE() + CFG.PADD;

        int elemH = Math.max(CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 4, IMGManager.getIMG(Images.flagRect2).getHeight() + CFG.PADD * 4);
        int tabH = Math.max(CFG.BUTTON_H * 3 / 5, CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 4);
        int halfW = (tempW - CFG.PADD * 3) / 2;

        PeaceTreaty_Data pt = CFG.peaceTreatyData;
        final int playerCivID = (CFG.core != null && CFG.core.getPlayer(CFG.PLAYER_TURN_ID) != null)
                ? CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId() : -1;
        final List<PeaceTreaty_Data.AIClaim> aiClaims = (pt != null && pt.peaceTreatyGD != null && playerCivID > 0)
                ? pt.getAIClaimsAgainst(playerCivID) : new ArrayList<PeaceTreaty_Data.AIClaim>();

        // 1-3. Вкладки: Вороги / Союзники / Вимоги до вас
        int tabW = (tempW - CFG.PADD * 4) / 3;
        menuElements.add(new TabButton(isUkr ? "Вороги" : "Enemies", CFG.PADD, tPosY, tabW, tabH, activeTab == 0) {
            @Override
            public void actionElem(int iID) {
                if (activeTab != 0) {
                    activeTab = 0;
                    CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                    CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                }
            }
        });
        menuElements.add(new TabButton(isUkr ? "Союзники" : "Allies", CFG.PADD * 2 + tabW, tPosY, tabW, tabH, activeTab == 1) {
            @Override
            public void actionElem(int iID) {
                if (activeTab != 1) {
                    activeTab = 1;
                    CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                    CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                }
            }
        });
        menuElements.add(new TabButton((isUkr ? "До вас" : "Claims") + (aiClaims.isEmpty() ? "" : " (" + aiClaims.size() + ")"),
                CFG.PADD * 3 + tabW * 2, tPosY, tempW - CFG.PADD * 4 - tabW * 2, tabH, activeTab == 2) {
            @Override
            public void actionElem(int iID) {
                if (activeTab != 2) {
                    activeTab = 2;
                    CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                    CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                }
            }
        });
        tPosY += tabH + CFG.PADD;

        boolean playerIsDefender = false;
        if (pt != null && pt.peaceTreatyGD != null) {
            for (int i = 0; i < pt.peaceTreatyGD.civsDemandsDefenders.size(); i++) {
                if (((PeaceTreaty_Demands)pt.peaceTreatyGD.civsDemandsDefenders.get(i)).iCivID == playerCivID) {
                    playerIsDefender = true;
                    break;
                }
            }
        }

        // Компактний 1-рядковий прогноз миру
        if (pt != null && pt.peaceTreatyGD != null && playerCivID > 0) {
            PeaceForecast forecast = evaluateAIWillingness(pt, playerIsDefender, isUkr);
            menuElements.add(new CompactRowButton(
                    -1,
                    forecast.shortLabel,
                    "",
                    0, tPosY, tempW, tabH,
                    false,
                    false,
                    forecast.willAccept ? CFG.COLOR_POSITIVE : CFG.COLOR_GOLD,
                    forecast.hoverDesc
            ));
            tPosY += tabH + CFG.PADD;
            if (!aiClaims.isEmpty() && activeTab != 2) {
                menuElements.add(new CompactRowButton(
                        -1,
                        (isUkr ? "⚠ Ворог вимагає від вас: " : "⚠ Enemy demands from you: ") + aiClaims.size(),
                        "",
                        0, tPosY, tempW, tabH,
                        true,
                        true,
                        CFG.COLOR_NEGATIVE_2,
                        isUkr ? "Перегляньте, що саме ворог забирає у вас, і відхиліть зайве перед підписанням миру. Натисніть, щоб відкрити список."
                              : "Review exactly what the enemy takes from you and reject unwanted terms before signing. Click to open the list."
                ) {
                    @Override
                    public void actionElem(int iID) {
                        activeTab = 2;
                        CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                        CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                    }
                });
                tPosY += tabH + CFG.PADD;
            }
        }

        if (pt != null && pt.peaceTreatyGD != null && playerCivID > 0) {
            if (pt.brushCivID <= 0) {
                pt.brushCivID = playerCivID;
            }
            List<PeaceTreaty_Demands> enemyDemands = playerIsDefender ? pt.peaceTreatyGD.civsDemandsAggressors : pt.peaceTreatyGD.civsDemandsDefenders;
            List<PeaceTreaty_Civs> enemyCivsData = playerIsDefender ? pt.peaceTreatyGD.civsDataAggressors : pt.peaceTreatyGD.civsDataDefenders;
            List<PeaceTreaty_Demands> allyDemands = playerIsDefender ? pt.peaceTreatyGD.civsDemandsDefenders : pt.peaceTreatyGD.civsDemandsAggressors;
            List<PeaceTreaty_Civs> allyCivsData = playerIsDefender ? pt.peaceTreatyGD.civsDataDefenders : pt.peaceTreatyGD.civsDataAggressors;

            if (activeTab == 0) {
                for (int i = 0; i < enemyDemands.size(); i++) {
                    final PeaceTreaty_Demands enemyD = enemyDemands.get(i);
                    if (enemyD == null || enemyD.iCivID <= 0) continue;
                    final int enemyCivID = enemyD.iCivID;
                    final PeaceTreaty_Civs civData = (i < enemyCivsData.size()) ? enemyCivsData.get(i) : null;
                    final boolean expanded = (civData == null || civData.showProvinces);
                    int totalVP = (civData != null) ? civData.getVictoryPointsTotal() : 0;

                    int overlordID = (CFG.core.getCiv(enemyCivID) != null) ? CFG.core.getCiv(enemyCivID).getPuppetOfCiv() : enemyCivID;
                    final boolean isVassal = (overlordID > 0 && overlordID != enemyCivID);
                    String cTitle = (CFG.core.getCiv(enemyCivID) != null) ? CFG.core.getCiv(enemyCivID).getCivName() : ("Civ " + enemyCivID);
                    if (isVassal) {
                        cTitle = cTitle + (isUkr ? " [васал]" : " [vassal]");
                    }
                    String hDesc = isUkr
                            ? "Натисніть, щоб згорнути або розгорнути вимоги для цієї держави."
                            : "Click to expand or collapse peace demands for this country.";

                    menuElements.add(new CivBlockHeaderButton(
                            enemyCivID,
                            cTitle,
                            totalVP,
                            expanded,
                            0, tPosY, tempW, elemH,
                            hDesc
                    ) {
                        @Override
                        public void actionElem(int iID) {
                            if (civData != null) {
                                civData.showProvinces = !civData.showProvinces;
                            }
                            CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                            CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                        }
                    });
                    tPosY += elemH;

                    if (!expanded) {
                        tPosY += CFG.PADD * 2;
                        continue;
                    }

                    // Стандартні ванільні вимоги миру (перший параметр = поточний стан вимоги, другий = enemyCivID)
                    menuElements.add(new Button_PeaceTreaty_Demands_Vassalize(enemyD.iWillBecomeVassalOfCivID, enemyCivID, 0, tPosY, tempW, elemH, true));
                    tPosY += elemH;

                    menuElements.add(new Button_PeaceTreaty_Demands_WarReparations(enemyD.iPaysWarReparationsToCivID, enemyCivID, 0, tPosY, tempW, elemH, false));
                    tPosY += elemH;

                    menuElements.add(new Button_PeaceTreaty_Demands_Government(enemyD.changeGovernmentTypeToCivID, enemyCivID, 0, tPosY, tempW, elemH, true));
                    tPosY += elemH;

                    menuElements.add(new Button_PeaceTreaty_Demands_Religion(enemyD.changeReligionToCivID, enemyCivID, 0, tPosY, tempW, elemH, false));
                    tPosY += elemH;

                    boolean rowAlt = true;

                    // Якщо ця держава є васалом — дії прямо в її блоці: звільнити або зробити своїм васалом
                    if (isVassal) {
                        final int lordCivID = overlordID;
                        final int freeCost = Math.max(2, pt.getVassalization_Cost(enemyCivID) / 2);
                        final int takeCost = Math.max(4, pt.getVassalization_Cost(enemyCivID));
                        final boolean freedQueued = PeaceTreaty_Data.isPendingVassalFreed(enemyCivID);
                        final boolean transferQueued = PeaceTreaty_Data.isPendingVassalTransferred(enemyCivID);

                        menuElements.add(new CompactRowButton(
                                enemyCivID,
                                (freedQueued ? "✓ " : "") + (isUkr ? "Звільнити васала (незалежна)" : "Free vassal (independent)"),
                                "" + freeCost,
                                0, tPosY, tempW, elemH,
                                rowAlt,
                                freedQueued || (!transferQueued && pt.getCivVictoryPointsLeftPublic(playerCivID) >= freeCost),
                                freedQueued ? CFG.COLOR_POSITIVE : CFG.COLOR_GOLD,
                                isUkr ? "Звільнити державу від сюзерена як незалежну. Натисніть ще раз, щоб скасувати."
                                      : "Free this vassal into independence. Click again to cancel."
                        ) {
                            @Override
                            public void actionElem(int iID) {
                                if (PeaceTreaty_Data.isPendingVassalFreed(enemyCivID)) {
                                    PeaceTreaty_Data.cancelFreeVassal(enemyCivID);
                                    CFG.peaceTreatyData.adjustCivVictoryPoints(playerCivID, freeCost);
                                } else {
                                    if (PeaceTreaty_Data.isPendingVassalTransferred(enemyCivID)) return;
                                    if (CFG.peaceTreatyData.getCivVictoryPointsLeftPublic(playerCivID) < freeCost) return;
                                    CFG.peaceTreatyData.adjustCivVictoryPoints(playerCivID, -freeCost);
                                    PeaceTreaty_Data.queueFreeVassal(enemyCivID, lordCivID, playerCivID);
                                }
                                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                                CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                            }
                        });
                        tPosY += elemH;
                        rowAlt = !rowAlt;

                        menuElements.add(new CompactRowButton(
                                enemyCivID,
                                (transferQueued ? "✓ " : "") + (isUkr ? "Передати собі у васали" : "Transfer vassal to you"),
                                "" + takeCost,
                                0, tPosY, tempW, elemH,
                                rowAlt,
                                transferQueued || (!freedQueued && pt.getCivVictoryPointsLeftPublic(playerCivID) >= takeCost),
                                transferQueued ? CFG.COLOR_POSITIVE : CFG.COLOR_TEXT_NUM_OF_PROVINCES,
                                isUkr ? "Перевести васала ворога під ваш протекторат. Натисніть ще раз, щоб скасувати."
                                      : "Transfer enemy's vassal under your overlordship. Click again to cancel."
                        ) {
                            @Override
                            public void actionElem(int iID) {
                                if (PeaceTreaty_Data.isPendingVassalTransferred(enemyCivID)) {
                                    PeaceTreaty_Data.cancelFreeVassal(enemyCivID);
                                    CFG.peaceTreatyData.adjustCivVictoryPoints(playerCivID, takeCost);
                                } else {
                                    if (PeaceTreaty_Data.isPendingVassalFreed(enemyCivID)) return;
                                    if (CFG.peaceTreatyData.getCivVictoryPointsLeftPublic(playerCivID) < takeCost) return;
                                    CFG.peaceTreatyData.adjustCivVictoryPoints(playerCivID, -takeCost);
                                    PeaceTreaty_Data.queueTransferVassal(enemyCivID, lordCivID, playerCivID);
                                }
                                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                                CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                            }
                        });
                        tPosY += elemH;
                        rowAlt = !rowAlt;
                    }

                    // Повернення національних земель саме цій державі (з інших ворогів у цій війні)
                    final List<Integer> ownCoresInEnemies = collectCoresForExistingCiv(pt, enemyCivID, playerCivID);
                    if (!ownCoresInEnemies.isEmpty()) {
                        int sumOwnCost = 0;
                        for (Integer pID : ownCoresInEnemies) {
                            sumOwnCost += pt.drawProvOwners.get(pID).iProvinceValue;
                        }
                        menuElements.add(new CompactRowButton(
                                enemyCivID,
                                (isUkr ? "Повернути нац. землі (" : "Return cores (") + ownCoresInEnemies.size() + ")",
                                "" + sumOwnCost,
                                0, tPosY, tempW, elemH,
                                rowAlt,
                                true,
                                CFG.COLOR_POSITIVE,
                                isUkr ? "Виділяє на карті всі нац. провінції цієї держави, що зараз в інших ворогів. Зайві знімайте кліком по карті."
                                      : "Selects all cored provinces of this country held by other enemies. Click map provinces to deselect."
                        ) {
                            @Override
                            public void actionElem(int iID) {
                                selectCoresForTargetWithBrush(CFG.peaceTreatyData, playerCivID, enemyCivID, ownCoresInEnemies, isUkr);
                            }
                        });
                        tPosY += elemH;
                        rowAlt = !rowAlt;
                    }

                    // Виділення нових держав з окупованих земель цієї країни (тільки ті, яких ще немає у війні)
                    if (enemyD.lReleasableCivs != null) {
                        for (int r = 0; r < enemyD.lReleasableCivs.size(); r++) {
                            final PeaceTreaty_ReleaseableVassals rv = enemyD.lReleasableCivs.get(r);
                            if (rv == null || rv.iCivID <= 0 || rv.iCivID == enemyCivID) continue;
                            if (pt.getDemandsObjPublic(rv.iCivID) != null) continue; // уже є власний блок у війні

                            menuElements.add(new Button_PeaceTreaty_Demands_ReleaseVassal(rv.iReleasesToCivID, rv.iCivID, enemyCivID, rv.getScoreValue(), 0, tPosY, tempW, elemH, rowAlt));
                            tPosY += elemH;
                            rowAlt = !rowAlt;

                            if (rv.iReleasesToCivID <= 0 && rv.lProvinces != null && !rv.lProvinces.isEmpty()) {
                                final int freeCost = Math.max(1, rv.getScoreValue() / 2);
                                String rName = (CFG.core.getCiv(rv.iCivID) != null) ? CFG.core.getCiv(rv.iCivID).getCivName() : ("Civ " + rv.iCivID);
                                final boolean pending = PeaceTreaty_Data.isPendingIndependentRelease(rv.iCivID);
                                String lbl = (pending ? "✓ " : "") + (isUkr ? "Вільно: " : "Free: ") + rName;
                                menuElements.add(new CompactRowButton(
                                        rv.iCivID,
                                        lbl,
                                        "" + freeCost,
                                        0, tPosY, tempW, elemH,
                                        rowAlt,
                                        pending || pt.getCivVictoryPointsLeftPublic(playerCivID) >= freeCost,
                                        pending ? CFG.COLOR_POSITIVE : CFG.COLOR_GOLD,
                                        isUkr ? "Звільнити державу як незалежну (не ваш васал). Натисніть ще раз, щоб скасувати."
                                              : "Liberate as an independent state (not your vassal). Click again to cancel."
                                ) {
                                    @Override
                                    public void actionElem(int iID) {
                                        if (PeaceTreaty_Data.isPendingIndependentRelease(rv.iCivID)) {
                                            PeaceTreaty_Data.cancelIndependentRelease(rv.iCivID);
                                            CFG.peaceTreatyData.adjustCivVictoryPoints(playerCivID, freeCost);
                                            for (Integer pID : rv.lProvinces) {
                                                if (pID >= 0 && pID < CFG.peaceTreatyData.drawProvOwners.size()) {
                                                    CFG.peaceTreatyData.drawProvOwners.get(pID).isTaken = -1;
                                                    CFG.peaceTreatyData.drawProvOwners.get(pID).iCivID = CFG.core.getProv(pID).getTrueOwnerOfProv();
                                                    CFG.peaceTreatyData.addProvincesLeftToTake(pID);
                                                }
                                            }
                                        } else {
                                            if (CFG.peaceTreatyData.getCivVictoryPointsLeftPublic(playerCivID) < freeCost) return;
                                            CFG.peaceTreatyData.adjustCivVictoryPoints(playerCivID, -freeCost);
                                            for (Integer pID : rv.lProvinces) {
                                                if (pID >= 0 && pID < CFG.peaceTreatyData.drawProvOwners.size()) {
                                                    CFG.peaceTreatyData.drawProvOwners.get(pID).isTaken = playerCivID;
                                                    CFG.peaceTreatyData.drawProvOwners.get(pID).iCivID = rv.iCivID;
                                                    CFG.peaceTreatyData.removeProvincesLeftToTake(pID);
                                                }
                                            }
                                            PeaceTreaty_Data.queueIndependentRelease(rv.iCivID, enemyCivID, playerCivID, rv.lProvinces);
                                            CFG.peaceTreatyData.brushCivID = rv.iCivID;
                                        }
                                        CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                                        CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                                        CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                                    }
                                });
                                tPosY += elemH;
                                rowAlt = !rowAlt;
                            }
                        }
                    }

                    // Повернути ядра третім не-воюючим країнам
                    Map<Integer, List<Integer>> coresMap = collectEnemyCoresForCivs(pt, enemyCivID, playerCivID, false);
                    for (Map.Entry<Integer, List<Integer>> entry : coresMap.entrySet()) {
                        final int thirdCiv = entry.getKey();
                        final List<Integer> coreProvs = entry.getValue();
                        int sumCost = 0;
                        for (Integer pID : coreProvs) {
                            sumCost += pt.drawProvOwners.get(pID).iProvinceValue;
                        }
                        String cName = CFG.core.getCiv(thirdCiv).getCivName();
                        menuElements.add(new CompactRowButton(
                                thirdCiv,
                                (isUkr ? "Повернути: " : "Return: ") + cName + " (" + coreProvs.size() + ")",
                                "" + sumCost,
                                0, tPosY, tempW, elemH,
                                rowAlt,
                                true,
                                CFG.COLOR_POSITIVE,
                                isUkr ? "Виділяє нац. провінції цієї країни на карті; клік по провінції на карті знімає чи додає її."
                                      : "Selects this nation's cored provinces on the map; click map provinces to deselect or add."
                        ) {
                            @Override
                            public void actionElem(int iID) {
                                selectCoresForTargetWithBrush(CFG.peaceTreatyData, playerCivID, thirdCiv, coreProvs, isUkr);
                            }
                        });
                        tPosY += elemH;
                        rowAlt = !rowAlt;
                    }

                    // Чіткий візуальний відступ між блоками країн
                    tPosY += CFG.PADD * 3;
                }
            } else if (activeTab == 1) {
                // ВКЛАДКА 2: СОЮЗНИКИ (передача ворожих земель союзникам)
                for (int i = 0; i < allyDemands.size(); i++) {
                    PeaceTreaty_Demands allyD = allyDemands.get(i);
                    if (allyD == null || allyD.iCivID <= 0) continue;
                    final int allyCivID = allyD.iCivID;
                    final PeaceTreaty_Civs civData = (i < allyCivsData.size()) ? allyCivsData.get(i) : null;
                    final boolean expanded = (civData == null || civData.showProvinces);
                    int totalVP = (civData != null) ? civData.getVictoryPointsTotal() : 0;
                    String aTitle = (CFG.core.getCiv(allyCivID) != null) ? CFG.core.getCiv(allyCivID).getCivName() : ("Civ " + allyCivID);

                    menuElements.add(new CivBlockHeaderButton(
                            allyCivID,
                            aTitle,
                            totalVP,
                            expanded,
                            0, tPosY, tempW, elemH,
                            isUkr ? "Натисніть, щоб згорнути або розгорнути вимоги союзника." : "Click to expand or collapse ally demands."
                    ) {
                        @Override
                        public void actionElem(int iID) {
                            if (civData != null) {
                                civData.showProvinces = !civData.showProvinces;
                            }
                            CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                            CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                        }
                    });
                    tPosY += elemH;

                    if (!expanded) {
                        tPosY += CFG.PADD * 2;
                        continue;
                    }

                    for (int j = 0; j < allyD.lDemands.size(); j++) {
                        int pID = allyD.lDemands.get(j);
                        menuElements.add(new Button_PeaceTreaty_Demands_Province(pID, 0, tPosY, tempW, elemH, (j % 2 == 0)));
                        tPosY += elemH;
                    }

                    final List<Integer> allyCores = collectCoresForExistingCiv(pt, allyCivID, playerCivID);
                    if (!allyCores.isEmpty()) {
                        int allyCost = 0;
                        for (Integer pID : allyCores) {
                            allyCost += pt.drawProvOwners.get(pID).iProvinceValue;
                        }
                        menuElements.add(new CompactRowButton(
                                allyCivID,
                                (isUkr ? "Повернути нац. землі (" : "Return cores (") + allyCores.size() + ")",
                                "" + allyCost,
                                0, tPosY, tempW, elemH,
                                true,
                                true,
                                CFG.COLOR_POSITIVE,
                                isUkr ? "Виділяє на карті всі нац. провінції союзника; зайві можна зняти кліком по карті."
                                      : "Highlights ally's cored enemy provinces on the map; click map provinces to deselect."
                        ) {
                            @Override
                            public void actionElem(int iID) {
                                CFG.peaceTreatyData.brushCivID = allyCivID;
                                int taken = 0;
                                for (Integer pID : allyCores) {
                                    if (CFG.peaceTreatyData.takeProvince(pID, allyCivID, playerCivID)) {
                                        taken++;
                                    }
                                }
                                if (CFG.core.getProv(allyCores.get(0)) != null) {
                                    CFG.map.getMpC().centerToProvID(allyCores.get(0));
                                }
                                CFG.toastM.addM(
                                        isUkr ? ("Виділено " + taken + " пров. — клік по карті знімає зайві")
                                              : ("Selected " + taken + " prov. — click map to adjust"),
                                        CFG.COLOR_POSITIVE
                                );
                                CFG.toastM.setTimeInView(3500);
                                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                                CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                            }
                        });
                        tPosY += elemH;
                    }

                    tPosY += CFG.PADD * 3;
                }
            } else {
                // ВКЛАДКА 3: ВИМОГИ ВОРОГА ДО ВАС — видно все, що ворог забирає, і можна відхилити
                if (aiClaims.isEmpty()) {
                    menuElements.add(new CompactRowButton(
                            -1,
                            isUkr ? "Ворог нічого у вас не вимагає" : "The enemy demands nothing from you",
                            "",
                            0, tPosY, tempW, elemH,
                            true, false, CFG.COLOR_POSITIVE, ""
                    ));
                    tPosY += elemH;
                } else {
                    menuElements.add(new CompactRowButton(
                            -1,
                            isUkr ? "✕ Відхилити всі вимоги ворога" : "✕ Reject all enemy demands",
                            "",
                            0, tPosY, tempW, elemH,
                            false, true, CFG.COLOR_NEGATIVE_2,
                            isUkr ? "Ворог відмовиться від усіх вимог до вас. Чи погодиться він на такий мир — дивіться прогноз угорі."
                                  : "The enemy drops all demands against you. See the forecast on top for whether it will accept."
                    ) {
                        @Override
                        public void actionElem(int iID) {
                            CFG.peaceTreatyData.vetoAllAIClaims(playerCivID);
                            CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                            CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                            CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                        }
                    });
                    tPosY += elemH;

                    boolean claimAlt = true;
                    for (final PeaceTreaty_Data.AIClaim claim : aiClaims) {
                        String victim = (CFG.core.getCiv(claim.victimCivID) != null) ? CFG.core.getCiv(claim.victimCivID).getCivName() : "";
                        String label;
                        String desc;
                        switch (claim.type) {
                            case PeaceTreaty_Data.CLAIM_PROVINCE: {
                                String pName = CFG.core.getProv(claim.provID).getName();
                                label = (isUkr ? "Земля: " : "Land: ") + (pName != null && !pName.isEmpty() ? pName : ("#" + claim.provID));
                                desc = (isUkr ? "Ворог забирає провінцію (власник: " : "Enemy takes a province (owner: ") + victim + (isUkr ? "). Натисніть, щоб відхилити." : "). Click to reject.");
                                break;
                            }
                            case PeaceTreaty_Data.CLAIM_VASSALIZE:
                                label = (isUkr ? "Васалізація: " : "Vassalize: ") + victim;
                                desc = isUkr ? "Ворог робить державу васалом. Натисніть, щоб відхилити." : "Enemy vassalizes this state. Click to reject.";
                                break;
                            case PeaceTreaty_Data.CLAIM_REPARATIONS:
                                label = (isUkr ? "Репарації: " : "Reparations: ") + victim;
                                desc = isUkr ? "Держава платитиме ворогу репарації. Натисніть, щоб відхилити." : "State pays reparations to the enemy. Click to reject.";
                                break;
                            case PeaceTreaty_Data.CLAIM_RELEASE: {
                                String rName = (CFG.core.getCiv(claim.provID) != null) ? CFG.core.getCiv(claim.provID).getCivName() : ("#" + claim.provID);
                                label = (isUkr ? "Новий васал: " : "New vassal: ") + rName;
                                desc = (isUkr ? "Ворог створює з ваших земель державу-васала. Натисніть, щоб відхилити." : "Enemy creates a puppet state from your lands. Click to reject.");
                                break;
                            }
                            case PeaceTreaty_Data.CLAIM_GOVERNMENT:
                                label = (isUkr ? "Зміна ладу: " : "Change gov.: ") + victim;
                                desc = isUkr ? "Ворог змінює форму правління. Натисніть, щоб відхилити." : "Enemy changes the government. Click to reject.";
                                break;
                            default:
                                label = (isUkr ? "Зміна релігії: " : "Change religion: ") + victim;
                                desc = isUkr ? "Ворог змінює релігію. Натисніть, щоб відхилити." : "Enemy changes the religion. Click to reject.";
                                break;
                        }
                        menuElements.add(new CompactRowButton(
                                claim.aiCivID,
                                label,
                                "" + pt.getAIClaimCost(claim),
                                0, tPosY, tempW, elemH,
                                claimAlt, true, CFG.COLOR_NEGATIVE_2, desc
                        ) {
                            @Override
                            public void actionElem(int iID) {
                                CFG.peaceTreatyData.vetoAIClaim(claim);
                                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                                CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                            }
                        });
                        tPosY += elemH;
                        claimAlt = !claimAlt;
                    }
                }
            }
        }

        int topOffset = Math.max(
                IMGManager.getIMG(Images.flagDiplomacyOver).getHeight() + CFG.PADD * 4 + CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 2,
                CFG.BUTTON_H + CFG.PADD
        );
        int menuH = Math.min(
                CFG.GAMEHEIGHT - (topOffset + CFG.BUTTON_H * 3 / 4) - CFG.BUTTON_H,
                menuElements.size() > 0
                        ? (menuElements.get(menuElements.size() - 1).getPosY() + menuElements.get(menuElements.size() - 1).getHeightE())
                        : elemH
        );

        this.initMenu(
                new TitleM_TextSmall(null, CFG.BUTTON_H * 3 / 4, false, false) {
                    @Override
                    public void drawT(SpriteBatch oSB, int iTranslateX, int iTranslateY, int iWidth, int iHeight, boolean isActive) {
                        super.drawT(oSB, iTranslateX, iTranslateY, iWidth, iHeight, isActive);
                    }
                },
                CFG.GAMEWIDTH - tempW,
                topOffset + CFG.BUTTON_H * 3 / 4,
                tempW,
                menuH,
                menuElements,
                true,
                true
        );

        this.updateLang();
        if (this.getMenuElemsSize() > 0 && CFG.peaceTreatyData != null && CFG.peaceTreatyData.peaceTreatyGD != null) {
            this.getMenuElem(0).setCurr(CFG.peaceTreatyData.peaceTreatyGD.TRUCE_LENGTH);
        }
    }

    private static List<Integer> collectCoresForExistingCiv(PeaceTreaty_Data pt, int targetCivID, int playerCivID) {
        List<Integer> list = new ArrayList<Integer>();
        if (pt == null || targetCivID <= 0) return list;
        for (int k = 0; k < pt.provsLeftToTake.size(); k++) {
            int pID = pt.provsLeftToTake.get(k);
            if (pID < 0 || pID >= pt.drawProvOwners.size() || CFG.core.getProv(pID) == null) continue;
            if (pt.drawProvOwners.get(pID).isTaken > 0) continue;
            int tOwn = CFG.core.getProv(pID).getTrueOwnerOfProv();
            if (tOwn == targetCivID) continue;
            if (!pt.isOpposingSide(playerCivID, tOwn)) continue;
            if (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(targetCivID)) {
                list.add(pID);
            }
        }
        return list;
    }

    private static Map<Integer, List<Integer>> collectEnemyCoresForCivs(PeaceTreaty_Data pt, int enemyCivID, int playerCivID, boolean onlyAllies) {
        Map<Integer, List<Integer>> result = new HashMap<Integer, List<Integer>>();
        for (int k = 0; k < pt.provsLeftToTake.size(); k++) {
            int pID = pt.provsLeftToTake.get(k);
            if (pID < 0 || pID >= pt.drawProvOwners.size() || CFG.core.getProv(pID) == null) continue;
            if (pt.drawProvOwners.get(pID).isTaken > 0) continue;
            if (CFG.core.getProv(pID).getTrueOwnerOfProv() != enemyCivID) continue;
            if (CFG.core.getProv(pID).getCores() == null) continue;
            int cSize = CFG.core.getProv(pID).getCores().getCivsSize();
            for (int c = 0; c < cSize; c++) {
                int third = CFG.core.getProv(pID).getCores().getCivID(c);
                if (third <= 0 || third == enemyCivID || third == playerCivID || pt.isOpposingSide(playerCivID, third)) continue;
                if (third >= CFG.core.getCivsSize() || CFG.core.getCiv(third) == null || CFG.core.getCiv(third).getNumOfProvs() <= 0) continue;
                boolean isAlly = (pt.getDemandsObjPublic(third) != null);
                if (onlyAllies && !isAlly) continue;
                if (!onlyAllies && isAlly) continue;
                List<Integer> list = result.get(third);
                if (list == null) {
                    list = new ArrayList<Integer>();
                    result.put(third, list);
                }
                if (!list.contains(pID)) list.add(pID);
            }
        }
        return result;
    }

    private static void selectCoresForTargetWithBrush(PeaceTreaty_Data pt, int playerCivID, int targetCivID, List<Integer> coreProvs, boolean isUkr) {
        if (pt == null || coreProvs.isEmpty()) return;
        pt.brushCivID = targetCivID;
        int taken = 0;
        for (Integer pID : coreProvs) {
            if (pID < 0 || pID >= pt.drawProvOwners.size()) continue;
            if (pt.drawProvOwners.get(pID).isTaken > 0) continue;
            int pCost = pt.drawProvOwners.get(pID).iProvinceValue;
            if (pt.getCivVictoryPointsLeftPublic(playerCivID) < pCost) break;
            int loser = CFG.core.getProv(pID).getTrueOwnerOfProv();
            pt.adjustCivVictoryPoints(playerCivID, -pCost);
            pt.drawProvOwners.get(pID).isTaken = playerCivID;
            pt.drawProvOwners.get(pID).iCivID = targetCivID;
            pt.removeProvincesLeftToTake(pID);
            PeaceTreaty_Data.queueThirdPartyCoreReturn(pID, loser, targetCivID, playerCivID);
            taken++;
        }
        if (CFG.core.getProv(coreProvs.get(0)) != null) {
            CFG.map.getMpC().centerToProvID(coreProvs.get(0));
        }
        String name = CFG.core.getCiv(targetCivID) != null ? CFG.core.getCiv(targetCivID).getCivName() : "";
        CFG.toastM.addM(
                isUkr ? (name + ": виділено " + taken + " пров. Клікайте по карті, щоб зняти зайві!")
                      : (name + ": selected " + taken + " prov. Click map provinces to deselect unwanted ones!"),
                taken > 0 ? CFG.COLOR_POSITIVE : CFG.COLOR_GOLD
        );
        CFG.toastM.setTimeInView(4000);
        CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
        CFG.menus.rebuildInGame_PeaceTreaty_Scores();
        CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
    }

    private static class PeaceForecast {
        final boolean willAccept;
        final String shortLabel;
        final String hoverDesc;

        PeaceForecast(boolean ok, String label, String desc) {
            this.willAccept = ok;
            this.shortLabel = label;
            this.hoverDesc = desc;
        }
    }

    private static PeaceForecast evaluateAIWillingness(PeaceTreaty_Data pt, boolean playerIsDefender, boolean isUkr) {
        try {
            int warID = pt.peaceTreatyGD.iWarID;
            if (warID < 0 || warID >= CFG.core.getWarsSize() || CFG.core.getWar(warID) == null) {
                return new PeaceForecast(true, isUkr ? "✓ Мир можливий" : "✓ Peace Ready", "");
            }

            List<PeaceTreaty_Demands> enemyDemands = playerIsDefender ? pt.peaceTreatyGD.civsDemandsAggressors : pt.peaceTreatyGD.civsDemandsDefenders;
            for (PeaceTreaty_Demands ed : enemyDemands) {
                if (ed == null || ed.iCivID <= 0 || CFG.core.getCiv(ed.iCivID) == null) continue;
                if (CFG.core.getCiv(ed.iCivID).getIsPlayer()) continue;
                if (CFG.ideologiesMgr.getIdeologyID(CFG.core.getCiv(ed.iCivID).getIdeology()).REVOLUTIONARY) {
                    return new PeaceForecast(false,
                            isUkr ? "✕ Повстанці не йдуть на мир" : "✕ Rebels refuse peace",
                            isUkr ? "Революційні держави ігнорують мирні пропозиції — потрібна повна перемога."
                                  : "Revolutionary states ignore peace offers — full victory required.");
                }
            }

            PeaceTreaty_Data.WarExhaustionResult res = PeaceTreaty_Data.evaluateWarExhaustion(warID, playerIsDefender, pt.peaceTreatyGD, isUkr);
            return new PeaceForecast(res.willAccept, res.summary, res.breakdown);
        } catch (Exception ignored) {
            return new PeaceForecast(true, isUkr ? "✓ Мир" : "✓ Peace", "");
        }
    }

    @Override
    public void updateLang() {
        this.getTitleM().setText(CFG.lang.get("MakeDemands"));
    }

    @Override
    public void draw(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean sliderMenuIsActive) {
        if (Menu_Civilization_Info.lTime + 250L >= System.currentTimeMillis()) {
            iTranslateX += this.getWidthM() - (int)((float)this.getWidthM() * ((float)(System.currentTimeMillis() - Menu_Civilization_Info.lTime) / 250.0f));
        }
        super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
    }

    @Override
    public void drawScrollPos(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean sliderMenuIsActive) {
        if (sliderMenuIsActive) {
            super.drawScrollPos(oSB, iTranslateX + CFG.PADD, iTranslateY, sliderMenuIsActive);
        }
    }

    @Override
    public void actionEL(int iID) {
        MenuElemUI elem = this.getMenuElem(iID);
        boolean isVanillaDemandBtn = (elem instanceof Button_PeaceTreaty_Demands_Vassalize
                || elem instanceof Button_PeaceTreaty_Demands_WarReparations
                || elem instanceof Button_PeaceTreaty_Demands_Government
                || elem instanceof Button_PeaceTreaty_Demands_Religion
                || elem instanceof Button_PeaceTreaty_Demands_ReleaseVassal);
        if (isVanillaDemandBtn && CFG.peaceTreatyData != null) {
            int pCiv = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
            if (pCiv > 0) {
                CFG.peaceTreatyData.brushCivID = pCiv;
            }
        }
        elem.actionElem(iID);
        if (isVanillaDemandBtn && CFG.menus.getInGame_PeaceTreaty()) {
            CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
        }
    }

    @Override
    public void actionCloseMenu() {
        this.setVisibleM(false);
        CFG.menus.hidePeaceTreatyProvinces();
    }

    @Override
    public void setVisibleM(boolean visible) {
        if (visible && !this.getVisibleM()) {
            Menu_Civilization_Info.lTime = System.currentTimeMillis();
        }
        super.setVisibleM(visible);
    }

    private static class CivBlockHeaderButton extends Button_Classic {
        private final int civID;
        private final int totalVP;
        private final boolean expanded;
        private final String hoverDesc;

        CivBlockHeaderButton(int civID, String title, int totalVP, boolean expanded, int x, int y, int w, int h, String hoverDesc) {
            super(title, CFG.FONT_BOLD_SMALL, x, y, w, h, true);
            this.civID = civID;
            this.totalVP = totalVP;
            this.expanded = expanded;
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
            if (isActive) {
                oSB.setColor(new Color(0.20f, 0.27f, 0.39f, 0.98f));
            } else {
                oSB.setColor(new Color(0.13f, 0.18f, 0.27f, 0.96f));
            }
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, h);
            oSB.setColor(CFG.COLOR_GOLD);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, 1);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y + h - 2, w, 2);
            oSB.setColor(Color.WHITE);
        }

        @Override
        public void drawTextE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive) {
            int x = this.getPosXE() + iTranslateX;
            int y = this.getPosY() + iTranslateY;
            int w = this.getWidthE();
            int h = this.getHeightE();

            int leftPad = CFG.PADD * 2;
            String arrow = this.expanded ? "▼ " : "▶ ";
            CFG.glyphLay.setText(CFG.fontMain.get(this.fontID), arrow);
            Renderer.drawTextWithShadow(oSB, this.fontID, arrow, x + leftPad, y + h / 2 - CFG.TEXT_HEIGHT_DEFAULT / 2, CFG.COLOR_GOLD);
            leftPad += (int)CFG.glyphLay.width;

            if (this.civID > 0 && CFG.core != null && this.civID < CFG.core.getCivsSize() && CFG.core.getCiv(this.civID) != null) {
                try {
                    int fw = CFG.CIV_FLAG_WIDTH;
                    int fh = CFG.CIV_FLAG_HEIGHT;
                    CFG.core.getCiv(this.civID).getFlagC().draw(oSB, x + leftPad, y + h / 2 - fh / 2, fw, fh);
                    leftPad += fw + CFG.PADD;
                } catch (Exception ignored) {
                }
            }

            String vpStr = "" + this.totalVP;
            CFG.glyphLay.setText(CFG.fontMain.get(this.fontID), vpStr);
            int cw = (int)CFG.glyphLay.width;
            int starSize = Math.min(CFG.TEXT_HEIGHT_DEFAULT, IMGManager.getIMG(Images.victoryPoints).getHeight());
            int starX = x + w - CFG.PADD - starSize;
            int costX = starX - CFG.PADD - cw;
            Renderer.drawTextWithShadow(oSB, this.fontID, vpStr, costX, y + h / 2 - CFG.TEXT_HEIGHT_DEFAULT / 2, CFG.COLOR_TEXT_NUM_OF_PROVINCES);
            IMGManager.getIMG(Images.victoryPoints).drawO(oSB, starX, y + h / 2 - starSize / 2, starSize, starSize);
            int rightPad = w - costX + CFG.PADD;

            int maxTextW = Math.max(20, w - leftPad - rightPad);
            String txt = this.getTextE();
            if (txt != null && !txt.isEmpty()) {
                CFG.glyphLay.setText(CFG.fontMain.get(this.fontID), txt);
                if (CFG.glyphLay.width > maxTextW) {
                    while (txt.length() > 4) {
                        txt = txt.substring(0, txt.length() - 1);
                        CFG.glyphLay.setText(CFG.fontMain.get(this.fontID), txt + "..");
                        if (CFG.glyphLay.width <= maxTextW) {
                            txt = txt + "..";
                            break;
                        }
                    }
                }
                Renderer.drawTextWithShadow(oSB, this.fontID, txt, x + leftPad, y + h / 2 - CFG.TEXT_HEIGHT_DEFAULT / 2, Color.WHITE);
            }
        }
    }

    private static class TabButton extends Button_Classic {
        private final boolean selected;

        TabButton(String text, int x, int y, int w, int h, boolean selected) {
            super(text, -1, x, y, w, h, true);
            this.selected = selected;
        }

        @Override
        public void drawButtonBGE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive) {
            int x = this.getPosXE() + iTranslateX;
            int y = this.getPosY() + iTranslateY;
            int w = this.getWidthE();
            int h = this.getHeightE();
            if (this.selected) {
                oSB.setColor(new Color(0.18f, 0.34f, 0.56f, 0.96f));
            } else if (isActive) {
                oSB.setColor(new Color(0.14f, 0.19f, 0.28f, 0.94f));
            } else {
                oSB.setColor(new Color(0.08f, 0.11f, 0.16f, 0.92f));
            }
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, h);
            oSB.setColor(this.selected ? CFG.COLOR_GOLD : new Color(0.30f, 0.36f, 0.45f, 0.7f));
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y + h - 2, w, 2);
            oSB.setColor(Color.WHITE);
        }
    }

    /**
     * Компактний рядок у нативному стилі AoH2: прапорець + обрізана назва зліва + ціна в зірках справа.
     */
    private static class CompactRowButton extends Button_Classic {
        private final int flagCivID;
        private final String costText;
        private final boolean rowAlt;
        private final Color accent;
        private final String hoverDesc;

        CompactRowButton(int flagCivID, String text, String costText, int x, int y, int w, int h, boolean rowAlt, boolean clickable, Color accent, String hoverDesc) {
            super(text, CFG.FONT_BOLD_SMALL, x, y, w, h, clickable);
            this.flagCivID = flagCivID;
            this.costText = costText != null ? costText : "";
            this.rowAlt = rowAlt;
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
            if (isActive && this.getIsClickable()) {
                oSB.setColor(new Color(0.16f, 0.21f, 0.30f, 0.96f));
            } else if (this.rowAlt) {
                oSB.setColor(new Color(0.06f, 0.09f, 0.14f, 0.92f));
            } else {
                oSB.setColor(new Color(0.09f, 0.12f, 0.18f, 0.92f));
            }
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, h);
            oSB.setColor(this.accent);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, 3, h);
            oSB.setColor(Color.WHITE);
        }

        @Override
        public void drawTextE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive) {
            int x = this.getPosXE() + iTranslateX;
            int y = this.getPosY() + iTranslateY;
            int w = this.getWidthE();
            int h = this.getHeightE();

            int leftPad = CFG.PADD * 2;
            if (this.flagCivID > 0 && CFG.core != null && this.flagCivID < CFG.core.getCivsSize() && CFG.core.getCiv(this.flagCivID) != null) {
                try {
                    int fw = CFG.CIV_FLAG_WIDTH;
                    int fh = CFG.CIV_FLAG_HEIGHT;
                    CFG.core.getCiv(this.flagCivID).getFlagC().draw(oSB, x + leftPad, y + h / 2 - fh / 2, fw, fh);
                    leftPad += fw + CFG.PADD;
                } catch (Exception ignored) {
                }
            }

            int rightPad = CFG.PADD * 2;
            if (!this.costText.isEmpty()) {
                CFG.glyphLay.setText(CFG.fontMain.get(this.fontID), this.costText);
                int cw = (int)CFG.glyphLay.width;
                int starSize = Math.min(CFG.TEXT_HEIGHT_DEFAULT, IMGManager.getIMG(Images.victoryPoints).getHeight());
                int starX = x + w - CFG.PADD - starSize;
                int costX = starX - CFG.PADD - cw;
                Renderer.drawTextWithShadow(oSB, this.fontID, this.costText, costX, y + h / 2 - CFG.TEXT_HEIGHT_DEFAULT / 2, CFG.COLOR_TEXT_NUM_OF_PROVINCES);
                IMGManager.getIMG(Images.victoryPoints).drawO(oSB, starX, y + h / 2 - starSize / 2, starSize, starSize);
                rightPad = w - costX + CFG.PADD;
            }

            int maxTextW = Math.max(20, w - leftPad - rightPad);
            String txt = this.getTextE();
            if (txt != null && !txt.isEmpty()) {
                CFG.glyphLay.setText(CFG.fontMain.get(this.fontID), txt);
                if (CFG.glyphLay.width > maxTextW) {
                    while (txt.length() > 4) {
                        txt = txt.substring(0, txt.length() - 1);
                        CFG.glyphLay.setText(CFG.fontMain.get(this.fontID), txt + "..");
                        if (CFG.glyphLay.width <= maxTextW) {
                            txt = txt + "..";
                            break;
                        }
                    }
                }
                Renderer.drawTextWithShadow(oSB, this.fontID, txt, x + leftPad, y + h / 2 - CFG.TEXT_HEIGHT_DEFAULT / 2, this.getColorE(isActive));
            }
        }
    }
}
