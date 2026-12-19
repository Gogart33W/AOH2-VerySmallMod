package age.of.civilizations2.jakowski.lukasz.Menus.PeaceTreaty;

import age.of.civilizations2.jakowski.lukasz.Button.Button_Casualties;
import age.of.civilizations2.jakowski.lukasz.Button.Game.Button_Game;
import age.of.civilizations2.jakowski.lukasz.Button.MenuElemUI;
import age.of.civilizations2.jakowski.lukasz.Button.Peace.Button_PeaceTreaty;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Demands;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.IMGManager;
import age.of.civilizations2.jakowski.lukasz.Images;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.MEHover_2E;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Space;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Text;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Text_Big;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_v2;
import age.of.civilizations2.jakowski.lukasz.Menus.PeaceTreaty.Response.Menu_PeaceTreaty_Response;
import age.of.civilizations2.jakowski.lukasz.Render;
import age.of.civilizations2.jakowski.lukasz.Renderer;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import age.of.civilizations2.jakowski.lukasz.TextB.Text;
import age.of.civilizations2.jakowski.lukasz.View;
import age.of.civilizations2.jakowski.lukasz.Z_Other.DialogType;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;
import java.util.List;

public class Menu_PeaceTreaty extends Menu {
    public static int WAR_ID = 0;
    private String sScore = "";
    private int iScoreWidth = 0;

    private List<String> formableTags = new ArrayList<String>();
    private int selectedFormableIdx = 0;
    private int idFormableTakeBtn = -1;
    private int idFormableNextBtn = -1;
    private int idExtraBtn = -1;
    private int idNegotiateBtn = -1;

    public Menu_PeaceTreaty() {
        for (int i = 0; i < CFG.core.getProvinSize(); i++) {
            CFG.core.getProv(i).getArmyObject(0).updateArmyWidth(CFG.peaceTreatyData.drawProvOwners.get(i).iProvinceValue);
        }

        List<MenuElemUI> menuElements = new ArrayList<MenuElemUI>();
        int topH = Math.max(
                CFG.BUTTON_H * 4 / 5,
                Math.max(
                        IMGManager.getIMG(Images.flagDiplomacyOver).getHeight() + CFG.PADD * 4,
                        (CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD) * 2 + CFG.PADD
                )
        );

        // 0: Top Banner
        menuElements.add(new Button_PeaceTreaty(CFG.lang.get("PeaceNegotiations"), WAR_ID, 0, 0, CFG.GAMEWIDTH, topH, true, false) {
            @Override
            public void buildElemHover() {
                // Keep default hover or minimal info
            }
        });

        // 1: Back (bottom-left)
        menuElements.add(new Text(null, -1, 0, 0, CFG.BUTTON_W, IMGManager.getIMG(Images.topBar).getHeight()) {
            @Override
            public int getPosY() {
                return CFG.GAMEHEIGHT - this.getHeightE();
            }

            @Override
            public int getWidthE() {
                return Math.max(CFG.BUTTON_W + CFG.BUTTON_W / 2, this.getTextWidthU() + CFG.PADD * 4);
            }

            @Override
            public int getSFXElem() {
                return SFXManager.SFX_CLICK2;
            }
        });

        // 2: Casualties
        int casH = Math.max(CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 4, CFG.CIV_FLAG_HEIGHT + CFG.PADD * 2);
        menuElements.add(new Button_Casualties(
                WAR_ID,
                0,
                CFG.GAMEHEIGHT - IMGManager.getIMG(Images.topBar).getHeight() - CFG.PADD - casH,
                CFG.CIV_INFO_MENU_WIDTH * 3 / 4,
                casH,
                true
        ));

        // 3: Send Demands (bottom-right)
        menuElements.add(new Text(null, -1, 0, 0, CFG.BUTTON_W, IMGManager.getIMG(Images.topBar).getHeight()) {
            @Override
            public int getPosXE() {
                return CFG.GAMEWIDTH - this.getWidthE();
            }

            @Override
            public int getPosY() {
                return CFG.GAMEHEIGHT - this.getHeightE();
            }

            @Override
            public int getWidthE() {
                return Math.max(CFG.BUTTON_W + CFG.BUTTON_W / 2, this.getTextWidthU() + CFG.PADD * 4);
            }

            @Override
            public int getSFXElem() {
                return SFXManager.SFX_CLICK3;
            }
        });

        // 4 & 5: Кнопка "Взяти провінції для формування..." (якщо у мирному договорі є потрібні провінції)
        try {
            int playerCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
            this.formableTags = CFG.peaceTreatyData.getAvailableFormableTags(playerCivID);
            if (!this.formableTags.isEmpty()) {
                boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                String fTag = this.formableTags.get(0);
                String fName = CFG.lang.getCiv(fTag);
                String btnTxt = (isUkr ? "Для формування: " : "Formable: ") + fName
                        + (this.formableTags.size() > 1 ? (" (1/" + this.formableTags.size() + ")") : "");
                int btnW = Math.min(CFG.BUTTON_W * 3, Math.max(CFG.BUTTON_W * 2, CFG.GAMEWIDTH / 4));
                int nextW = (this.formableTags.size() > 1) ? CFG.BUTTON_H : 0;
                int totalW = btnW + (nextW > 0 ? (nextW + CFG.PADD) : 0);
                int startX = CFG.GAMEWIDTH / 2 - totalW / 2;
                int btnY = CFG.GAMEHEIGHT - CFG.BUTTON_H - CFG.PADD;

                menuElements.add(new Button_Game(btnTxt, -1, startX, btnY, btnW) {
                    @Override
                    public void buildElemHover() {
                        boolean ukr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                        ArrayList<MEHover_2E> nElements = new ArrayList<MEHover_2E>();
                        ArrayList<ME_Hover_2Type> nData = new ArrayList<ME_Hover_2Type>();
                        String activeTag = formableTags.get(selectedFormableIdx % formableTags.size());
                        nData.add(new ME_Hover_2Type_Text_Big((ukr ? "Взяти землі для: " : "Take provinces for: ") + CFG.lang.getCiv(activeTag), CFG.COLOR_HOVER_TITLE));
                        nElements.add(new MEHover_2E(nData));
                        nData.clear();
                        nData.add(new ME_Hover_2Type_Space());
                        nElements.add(new MEHover_2E(nData));
                        nData.clear();
                        nData.add(new ME_Hover_2Type_Text(ukr
                                ? "Натисніть, щоб автоматично виділити всі доступні провінції для формування цієї держави!"
                                : "Click to select all available provinces needed to form this civilization!", CFG.COLOR_POSITIVE));
                        nElements.add(new MEHover_2E(nData));
                        nData.clear();
                        this.menuElemHover = new ME_Hover_v2(nElements);
                    }
                });
                this.idFormableTakeBtn = menuElements.size() - 1;

                if (this.formableTags.size() > 1) {
                    menuElements.add(new Button_Game(">", -1, startX + btnW + CFG.PADD, btnY, nextW) {
                        @Override
                        public void buildElemHover() {
                            boolean ukr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                            ArrayList<MEHover_2E> nElements = new ArrayList<MEHover_2E>();
                            ArrayList<ME_Hover_2Type> nData = new ArrayList<ME_Hover_2Type>();
                            nData.add(new ME_Hover_2Type_Text(
                                    ukr ? "Наступна доступна для формування держава (" + ((selectedFormableIdx % formableTags.size()) + 1) + "/" + formableTags.size() + ")"
                                        : "Next available formable civilization (" + ((selectedFormableIdx % formableTags.size()) + 1) + "/" + formableTags.size() + ")",
                                    CFG.COLOR_HOVER_TITLE
                            ));
                            nElements.add(new MEHover_2E(nData));
                            this.menuElemHover = new ME_Hover_v2(nElements);
                        }
                    });
                    this.idFormableNextBtn = menuElements.size() - 1;
                }
            }
        } catch (Exception ignored) {
        }

        // Кнопки додаткових умов миру (звільнення / ядра) та переговорів (торг / контрпропозиція) — зліва зверху, щоб не перекривати панель вимог праворуч
        try {
            boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
            int topBtnY = topH + CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 3;
            int topBtnW = Math.min(CFG.BUTTON_W * 2, Math.max(CFG.BUTTON_W + CFG.BUTTON_W / 2, CFG.GAMEWIDTH / 6));
            int extraX = CFG.PADD * 2;
            menuElements.add(new Button_Game(isUkr ? "Звільнення / Ядра" : "Liberate / Cores", -1, extraX, topBtnY, topBtnW) {
                @Override
                public void buildElemHover() {
                    boolean ukr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                    ArrayList<MEHover_2E> nElements = new ArrayList<MEHover_2E>();
                    ArrayList<ME_Hover_2Type> nData = new ArrayList<ME_Hover_2Type>();
                    nData.add(new ME_Hover_2Type_Text(
                            ukr ? "Звільнити народ як незалежну державу (у 2р. дешевше), розірвати чужий васалітет або повернути ядра."
                                : "Liberate independent states (50% cost), free enemy vassals, or return third-party cores.",
                            CFG.COLOR_HOVER_TITLE
                    ));
                    nElements.add(new MEHover_2E(nData));
                    this.menuElemHover = new ME_Hover_v2(nElements);
                }
            });
            this.idExtraBtn = menuElements.size() - 1;

            int negX = extraX + topBtnW + CFG.PADD;
            menuElements.add(new Button_Game(isUkr ? "Переговори / Торг" : "Negotiate / Counter", -1, negX, topBtnY, topBtnW) {
                @Override
                public void buildElemHover() {
                    boolean ukr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                    ArrayList<MEHover_2E> nElements = new ArrayList<MEHover_2E>();
                    ArrayList<ME_Hover_2Type> nData = new ArrayList<ME_Hover_2Type>();
                    nData.add(new ME_Hover_2Type_Text(
                            ukr ? "Перевірити готовність ворога прийняти умови або отримати його зустрічну компромісну пропозицію."
                                : "Check enemy willingness or receive their realistic counter-proposal.",
                            CFG.COLOR_HOVER_TITLE
                    ));
                    nElements.add(new MEHover_2E(nData));
                    this.menuElemHover = new ME_Hover_v2(nElements);
                }
            });
            this.idNegotiateBtn = menuElements.size() - 1;
        } catch (Exception ignored) {
        }

        this.initMenu(null, 0, 0, CFG.GAMEWIDTH, CFG.GAMEHEIGHT, menuElements);

        try {
            if (CFG.core != null && CFG.core.getPlayer(CFG.PLAYER_TURN_ID) != null) {
                int playerCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
                if (playerCivID > 0 && playerCivID < CFG.core.getCivsSize() && CFG.core.getCiv(playerCivID) != null) {
                    int capID = CFG.core.getCiv(playerCivID).getCapitalProvID();
                    String capName = (capID >= 0 && CFG.core.getProv(capID) != null) ? CFG.core.getProv(capID).getName() : "";
                    this.sScore = GameCalendar.getCurrDate() + (capName.isEmpty() ? "" : (" - " + capName));
                    CFG.glyphLay.setText(CFG.fontMain.get(0), this.sScore);
                    this.iScoreWidth = (int)CFG.glyphLay.width;
                }
            }
        } catch (Exception ex) {
            this.sScore = "";
            this.iScoreWidth = 0;
        }

        this.updateLang();
        if (age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Data.lastTreatyExpandedAlliance) {
            age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Data.lastTreatyExpandedAlliance = false;
            try {
                boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                CFG.toastM.addM(
                        isUkr ? "Сепаратний мир заборонено: переговори ведуться з усім альянсом!" : "Separate peace is forbidden: negotiating with the entire alliance!",
                        CFG.COLOR_GOLD
                );
                CFG.toastM.setTimeInView(4000);
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void updateLang() {
        this.getMenuElem(1).setTextE(CFG.lang.get("Back"));
        this.getMenuElem(3).setTextE(CFG.lang.get("SendDemands"));
    }

    @Override
    public void draw(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean sliderMenuIsActive) {
        oSB.setColor(new Color(0.0f, 0.0f, 0.0f, 0.45f));
        IMGManager.getIMG(Images.gradient).drawO(oSB, iTranslateX, -IMGManager.getIMG(Images.gradient).getHeight() + iTranslateY, CFG.GAMEWIDTH, CFG.BUTTON_H / 2);
        IMGManager.getIMG(Images.gradient).drawO(oSB, iTranslateX, CFG.GAMEHEIGHT - IMGManager.getIMG(Images.gradient).getHeight() + iTranslateY, CFG.GAMEWIDTH, CFG.BUTTON_H / 2, false, true);
        oSB.setColor(Color.WHITE);

        int topBarH = IMGManager.getIMG(Images.topBar).getHeight();
        IMGManager.getIMG(Images.topBar).draw2(oSB, this.getMenuElem(1).getPosXE() + iTranslateX, this.getMenuElem(1).getPosY() + iTranslateY, CFG.PADD * 3 + this.getMenuElem(1).getWidthE(), topBarH, true, true);
        if (this.getMenuElem(1).getIsHovered()) {
            IMGManager.getIMG(Images.topBar).draw2(oSB, this.getMenuElem(1).getPosXE() + iTranslateX, this.getMenuElem(1).getPosY() + iTranslateY, CFG.PADD * 3 + this.getMenuElem(1).getWidthE(), topBarH, true, true);
        }

        IMGManager.getIMG(Images.topBar).draw2(oSB, this.getMenuElem(3).getPosXE() - CFG.PADD * 3 + iTranslateX, this.getMenuElem(3).getPosY() + iTranslateY, CFG.PADD * 3 + this.getMenuElem(3).getWidthE(), topBarH, false, true);
        if (this.getMenuElem(3).getIsHovered()) {
            IMGManager.getIMG(Images.topBar).draw2(oSB, this.getMenuElem(3).getPosXE() - CFG.PADD * 3 + iTranslateX, this.getMenuElem(3).getPosY() + iTranslateY, CFG.PADD * 3 + this.getMenuElem(3).getWidthE(), topBarH, false, true);
        }

        if (!this.sScore.isEmpty()) {
            oSB.setColor(new Color(CFG.COLOR_GRADIENT_DARK_BLUE.r, CFG.COLOR_GRADIENT_DARK_BLUE.g, CFG.COLOR_GRADIENT_DARK_BLUE.b, 0.55f));
            int barY = this.getMenuElem(0).getPosY() + this.getMenuElem(0).getHeightE() + iTranslateY;
            IMGManager.getIMG(Images.gradient).draw(oSB, iTranslateX, barY, CFG.GAMEWIDTH, CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 2);
            oSB.setColor(Color.WHITE);
            Renderer.drawTextWithShadow(oSB, 0, this.sScore, CFG.GAMEWIDTH / 2 - this.iScoreWidth / 2 + iTranslateX, barY + CFG.PADD, CFG.COLOR_TEXT_NUM_OF_PROVINCES);
        }

        super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
    }

    @Override
    public final void actionEL(int iID) {
        if (iID == 0) {
            Menu_PeaceTreaty_Response.DRAW_TREATY_PROVINCES = !Menu_PeaceTreaty_Response.DRAW_TREATY_PROVINCES;
            Render.updateRenderer();
            for (int i = 0; i < CFG.core.getProvinSize(); i++) {
                if (Menu_PeaceTreaty_Response.DRAW_TREATY_PROVINCES) {
                    CFG.core.getProv(i).getArmyObject(0).updateArmyWidth(CFG.peaceTreatyData.drawProvOwners.get(i).iProvinceValue);
                } else {
                    CFG.core.getProv(i).getArmyObject(0).updateArmyWidth_Just(i);
                }
            }
            return;
        }
        if (iID == 1) {
            boolean hasDemands = false;
            for (int i = 0; i < CFG.peaceTreatyData.peaceTreatyGD.civsDemandsDefenders.size(); i++) {
                if (!((PeaceTreaty_Demands)CFG.peaceTreatyData.peaceTreatyGD.civsDemandsDefenders.get(i)).lDemands.isEmpty()) {
                    hasDemands = true;
                    break;
                }
            }
            if (!hasDemands) {
                for (int i = 0; i < CFG.peaceTreatyData.peaceTreatyGD.civsDemandsAggressors.size(); i++) {
                    if (!((PeaceTreaty_Demands)CFG.peaceTreatyData.peaceTreatyGD.civsDemandsAggressors.get(i)).lDemands.isEmpty()) {
                        hasDemands = true;
                        break;
                    }
                }
            }
            if (hasDemands) {
                CFG.setDialogType(DialogType.PEACE_TREATY_BACK_ARE_YOU_SURE);
            } else {
                this.onBackPressed();
            }
            return;
        }
        if (iID == 3) {
            this.getMenuElem(iID).setCheckboxSt(!this.getMenuElem(iID).getCheckboxSt());
            CFG.setDialogType(DialogType.SEND_DEMANDS);
            return;
        }
        if (this.idFormableTakeBtn >= 0 && iID == this.idFormableTakeBtn && !this.formableTags.isEmpty()) {
            int playerCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
            String fTag = this.formableTags.get(this.selectedFormableIdx % this.formableTags.size());
            int taken = CFG.peaceTreatyData.takeFormableProvinces(playerCivID, fTag);
            boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
            String fName = CFG.lang.getCiv(fTag);
            if (taken > 0) {
                CFG.toastM.addM(isUkr ? ("Виділено " + taken + " пров. для формування: " + fName) : ("Selected " + taken + " prov. to form: " + fName), CFG.COLOR_POSITIVE);
            } else {
                CFG.toastM.addM(isUkr ? "Недостатньо очок перемоги або провінції вже вибрано!" : "Not enough victory points or provinces already selected!", CFG.COLOR_GOLD);
            }
            CFG.toastM.setTimeInView(3500);
            return;
        }
        if (this.idFormableNextBtn >= 0 && iID == this.idFormableNextBtn && this.formableTags.size() > 1) {
            this.selectedFormableIdx = (this.selectedFormableIdx + 1) % this.formableTags.size();
            String fTag = this.formableTags.get(this.selectedFormableIdx);
            boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
            this.getMenuElem(this.idFormableTakeBtn).setTextE((isUkr ? "Для формування: " : "Formable: ") + CFG.lang.getCiv(fTag) + " (" + (this.selectedFormableIdx + 1) + "/" + this.formableTags.size() + ")");
            this.getMenuElem(this.idFormableTakeBtn).buildElemHover();
            return;
        }
        if (this.idExtraBtn >= 0 && iID == this.idExtraBtn) {
            Menu_PeaceTreaty_Extra.toggle();
            return;
        }
        if (this.idNegotiateBtn >= 0 && iID == this.idNegotiateBtn) {
            this.runNegotiationCounterOffer();
        }
    }

    private void runNegotiationCounterOffer() {
        try {
            if (CFG.peaceTreatyData == null || CFG.core == null || CFG.core.getPlayer(CFG.PLAYER_TURN_ID) == null) return;
            int playerCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
            boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));

            // Збираємо всі провінції, які гравець зараз вимагає
            List<Integer> demanded = new ArrayList<Integer>();
            int occupiedDemandedCost = 0;
            int unoccupiedDemandedCost = 0;
            for (int p = 0; p < CFG.peaceTreatyData.drawProvOwners.size(); p++) {
                if (CFG.peaceTreatyData.drawProvOwners.get(p).isTaken == playerCivID
                        && CFG.peaceTreatyData.drawProvOwners.get(p).iCivID == playerCivID) {
                    demanded.add(p);
                    int val = CFG.peaceTreatyData.drawProvOwners.get(p).iProvinceValue;
                    if (CFG.core.getProv(p) != null && CFG.core.getProv(p).isOccupied()) {
                        occupiedDemandedCost += val;
                    } else {
                        unoccupiedDemandedCost += val;
                    }
                }
            }
            int vpLeft = CFG.peaceTreatyData.getCivVictoryPointsLeftPublic(playerCivID);
            int maxWilling = occupiedDemandedCost + vpLeft + (int)Math.round(occupiedDemandedCost * 0.25);
            int effectiveCost = occupiedDemandedCost + (int)Math.round(unoccupiedDemandedCost * 1.35);

            if (effectiveCost <= maxWilling) {
                CFG.toastM.addM(
                        isUkr ? "Ворог готовий прийняти ці умови! Натисніть «Надіслати вимоги»."
                              : "Enemy is willing to accept these terms! You can send demands.",
                        CFG.COLOR_POSITIVE
                );
                CFG.toastM.setTimeInView(3800);
                return;
            }

            // Ворог пропонує компроміс: знімає надлишкові неокуповані вимоги до прийнятного порогу
            int trimmed = 0;
            for (int i = demanded.size() - 1; i >= 0 && effectiveCost > maxWilling; i--) {
                int pID = demanded.get(i);
                if (CFG.core.getProv(pID) != null && !CFG.core.getProv(pID).isOccupied()) {
                    int val = CFG.peaceTreatyData.drawProvOwners.get(pID).iProvinceValue;
                    if (CFG.peaceTreatyData.takeProvince(pID, playerCivID, playerCivID)) {
                        effectiveCost -= (int)Math.round(val * 1.35);
                        trimmed++;
                    }
                }
            }
            CFG.menus.rebuildInGame_PeaceTreaty_Scores();
            CFG.toastM.addM(
                    isUkr ? ("Зустрічна пропозиція ворога: прибрано " + trimmed + " неокупованих пров. — тепер компроміс досяжний.")
                          : ("Enemy counter-offer: trimmed " + trimmed + " unoccupied prov. to reach a compromise."),
                    CFG.COLOR_GOLD
            );
            CFG.toastM.setTimeInView(4500);
        } catch (Exception ignored) {
        }
    }

    @Override
    public final void onBackPressed() {
        backToInGame();
    }

    public static final void backToInGame() {
        CFG.menus.setMenuID(View.eINGAME);
        for (int i = 0; i < CFG.core.getProvinSize(); i++) {
            CFG.core.getProv(i).getArmyObject(0).updateArmyWidth_Just(i);
        }
        CFG.core.checkProvinceActionMenu();
        CFG.map.getMpB().updateWorldMap_Shaders();
        CFG.mapModesManager.setActiveMapModeID(CFG.core.getPlayer(CFG.PLAYER_TURN_ID).iACTIVE_VIEW_MODE);
    }
}
