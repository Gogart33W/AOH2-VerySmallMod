package age.of.civilizations2.jakowski.lukasz.Menus.Formable;

import age.of.civilizations2.jakowski.lukasz.Button.Button_FormCivTitle;
import age.of.civilizations2.jakowski.lukasz.Button.Button_TodayPartOf_Population;
import age.of.civilizations2.jakowski.lukasz.Button.Game.Button_Game;
import age.of.civilizations2.jakowski.lukasz.Button.MenuElemUI;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Files.FileManager;
import age.of.civilizations2.jakowski.lukasz.GameValues.GameValues;
import age.of.civilizations2.jakowski.lukasz.IMGManager;
import age.of.civilizations2.jakowski.lukasz.Image;
import age.of.civilizations2.jakowski.lukasz.Images;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.MEHover_2E;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Image;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Space;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Text;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_2Type_Text_Big;
import age.of.civilizations2.jakowski.lukasz.MenuE_HoverP.ME_Hover_v2;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalManager;
import age.of.civilizations2.jakowski.lukasz.Province;
import age.of.civilizations2.jakowski.lukasz.Render;
import age.of.civilizations2.jakowski.lukasz.RenderProvince;
import age.of.civilizations2.jakowski.lukasz.Renderer;
import age.of.civilizations2.jakowski.lukasz.Touch;
import age.of.civilizations2.jakowski.lukasz.View;
import age.of.civilizations2.jakowski.lukasz.Z_Other.DialogType;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;
import java.util.List;

/**
 * Menu_InGame_FormableCiv_Provinces - меню формування нової держави,
 * яке також зараховує провінції, контрольовані васалами гравця.
 */
public class Menu_InGame_FormableCiv_Provinces extends Menu {
    public static Image lFlag = null;
    private final int cachedPlayerCivID;

    public Menu_InGame_FormableCiv_Provinces() {
        List<MenuElemUI> menuElements = new ArrayList<MenuElemUI>();
        final int playerCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
        this.cachedPlayerCivID = playerCivID;
        final String formTag = CFG.formableCivs_GameData.getFormableCivTag();
        boolean canFormNow = VassalManager.canFormCivWithVassals(playerCivID, formTag, false);

        int titleH = Math.max(
                CFG.BUTTON_H * 4 / 5,
                Math.max(
                        IMGManager.getIMG(Images.flagDiplomacyOver).getHeight() + CFG.PADD * 4,
                        (CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD) * 2 + CFG.PADD
                )
        );

        menuElements.add(new Button_FormCivTitle(
                CFG.lang.get("FormX", CFG.lang.getCiv(formTag)),
                0,
                0,
                CFG.GAMEWIDTH,
                titleH,
                true,
                canFormNow
        ) {
            @Override
            public void drawTextE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive) {
                super.drawTextE(oSB, iTranslateX, iTranslateY, isActive);
                int flagX = this.getPosXE() + (this.getWidthE() - this.getTextWidthU()) / 2 - IMGManager.getIMG(Images.flagDiplomacyOver).getWidth() - CFG.PADD + iTranslateX;
                int flagY = this.getPosY() + this.getHeightE() / 2 - IMGManager.getIMG(Images.flagDiplomacyOver).getHeight() / 2 + iTranslateY;
                if (Menu_InGame_FormableCiv_Provinces.lFlag != null) {
                    oSB.setShader(Renderer.shaderAlpha);
                    Menu_InGame_FormableCiv_Provinces.lFlag.getTexture().bind(1);
                    Gdx.gl.glActiveTexture(33984);
                    IMGManager.getIMG(Images.flagDiplomacyMask).drawO(oSB, flagX + IMGManager.getIMG(Images.flagDiplomacyOver).getWidth() / 2 - IMGManager.getIMG(Images.flagDiplomacyMask).getWidth() / 2, flagY + IMGManager.getIMG(Images.flagDiplomacyOver).getHeight() / 2 - IMGManager.getIMG(Images.flagDiplomacyMask).getHeight() / 2);
                    oSB.flush();
                    oSB.setShader(null);
                }
                IMGManager.getIMG(Images.flagDiplomacyOver).drawO(oSB, flagX, flagY);
            }

            @Override
            public void buildElemHover() {
                try {
                    int pCiv = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
                    String fTag = CFG.formableCivs_GameData.getFormableCivTag();
                    boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                    int controlled = VassalManager.countFormableProvincesWithVassals(pCiv);
                    int required = CFG.ownAllProvinces_FormableCiv_NumOfProvinces(pCiv);
                    boolean ownAll = VassalManager.ownAllProvincesWithVassals(pCiv);

                    ArrayList<MEHover_2E> nElements = new ArrayList<MEHover_2E>();
                    ArrayList<ME_Hover_2Type> nData = new ArrayList<ME_Hover_2Type>();

                    nData.add(new ME_Hover_2Type_Text_Big(CFG.lang.get("FormX", CFG.lang.getCiv(fTag)), CFG.COLOR_HOVER_TITLE));
                    nElements.add(new MEHover_2E(nData));
                    nData.clear();

                    nData.add(new ME_Hover_2Type_Space());
                    nElements.add(new MEHover_2E(nData));
                    nData.clear();

                    nData.add(new ME_Hover_2Type_Image(ownAll ? Images.iconTrue : Images.iconFalse));
                    nData.add(new ME_Hover_2Type_Text((isUkr ? "Провінції (ваші + васали + союзники): " : "Provinces (yours + vassals + allies): ") + controlled + " / " + required, ownAll ? CFG.COLOR_POSITIVE : CFG.COLOR_NEGATIVE_2));
                    nElements.add(new MEHover_2E(nData));
                    nData.clear();

                    boolean atPeace = CFG.core.isAtPeace(pCiv);
                    nData.add(new ME_Hover_2Type_Image(atPeace ? Images.iconTrue : Images.iconFalse));
                    nData.add(new ME_Hover_2Type_Text(CFG.lang.get("AtPeace")));
                    nElements.add(new MEHover_2E(nData));
                    nData.clear();

                    boolean hasGold = CFG.core.getCiv(pCiv).getGold() >= (long)GameValues.gvFormCiv.COST_OF_FORM_CIVILIZATION_GOLD;
                    nData.add(new ME_Hover_2Type_Image(hasGold ? Images.iconTrue : Images.iconFalse));
                    nData.add(new ME_Hover_2Type_Text(CFG.lang.get("Cost") + ": " + GameValues.gvFormCiv.COST_OF_FORM_CIVILIZATION_GOLD));
                    nData.add(new ME_Hover_2Type_Image(Images.topGold, CFG.PADD, 0));
                    nElements.add(new MEHover_2E(nData));
                    nData.clear();

                    boolean hasDiplo = CFG.core.getCiv(pCiv).getDiploPoints() >= GameValues.gvFormCiv.COST_OF_FORM_CIVILIZATION_DIPLOMACY_POINTS;
                    nData.add(new ME_Hover_2Type_Image(hasDiplo ? Images.iconTrue : Images.iconFalse));
                    nData.add(new ME_Hover_2Type_Text(CFG.lang.get("DiplomacyPoints") + ": " + CFG.getPrecision2((float)GameValues.gvFormCiv.COST_OF_FORM_CIVILIZATION_DIPLOMACY_POINTS / 10.0f, 10)));
                    nData.add(new ME_Hover_2Type_Image(Images.topDiplomacyPoints, CFG.PADD, 0));
                    nElements.add(new MEHover_2E(nData));
                    nData.clear();

                    boolean notExists = CFG.doesNotExists_FormableCiv(fTag);
                    nData.add(new ME_Hover_2Type_Image(notExists ? Images.iconTrue : Images.iconFalse));
                    nData.add(new ME_Hover_2Type_Text(CFG.lang.get("XDoesNotExist", CFG.lang.getCiv(fTag))));
                    nElements.add(new MEHover_2E(nData));
                    nData.clear();

                    this.menuElemHover = new ME_Hover_v2(nElements);
                } catch (Exception ignored) {
                    this.menuElemHover = null;
                }
            }
        });

        menuElements.add(new Button_Game(null, -1, CFG.PADD, CFG.GAMEHEIGHT - CFG.BUTTON_H - CFG.PADD, CFG.BUTTON_W + CFG.BUTTON_W / 2));

        menuElements.add(new Button_Game(null, -1, CFG.PADD * 2 + CFG.BUTTON_W + CFG.BUTTON_W / 2, CFG.GAMEHEIGHT - CFG.BUTTON_H - CFG.PADD, CFG.BUTTON_W) {
            @Override
            public void drawTextE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive) {
                if (this.getIsHovered()) {
                    oSB.setColor(new Color(1.0f, 1.0f, 1.0f, 0.75f));
                }
                IMGManager.getIMG(Images.wikipedia).drawO(oSB, this.getPosXE() + this.getWidthE() / 2 - IMGManager.getIMG(Images.wikipedia).getWidth() / 2 + iTranslateX, this.getPosY() + this.getHeightE() / 2 - IMGManager.getIMG(Images.wikipedia).getHeight() / 2 + iTranslateY);
                oSB.setColor(Color.WHITE);
            }

            @Override
            public void buildElemHover() {
                try {
                    ArrayList<MEHover_2E> nElements = new ArrayList<MEHover_2E>();
                    ArrayList<ME_Hover_2Type> nData = new ArrayList<ME_Hover_2Type>();
                    nData.add(new ME_Hover_2Type_Text(CFG.lang.get("Wiki") + ": "));
                    nData.add(new ME_Hover_2Type_Text(CFG.lang.getCiv(CFG.formableCivs_GameData.getFormableCivTag()), CFG.COLOR_HOVER_TITLE));
                    nData.add(new ME_Hover_2Type_Image(Images.wikipedia, CFG.PADD, 0));
                    nElements.add(new MEHover_2E(nData));
                    nData.clear();
                    this.menuElemHover = new ME_Hover_v2(nElements);
                } catch (IndexOutOfBoundsException ex) {
                    this.menuElemHover = null;
                }
            }
        });

        int totalPop = 0;
        for (int i = 0; i < CFG.formableCivs_GameData.getProvincesSize(); i++) {
            int pID = CFG.formableCivs_GameData.getProvinceID(i);
            if (pID >= 0 && CFG.core.getProv(pID) != null) {
                totalPop += CFG.core.getProv(pID).getPop().getPops();
            }
        }
        int popBoxH = Math.max(CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 4, CFG.CIV_FLAG_HEIGHT + CFG.PADD * 2);
        menuElements.add(new Button_TodayPartOf_Population(
                "" + CFG.getNumberWthSpaces("" + totalPop),
                CFG.getPercentageOld(totalPop, CFG.core.countWorld_Population(), 4),
                0,
                CFG.GAMEHEIGHT - CFG.BUTTON_H - CFG.PADD * 3 - popBoxH,
                CFG.CIV_INFO_MENU_WIDTH * 3 / 4,
                popBoxH,
                true
        ));

        // Індекс 4: Тумблер поглинання провінцій васалів при формуванні держави
        boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
        String absorbLbl = isUkr
                ? (VassalManager.absorbVassalProvsOnForm ? "УВІМК.: Забрати пров. васалів" : "ВИМК.: Забрати пров. васалів")
                : (VassalManager.absorbVassalProvsOnForm ? "ON: Absorb Vassal Prov." : "OFF: Absorb Vassal Prov.");
        int toggleX = CFG.PADD * 3 + CFG.BUTTON_W * 2 + CFG.BUTTON_W / 2;
        int toggleW = Math.max(CFG.BUTTON_W * 2, CFG.CIV_INFO_MENU_WIDTH);
        menuElements.add(new Button_Game(absorbLbl, -1, toggleX, CFG.GAMEHEIGHT - CFG.BUTTON_H - CFG.PADD, toggleW) {
            @Override
            public Color getColorE(boolean isActive) {
                return VassalManager.absorbVassalProvsOnForm ? CFG.COLOR_TEXT_GREEN : super.getColorE(isActive);
            }

            @Override
            public void buildElemHover() {
                boolean ukr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                ArrayList<MEHover_2E> nElements = new ArrayList<MEHover_2E>();
                ArrayList<ME_Hover_2Type> nData = new ArrayList<ME_Hover_2Type>();
                nData.add(new ME_Hover_2Type_Text_Big(ukr ? "Приєднання земель васалів при формуванні" : "Absorb Vassal Provinces on Form", CFG.COLOR_HOVER_TITLE));
                nElements.add(new MEHover_2E(nData));
                nData.clear();
                nData.add(new ME_Hover_2Type_Space());
                nElements.add(new MEHover_2E(nData));
                nData.clear();
                nData.add(new ME_Hover_2Type_Text(ukr
                        ? (VassalManager.absorbVassalProvsOnForm
                            ? "УВІМК.: потрібні провінції васалів перейдуть під вас (землі союзників завжди лишаються в них)."
                            : "ВИМК.: держава сформується, а васали й союзники збережуть свої землі.")
                        : (VassalManager.absorbVassalProvsOnForm
                            ? "ON: required vassal provinces are absorbed (ally provinces always stay with allies)."
                            : "OFF: vassals and allies keep their provinces while you form the state."),
                        VassalManager.absorbVassalProvsOnForm ? CFG.COLOR_POSITIVE : CFG.COLOR_GOLD));
                nElements.add(new MEHover_2E(nData));
                nData.clear();
                this.menuElemHover = new ME_Hover_v2(nElements);
            }
        });

        this.initMenu(null, 0, 0, CFG.GAMEWIDTH, CFG.GAMEHEIGHT, menuElements);
        this.updateLang();
        this.loadFlag(formTag);
        this.ensureVassalMapOverlay(playerCivID);
    }

    private void ensureVassalMapOverlay(final int pCivID) {
        try {
            java.lang.reflect.Field f = Render.class.getDeclaredField("oRenderer");
            f.setAccessible(true);
            final Object orig = f.get(null);
            if (orig == null || java.lang.reflect.Proxy.isProxyClass(orig.getClass())) {
                return;
            }
            Class<?> rendererIface = Class.forName("age.of.civilizations2.jakowski.lukasz.Render$Renderer");
            Object proxy = java.lang.reflect.Proxy.newProxyInstance(
                    rendererIface.getClassLoader(),
                    new Class<?>[] { rendererIface },
                    new java.lang.reflect.InvocationHandler() {
                        @Override
                        public Object invoke(Object p, java.lang.reflect.Method method, Object[] args) throws Throwable {
                            Object res = method.invoke(orig, args);
                            if ("drawRenderer".equals(method.getName()) && args != null && args.length == 1 && args[0] instanceof SpriteBatch) {
                                drawVassalProvincesGreen((SpriteBatch) args[0], pCivID);
                            }
                            return res;
                        }
                    }
            );
            f.set(null, proxy);
        } catch (Throwable ignored) {
        }
    }

    private static void drawVassalProvincesGreen(SpriteBatch oSB, int pCivID) {
        try {
            if (CFG.formableCivs_GameData == null || CFG.core == null) return;
            float alpha = CFG.settingsGD.PROV_ALPHA / 255.0f * 0.85f;
            int size = CFG.formableCivs_GameData.getProvincesSize();
            boolean checkFog = (CFG.FOG_OF_WAR == 2);
            boolean drewAny = false;

            // Зеленим — провінції ваших васалів
            oSB.setColor(new Color(0.18f, 0.72f, 0.28f, alpha));
            for (int i = 0; i < size; i++) {
                int pID = CFG.formableCivs_GameData.getProvinceID(i);
                if (pID < 0) continue;
                Province prov = CFG.core.getProv(pID);
                if (prov == null || prov.getWastelandLvl() >= 0) continue;
                if (checkFog && !CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getMetProv(pID)) continue;
                int owner = prov.getCivId();
                if (owner != pCivID && owner > 0 && owner < CFG.core.getCivsSize()
                        && CFG.core.getCiv(owner).getPuppetOfCiv() == pCivID) {
                    prov.drawLandProv(oSB);
                    drewAny = true;
                }
            }

            // Синім — провінції ваших союзників (залишаються в союзників, але зараховуються для формування)
            oSB.setColor(new Color(0.18f, 0.58f, 0.96f, alpha));
            for (int i = 0; i < size; i++) {
                int pID = CFG.formableCivs_GameData.getProvinceID(i);
                if (pID < 0) continue;
                Province prov = CFG.core.getProv(pID);
                if (prov == null || prov.getWastelandLvl() >= 0) continue;
                if (checkFog && !CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getMetProv(pID)) continue;
                int owner = prov.getCivId();
                if (owner != pCivID && owner > 0 && owner < CFG.core.getCivsSize()
                        && CFG.core.getCiv(owner).getPuppetOfCiv() != pCivID
                        && (CFG.core.getCivsInAlliance(pCivID, owner) || CFG.core.getCivsAreAllied(pCivID, owner))) {
                    prov.drawLandProv(oSB);
                    drewAny = true;
                }
            }

            if (drewAny) {
                RenderProvince.drawProvincesBorder_NextPlayer(oSB);
            }
            oSB.setColor(Color.WHITE);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void updateLang() {
        this.getMenuElem(1).setTextE(CFG.lang.get("Back"));
    }

    @Override
    public void draw(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean sliderMenuIsActive) {
        this.ensureVassalMapOverlay(this.cachedPlayerCivID);
        oSB.setColor(new Color(0.0f, 0.0f, 0.0f, 0.45f));
        IMGManager.getIMG(Images.gradient).draw(oSB, iTranslateX, -IMGManager.getIMG(Images.gradient).getHeight() + iTranslateY, CFG.GAMEWIDTH, CFG.BUTTON_H / 2 + CFG.PADD);
        oSB.setColor(Color.WHITE);
        super.draw(oSB, iTranslateX, iTranslateY, sliderMenuIsActive);
    }

    @Override
    public final void actionEL(int iID) {
        switch (iID) {
            case 0: {
                synchronized (age.of.civilizations2.jakowski.lukasz.Menus.Empire.AIGoalManager.FORMABLE_DATA_LOCK) {
                    try {
                        int pCiv = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
                        if (CFG.formableCivs_GameData == null) break;
                        String fTag = CFG.formableCivs_GameData.getFormableCivTag();
                        if (CFG.canFormACiv(pCiv, fTag, false) && !VassalManager.absorbVassalProvsOnForm) {
                            CFG.setDialogType(DialogType.FORM_A_CIV);
                        } else if (VassalManager.canFormCivWithVassals(pCiv, fTag, false)) {
                            if (VassalManager.formCivWithVassals(pCiv)) {
                                this.onBackPressed();
                            }
                        } else if (!VassalManager.ownAllProvincesWithVassals(pCiv)) {
                            CFG.map.getMpC().centerToProvID(CFG.formableCivs_GameData.getCapitalProvinceID());
                        }
                    } catch (Exception ignored) {
                    }
                }
                break;
            }
            case 1: {
                this.onBackPressed();
                break;
            }
            case 2: {
                if (CFG.formableCivs_GameData != null) {
                    CFG.EDITOR_ACTIVE_GAMEDATA_TAG = CFG.formableCivs_GameData.getFormableCivTag();
                    CFG.setDialogType(DialogType.GO_TO_WIKI);
                }
                break;
            }
            case 4: {
                VassalManager.absorbVassalProvsOnForm = !VassalManager.absorbVassalProvsOnForm;
                boolean ukr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                String lbl = ukr
                        ? (VassalManager.absorbVassalProvsOnForm ? "[ВКЛ] Забрати пров. васалів" : "[ВИКЛ] Забрати пров. васалів")
                        : (VassalManager.absorbVassalProvsOnForm ? "[ON] Absorb Vassal Prov." : "[OFF] Absorb Vassal Prov.");
                this.getMenuElem(4).setTextE(lbl);
                this.getMenuElem(4).buildElemHover();
                this.getMenuElem(0).buildElemHover();
                break;
            }
        }
    }

    @Override
    public final void onBackPressed() {
        this.disposeFlag();
        CFG.formableCivs_GameData = null;
        try {
            age.of.civilizations2.jakowski.lukasz.Render.updateRenderer();
        } catch (Throwable ignored) {
        }
        CFG.menus.setMenuID(View.eINGAME);
        CFG.core.setActiveProvID(CFG.core.getPlayer(CFG.PLAYER_TURN_ID).iBefore_ActiveProvince);
        CFG.core.checkProvinceActionMenu();
        CFG.map.getMpB().updateWorldMap_Shaders();
        CFG.mapModesManager.setActiveMapModeID(CFG.core.getPlayer(CFG.PLAYER_TURN_ID).iACTIVE_VIEW_MODE);
    }

    @Override
    public void onMenuPressed() {
        this.onBackPressed();
    }

    private final void loadFlag(String tag) {
        this.disposeFlag();
        try {
            if (FileManager.loadFile("game/flagsXH/" + tag + ".png").exists()) {
                lFlag = new Image(new Texture(FileManager.loadFile("game/flagsXH/" + tag + ".png")), Texture.TextureFilter.Linear);
            } else if (FileManager.loadFile("game/flagsXH/" + CFG.ideologiesMgr.getRealTag(tag) + ".png").exists()) {
                lFlag = new Image(new Texture(FileManager.loadFile("game/flagsXH/" + CFG.ideologiesMgr.getRealTag(tag) + ".png")), Texture.TextureFilter.Linear);
            } else if (FileManager.loadFile("game/flagsH/" + tag + ".png").exists()) {
                lFlag = new Image(new Texture(FileManager.loadFile("game/flagsH/" + tag + ".png")), Texture.TextureFilter.Linear);
            } else if (FileManager.loadFile("game/flagsH/" + CFG.ideologiesMgr.getRealTag(tag) + ".png").exists()) {
                lFlag = new Image(new Texture(FileManager.loadFile("game/flagsH/" + CFG.ideologiesMgr.getRealTag(tag) + ".png")), Texture.TextureFilter.Linear);
            } else if (FileManager.loadFile("game/flags/" + tag + ".png").exists()) {
                lFlag = new Image(new Texture(FileManager.loadFile("game/flags/" + tag + ".png")), Texture.TextureFilter.Linear);
            } else if (FileManager.loadFile("game/flags/" + CFG.ideologiesMgr.getRealTag(tag) + ".png").exists()) {
                lFlag = new Image(new Texture(FileManager.loadFile("game/flags/" + CFG.ideologiesMgr.getRealTag(tag) + ".png")), Texture.TextureFilter.Linear);
            }
        } catch (Exception ignored) {
        }
    }

    private final void disposeFlag() {
        if (lFlag != null) {
            lFlag.getTexture().dispose();
            lFlag = null;
        }
    }
}
