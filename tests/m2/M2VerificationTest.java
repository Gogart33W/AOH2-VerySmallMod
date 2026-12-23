package age.of.civilizations2.jakowski.lukasz.tests.m2;

import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Civilization;
import age.of.civilizations2.jakowski.lukasz.Core.Core;
import age.of.civilizations2.jakowski.lukasz.LangManager;
import age.of.civilizations2.jakowski.lukasz.Map;
import age.of.civilizations2.jakowski.lukasz.MapScale;
import age.of.civilizations2.jakowski.lukasz.MapScroll;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.MenuManager;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalMapOverlay;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalMapOverlay.SelectionListener;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalMapOverlay.SelectionMode;
import age.of.civilizations2.jakowski.lukasz.Province;
import age.of.civilizations2.jakowski.lukasz.Province_GameData2;
import age.of.civilizations2.jakowski.lukasz.Render;
import age.of.civilizations2.jakowski.lukasz.Save.Save_Civ_GameData;
import age.of.civilizations2.jakowski.lukasz.Touch;
import age.of.civilizations2.jakowski.lukasz.TouchManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Files;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.GdxNativesLoader;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class M2VerificationTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
        } else {
            failed++;
            System.err.println("FAIL: " + name);
        }
    }

    private static void checkEquals(String name, Object expected, Object actual) {
        boolean eq = (expected == null) ? (actual == null) : expected.equals(actual);
        if (!eq) {
            failed++;
            System.err.println("FAIL: " + name + " | expected=" + expected + " actual=" + actual);
        } else {
            passed++;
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
            com.badlogic.gdx.Application mockApp = (com.badlogic.gdx.Application) Proxy.newProxyInstance(
                    com.badlogic.gdx.Application.class.getClassLoader(),
                    new Class<?>[] { com.badlogic.gdx.Application.class },
                    new InvocationHandler() {
                        @Override
                        public Object invoke(Object proxy, Method method, Object[] args) {
                            if ("getType".equals(method.getName())) {
                                return com.badlogic.gdx.Application.ApplicationType.Desktop;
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
        age.of.civilizations2.jakowski.lukasz.Files.FileManager.initLoadInterface();
    }

    private static Civilization makeCiv(int id, String tag, String name, int puppetOfCivID) throws Exception {
        Save_Civ_GameData gd = new Save_Civ_GameData();
        gd.sCivTag = tag;
        gd.sCivName = name;
        gd.puppetOfCivID = puppetOfCivID;
        gd.iR = 100;
        gd.iG = 140;
        gd.iB = 200;
        Civilization civ = new Civilization(gd, id);
        civ.setCivName(name);
        civ.civGD.puppetOfCivID = puppetOfCivID;
        return civ;
    }

    private static Province makeProvince(int id, String name, int ownerCivID, int trueOwnerCivID,
                                         boolean isSea, int wastelandLvl) throws Exception {
        Province p = allocateInstance(Province.class);
        setField(Province.class, p, "iProvinceID", Integer.valueOf(id));
        p.provGD = new age.of.civilizations2.jakowski.lukasz.Save.Province_Save_GD();
        p.provGD.armiesC = new java.util.concurrent.CopyOnWriteArrayList<age.of.civilizations2.jakowski.lukasz.Province_Army>();
        p.provGD.armiesC.add(new age.of.civilizations2.jakowski.lukasz.Province_Army(ownerCivID, 0, id));
        p.provGD.civsSize = 1;
        p.provGD.trueOwnerOfProvince = trueOwnerCivID;
        p.provGD.wastelandLevel = wastelandLvl;
        setField(Province.class, p, "provinceName", name);
        setField(Province.class, p, "sProvinceNameUpperCase", name.toUpperCase());
        setField(Province.class, p, "seaProvince", Boolean.valueOf(isSea));
        int bx = (id == 3) ? 280 : 0;
        int by = (id == 3) ? 280 : 0;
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

    private static void setupWorld() throws Exception {
        CFG.PADD = 5;
        CFG.DENSITY = 1.0f;
        CFG.toastM = null;
        CFG.SFXManager = null;
        CFG.lang = null;
        CFG.map = null;
        CFG.menus = null;

        if (CFG.ideologiesMgr == null) {
            CFG.ideologiesMgr = new age.of.civilizations2.jakowski.lukasz.IdeologiesManager();
            age.of.civilizations2.jakowski.lukasz.Ideology ideo = allocateInstance(age.of.civilizations2.jakowski.lukasz.Ideology.class);
            setField(age.of.civilizations2.jakowski.lukasz.Ideology.class, ideo, "sName", "Republic");
            ideo.extraTag = "";
            List<age.of.civilizations2.jakowski.lukasz.Ideology> ideos = new ArrayList<age.of.civilizations2.jakowski.lukasz.Ideology>();
            ideos.add(ideo);
            setField(age.of.civilizations2.jakowski.lukasz.IdeologiesManager.class, CFG.ideologiesMgr, "lIdeologies", ideos);
        }
        if (CFG.oAI == null) {
            CFG.oAI = new age.of.civilizations2.jakowski.lukasz.AI.AI();
        }
        Core core = new Core();
        CFG.core = core;
        List<Civilization> civs = new ArrayList<Civilization>();
        // 0: Neutral, 1: Player, 2: Vassal A, 3: Vassal B, 4: Foreign
        civs.add(makeCiv(0, "neu", "Neutral", 0));
        Civilization player = makeCiv(1, "ukr", "Ukraine", 1);
        Civilization vassalA = makeCiv(2, "cri", "Crimea", 1);
        Civilization vassalB = makeCiv(3, "gal", "Galicia", 1);
        Civilization foreign = makeCiv(4, "pol", "Poland", 4);
        civs.add(player);
        civs.add(vassalA);
        civs.add(vassalB);
        civs.add(foreign);

        List<Province> provs = new ArrayList<Province>();
        // Player provinces: 0, 1, 2 (3 total)
        provs.add(makeProvince(0, "Kyiv", 1, 1, false, -1));
        provs.add(makeProvince(1, "Lviv", 1, 1, false, -1));
        provs.add(makeProvince(2, "Odesa", 1, 1, false, -1));
        // Vassal A provinces: 3, 4
        provs.add(makeProvince(3, "Simferopol", 2, 2, false, -1));
        provs.add(makeProvince(4, "Sevastopol", 2, 2, false, -1));
        // Vassal B provinces: 5, 6
        provs.add(makeProvince(5, "Halych", 3, 3, false, -1));
        provs.add(makeProvince(6, "Ternopil", 3, 3, false, -1));
        // Foreign province: 7
        provs.add(makeProvince(7, "Warsaw", 4, 4, false, -1));
        // Sea province: 8
        provs.add(makeProvince(8, "Black Sea", 0, 0, true, -1));
        // Wasteland province: 9
        provs.add(makeProvince(9, "High Peaks", 0, 0, false, 0));
        // Occupied province (true owner Vassal A=2, occupied by Foreign=4): 10
        provs.add(makeProvince(10, "Kerch", 4, 2, false, -1));
        // Uncolonized neutral province: 11
        provs.add(makeProvince(11, "Wild Steppe", 0, 0, false, -1));

        setField(Civilization.class, player, "numOfProvinces", Integer.valueOf(3));
        setField(Civilization.class, vassalA, "numOfProvinces", Integer.valueOf(2));
        setField(Civilization.class, vassalB, "numOfProvinces", Integer.valueOf(2));
        setField(Civilization.class, foreign, "numOfProvinces", Integer.valueOf(2));

        setField(Core.class, core, "lCivs", civs);
        setField(Core.class, core, "iCivsSize", Integer.valueOf(civs.size()));
        setField(Core.class, core, "lProvs", provs);
        setField(Core.class, core, "iProvincesSize", Integer.valueOf(provs.size()));

        VassalMapOverlay.deactivate();
    }

    private static void testStructuralDecouplingAndTouch() throws Exception {
        // Touch must have 0 inner classes
        checkEquals("Touch has 0 inner classes", Integer.valueOf(0), Integer.valueOf(Touch.class.getDeclaredClasses().length));

        // Verify public static fields and signatures of Touch exist
        check("Touch.mousePosX field", Touch.class.getField("mousePosX").getType().equals(int.class));
        check("Touch.mousePosY field", Touch.class.getField("mousePosY").getType().equals(int.class));
        check("Touch.sAMD field", Touch.class.getField("sAMD").getType().equals(boolean.class));
    }

    private static void testEligibilityAndSelectionModes() throws Exception {
        setupWorld();

        // Inactive initially
        check("Initially inactive", !VassalMapOverlay.isMapSelectionActive());
        checkEquals("Initial mode NONE", SelectionMode.NONE, VassalMapOverlay.getMode());
        checkEquals("Initial target -1", Integer.valueOf(-1), Integer.valueOf(VassalMapOverlay.getTargetVassalID()));
        check("Ineligible when inactive", !VassalMapOverlay.isProvinceEligible(3));
        check("Click ignored when inactive", !VassalMapOverlay.onMapProvinceClicked(3));

        // Listener tracking
        final int[] listenerCalls = new int[1];
        final int[] lastCount = new int[] { -1 };
        final int[] lastProv = new int[] { -99 };
        final String[] lastMsg = new String[] { "" };
        VassalMapOverlay.setListener(new SelectionListener() {
            @Override
            public void onSelectionChanged(int selectedCount, int lastProvID, String statusMessage) {
                listenerCalls[0]++;
                lastCount[0] = selectedCount;
                lastProv[0] = lastProvID;
                lastMsg[0] = statusMessage;
            }
        });

        // 1. TAKE_PROVINCES
        VassalMapOverlay.setMode(SelectionMode.TAKE_PROVINCES, 1, -1);
        check("Active in TAKE_PROVINCES", VassalMapOverlay.isMapSelectionActive());
        check("TAKE: vassal A prov 3 eligible", VassalMapOverlay.isProvinceEligible(3));
        check("TAKE: vassal B prov 5 eligible", VassalMapOverlay.isProvinceEligible(5));
        check("TAKE: player prov 0 ineligible", !VassalMapOverlay.isProvinceEligible(0));
        check("TAKE: foreign prov 7 ineligible", !VassalMapOverlay.isProvinceEligible(7));
        check("TAKE: sea prov 8 ineligible", !VassalMapOverlay.isProvinceEligible(8));
        check("TAKE: wasteland prov 9 ineligible", !VassalMapOverlay.isProvinceEligible(9));
        check("TAKE: occupied prov 10 ineligible", !VassalMapOverlay.isProvinceEligible(10));
        check("TAKE: neutral prov 11 ineligible", !VassalMapOverlay.isProvinceEligible(11));
        check("TAKE: negative prov -1 ineligible", !VassalMapOverlay.isProvinceEligible(-1));
        check("TAKE: out-of-range prov 999 ineligible", !VassalMapOverlay.isProvinceEligible(999));

        check("TAKE: click prov 3 selects", VassalMapOverlay.onMapProvinceClicked(3));
        checkEquals("TAKE: selected size 1", Integer.valueOf(1), Integer.valueOf(VassalMapOverlay.getSelectedProvinces().size()));
        checkEquals("Listener count 1", Integer.valueOf(1), Integer.valueOf(lastCount[0]));
        checkEquals("Listener prov 3", Integer.valueOf(3), Integer.valueOf(lastProv[0]));
        check("Listener message non-empty", lastMsg[0] != null && lastMsg[0].contains("Simferopol"));

        check("TAKE: click prov 5 selects", VassalMapOverlay.onMapProvinceClicked(5));
        checkEquals("TAKE: selected list", Arrays.asList(3, 5), VassalMapOverlay.getSelectedProvinces());

        check("TAKE: click prov 3 again deselects", VassalMapOverlay.onMapProvinceClicked(3));
        checkEquals("TAKE: selected list after deselect", Arrays.asList(5), VassalMapOverlay.getSelectedProvinces());

        check("TAKE: click player prov 0 rejected", !VassalMapOverlay.onMapProvinceClicked(0));
        checkEquals("TAKE: selected unchanged", Arrays.asList(5), VassalMapOverlay.getSelectedProvinces());

        // 2. TRANSFER_TO_VASSAL (target = Vassal A = 2)
        VassalMapOverlay.setMode(SelectionMode.TRANSFER_TO_VASSAL, 1, 2);
        check("Switching mode clears previous selection", VassalMapOverlay.getSelectedProvinces().isEmpty());
        checkEquals("Target vassal 2", Integer.valueOf(2), Integer.valueOf(VassalMapOverlay.getTargetVassalID()));
        check("TRANSFER: vassal B prov 5 eligible", VassalMapOverlay.isProvinceEligible(5));
        check("TRANSFER: target vassal A prov 3 ineligible", !VassalMapOverlay.isProvinceEligible(3));
        check("TRANSFER: player prov 0 ineligible", !VassalMapOverlay.isProvinceEligible(0));
        check("TRANSFER: foreign prov 7 ineligible", !VassalMapOverlay.isProvinceEligible(7));
        check("TRANSFER: occupied prov 10 ineligible", !VassalMapOverlay.isProvinceEligible(10));

        VassalMapOverlay.setMode(SelectionMode.TRANSFER_TO_VASSAL, 1, -1);
        check("TRANSFER: invalid target -1 makes all ineligible", !VassalMapOverlay.isProvinceEligible(5));

        // 3. GIVE_TO_VASSAL (target = Vassal A = 2, player has 3 provs: 0, 1, 2)
        VassalMapOverlay.setMode(SelectionMode.GIVE_TO_VASSAL, 1, 2);
        check("GIVE: player prov 0 eligible", VassalMapOverlay.isProvinceEligible(0));
        check("GIVE: vassal prov 3 ineligible", !VassalMapOverlay.isProvinceEligible(3));
        check("GIVE: select prov 0", VassalMapOverlay.onMapProvinceClicked(0));
        check("GIVE: select prov 1", VassalMapOverlay.onMapProvinceClicked(1));
        check("GIVE: prov 2 ineligible when 2 of 3 selected (must keep >=1)", !VassalMapOverlay.isProvinceEligible(2));
        check("GIVE: click prov 2 rejected", !VassalMapOverlay.onMapProvinceClicked(2));
        check("GIVE: already selected prov 0 still eligible for deselect", VassalMapOverlay.isProvinceEligible(0));
        check("GIVE: deselect prov 0", VassalMapOverlay.onMapProvinceClicked(0));
        check("GIVE: prov 2 eligible again after deselect", VassalMapOverlay.isProvinceEligible(2));

        // 4. CREATE_VASSAL (player has 3 provs: 0, 1, 2; vassals have 3,4,5,6)
        VassalMapOverlay.setMode(SelectionMode.CREATE_VASSAL, 1, -1);
        check("CREATE: select vassal prov 3", VassalMapOverlay.onMapProvinceClicked(3));
        check("CREATE: select player prov 0", VassalMapOverlay.onMapProvinceClicked(0));
        check("CREATE: player prov 1 still eligible (1 of 3 player provs selected, vassal prov doesn't count against player)", VassalMapOverlay.isProvinceEligible(1));
        check("CREATE: select player prov 1", VassalMapOverlay.onMapProvinceClicked(1));
        check("CREATE: player prov 2 ineligible (2 of 3 player provs selected)", !VassalMapOverlay.isProvinceEligible(2));
        check("CREATE: vassal prov 5 STILL eligible even when player at min-1 limit", VassalMapOverlay.isProvinceEligible(5));
        check("CREATE: select vassal prov 5", VassalMapOverlay.onMapProvinceClicked(5));
        checkEquals("CREATE: selected count 4", Integer.valueOf(4), Integer.valueOf(VassalMapOverlay.getSelectedProvinces().size()));

        // clearSelection
        VassalMapOverlay.clearSelection();
        check("clearSelection empties selection", VassalMapOverlay.getSelectedProvinces().isEmpty());
        checkEquals("clearSelection notifies listener with 0", Integer.valueOf(0), Integer.valueOf(lastCount[0]));

        // Hover descriptions (English default when CFG.lang == null)
        VassalMapOverlay.setMode(SelectionMode.TAKE_PROVINCES, 1, -1);
        VassalMapOverlay.onMapProvinceClicked(3);
        check("Hover selected prov 3", VassalMapOverlay.getHoverDescription(3).contains("[SELECTED]"));
        check("Hover eligible prov 5", VassalMapOverlay.getHoverDescription(5).contains("Galicia"));
        check("Hover sea prov 8", VassalMapOverlay.getHoverDescription(8).contains("Sea"));
        check("Hover wasteland prov 9", VassalMapOverlay.getHoverDescription(9).contains("Wasteland"));
        check("Hover occupied prov 10", VassalMapOverlay.getHoverDescription(10).contains("Occupied"));
        checkEquals("Hover invalid prov -1", "", VassalMapOverlay.getHoverDescription(-1));

        // Bilingual Ukrainian check via LangManager (if Bundle_ua exists in game dir)
        try {
            CFG.lang = new LangManager("ua");
            String ukrHover = VassalMapOverlay.getHoverDescription(3);
            check("Ukrainian hover contains ОБРАНО", ukrHover.contains("ОБРАНО"));
            CFG.lang = null;
        } catch (Throwable t) {
            System.out.println("Info: skipped live LangManager(\"ua\") load: " + t.getMessage());
        }

        VassalMapOverlay.deactivate();
        check("Deactivate clears active mode", !VassalMapOverlay.isMapSelectionActive());
        check("Deactivate clears selection", VassalMapOverlay.getSelectedProvinces().isEmpty());
    }

    private static void testProxyOverlayInstallAndDeactivate() throws Exception {
        setupWorld();

        // Install when CFG.map == null should be safe no-op
        VassalMapOverlay.setMode(SelectionMode.TAKE_PROVINCES, 1, -1);
        VassalMapOverlay.installOverlay();
        check("installOverlay safe when CFG.map == null", true);

        // Now populate CFG.map and Render.oRenderer with a stub Renderer
        Map map = allocateInstance(Map.class);
        setField(Map.class, map, "mpS", new MapScale());
        setField(Map.class, map, "mpSl", new MapScroll());
        setField(Map.class, map, "touchMgr", allocateInstance(TouchManager.class));
        CFG.map = map;

        final int[] origDrawCalls = new int[1];
        Render.Renderer nonProxyOrig = new Render.Renderer() {
            @Override
            public void drawRenderer(SpriteBatch oSB) {
                origDrawCalls[0]++;
            }

            @Override
            public void drawRendererWithoutScale(SpriteBatch oSB) {
            }

            @Override
            public void drawRendererMapDetails(SpriteBatch oSB) {
            }
        };
        setField(Render.class, null, "oRenderer", nonProxyOrig);

        VassalMapOverlay.installOverlay();
        Object installed = getField(Render.class, null, "oRenderer");
        check("installOverlay wraps Render.oRenderer in Proxy", installed != null && Proxy.isProxyClass(installed.getClass()));

        // Calling installOverlay again does not double-wrap
        VassalMapOverlay.installOverlay();
        check("installOverlay idempotent (same proxy)", getField(Render.class, null, "oRenderer") == installed);

        // When active, drawRenderer intercepts instead of calling orig
        Render.Renderer proxyRenderer = (Render.Renderer) installed;
        SpriteBatch dummyBatch = allocateInstance(SpriteBatch.class);
        proxyRenderer.drawRenderer(dummyBatch);
        checkEquals("Active mode intercepts drawRenderer", Integer.valueOf(0), Integer.valueOf(origDrawCalls[0]));

        // When mode set to NONE, proxy delegates to orig
        VassalMapOverlay.setMode(SelectionMode.NONE, -1, -1);
        proxyRenderer.drawRenderer(dummyBatch);
        checkEquals("Inactive mode delegates drawRenderer to orig", Integer.valueOf(1), Integer.valueOf(origDrawCalls[0]));

        // Deactivate safely resets state
        VassalMapOverlay.deactivate();
        check("Deactivate clears mode", !VassalMapOverlay.isMapSelectionActive());
        setField(Render.class, null, "oRenderer", null);
    }

    private static void testTouchActionUpRouting() throws Exception {
        setupWorld();

        // Prepare TouchManager with observable mAcUEA (ExtraAction)
        TouchManager touchMgr = allocateInstance(TouchManager.class);
        final int[] touchMgrExtraCalls = new int[1];
        TouchManager.ExtraAction spyExtra = new TouchManager.ExtraAction() {
            @Override
            public void extraAction(int x, int y) {
                touchMgrExtraCalls[0]++;
            }
        };
        TouchManager.ExtraAction noopExtra = new TouchManager.ExtraAction() {
            @Override
            public void extraAction(int x, int y) {
            }
        };
        setField(TouchManager.class, touchMgr, "mAcUEA", spyExtra);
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

        MapScale mapScale = new MapScale();
        setField(MapScale.class, mapScale, "scaleMode", Boolean.FALSE);
        setField(MapScale.class, mapScale, "fCurrScale", Float.valueOf(1.0f));

        Map map = allocateInstance(Map.class);
        setField(Map.class, map, "touchMgr", touchMgr);
        setField(Map.class, map, "mpS", mapScale);
        setField(Map.class, map, "mpSl", new MapScroll());
        age.of.civilizations2.jakowski.lukasz.MapBG mpB = allocateInstance(age.of.civilizations2.jakowski.lukasz.MapBG.class);
        setField(age.of.civilizations2.jakowski.lukasz.MapBG.class, mpB, "iWidth", Integer.valueOf(2000));
        setField(Map.class, map, "mpB", mpB);
        setField(Map.class, map, "activeMapID", Integer.valueOf(0));
        setField(Map.class, map, "iMAP_SCALE", Arrays.asList(Integer.valueOf(1)));
        age.of.civilizations2.jakowski.lukasz.MapCoords mpC = new age.of.civilizations2.jakowski.lukasz.MapCoords();
        mpC.setDisableMovingMap(true);
        setField(Map.class, map, "mpC", mpC);
        CFG.map = map;

        // Prepare MenuManager with visible/invisible dialogMenu
        MenuManager menuMgr = allocateInstance(MenuManager.class);
        Menu dialogMenu = new Menu() {};
        dialogMenu.setVisibleM(false);
        setField(MenuManager.class, menuMgr, "dialogMenu", dialogMenu);
        setField(MenuManager.class, menuMgr, "activeMenuID", Integer.valueOf(-1));
        setField(MenuManager.class, menuMgr, "activeMenuElemeID", Integer.valueOf(-1));
        setField(MenuManager.class, menuMgr, "FLAG_PAINTER", Integer.valueOf(-99));
        List<List<Menu>> menusList = new ArrayList<List<Menu>>();
        menusList.add(new ArrayList<Menu>());
        List<List<Integer>> orderList = new ArrayList<List<Integer>>();
        orderList.add(new ArrayList<Integer>());
        setField(MenuManager.class, menuMgr, "menus", menusList);
        setField(MenuManager.class, menuMgr, "orderOfMenu", orderList);
        setField(MenuManager.class, menuMgr, "colorPicker", allocateInstance(age.of.civilizations2.jakowski.lukasz.Z_Other.ColorPicker.ColorPicker_AoC.class));
        setField(MenuManager.class, menuMgr, "viewID", Integer.valueOf(0));
        CFG.menus = menuMgr;

        Touch touch = new Touch();

        // Case 1: Map selection INACTIVE -> vanilla TouchManager.actionUp IS called
        MenuManager.iHoveredProvinceID = -1;
        touchMgrExtraCalls[0] = 0;
        touch.actionDown(300, 300, 0, 0);
        touch.actionUp(300, 300, 0, 0);
        checkEquals("Inactive mode calls TouchManager.actionUp", Integer.valueOf(1), Integer.valueOf(touchMgrExtraCalls[0]));
        check("Inactive mode does not select province", VassalMapOverlay.getSelectedProvinces().isEmpty());

        // Case 2: Map selection ACTIVE + non-drag left click -> geometric lookup resolves prov 3 (even with iHoveredProvinceID=-1) & suppresses TouchManager
        VassalMapOverlay.setMode(SelectionMode.TAKE_PROVINCES, 1, -1);
        MenuManager.iHoveredProvinceID = -1;
        touchMgrExtraCalls[0] = 0;
        touch.actionDown(300, 300, 0, 0);
        touch.actionUp(303, 302, 0, 0); // dx=3, dy=2 <= 5*1.0 -> lands inside prov 3 [280..320]
        checkEquals("Active non-drag click suppresses TouchManager.actionUp", Integer.valueOf(0), Integer.valueOf(touchMgrExtraCalls[0]));
        checkEquals("Active non-drag click geometrically resolves & selects prov 3", Arrays.asList(3), VassalMapOverlay.getSelectedProvinces());

        // Case 3: Map selection ACTIVE + drag (> PADD*DENSITY) -> rejects click & calls TouchManager (map pan/scroll)
        MenuManager.iHoveredProvinceID = 5;
        touchMgrExtraCalls[0] = 0;
        touch.actionDown(200, 200, 0, 0);
        touch.actionUp(230, 200, 0, 0); // dx=30 > 5
        checkEquals("Drag falls through to TouchManager.actionUp", Integer.valueOf(1), Integer.valueOf(touchMgrExtraCalls[0]));
        checkEquals("Drag does not toggle prov 5", Arrays.asList(3), VassalMapOverlay.getSelectedProvinces());

        // Case 4: Menu consumes click (CFG.menus.actionUp == true) -> UI wins over map selection & TouchManager
        dialogMenu.setVisibleM(true);
        touchMgrExtraCalls[0] = 0;
        touch.actionDown(200, 200, 0, 0);
        touch.actionUp(200, 200, 0, 0);
        checkEquals("Menu priority suppresses TouchManager.actionUp", Integer.valueOf(0), Integer.valueOf(touchMgrExtraCalls[0]));
        checkEquals("Menu priority prevents map toggle", Arrays.asList(3), VassalMapOverlay.getSelectedProvinces());
        dialogMenu.setVisibleM(false);

        // Case 5: Right click (button == 1) does NOT trigger map selection
        touchMgrExtraCalls[0] = 0;
        touch.actionDown(200, 200, 0, 1);
        touch.actionUp(200, 200, 0, 1);
        checkEquals("Right click falls through to TouchManager", Integer.valueOf(1), Integer.valueOf(touchMgrExtraCalls[0]));
        checkEquals("Right click does not toggle prov 5", Arrays.asList(3), VassalMapOverlay.getSelectedProvinces());

        // Case 6: Scale mode active -> does NOT trigger map selection
        setField(MapScale.class, mapScale, "scaleMode", Boolean.TRUE);
        touchMgrExtraCalls[0] = 0;
        touch.actionDown(200, 200, 0, 0);
        touch.actionUp(200, 200, 0, 0);
        checkEquals("Scale mode suppresses map selection", Arrays.asList(3), VassalMapOverlay.getSelectedProvinces());
        setField(MapScale.class, mapScale, "scaleMode", Boolean.FALSE);

        // Case 7: CFG.map == null headless fallback -> still routes click via MenuManager.iHoveredProvinceID
        CFG.map = null;
        MenuManager.iHoveredProvinceID = 5;
        touch.actionDown(150, 150, 0, 0);
        touch.actionUp(150, 150, 0, 0);
        checkEquals("CFG.map==null fallback toggles prov 5", Arrays.asList(3, 5), VassalMapOverlay.getSelectedProvinces());

        VassalMapOverlay.deactivate();
    }

    private static void testNullSafety() throws Exception {
        CFG.core = null;
        CFG.map = null;
        CFG.menus = null;
        CFG.toastM = null;
        CFG.SFXManager = null;
        CFG.lang = null;
        com.badlogic.gdx.Application savedApp = Gdx.app;
        Gdx.app = null;
        try {
            VassalMapOverlay.setMode(SelectionMode.TAKE_PROVINCES, 1, -1);
            check("Null core: isProvinceEligible returns false", !VassalMapOverlay.isProvinceEligible(0));
            check("Null core: onMapProvinceClicked returns false", !VassalMapOverlay.onMapProvinceClicked(0));
            checkEquals("Null core: getHoverDescription returns empty", "", VassalMapOverlay.getHoverDescription(0));
            VassalMapOverlay.installOverlay();
            Touch touch = new Touch();
            touch.actionDown(10, 10, 0, 0);
            touch.actionUp(10, 10, 0, 0);
            Touch.resetAllModes();
            VassalMapOverlay.deactivate();
            check("Null Gdx.app/CFG fields handled without exception", true);
        } finally {
            Gdx.app = savedApp;
        }
    }

    public static void main(String[] args) throws Exception {
        initHeadlessGdx();
        testStructuralDecouplingAndTouch();
        testEligibilityAndSelectionModes();
        testProxyOverlayInstallAndDeactivate();
        testTouchActionUpRouting();
        testNullSafety();

        System.out.println("M2 Verification Results: passed=" + passed + " failed=" + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }
}
