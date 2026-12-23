package age.of.civilizations2.jakowski.lukasz.tests.m3;

import age.of.civilizations2.jakowski.lukasz.Button.MenuElemUI;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Civilization;
import age.of.civilizations2.jakowski.lukasz.Core.Core;
import age.of.civilizations2.jakowski.lukasz.Files.FileManager;
import age.of.civilizations2.jakowski.lukasz.GameAction;
import age.of.civilizations2.jakowski.lukasz.IMGManager;
import age.of.civilizations2.jakowski.lukasz.Image;
import age.of.civilizations2.jakowski.lukasz.Images;
import age.of.civilizations2.jakowski.lukasz.LangManager;
import age.of.civilizations2.jakowski.lukasz.Map;
import age.of.civilizations2.jakowski.lukasz.MapScale;
import age.of.civilizations2.jakowski.lukasz.MapScroll;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.MenuManager;
import age.of.civilizations2.jakowski.lukasz.Menus.Options.Menu_SwitchCountry;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.Menu_InGame_VassalManager;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalMapOverlay;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalReorgManager;
import age.of.civilizations2.jakowski.lukasz.Menus.ZRest.Menu_InGame_2;
import age.of.civilizations2.jakowski.lukasz.Player;
import age.of.civilizations2.jakowski.lukasz.Province;
import age.of.civilizations2.jakowski.lukasz.Province_Army;
import age.of.civilizations2.jakowski.lukasz.RTS;
import age.of.civilizations2.jakowski.lukasz.Save.Province_Save_GD;
import age.of.civilizations2.jakowski.lukasz.Save.Save_Civ_GameData;
import age.of.civilizations2.jakowski.lukasz.Touch;
import age.of.civilizations2.jakowski.lukasz.TouchManager;
import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Files;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.GdxNativesLoader;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Standalone headless UI layout & integration verification test for Milestone M3:
 * - Multi-resolution bounds, overlap, text overflow & glyph safety for Menu_InGame_VassalManager
 *   across {962,725}, {1280,720}, {1366,768}, {1920,1080} (0 vassals, 2 vassals, 25 vassals, UA & EN, all tabs)
 * - Dynamic menu registration & ID uniqueness, SPECTATOR_MODE guard, SwitchCountry teardown
 * - Menu_InGame_2 top bar elem 16 bounds & zero overlap with date/speed elements even at 962x725
 * - Touch.actionUp -> VassalMapOverlay -> Menu_InGame_VassalManager listener & UI actions
 */
public class MenuVassalLayoutTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean cond) {
        if (cond) {
            passed++;
        } else {
            failed++;
            System.err.println("FAIL: " + name);
        }
    }

    private static void checkEquals(String name, Object expected, Object actual) {
        boolean eq = (expected == null) ? (actual == null) : expected.equals(actual);
        if (eq) {
            passed++;
        } else {
            failed++;
            System.err.println("FAIL: " + name + " | expected=" + expected + " actual=" + actual);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T allocateInstance(Class<T> cls) throws Exception {
        Class<?> unsafeCls = Class.forName("sun.misc.Unsafe");
        Field f = unsafeCls.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Object unsafe = f.get(null);
        Method m = unsafeCls.getMethod("allocateInstance", Class.class);
        return (T) m.invoke(unsafe, cls);
    }

    private static void setField(Class<?> cls, Object target, String name, Object val) throws Exception {
        Field f = cls.getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, val);
    }

    private static Object getField(Class<?> cls, Object target, String name) throws Exception {
        Field f = cls.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    private static void initHeadlessGdx() {
        GdxNativesLoader.load();
        if (Gdx.files == null) {
            Gdx.files = new Lwjgl3Files();
        }
        if (Gdx.gl == null) {
            GL20 mockGL = (GL20) Proxy.newProxyInstance(
                    GL20.class.getClassLoader(),
                    new Class<?>[] { GL20.class },
                    new InvocationHandler() {
                        @Override
                        public Object invoke(Object proxy, Method method, Object[] args) {
                            Class<?> rt = method.getReturnType();
                            if (rt.equals(int.class)) return 1;
                            if (rt.equals(boolean.class)) return false;
                            if (rt.equals(float.class)) return 0.0f;
                            if (rt.equals(long.class)) return 0L;
                            if (rt.equals(String.class)) return "";
                            return null;
                        }
                    }
            );
            Gdx.gl = mockGL;
            Gdx.gl20 = mockGL;
        }
        if (Gdx.graphics == null) {
            Graphics mockGraphics = (Graphics) Proxy.newProxyInstance(
                    Graphics.class.getClassLoader(),
                    new Class<?>[] { Graphics.class },
                    new InvocationHandler() {
                        @Override
                        public Object invoke(Object proxy, Method method, Object[] args) {
                            Class<?> rt = method.getReturnType();
                            if (rt.equals(int.class)) return 1280;
                            if (rt.equals(boolean.class)) return false;
                            if (rt.equals(float.class)) return 1.0f;
                            if (rt.equals(long.class)) return 0L;
                            if (rt.equals(String.class)) return "";
                            return null;
                        }
                    }
            );
            Gdx.graphics = mockGraphics;
        }
        if (Gdx.app == null) {
            Application mockApp = (Application) Proxy.newProxyInstance(
                    Application.class.getClassLoader(),
                    new Class<?>[] { Application.class },
                    new InvocationHandler() {
                        @Override
                        public Object invoke(Object proxy, Method method, Object[] args) {
                            if ("getType".equals(method.getName())) {
                                return Application.ApplicationType.Desktop;
                            }
                            Class<?> rt = method.getReturnType();
                            if (rt.equals(int.class)) return 0;
                            if (rt.equals(boolean.class)) return false;
                            if (rt.equals(float.class)) return 0.0f;
                            if (rt.equals(long.class)) return 0L;
                            if (rt.equals(String.class)) return "";
                            return null;
                        }
                    }
            );
            Gdx.app = mockApp;
        }
        FileManager.initLoadInterface();
    }

    private static Civilization makeCiv(int id, String tag, String name, int puppetOfCivID) throws Exception {
        Save_Civ_GameData gd = new Save_Civ_GameData();
        gd.sCivTag = tag;
        gd.sCivName = name;
        gd.puppetOfCivID = puppetOfCivID;
        gd.iR = 100;
        gd.iG = 140;
        gd.iB = 200;
        gd.warReparationsPay = new ArrayList<age.of.civilizations2.jakowski.lukasz.WarReparations>();
        gd.lWarReparationsGets = new ArrayList<age.of.civilizations2.jakowski.lukasz.WarReparations>();
        gd.loansTaken = new ArrayList<age.of.civilizations2.jakowski.lukasz.Civilizations.Loan_GameData>();
        gd.lLoansTakenFromCiv = new ArrayList<age.of.civilizations2.jakowski.lukasz.Civilizations.LoanCiv_GameData>();
        gd.civRivals = new ArrayList<age.of.civilizations2.jakowski.lukasz.AI.AI_Rival>();
        gd.lEvents_DecisionsTaken = new ArrayList<String>();
        gd.lRegroupArmy = new ArrayList<age.of.civilizations2.jakowski.lukasz.RegroupArmy.RegroupArmy>();
        gd.coloniesFounded = new ArrayList<age.of.civilizations2.jakowski.lukasz.Civilization_Colonies>();
        gd.civsToImproveRelationsWith = new ArrayList<age.of.civilizations2.jakowski.lukasz.AI.AI_ImproveRelations>();
        gd.nukesConstruction = new ArrayList<Integer>();
        gd.lHatedCivs = new ArrayList<age.of.civilizations2.jakowski.lukasz.Civilization_Hated_GameData>();
        gd.lHatedCivs_By = new ArrayList<Integer>();
        gd.sentMessages = new ArrayList<age.of.civilizations2.jakowski.lukasz.Civilization_SentMessages>();
        gd.lGifts_Received = new ArrayList<age.of.civilizations2.jakowski.lukasz.Civilizations.Civ_Gift_GameData>();
        gd.lSanctions = new ArrayList<age.of.civilizations2.jakowski.lukasz.Civilization_Sanctions>();
        gd.festivals = new ArrayList<age.of.civilizations2.jakowski.lukasz.CivTask>();
        gd.assimilates = new ArrayList<age.of.civilizations2.jakowski.lukasz.CivTask>();
        gd.investsEco = new ArrayList<age.of.civilizations2.jakowski.lukasz.CivInvest>();
        gd.investsDev = new ArrayList<age.of.civilizations2.jakowski.lukasz.CivInvest_Development>();
        gd.lConstructions = new ArrayList<age.of.civilizations2.jakowski.lukasz.Civilizations.Construction.BuildingsConstruction>();
        gd.bonusesCiv = new ArrayList<age.of.civilizations2.jakowski.lukasz.CivBonus_GameData>();
        gd.friendlyCivs = new ArrayList<age.of.civilizations2.jakowski.lukasz.Civilization_Friends_GameData>();
        gd.vassals = new ArrayList<age.of.civilizations2.jakowski.lukasz.Vassal_GameData>();
        gd.civDiploGD = new age.of.civilizations2.jakowski.lukasz.Civilization_Diplomacy_GameData();
        Civilization civ = new Civilization(gd, id);
        civ.setCivName(name);
        civ.civGD.puppetOfCivID = puppetOfCivID;
        return civ;
    }

    private static Province makeProvince(int id, String name, int ownerCivID, int bx, int by) throws Exception {
        Province p = allocateInstance(Province.class);
        setField(Province.class, p, "iProvinceID", Integer.valueOf(id));
        p.provGD = new Province_Save_GD();
        p.provGD.pops = new age.of.civilizations2.jakowski.lukasz.Province_Population();
        p.provGD.oProvinceCore = new age.of.civilizations2.jakowski.lukasz.Province_Core();
        p.provGD.oProvinceCore.addNewCore(ownerCivID, 1);
        p.provGD.armiesC = new java.util.concurrent.CopyOnWriteArrayList<Province_Army>();
        p.provGD.armiesC.add(new Province_Army(ownerCivID, 0, id));
        p.provGD.civsSize = 1;
        p.provGD.trueOwnerOfProvince = ownerCivID;
        p.provGD.wastelandLevel = -1;
        setField(Province.class, p, "provinceName", name);
        setField(Province.class, p, "sProvinceNameUpperCase", name.toUpperCase());
        setField(Province.class, p, "seaProvince", Boolean.FALSE);
        int bw = 40;
        setField(Province.class, p, "pointsX", Arrays.asList((short) bx, (short) (bx + bw), (short) (bx + bw), (short) bx));
        setField(Province.class, p, "pointsY", Arrays.asList((short) by, (short) by, (short) (by + bw), (short) (by + bw)));
        setField(Province.class, p, "pointsSize", Integer.valueOf(4));
        setField(Province.class, p, "miX", Integer.valueOf(bx));
        setField(Province.class, p, "maX", Integer.valueOf(bx + bw));
        setField(Province.class, p, "miY", Integer.valueOf(by));
        setField(Province.class, p, "maY", Integer.valueOf(by + bw));
        return p;
    }

    private static void setupWorld(int vassalCount) throws Exception {
        CFG.PADD = 5;
        CFG.DENSITY = 1.0f;
        CFG.BUTTON_H = 40;
        CFG.BUTTON_W = 100;
        CFG.TEXT_HEIGHT_DEFAULT = 16;
        CFG.GUI_SCALE = 2;
        CFG.SPECTATOR_MODE = false;
        CFG.PLAYER_TURN_ID = 0;
        CFG.toastM = null;
        CFG.SFXManager = null;
        CFG.map = null;

        if (CFG.ideologiesMgr == null) {
            CFG.ideologiesMgr = new age.of.civilizations2.jakowski.lukasz.IdeologiesManager();
            List<age.of.civilizations2.jakowski.lukasz.Ideology> ideos = new ArrayList<age.of.civilizations2.jakowski.lukasz.Ideology>();
            ideos.add(new age.of.civilizations2.jakowski.lukasz.Ideology("Monarchy", "", 0, 200, 180, 0.2f, 0.1f, 0, 0, 0,
                    0.5f, 0.5f, 1, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1, 1, 1, 1, 1,
                    1.0f, 0.0f, "MONARCHY", false, 0, "Monarchy"));
            setField(age.of.civilizations2.jakowski.lukasz.IdeologiesManager.class, CFG.ideologiesMgr, "lIdeologies", ideos);
        }
        if (CFG.religionManager == null) {
            age.of.civilizations2.jakowski.lukasz.ReligionManager rm = new age.of.civilizations2.jakowski.lukasz.ReligionManager();
            List<age.of.civilizations2.jakowski.lukasz.ReligionManager.Religion> rels = new ArrayList<age.of.civilizations2.jakowski.lukasz.ReligionManager.Religion>();
            age.of.civilizations2.jakowski.lukasz.ReligionManager.Religion r0 = new age.of.civilizations2.jakowski.lukasz.ReligionManager.Religion();
            r0.Name = "Orthodox";
            r0.Color = new float[] { 0.8f, 0.7f, 0.2f };
            rels.add(r0);
            rm.lReligions = rels;
            setField(age.of.civilizations2.jakowski.lukasz.ReligionManager.class, rm, "iReligionsSize", Integer.valueOf(rels.size()));
            CFG.religionManager = rm;
        }
        if (CFG.oAI == null) {
            CFG.oAI = new age.of.civilizations2.jakowski.lukasz.AI.AI();
        }

        Core core = new Core();
        CFG.core = core;
        setField(Core.class, core, "gameScenarios", new age.of.civilizations2.jakowski.lukasz.Game_Scenarios());

        List<Civilization> civs = new ArrayList<Civilization>();
        civs.add(makeCiv(0, "neu", "Neutral", 0));
        Civilization player = makeCiv(1, "ukr", "Ukraine", 1);
        civs.add(player);

        List<Province> provs = new ArrayList<Province>();
        // 4 player provinces (0..3)
        for (int i = 0; i < 4; i++) {
            int pID = provs.size();
            provs.add(makeProvince(pID, "PlayerProv" + i, 1, i * 50, 0));
            player.addProv_Just(pID);
        }
        setField(Civilization.class, player, "numOfProvinces", Integer.valueOf(4));
        player.setCapitalProvID(0);

        for (int v = 0; v < vassalCount; v++) {
            int vID = 2 + v;
            Civilization vas = makeCiv(vID, "v" + v, "VassalStateLongName_" + v, 1);
            int p1 = provs.size();
            provs.add(makeProvince(p1, "VasProv_" + v + "_A", vID, (v + 1) * 50, 100));
            vas.addProv_Just(p1);
            int p2 = provs.size();
            provs.add(makeProvince(p2, "VasProv_" + v + "_B", vID, (v + 1) * 50, 200));
            vas.addProv_Just(p2);
            setField(Civilization.class, vas, "numOfProvinces", Integer.valueOf(2));
            vas.setCapitalProvID(p1);
            civs.add(vas);
        }

        // Foreign civ
        int fID = civs.size();
        Civilization foreign = makeCiv(fID, "pol", "Poland", fID);
        int fp = provs.size();
        provs.add(makeProvince(fp, "Warsaw", fID, 500, 500));
        foreign.addProv_Just(fp);
        setField(Civilization.class, foreign, "numOfProvinces", Integer.valueOf(1));
        civs.add(foreign);

        setField(Core.class, core, "lCivs", civs);
        setField(Core.class, core, "iCivsSize", Integer.valueOf(civs.size()));
        setField(Core.class, core, "lProvs", provs);
        setField(Core.class, core, "iProvincesSize", Integer.valueOf(provs.size()));

        Player pl = allocateInstance(Player.class);
        pl.playerGD = new age.of.civilizations2.jakowski.lukasz.PlayerGD();
        pl.setCivId(1);
        List<Player> players = new ArrayList<Player>();
        players.add(pl);
        setField(Core.class, core, "lPlayers", players);
        setField(Core.class, core, "iPlayersSize", Integer.valueOf(1));
        pl.initFogOfWar();

        VassalMapOverlay.deactivate();
    }

    private static boolean containsForbiddenGlyph(String s) {
        if (s == null) return false;
        return s.indexOf('\u2713') >= 0 // ✓
                || s.indexOf('\u2715') >= 0 // ✕
                || s.indexOf('\u25BC') >= 0 // ▼
                || s.indexOf('\u25B6') >= 0 // ▶
                || s.indexOf('\u2192') >= 0; // →
    }

    private static void verifyMenuPanelLayout(Menu_InGame_VassalManager menu, int gw, int gh, String label) {
        int px = menu.getPosX();
        int py = menu.getPosY();
        int pw = menu.getWidthM();
        int ph = menu.getHeightM();

        check(label + " panelX >= 0", px >= 0);
        check(label + " panelY >= 0", py >= 0);
        check(label + " panel right <= gw", px + pw <= gw);
        check(label + " panel bottom <= gh", py + ph <= gh);

        // >= 60% unobstructed viewport check
        double widthRatio = (double) pw / (double) gw;
        double areaRatio = (double) (pw * ph) / (double) (gw * gh);
        check(label + " leaves >= 60% width free (" + String.format("%.2f", widthRatio) + ")", widthRatio <= 0.40);
        check(label + " leaves >= 60% area free (" + String.format("%.2f", areaRatio) + ")", areaRatio <= 0.40);

        int elemCount = menu.getMenuElemsSize();
        check(label + " has elements", elemCount > 0);
        int pad = Math.max(3, CFG.PADD);

        for (int i = 0; i < elemCount; i++) {
            MenuElemUI e = menu.getMenuElem(i);
            check(label + " no full-screen BUTTON_TRANSPARENT elem[" + i + "]",
                    !(e.typeOfMenuElemUI == MenuElemUI.TypeOfMenuElemUI.BUTTON_TRANSPARENT && e.getWidthE() >= gw - 20));

            int x1 = e.getPosXE();
            int y1 = e.getPosY();
            int w = e.getWidthE();
            int h = e.getHeightE();
            int x2 = x1 + w;
            int y2 = y1 + h;

            if (x1 < 0 || x2 > pw || y1 < 0 || y2 > ph) {
                failed++;
                System.err.println("FAIL: " + label + " elem[" + i + " '" + e.getTextE() + "'] out of panel bounds ["
                        + x1 + "," + y1 + "," + w + "," + h + "] in [0,0," + pw + "," + ph + "]");
            } else {
                passed++;
            }

            if (e.getTextE() != null && !e.getTextE().isEmpty()) {
                int tw = e.getTextWidthU();
                int maxTw = w - 8;
                if (tw > maxTw) {
                    failed++;
                    System.err.println("FAIL: " + label + " elem[" + i + " '" + e.getTextE() + "'] text overflow tw="
                            + tw + " > max=" + maxTw + " (w=" + w + ")");
                } else {
                    passed++;
                }
                check(label + " elem[" + i + "] no forbidden Unicode glyphs", !containsForbiddenGlyph(e.getTextE()));
            }
        }

        // Pairwise overlap check
        int overlaps = 0;
        for (int i = 0; i < elemCount; i++) {
            MenuElemUI e1 = menu.getMenuElem(i);
            int e1x1 = e1.getPosXE(), e1y1 = e1.getPosY(), e1x2 = e1x1 + e1.getWidthE(), e1y2 = e1y1 + e1.getHeightE();
            for (int j = i + 1; j < elemCount; j++) {
                MenuElemUI e2 = menu.getMenuElem(j);
                int e2x1 = e2.getPosXE(), e2y1 = e2.getPosY(), e2x2 = e2x1 + e2.getWidthE(), e2y2 = e2y1 + e2.getHeightE();
                boolean xo = Math.max(e1x1, e2x1) < Math.min(e1x2, e2x2);
                boolean yo = Math.max(e1y1, e2y1) < Math.min(e1y2, e2y2);
                if (xo && yo) {
                    overlaps++;
                    System.err.println("FAIL: " + label + " overlap between elem[" + i + " '" + e1.getTextE()
                            + "'] and elem[" + j + " '" + e2.getTextE() + "']");
                }
            }
        }
        checkEquals(label + " zero pairwise overlaps", Integer.valueOf(0), Integer.valueOf(overlaps));
    }

    private static void testMultiResolutionAndTabs() throws Exception {
        int[][] resList = new int[][] {
                {962, 725},
                {1280, 720},
                {1366, 768},
                {1920, 1080}
        };
        int[] vassalCounts = new int[] { 0, 2, 25 };

        LangManager enLang = new LangManager("");
        LangManager uaLang = new LangManager("ua");
        LangManager[] langs = new LangManager[] { enLang, uaLang };
        String[] langNames = new String[] { "EN", "UA" };

        for (int li = 0; li < langs.length; li++) {
            CFG.lang = langs[li];
            for (int vc : vassalCounts) {
                setupWorld(vc);
                CFG.lang = langs[li];
                for (int[] res : resList) {
                    CFG.GAMEWIDTH = res[0];
                    CFG.GAMEHEIGHT = res[1];

                    Menu_InGame_VassalManager menu = new Menu_InGame_VassalManager();

                    // Tab 0 (all 3 sub-modes)
                    menu.setActiveTab(Menu_InGame_VassalManager.TAB_TERRITORIES);
                    for (int sm = 0; sm <= 2; sm++) {
                        menu.setTerritorySubMode(sm);
                        verifyMenuPanelLayout(menu, res[0], res[1],
                                langNames[li] + " v=" + vc + " " + res[0] + "x" + res[1] + " Tab0_Sub" + sm);
                    }

                    // Tab 1 (Merge)
                    menu.setActiveTab(Menu_InGame_VassalManager.TAB_MERGE);
                    verifyMenuPanelLayout(menu, res[0], res[1],
                            langNames[li] + " v=" + vc + " " + res[0] + "x" + res[1] + " Tab1_Merge");

                    // Tab 2 (Actions & Create)
                    menu.setActiveTab(Menu_InGame_VassalManager.TAB_ACTIONS);
                    verifyMenuPanelLayout(menu, res[0], res[1],
                            langNames[li] + " v=" + vc + " " + res[0] + "x" + res[1] + " Tab2_Actions");
                }
            }
        }
        VassalMapOverlay.deactivate();
    }

    private static void setupFakeImagesForTopBar() throws Exception {
        Image iconImg = allocateInstance(Image.class);
        setField(Image.class, iconImg, "iWidth", Integer.valueOf(20));
        setField(Image.class, iconImg, "iHeight", Integer.valueOf(20));

        Image topBarImg = allocateInstance(Image.class);
        setField(Image.class, topBarImg, "iWidth", Integer.valueOf(512));
        setField(Image.class, topBarImg, "iHeight", Integer.valueOf(55));

        Image flagBgImg = allocateInstance(Image.class);
        setField(Image.class, flagBgImg, "iWidth", Integer.valueOf(155));
        setField(Image.class, flagBgImg, "iHeight", Integer.valueOf(105));

        Image flagFrameImg = allocateInstance(Image.class);
        setField(Image.class, flagFrameImg, "iWidth", Integer.valueOf(68));
        setField(Image.class, flagFrameImg, "iHeight", Integer.valueOf(44));

        List<Image> imgs = new ArrayList<Image>();
        for (int i = 0; i < 400; i++) {
            imgs.add(iconImg);
        }
        imgs.set(Images.topFlagBG, flagBgImg);
        imgs.set(Images.topBar, topBarImg);
        imgs.set(Images.topBar2, topBarImg);
        imgs.set(Images.topFlagFrame, flagFrameImg);
        IMGManager.images = imgs;
    }

    @SuppressWarnings("unchecked")
    private static MenuManager createMinimalMenuManager() throws Exception {
        MenuManager mm = allocateInstance(MenuManager.class);
        mm.IN_GAME_MENU = 0;
        Menu dialogMenu = new Menu() {};
        dialogMenu.setVisibleM(false);
        setField(MenuManager.class, mm, "dialogMenu", dialogMenu);
        setField(MenuManager.class, mm, "activeMenuID", Integer.valueOf(-1));
        setField(MenuManager.class, mm, "activeMenuElemeID", Integer.valueOf(-1));
        setField(MenuManager.class, mm, "FLAG_PAINTER", Integer.valueOf(-99));
        setField(MenuManager.class, mm, "colorPicker", allocateInstance(age.of.civilizations2.jakowski.lukasz.Z_Other.ColorPicker.ColorPicker_AoC.class));

        List<List<Menu>> menus = new ArrayList<List<Menu>>();
        menus.add(new ArrayList<Menu>());
        List<List<Integer>> orders = new ArrayList<List<Integer>>();
        orders.add(new ArrayList<Integer>());
        setField(MenuManager.class, mm, "menus", menus);
        setField(MenuManager.class, mm, "orderOfMenu", orders);
        setField(MenuManager.class, mm, "viewID", Integer.valueOf(0));
        // Add 3 pre-existing vanilla placeholder menus
        for (int i = 0; i < 3; i++) {
            Menu m = new Menu();
            m.setVisibleM(false);
            mm.addNewMenuToViewID(0, m);
        }
        return mm;
    }

    private static void testLifecycleMenuRegistrationAndSwitchCountry() throws Exception {
        setupWorld(2);
        CFG.lang = new LangManager("ua");
        CFG.GAMEWIDTH = 1280;
        CFG.GAMEHEIGHT = 720;

        MenuManager mm = createMinimalMenuManager();
        CFG.menus = mm;

        // Reset static menuID/instance via closeIfOpen + open
        Menu_InGame_VassalManager.closeIfOpen();

        // Spectator mode must block opening
        CFG.SPECTATOR_MODE = true;
        Menu_InGame_VassalManager.open();
        check("Spectator mode blocks open()", !Menu_InGame_VassalManager.isOpen());
        CFG.SPECTATOR_MODE = false;

        // Normal open
        Menu_InGame_VassalManager.open();
        check("open() makes menu visible", Menu_InGame_VassalManager.isOpen());
        int id = Menu_InGame_VassalManager.getMenuID();
        check("getMenuID() >= 3 (after vanilla placeholders)", id >= 3);
        check("VassalMapOverlay active after open()", VassalMapOverlay.isMapSelectionActive());

        // Check no menu ID collisions in CFG.menus
        @SuppressWarnings("unchecked")
        List<List<Menu>> allMenus = (List<List<Menu>>) getField(MenuManager.class, mm, "menus");
        List<Menu> inGameMenus = allMenus.get(mm.IN_GAME_MENU);
        Set<Integer> seenIdentity = new HashSet<Integer>();
        for (Menu m : inGameMenus) {
            seenIdentity.add(System.identityHashCode(m));
        }
        checkEquals("All menus in IN_GAME_MENU distinct", Integer.valueOf(inGameMenus.size()), Integer.valueOf(seenIdentity.size()));
        check("Registered menu at getMenuID() is Menu_InGame_VassalManager",
                inGameMenus.get(id) instanceof Menu_InGame_VassalManager);

        // openForVassal(3) focuses vassal 3
        Menu_InGame_VassalManager.openForVassal(3);
        check("openForVassal(3) isOpen", Menu_InGame_VassalManager.isOpen());
        checkEquals("openForVassal(3) sets overlay target 3", Integer.valueOf(3), Integer.valueOf(VassalMapOverlay.getTargetVassalID()));

        // closeIfOpen() deactivates overlay and hides menu
        Menu_InGame_VassalManager.closeIfOpen();
        check("closeIfOpen() hides menu", !Menu_InGame_VassalManager.isOpen());
        check("closeIfOpen() deactivates overlay", !VassalMapOverlay.isMapSelectionActive());

        // Re-open, then test Menu_SwitchCountry.switchToCiv closes it cleanly
        setupFakeImagesForTopBar();
        setupFakeFontsForTopBar();
        CFG.gameAction = allocateInstance(GameAction.class);
        setField(GameAction.class, CFG.gameAction, "battleReports", new ArrayList<Object>());
        CFG.gameUpdate = allocateInstance(age.of.civilizations2.jakowski.lukasz.Game.GameUpdate.class);
        if (CFG.gameAges == null) {
            CFG.gameAges = new age.of.civilizations2.jakowski.lukasz.GameAges();
        }
        if (CFG.mapModesManager == null) {
            CFG.mapModesManager = allocateInstance(age.of.civilizations2.jakowski.lukasz.MapA.Mode.MapModesManager.class);
            setField(age.of.civilizations2.jakowski.lukasz.MapA.Mode.MapModesManager.class, CFG.mapModesManager, "iActiveMapModeID", Integer.valueOf(-1));
        }
        if (CFG.terrainTypesManager == null) {
            CFG.terrainTypesManager = new age.of.civilizations2.jakowski.lukasz.TerrainTypesManager();
        }
        setupMinimalMap();
        Menu_InGame_2.initTopBox();
        allMenus.get(mm.IN_GAME_MENU).set(0, new Menu_InGame_2());
        Menu_InGame_VassalManager.open();
        check("Re-open succeeds", Menu_InGame_VassalManager.isOpen());
        Menu_SwitchCountry.switchToCiv(2);
        check("switchToCiv closes Menu_InGame_VassalManager", !Menu_InGame_VassalManager.isOpen());
        check("switchToCiv deactivates VassalMapOverlay", !VassalMapOverlay.isMapSelectionActive());
    }

    private static void setupMinimalMap() throws Exception {
        TouchManager touchMgr = allocateInstance(TouchManager.class);
        TouchManager.ExtraAction noopExtra = new TouchManager.ExtraAction() {
            @Override
            public void extraAction(int x, int y) {
            }
        };
        setField(TouchManager.class, touchMgr, "mAcUEA", noopExtra);
        setField(TouchManager.class, touchMgr, "mAxDEA", noopExtra);
        setField(TouchManager.class, touchMgr, "mpAMEAc", noopExtra);
        setField(TouchManager.class, touchMgr, "mAcUSAPEAc", noopExtra);
        setField(TouchManager.class, touchMgr, "enableScaling", Boolean.FALSE);
        Class<?> revIface = Class.forName("age.of.civilizations2.jakowski.lukasz.TouchManager$ReverseDirection");
        Object revStub = Proxy.newProxyInstance(
                revIface.getClassLoader(),
                new Class<?>[] { revIface },
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        return Integer.valueOf(0);
                    }
                }
        );
        setField(TouchManager.class, touchMgr, "revDirectionX", revStub);
        setField(TouchManager.class, touchMgr, "revDirectionY", revStub);

        MapScale mpS = new MapScale();
        setField(MapScale.class, mpS, "scaleMode", Boolean.FALSE);
        setField(MapScale.class, mpS, "fCurrScale", Float.valueOf(1.0f));

        Map map = allocateInstance(Map.class);
        setField(Map.class, map, "touchMgr", touchMgr);
        setField(Map.class, map, "mpS", mpS);
        setField(Map.class, map, "mpSl", new MapScroll());
        age.of.civilizations2.jakowski.lukasz.MapBG mpB = allocateInstance(age.of.civilizations2.jakowski.lukasz.MapBG.class);
        setField(age.of.civilizations2.jakowski.lukasz.MapBG.class, mpB, "iWidth", Integer.valueOf(2000));
        setField(age.of.civilizations2.jakowski.lukasz.MapBG.class, mpB, "iMinimapWidth", Integer.valueOf(200));
        setField(age.of.civilizations2.jakowski.lukasz.MapBG.class, mpB, "iMinimapHeight", Integer.valueOf(140));
        setField(Map.class, map, "mpB", mpB);
        setField(Map.class, map, "activeMapID", Integer.valueOf(0));
        setField(Map.class, map, "iMAP_SCALE", Arrays.asList(Integer.valueOf(1)));
        age.of.civilizations2.jakowski.lukasz.MapCoords mpC = new age.of.civilizations2.jakowski.lukasz.MapCoords();
        mpC.setDisableMovingMap(true);
        setField(Map.class, map, "mpC", mpC);
        CFG.map = map;
    }

    private static void setupFakeFontsForTopBar() throws Exception {
        com.badlogic.gdx.graphics.g2d.BitmapFont base = new com.badlogic.gdx.graphics.g2d.BitmapFont();
        final com.badlogic.gdx.graphics.g2d.BitmapFont.Glyph fallbackGlyph = new com.badlogic.gdx.graphics.g2d.BitmapFont.Glyph();
        fallbackGlyph.width = 8;
        fallbackGlyph.height = 14;
        fallbackGlyph.xadvance = 8;
        com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData baseData = base.getData();
        com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData customData = new com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData() {
            @Override
            public com.badlogic.gdx.graphics.g2d.BitmapFont.Glyph getGlyph(char ch) {
                com.badlogic.gdx.graphics.g2d.BitmapFont.Glyph g = baseData.getGlyph(ch);
                return (g != null) ? g : fallbackGlyph;
            }
        };
        customData.lineHeight = baseData.lineHeight;
        customData.capHeight = baseData.capHeight;
        customData.ascent = baseData.ascent;
        customData.descent = baseData.descent;
        customData.down = baseData.down;
        customData.spaceXadvance = baseData.spaceXadvance;
        com.badlogic.gdx.graphics.g2d.BitmapFont font = new com.badlogic.gdx.graphics.g2d.BitmapFont(customData, base.getRegion(), false);
        CFG.fontMain.clear();
        for (int i = 0; i < 6; i++) {
            CFG.fontMain.add(font);
        }
        CFG.fontArmy = font;
        CFG.FONT_BOLD = 0;
        CFG.FONT_BOLD_SMALL = 0;
        CFG.FONT_REGULAR_SMALL = 0;
    }

    private static void testMenuInGame2TopBarElem16() throws Exception {
        setupWorld(3);
        setupFakeImagesForTopBar();
        setupFakeFontsForTopBar();
        setupMinimalMap();
        CFG.gameAction = allocateInstance(GameAction.class);
        CFG.gameUpdate = allocateInstance(age.of.civilizations2.jakowski.lukasz.Game.GameUpdate.class);
        if (CFG.gameAges == null) {
            CFG.gameAges = new age.of.civilizations2.jakowski.lukasz.GameAges();
        }
        if (CFG.mapModesManager == null) {
            CFG.mapModesManager = allocateInstance(age.of.civilizations2.jakowski.lukasz.MapA.Mode.MapModesManager.class);
            setField(age.of.civilizations2.jakowski.lukasz.MapA.Mode.MapModesManager.class, CFG.mapModesManager, "iActiveMapModeID", Integer.valueOf(-1));
        }

        MenuManager mm = createMinimalMenuManager();
        CFG.menus = mm;

        int[][] resList = new int[][] {
                {962, 725},
                {1280, 720},
                {1366, 768},
                {1920, 1080}
        };
        LangManager enLang = new LangManager("");
        LangManager uaLang = new LangManager("ua");
        LangManager[] langs = new LangManager[] { enLang, uaLang };
        String[] langNames = new String[] { "EN", "UA" };
        // RTS.isEnabled() is true when Core.getPlayersSize() == 1
        boolean[] rtsStates = new boolean[] { false, true };

        for (boolean rts : rtsStates) {
            RTS.PAUSE = true;
            setField(Core.class, CFG.core, "iPlayersSize", Integer.valueOf(rts ? 1 : 2));
            for (int li = 0; li < langs.length; li++) {
                CFG.lang = langs[li];
                for (int[] res : resList) {
                    CFG.GAMEWIDTH = res[0];
                    CFG.GAMEHEIGHT = res[1];
                    Menu_InGame_2.initTopBox();
                    Menu_InGame_2 topHud = new Menu_InGame_2();
                    // Bind into mm slot 0 so TextTop getPosXE referencing CFG.menus.getInGameMenu() works
                    @SuppressWarnings("unchecked")
                    List<List<Menu>> allMenus = (List<List<Menu>>) getField(MenuManager.class, mm, "menus");
                    allMenus.get(mm.IN_GAME_MENU).set(0, topHud);

                    check("Menu_InGame_2 has elem 16 (" + langNames[li] + " " + res[0] + "x" + res[1] + ")",
                            topHud.getMenuElemsSize() > 16);

                    MenuElemUI e16 = topHud.getMenuElem(16);
                    String tag = langNames[li] + " RTS=" + rts + " " + res[0] + "x" + res[1];
                    check("TopBar elem16 visible " + tag, e16.getVisibleE());
                    check("TopBar elem16 width > 20 " + tag + " (w=" + e16.getWidthE() + ")", e16.getWidthE() > 20);
                    check("TopBar elem16 in screen X " + tag, e16.getPosXE() >= 0 && e16.getPosXE() + e16.getWidthE() <= res[0]);
                    check("TopBar elem16 in screen Y " + tag, e16.getPosY() >= 0 && e16.getPosY() + e16.getHeightE() <= res[1]);

                    // Verify 2D non-overlap of elem 16 against all other visible top bar elements
                    int[] topIndices = new int[] { 1, 2, 13, 3, 4, 5, 6, 7, 8, 9, 11, 12, 14, 15, 16 };
                    int topOverlaps = 0;
                    for (int a = 0; a < topIndices.length; a++) {
                        MenuElemUI ea = topHud.getMenuElem(topIndices[a]);
                        if (!ea.getVisibleE()) continue;
                        for (int b = a + 1; b < topIndices.length; b++) {
                            MenuElemUI eb = topHud.getMenuElem(topIndices[b]);
                            if (!eb.getVisibleE()) continue;
                            // Note: elem 4 (Date) & elem 5 (Turn) stack vertically; elem 6 (Rank) & elem 7 (Flag) intentionally overlap on topFlagBG
                            if ((topIndices[a] == 6 && topIndices[b] == 7) || (topIndices[a] == 7 && topIndices[b] == 6)) {
                                continue;
                            }
                            if (topIndices[a] != 14 && topIndices[a] != 15 && topIndices[a] != 16
                                    && topIndices[b] != 14 && topIndices[b] != 15 && topIndices[b] != 16) {
                                continue;
                            }
                            boolean xo = Math.max(ea.getPosXE(), eb.getPosXE()) < Math.min(ea.getPosXE() + ea.getWidthE(), eb.getPosXE() + eb.getWidthE());
                            boolean yo = Math.max(ea.getPosY(), eb.getPosY()) < Math.min(ea.getPosY() + ea.getHeightE(), eb.getPosY() + eb.getHeightE());
                            if (xo && yo) {
                                topOverlaps++;
                                System.err.println("FAIL: TopBar overlap " + tag + " elem[" + topIndices[a] + "] and elem[" + topIndices[b] + "]");
                            }
                        }
                    }
                    checkEquals("TopBar zero overlap with mod elems 14..16 " + tag, Integer.valueOf(0), Integer.valueOf(topOverlaps));
                }
            }
        }
        setField(Core.class, CFG.core, "iPlayersSize", Integer.valueOf(1));
    }

    private static void testMapClickRoutingAndMenuActions() throws Exception {
        setupWorld(2);
        CFG.lang = new LangManager("");
        CFG.GAMEWIDTH = 1280;
        CFG.GAMEHEIGHT = 720;

        MenuManager mm = createMinimalMenuManager();
        CFG.menus = mm;
        Menu_InGame_VassalManager.closeIfOpen();

        setupMinimalMap();

        Menu_InGame_VassalManager.open();
        @SuppressWarnings("unchecked")
        List<List<Menu>> allMenus = (List<List<Menu>>) getField(MenuManager.class, mm, "menus");
        Menu_InGame_VassalManager menu = (Menu_InGame_VassalManager)
                allMenus.get(mm.IN_GAME_MENU).get(Menu_InGame_VassalManager.getMenuID());

        // Prov 4 belongs to Vassal 2 at (50..90, 100..140)
        Touch touch = new Touch();
        touch.actionDown(65, 115, 0, 0);
        touch.actionUp(65, 115, 0, 0);

        checkEquals("Touch click selected prov 4", Arrays.asList(4), VassalMapOverlay.getSelectedProvinces());

        // Check that menu's Selected readout updated
        Field fSel = Menu_InGame_VassalManager.class.getDeclaredField("idSelectedCountBtn");
        fSel.setAccessible(true);
        int selElemID = fSel.getInt(menu);
        check("Selected readout shows 1", menu.getMenuElem(selElemID).getTextE().contains("1"));

        // Click Apply button on Menu_InGame_VassalManager
        Field fApply = Menu_InGame_VassalManager.class.getDeclaredField("idApplyTransferBtn");
        fApply.setAccessible(true);
        int applyID = fApply.getInt(menu);
        menu.actionEL(applyID);

        checkEquals("Apply transferred prov 4 to player 1", Integer.valueOf(1), Integer.valueOf(CFG.core.getProv(4).getCivId()));
        check("Selection cleared after Apply", VassalMapOverlay.getSelectedProvinces().isEmpty());

        // Test Instant Click mode: toggle Instant ON and click prov 5 (belongs to Vassal 2 at (50..90, 200..240))
        Field fInst = Menu_InGame_VassalManager.class.getDeclaredField("idInstantToggleBtn");
        fInst.setAccessible(true);
        menu.actionEL(fInst.getInt(menu));

        touch.actionDown(65, 215, 0, 0);
        touch.actionUp(65, 215, 0, 0);
        checkEquals("Instant click immediately transferred prov 5 to player 1", Integer.valueOf(1), Integer.valueOf(CFG.core.getProv(5).getCivId()));

        // Vassal 2 had provs 4 and 5 -> should now be eliminated (0 provs), leaving only 1 vassal (civ 3)
        checkEquals("1 active vassal remains", Integer.valueOf(1), Integer.valueOf(VassalReorgManager.getPlayerVassals(1).size()));

        // Test Tab 2 Actions: Liberate remaining vassal (civ 3)
        menu.setActiveTab(Menu_InGame_VassalManager.TAB_ACTIONS);
        Field fLib = Menu_InGame_VassalManager.class.getDeclaredField("idLiberateBtn");
        fLib.setAccessible(true);
        menu.actionEL(fLib.getInt(menu));
        checkEquals("0 active vassals after liberate", Integer.valueOf(0), Integer.valueOf(VassalReorgManager.getPlayerVassals(1).size()));

        // Test Tab 2 Create Vassal: click player prov 3 at (150..190, 0..40) then Create
        touch.actionDown(165, 15, 0, 0);
        touch.actionUp(165, 15, 0, 0);
        checkEquals("CREATE_VASSAL selected prov 3", Arrays.asList(3), VassalMapOverlay.getSelectedProvinces());
        Field fCreate = Menu_InGame_VassalManager.class.getDeclaredField("idExecuteCreateBtn");
        fCreate.setAccessible(true);
        menu.actionEL(fCreate.getInt(menu));
        checkEquals("1 active vassal after Create", Integer.valueOf(1), Integer.valueOf(VassalReorgManager.getPlayerVassals(1).size()));

        // Test Tab 2 Sync All and Annex via UI buttons
        Field fSyncAll = Menu_InGame_VassalManager.class.getDeclaredField("idSyncAllBtn");
        fSyncAll.setAccessible(true);
        menu.actionEL(fSyncAll.getInt(menu));
        int newVassalID = VassalReorgManager.getPlayerVassals(1).get(0).intValue();
        checkEquals("Sync All matches lord color R", Integer.valueOf(CFG.core.getCiv(1).getR()), Integer.valueOf(CFG.core.getCiv(newVassalID).getR()));

        Field fAnnex = Menu_InGame_VassalManager.class.getDeclaredField("idAnnexBtn");
        fAnnex.setAccessible(true);
        menu.actionEL(fAnnex.getInt(menu));
        checkEquals("0 active vassals after Annex button", Integer.valueOf(0), Integer.valueOf(VassalReorgManager.getPlayerVassals(1).size()));
        checkEquals("Player owns prov 3 again after Annex", Integer.valueOf(1), Integer.valueOf(CFG.core.getProv(3).getCivId()));

        // Test Tab 1 Merge UI flow on a fresh 2-vassal world
        Menu_InGame_VassalManager.closeIfOpen();
        setupWorld(2);
        CFG.menus = mm;
        setupMinimalMap();
        Menu_InGame_VassalManager.open();
        @SuppressWarnings("unchecked")
        List<List<Menu>> allMenus2 = (List<List<Menu>>) getField(MenuManager.class, mm, "menus");
        Menu_InGame_VassalManager menu2 = (Menu_InGame_VassalManager)
                allMenus2.get(mm.IN_GAME_MENU).get(Menu_InGame_VassalManager.getMenuID());
        menu2.setActiveTab(Menu_InGame_VassalManager.TAB_MERGE);
        Field fRows = Menu_InGame_VassalManager.class.getDeclaredField("rosterRowBtnIDs");
        fRows.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<Integer> rowBtns = (List<Integer>) fRows.get(menu2);
        // Row 0 is target (civ 2), Row 1 is absorbed candidate (civ 3)
        menu2.actionEL(rowBtns.get(1).intValue());
        Field fMerge = Menu_InGame_VassalManager.class.getDeclaredField("idExecuteMergeBtn");
        fMerge.setAccessible(true);
        menu2.actionEL(fMerge.getInt(menu2));
        checkEquals("1 vassal after UI Merge", Integer.valueOf(1), Integer.valueOf(VassalReorgManager.getPlayerVassals(1).size()));
        checkEquals("Target vassal 2 holds 4 provs after UI Merge", Integer.valueOf(4), Integer.valueOf(CFG.core.getCiv(2).getNumOfProvs()));

        Menu_InGame_VassalManager.closeIfOpen();
    }

    private static void testCivActionsEntryPoints() throws Exception {
        setupWorld(2);
        setupFakeImagesForTopBar();
        setupFakeFontsForTopBar();
        setupMinimalMap();
        CFG.lang = new LangManager("ua");
        CFG.GAMEWIDTH = 1280;
        CFG.GAMEHEIGHT = 720;
        CFG.gameAction = allocateInstance(GameAction.class);
        if (CFG.gameAges == null) {
            CFG.gameAges = new age.of.civilizations2.jakowski.lukasz.GameAges();
        }

        // Verify Menu_InGame_Civ_Actions constructor builds buttons for own civ (1) and vassal civ (2)
        MenuManager mm = createMinimalMenuManager();
        CFG.menus = mm;
        CFG.setActiveCivInfoId(1);
        age.of.civilizations2.jakowski.lukasz.Menus.Civilization.Menu_InGame_Civ_Actions ownActions =
                new age.of.civilizations2.jakowski.lukasz.Menus.Civilization.Menu_InGame_Civ_Actions();
        boolean foundOwnBtn = false;
        for (int i = 0; i < ownActions.getMenuElemsSize(); i++) {
            String t = ownActions.getMenuElem(i).getTextE();
            if ("Управління васалами".equals(t) || "Vassal Management".equals(t)) {
                foundOwnBtn = true;
                ownActions.getMenuElem(i).actionElem(i);
                break;
            }
        }
        check("Civ_Actions has 'Управління васалами' for own civ", foundOwnBtn);
        check("Clicking 'Управління васалами' opens Menu_InGame_VassalManager", Menu_InGame_VassalManager.isOpen());
        Menu_InGame_VassalManager.closeIfOpen();

        CFG.setActiveCivInfoId(2);
        age.of.civilizations2.jakowski.lukasz.Menus.Civilization.Menu_InGame_Civ_Actions vassalActions =
                new age.of.civilizations2.jakowski.lukasz.Menus.Civilization.Menu_InGame_Civ_Actions();
        boolean foundVassalBtn = false;
        for (int i = 0; i < vassalActions.getMenuElemsSize(); i++) {
            String t = vassalActions.getMenuElem(i).getTextE();
            if ("Управління васалом".equals(t) || "Manage Vassal".equals(t)) {
                foundVassalBtn = true;
                vassalActions.getMenuElem(i).actionElem(i);
                break;
            }
        }
        check("Civ_Actions has 'Управління васалом' for player vassal", foundVassalBtn);
        check("Clicking 'Управління васалом' opens Menu_InGame_VassalManager for vassal 2",
                Menu_InGame_VassalManager.isOpen() && VassalMapOverlay.getTargetVassalID() == 2);
        Menu_InGame_VassalManager.closeIfOpen();
    }

    public static void main(String[] args) {
        File timersFile = new File("vassal_timers.cfg");
        byte[] timersBackup = null;
        if (timersFile.exists() && timersFile.isFile()) {
            try {
                timersBackup = java.nio.file.Files.readAllBytes(timersFile.toPath());
            } catch (Throwable ignored) {
            }
        }
        boolean hadTimersFile = (timersBackup != null);

        try {
            initHeadlessGdx();
            testMultiResolutionAndTabs();
            testLifecycleMenuRegistrationAndSwitchCountry();
            testMenuInGame2TopBarElem16();
            testMapClickRoutingAndMenuActions();
            testCivActionsEntryPoints();
        } catch (Throwable t) {
            failed++;
            t.printStackTrace();
        } finally {
            try {
                Menu_InGame_VassalManager.closeIfOpen();
            } catch (Throwable ignored) {
            }
            try {
                if (hadTimersFile) {
                    java.nio.file.Files.write(timersFile.toPath(), timersBackup);
                } else if (timersFile.exists()) {
                    timersFile.delete();
                }
            } catch (Throwable ignored) {
            }
        }

        System.out.println("=== M3 MenuVassalLayoutTest SUMMARY ===");
        System.out.println("Passed: " + passed + " | Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }
}
