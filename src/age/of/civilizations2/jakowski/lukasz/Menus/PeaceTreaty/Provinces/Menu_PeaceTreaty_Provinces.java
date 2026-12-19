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

        // 1 & 2. Вкладки: Вороги / Союзники
        menuElements.add(new TabButton(isUkr ? "Вороги" : "Enemies", CFG.PADD, tPosY, halfW, tabH, activeTab == 0) {
            @Override
            public void actionElem(int iID) {
                if (activeTab != 0) {
                    activeTab = 0;
                    CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                    CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                }
            }
        });
        menuElements.add(new TabButton(isUkr ? "Союзники" : "Allies", CFG.PADD * 2 + halfW, tPosY, tempW - CFG.PADD * 3 - halfW, tabH, activeTab == 1) {
            @Override
            public void actionElem(int iID) {
                if (activeTab != 1) {
                    activeTab = 1;
                    CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                    CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                }
            }
        });
        tPosY += tabH + CFG.PADD;

        PeaceTreaty_Data pt = CFG.peaceTreatyData;
        final int playerCivID = (CFG.core != null && CFG.core.getPlayer(CFG.PLAYER_TURN_ID) != null)
                ? CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId() : -1;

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
        }

        if (pt != null && pt.peaceTreatyGD != null && playerCivID > 0) {
            List<PeaceTreaty_Demands> enemyDemands = playerIsDefender ? pt.peaceTreatyGD.civsDemandsAggressors : pt.peaceTreatyGD.civsDemandsDefenders;
            List<PeaceTreaty_Civs> enemyCivsData = playerIsDefender ? pt.peaceTreatyGD.civsDataAggressors : pt.peaceTreatyGD.civsDataDefenders;
            List<PeaceTreaty_Demands> allyDemands = playerIsDefender ? pt.peaceTreatyGD.civsDemandsDefenders : pt.peaceTreatyGD.civsDemandsAggressors;
            List<PeaceTreaty_Civs> allyCivsData = playerIsDefender ? pt.peaceTreatyGD.civsDataDefenders : pt.peaceTreatyGD.civsDataAggressors;

            if (activeTab == 0) {
                for (int i = 0; i < enemyDemands.size(); i++) {
                    PeaceTreaty_Demands enemyD = enemyDemands.get(i);
                    if (enemyD == null || enemyD.iCivID <= 0) continue;
                    final int enemyCivID = enemyD.iCivID;
                    int totalVP = (i < enemyCivsData.size() && enemyCivsData.get(i) != null)
                            ? enemyCivsData.get(i).getVictoryPointsTotal() : 0;

                    // Ванільний заголовок країни з прапором і зіркою рахунку
                    menuElements.add(new Button_PeaceTreaty_Demands_TakeAll(enemyCivID, 0, tPosY, tempW - CFG.BUTTON_W, elemH, true));
                    menuElements.add(new Button_PeaceTreaty_Demands_TakeAll_VicPoints(enemyCivID, totalVP, tempW - CFG.BUTTON_W, tPosY, CFG.BUTTON_W, elemH, true));
                    tPosY += elemH;

                    // Стандартні вимоги миру
                    menuElements.add(new Button_PeaceTreaty_Demands_Vassalize(enemyCivID, playerCivID, 0, tPosY, tempW, elemH, true));
                    tPosY += elemH;

                    menuElements.add(new Button_PeaceTreaty_Demands_WarReparations(enemyCivID, playerCivID, 0, tPosY, tempW, elemH, false));
                    tPosY += elemH;

                    menuElements.add(new Button_PeaceTreaty_Demands_Government(enemyCivID, playerCivID, 0, tPosY, tempW, elemH, true));
                    tPosY += elemH;

                    menuElements.add(new Button_PeaceTreaty_Demands_Religion(enemyCivID, playerCivID, 0, tPosY, tempW, elemH, false));
                    tPosY += elemH;

                    boolean rowAlt = true;
                    // Ванільне виділення народів + незалежне звільнення (50% ціни, перемикається)
                    if (enemyD.lReleasableCivs != null) {
                        for (int r = 0; r < enemyD.lReleasableCivs.size(); r++) {
                            final PeaceTreaty_ReleaseableVassals rv = enemyD.lReleasableCivs.get(r);
                            if (rv == null || rv.iCivID <= 0 || rv.iCivID == enemyCivID) continue;
                            menuElements.add(new Button_PeaceTreaty_Demands_ReleaseVassal(enemyCivID, rv.iCivID, playerCivID, rv.getScoreValue(), 0, tPosY, tempW, elemH, rowAlt));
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

                    // Існуючі васали цього ворога
                    for (int v = 1; v < CFG.core.getCivsSize(); v++) {
                        if (CFG.core.getCiv(v) == null || CFG.core.getCiv(v).getNumOfProvs() <= 0) continue;
                        if (CFG.core.getCiv(v).getPuppetOfCiv() != enemyCivID) continue;
                        final int vassalID = v;
                        String vName = CFG.core.getCiv(v).getCivName();
                        final boolean queued = PeaceTreaty_Data.isPendingFreeVassal(vassalID);
                        final int freeCost = Math.max(2, pt.getVassalization_Cost(vassalID) / 2);
                        final int takeCost = Math.max(4, pt.getVassalization_Cost(vassalID));

                        menuElements.add(new CompactRowButton(
                                vassalID,
                                (queued ? "✓ " : "") + (isUkr ? "Звільнити: " : "Free: ") + vName,
                                "" + freeCost,
                                0, tPosY, tempW, elemH,
                                rowAlt,
                                queued || pt.getCivVictoryPointsLeftPublic(playerCivID) >= freeCost,
                                CFG.COLOR_GOLD,
                                isUkr ? "Звільнити васала ворога на волю (не ваш васал). Натисніть ще раз, щоб скасувати."
                                      : "Free enemy's vassal into independence. Click again to cancel."
                        ) {
                            @Override
                            public void actionElem(int iID) {
                                if (PeaceTreaty_Data.isPendingFreeVassal(vassalID)) {
                                    PeaceTreaty_Data.cancelFreeVassal(vassalID);
                                    CFG.peaceTreatyData.adjustCivVictoryPoints(playerCivID, freeCost);
                                } else {
                                    if (CFG.peaceTreatyData.getCivVictoryPointsLeftPublic(playerCivID) < freeCost) return;
                                    CFG.peaceTreatyData.adjustCivVictoryPoints(playerCivID, -freeCost);
                                    PeaceTreaty_Data.queueFreeVassal(vassalID, enemyCivID, playerCivID);
                                }
                                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                                CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                            }
                        });
                        tPosY += elemH;
                        rowAlt = !rowAlt;

                        menuElements.add(new CompactRowButton(
                                vassalID,
                                (queued ? "✓ " : "") + (isUkr ? "Васалом: " : "Vassal: ") + vName,
                                "" + takeCost,
                                0, tPosY, tempW, elemH,
                                rowAlt,
                                !queued && pt.getCivVictoryPointsLeftPublic(playerCivID) >= takeCost,
                                CFG.COLOR_TEXT_NUM_OF_PROVINCES,
                                isUkr ? "Перевести васала ворога під ваш протекторат."
                                      : "Transfer enemy's vassal under your overlordship."
                        ) {
                            @Override
                            public void actionElem(int iID) {
                                if (PeaceTreaty_Data.isPendingFreeVassal(vassalID)) return;
                                if (CFG.peaceTreatyData.getCivVictoryPointsLeftPublic(playerCivID) < takeCost) return;
                                CFG.peaceTreatyData.adjustCivVictoryPoints(playerCivID, -takeCost);
                                PeaceTreaty_Data.queueTransferVassal(vassalID, enemyCivID, playerCivID);
                                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                                CFG.menus.rebuildInGame_PeaceTreaty_Scores();
                                CFG.menus.rebuildInGame_PeaceTreaty_Provinces();
                            }
                        });
                        tPosY += elemH;
                        rowAlt = !rowAlt;
                    }

                    // Повернути ядра третім країнам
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
                                (isUkr ? "Ядра: " : "Cores: ") + cName + " (" + coreProvs.size() + ")",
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
                }
            } else {
                // ВКЛАДКА 2: СОЮЗНИКИ (передача ворожих земель союзникам)
                for (int i = 0; i < allyDemands.size(); i++) {
                    PeaceTreaty_Demands allyD = allyDemands.get(i);
                    if (allyD == null || allyD.iCivID <= 0) continue;
                    final int allyCivID = allyD.iCivID;
                    int totalVP = (i < allyCivsData.size() && allyCivsData.get(i) != null)
                            ? allyCivsData.get(i).getVictoryPointsTotal() : 0;

                    menuElements.add(new Button_PeaceTreaty_Demands_TakeAll(allyCivID, 0, tPosY, tempW - CFG.BUTTON_W, elemH, true));
                    menuElements.add(new Button_PeaceTreaty_Demands_TakeAll_VicPoints(allyCivID, totalVP, tempW - CFG.BUTTON_W, tPosY, CFG.BUTTON_W, elemH, true));
                    tPosY += elemH;

                    for (int j = 0; j < allyD.lDemands.size(); j++) {
                        int pID = allyD.lDemands.get(j);
                        menuElements.add(new Button_PeaceTreaty_Demands_Province(pID, 0, tPosY, tempW, elemH, (j % 2 == 0)));
                        tPosY += elemH;
                    }

                    final List<Integer> allyCores = new ArrayList<Integer>();
                    int allyCost = 0;
                    for (int k = 0; k < pt.provsLeftToTake.size(); k++) {
                        int pID = pt.provsLeftToTake.get(k);
                        if (pID < 0 || pID >= pt.drawProvOwners.size() || CFG.core.getProv(pID) == null) continue;
                        if (pt.drawProvOwners.get(pID).isTaken > 0) continue;
                        int tOwn = CFG.core.getProv(pID).getTrueOwnerOfProv();
                        if (!pt.isOpposingSide(playerCivID, tOwn)) continue;
                        if (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(allyCivID)) {
                            allyCores.add(pID);
                            allyCost += pt.drawProvOwners.get(pID).iProvinceValue;
                        }
                    }
                    if (!allyCores.isEmpty()) {
                        String aName = CFG.core.getCiv(allyCivID).getCivName();
                        menuElements.add(new CompactRowButton(
                                allyCivID,
                                (isUkr ? "Нац. землі: " : "Cores: ") + aName + " (" + allyCores.size() + ")",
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
            age.of.civilizations2.jakowski.lukasz.War_GameData war = CFG.core.getWar(warID);
            int minTurns = GameValues.gvPeaceTreaty.AI_PEACE_TREATY_ACCEPTED_WAR_TURNS;
            int warAge = GameCalendar.TURNID - war.getWarTurnID();
            float capThreshold = 1.0f - GameValues.gvCapitulation.ACCEPT_PEACE_OFFER_IF_WAR_SCORE_OVER;
            int unitCost = Math.max(1, GameValues.gvArmyRecruit.COST_OF_RECRUIT_ARMY_GOLD_PER_UNIT);

            long defPow = 0L;
            long aggPow = 0L;
            for (int i = 0; i < pt.peaceTreatyGD.civsDemandsDefenders.size(); i++) {
                int cID = ((PeaceTreaty_Demands)pt.peaceTreatyGD.civsDemandsDefenders.get(i)).iCivID;
                if (cID > 0 && CFG.core.getCiv(cID) != null) {
                    defPow += Math.max(0L, CFG.core.getCiv(cID).getGold()) / unitCost
                            + CFG.core.getCiv(cID).getNumberOfUnits()
                            + CFG.core.getCiv(cID).getNumOfProvs();
                }
            }
            for (int i = 0; i < pt.peaceTreatyGD.civsDemandsAggressors.size(); i++) {
                int cID = ((PeaceTreaty_Demands)pt.peaceTreatyGD.civsDemandsAggressors.get(i)).iCivID;
                if (cID > 0 && CFG.core.getCiv(cID) != null) {
                    aggPow += Math.max(0L, CFG.core.getCiv(cID).getGold()) / unitCost
                            + CFG.core.getCiv(cID).getNumberOfUnits()
                            + CFG.core.getCiv(cID).getNumOfProvs();
                }
            }
            long enemyPow = playerIsDefender ? aggPow : defPow;
            long playerPow = playerIsDefender ? defPow : aggPow;

            if (warAge > minTurns) {
                return new PeaceForecast(true,
                        isUkr ? ("✓ Ворог ПРИЙМЕ мир (" + warAge + " х.)") : ("✓ Enemy ACCEPTS (" + warAge + "t)"),
                        isUkr ? "Війна триває понад 39 ходів — ворог підпише мир у межах ваших очок перемоги."
                              : "War lasted over 39 turns — enemy will accept any valid treaty within your victory points.");
            }

            List<PeaceTreaty_Demands> enemyDemands = playerIsDefender ? pt.peaceTreatyGD.civsDemandsAggressors : pt.peaceTreatyGD.civsDemandsDefenders;
            boolean allAccept = true;
            boolean hasRev = false;
            for (PeaceTreaty_Demands ed : enemyDemands) {
                if (ed == null || ed.iCivID <= 0 || CFG.core.getCiv(ed.iCivID) == null) continue;
                if (CFG.core.getCiv(ed.iCivID).getIsPlayer()) continue;
                if (CFG.ideologiesMgr.getIdeologyID(CFG.core.getCiv(ed.iCivID).getIdeology()).REVOLUTIONARY) {
                    hasRev = true;
                    allAccept = false;
                }
                if (CFG.core.getCiv(ed.iCivID).getNumOfProvs() > 0) {
                    float powerMod = GameValues.gvPeaceTreaty.AI_PEACE_TREATY_POWER_RIGHT_MODIFIER;
                    if ((double)enemyPow > (double)playerPow * powerMod) {
                        allAccept = false;
                    }
                }
            }

            int enemyLeaderID = playerIsDefender
                    ? (war.getAggressorsSize() > 0 ? war.getAggressorID(0).getCivID() : -1)
                    : (war.getDefendersSize() > 0 ? war.getDefenderID(0).getCivID() : -1);
            boolean leaderOccupied75 = false;
            if (enemyLeaderID > 0 && CFG.core.getCiv(enemyLeaderID) != null) {
                int trueCount = 0;
                for (int p = 0; p < CFG.core.getProvinSize(); p++) {
                    if (CFG.core.getProv(p) != null && CFG.core.getProv(p).getTrueOwnerOfProv() == enemyLeaderID) trueCount++;
                }
                if (trueCount > 0 && ((float)CFG.core.getCiv(enemyLeaderID).getNumOfProvs() / (float)trueCount) <= capThreshold) {
                    leaderOccupied75 = true;
                }
            }

            if (hasRev) {
                return new PeaceForecast(false,
                        isUkr ? "✕ Повстанці не йдуть на мир" : "✕ Rebels refuse peace",
                        isUkr ? "Революційні держави ігнорують мирні пропозиції — потрібна повна перемога."
                              : "Revolutionary states ignore peace offers — full victory required.");
            }
            if (allAccept || leaderOccupied75) {
                return new PeaceForecast(true,
                        isUkr ? "✓ Ворог ПРИЙМЕ мир!" : "✓ Enemy WILL ACCEPT!",
                        isUkr ? "Перевага сил або 75%+ окупації лідера — ворог прийме договір."
                              : "Power advantage or 75%+ leader occupation — enemy will accept.");
            }

            int turnsLeft = Math.max(1, (minTurns + 1) - warAge);
            return new PeaceForecast(false,
                    isUkr ? ("✕ Відхилить (ще " + turnsLeft + " х. / 75% окуп.)")
                          : ("✕ May refuse (" + turnsLeft + "t / 75% occ.)"),
                    isUkr ? "Щоб ворог прийняв мир: протримайте війну ще " + turnsLeft + " х., окупуйте 75%+ лідера або переважте за силою."
                          : "For peace: wait " + turnsLeft + " turns, occupy 75%+ of leader, or outmatch military power.");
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
        this.getMenuElem(iID).actionElem(iID);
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
