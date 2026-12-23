import age.of.civilizations2.jakowski.lukasz.AI.AI;
import age.of.civilizations2.jakowski.lukasz.Alliance;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Civilization;
import age.of.civilizations2.jakowski.lukasz.Core.Core;
import age.of.civilizations2.jakowski.lukasz.Files.FileManager;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.IdeologiesManager;
import age.of.civilizations2.jakowski.lukasz.LangManager;
import age.of.civilizations2.jakowski.lukasz.Map;
import age.of.civilizations2.jakowski.lukasz.MenuManager;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalManager;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalReorgManager;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalReorgManager.ActionResult;
import age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalReorgManager.CivCandidate;
import age.of.civilizations2.jakowski.lukasz.Province;
import age.of.civilizations2.jakowski.lukasz.Province_GameData2;
import age.of.civilizations2.jakowski.lukasz.Province_Info_GameData3;
import age.of.civilizations2.jakowski.lukasz.Save.Save_Civ_GameData;
import age.of.civilizations2.jakowski.lukasz.TerrainTypesManager;
import age.of.civilizations2.jakowski.lukasz.War_GameData;
import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Files;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.GdxNativesLoader;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Standalone headless unit test harness for Milestone M1 (VassalReorgManager + VassalManager).
 * Exercises real Core, Civilization, Province, War_GameData, Alliance, and VassalManager state.
 */
public class TestVassalReorgEngine {

    private static int passed = 0;
    private static int failed = 0;

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            failed++;
            throw new AssertionError("ASSERTION FAILED: " + msg);
        }
    }

    private static void assertEquals(int expected, int actual, String msg) {
        if (expected != actual) {
            failed++;
            throw new AssertionError("ASSERTION FAILED: " + msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void initHeadlessGdxAndManagers() {
        try {
            GdxNativesLoader.load();
            if (Gdx.files == null) {
                Gdx.files = new Lwjgl3Files();
            }
            if (Gdx.gl == null) {
                GL20 mockGL = (GL20) Proxy.newProxyInstance(
                        GL20.class.getClassLoader(),
                        new Class[]{GL20.class},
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
                Gdx.graphics = (Graphics) Proxy.newProxyInstance(
                        Graphics.class.getClassLoader(),
                        new Class[]{Graphics.class},
                        new InvocationHandler() {
                            @Override
                            public Object invoke(Object proxy, Method method, Object[] args) {
                                Class<?> rt = method.getReturnType();
                                if (rt.equals(int.class)) return 1000;
                                if (rt.equals(boolean.class)) return false;
                                if (rt.equals(float.class)) return 1.0f;
                                if (rt.equals(long.class)) return 0L;
                                if (rt.equals(String.class)) return "";
                                return null;
                            }
                        }
                );
            }
        } catch (Throwable t) {
            throw new RuntimeException("Failed headless Gdx init", t);
        }

        if (cachedApp == null) {
            cachedApp = (Application) Proxy.newProxyInstance(
                    Application.class.getClassLoader(),
                    new Class[]{Application.class},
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
        }

        // Intentionally test with Gdx.app, CFG.menus, CFG.map, CFG.historyManager, CFG.toastM, CFG.SFXManager, CFG.gameAction == null
        CFG.menus = null;
        CFG.map = null;
        CFG.historyManager = null;
        CFG.toastM = null;
        CFG.SFXManager = null;
        CFG.gameAction = null;
        CFG.FOG_OF_WAR = 0;
        GameCalendar.TURNID = 1;
        GameCalendar.currYear = 1444;

        if (CFG.oAI == null) {
            CFG.oAI = new AI();
        }
        Gdx.app = cachedApp;
        try {
            FileManager.initLoadInterface();
            if (CFG.lang == null) {
                CFG.lang = new LangManager("en");
                CFG.lang.initCivsBundle("en");
            }
            if (CFG.ideologiesMgr == null) {
                CFG.ideologiesMgr = new IdeologiesManager();
                CFG.ideologiesMgr.loadIdeologies();
            }
            if (CFG.terrainTypesManager == null) {
                CFG.terrainTypesManager = new TerrainTypesManager();
            }
            if (cachedMap == null) {
                CFG.menus = new MenuManager();
                cachedMap = new Map();
                cachedMap.initMapContinents();
            }
        } finally {
            CFG.menus = null;
            Gdx.app = null;
        }
    }

    private static Application cachedApp;
    private static Map cachedMap;

    private static class WorldBuilder {
        final Core core;
        final List<Civilization> civs = new ArrayList<Civilization>();
        final List<Province> provs = new ArrayList<Province>();

        WorldBuilder(int numProvs) throws Exception {
            this.core = new Core();
            CFG.core = this.core;

            // Neutral civ at index 0
            civs.add(makeCiv(0, "neu", "Neutral", 128, 128, 128, 0, 0));

            CFG.map = cachedMap;
            Gdx.app = cachedApp;
            try {
                for (int i = 0; i < numProvs; i++) {
                    Province_GameData2 gd2 = new Province_GameData2();
                    gd2.lPointsX = Arrays.asList((short) 0, (short) 10, (short) 10, (short) 0);
                    gd2.lPointsY = Arrays.asList((short) 0, (short) 0, (short) 10, (short) 10);
                    gd2.lProvinceBorder = new ArrayList<age.of.civilizations2.jakowski.lukasz.Province_Border_GameData>();
                    gd2.lNeighboringProvinces = new ArrayList<Short>();
                    gd2.lNeighboringSeaProvinces = new ArrayList<Short>();
                    Province_Info_GameData3 info = new Province_Info_GameData3();
                    gd2.provinceInfo = info;

                    Province p = new Province(i, gd2);
                    p.setWastelandLvl(-1);
                    p.getPop().setPopulationOfCivID(0, 1000 * (i + 1));
                    provs.add(p);
                }
            } finally {
                CFG.map = null;
                Gdx.app = null;
            }
            syncCoreLists();
        }

        private Civilization makeCiv(int id, String tag, String name, int r, int g, int b, int religion, int ideology) {
            Save_Civ_GameData gd = new Save_Civ_GameData();
            gd.sCivTag = tag;
            gd.sCivName = name;
            gd.iR = (short) r;
            gd.iG = (short) g;
            gd.iB = (short) b;
            gd.iReligionID = religion;
            gd.capitalProvinceID = -1;
            gd.puppetOfCivID = id;
            Civilization c = new Civilization(gd, id);
            c.setCivId(id);
            c.setCivName(name);
            c.setIdeology(ideology);
            return c;
        }

        int addCiv(String tag, String name, int r, int g, int b, int religion, int ideology, boolean isPlayer) throws Exception {
            int id = civs.size();
            Civilization c = makeCiv(id, tag, name, r, g, b, religion, ideology);
            c.setIsPlayer(isPlayer);
            civs.add(c);
            syncCoreLists();
            c.buildDiplomacy(true);
            for (int i = 0; i < civs.size(); i++) {
                civs.get(i).updateDiplomacy_AfterAddingCivilization();
            }
            return id;
        }

        void assignProvinces(int civID, int capitalProvID, int... provIDs) {
            Civilization c = civs.get(civID);
            for (int pID : provIDs) {
                Province p = provs.get(pID);
                p.setTrueOwnerOfProv(civID);
                p.setCivId(civID, false);
                p.updateArmy4(civID, 500);
                p.getPop().setPopulationOfCivID(civID, 5000 + pID * 1000);
            }
            c.setCapitalProvID(capitalProvID);
            provs.get(capitalProvID).setIsCapital(true);
            c.updateNumberOfUnits();
        }

        void setVassal(int vassalID, int lordID) {
            civs.get(vassalID).setPuppetOfCivId(lordID);
            VassalManager.registerVassalStart(vassalID, lordID);
        }

        @SuppressWarnings("unchecked")
        void syncCoreLists() throws Exception {
            Field fCivs = Core.class.getDeclaredField("lCivs");
            fCivs.setAccessible(true);
            fCivs.set(core, civs);
            Field fCivsSize = Core.class.getDeclaredField("iCivsSize");
            fCivsSize.setAccessible(true);
            fCivsSize.setInt(core, civs.size());

            Field fProvs = Core.class.getDeclaredField("lProvs");
            fProvs.setAccessible(true);
            fProvs.set(core, provs);
            Field fProvsSize = Core.class.getDeclaredField("iProvincesSize");
            fProvsSize.setAccessible(true);
            fProvsSize.setInt(core, provs.size());

            Field fWars = Core.class.getDeclaredField("lWars");
            fWars.setAccessible(true);
            if (fWars.get(core) == null) {
                fWars.set(core, new ArrayList<War_GameData>());
            }

            if (core.lAlliances == null) {
                core.lAlliances = new ArrayList<Alliance>();
                core.lAlliances.add(new Alliance("None"));
                core.iAlliancesSize = core.lAlliances.size();
            }
        }
    }

    private static void verifyGlobalInvariants(WorldBuilder wb, int playerID) {
        int civsSize = CFG.core.getCivsSize();
        for (int cID = 1; cID < civsSize; cID++) {
            Civilization c = CFG.core.getCiv(cID);
            if (c.getNumOfProvs() > 0) {
                int cap = c.getCapitalProvID();
                assertTrue(cap >= 0 && cap < CFG.core.getProvinSize(), "Living civ " + cID + " must have valid capitalProvID, got " + cap);
                Province capProv = CFG.core.getProv(cap);
                assertEquals(cID, capProv.getCivId(), "Capital province must be controlled by civ " + cID);
                assertTrue(capProv.isCapital(), "Capital province of civ " + cID + " must have isCapital()==true");

                int capCount = 0;
                for (int i = 0; i < c.getNumOfProvs(); i++) {
                    if (CFG.core.getProv(c.getProvID(i)).isCapital()) capCount++;
                }
                assertEquals(1, capCount, "Living civ " + cID + " must have exactly 1 capital province");
            } else {
                assertEquals(-1, c.getCapitalProvID(), "Eliminated civ " + cID + " must have capitalProvID == -1");
                assertEquals(0, c.getNumberOfUnits(), "Eliminated civ " + cID + " must have 0 units");
                assertEquals(cID, c.getPuppetOfCiv(), "Eliminated civ " + cID + " must not remain a puppet");
                for (int pID = 0; pID < CFG.core.getProvinSize(); pID++) {
                    Province p = CFG.core.getProv(pID);
                    assertTrue(p.getCivId() != cID, "Eliminated civ " + cID + " still controls prov " + pID);
                    assertTrue(p.getTrueOwnerOfProv() != cID, "Eliminated civ " + cID + " is still trueOwner of prov " + pID);
                    assertEquals(0, p.getArmyCivID1(cID), "Eliminated civ " + cID + " still has army in prov " + pID);
                }
            }
        }

        // Verify lord vassals list matches puppetOfCivID
        Civilization player = CFG.core.getCiv(playerID);
        Set<Integer> listed = new HashSet<Integer>();
        for (int i = 0; i < player.civGD.vassals.size(); i++) {
            int vID = player.civGD.vassals.get(i).iCivID;
            assertTrue(CFG.core.getCiv(vID).getNumOfProvs() > 0, "Zero-province phantom vassal in civGD.vassals: " + vID);
            assertEquals(playerID, CFG.core.getCiv(vID).getPuppetOfCiv(), "civGD.vassals mismatch for " + vID);
            listed.add(vID);
        }
        assertEquals(listed.size(), player.civGD.iVassalsSize, "iVassalsSize mismatch");
        for (int cID = 1; cID < civsSize; cID++) {
            if (cID == playerID) continue;
            if (CFG.core.getCiv(cID).getNumOfProvs() > 0 && CFG.core.getCiv(cID).getPuppetOfCiv() == playerID) {
                assertTrue(listed.contains(cID), "Active vassal " + cID + " missing from civGD.vassals");
            }
        }
    }

    // -------------------------------------------------------------------------
    // Tests
    // -------------------------------------------------------------------------

    private static void testF1_ListingAndReconciliation() throws Exception {
        WorldBuilder wb = new WorldBuilder(6);
        int player = wb.addCiv("pol", "Poland", 200, 30, 30, 0, 0, true);
        int v1 = wb.addCiv("ukr", "Ukraine", 220, 200, 20, 0, 0, false);
        int v2 = wb.addCiv("lit", "Lithuania", 100, 180, 50, 0, 0, false);
        int dead = wb.addCiv("gal", "Galicia", 50, 100, 150, 0, 0, false);

        wb.assignProvinces(player, 0, 0, 1);
        wb.assignProvinces(v1, 2, 2, 3);
        wb.assignProvinces(v2, 4, 4, 5);
        wb.setVassal(v1, player);
        wb.setVassal(v2, player);

        // Corrupt player's vassals list: add dead civ, remove v2 from civGD.vassals
        CFG.core.getCiv(player).addVassalN(dead);
        CFG.core.getCiv(player).removeVassalN(v2);

        List<Integer> listed = VassalReorgManager.getPlayerVassals(player);
        assertEquals(2, listed.size(), "Should list 2 active vassals");
        assertTrue(listed.contains(v1) && listed.contains(v2), "Should contain v1 and v2");
        assertTrue(!listed.contains(dead), "Should exclude 0-province civ");
        assertTrue(VassalReorgManager.isPlayerVassal(player, v1), "v1 is player vassal");
        assertTrue(!VassalReorgManager.isPlayerVassal(player, player), "player is not own vassal");
        assertTrue(!VassalReorgManager.isPlayerVassal(player, dead), "dead civ is not player vassal");
        verifyGlobalInvariants(wb, player);
    }

    private static void testF2_F3_MergeVassalsFullFreedomAndCleanup() throws Exception {
        WorldBuilder wb = new WorldBuilder(10);
        int player = wb.addCiv("fra", "France", 30, 60, 200, 0, 1, true);
        int vTarget = wb.addCiv("bri", "Brittany", 100, 100, 200, 0, 1, false);
        int vAbs1 = wb.addCiv("nor", "Normandy", 180, 50, 50, 0, 1, false);
        int vAbs2 = wb.addCiv("bur", "Burgundy", 120, 20, 40, 0, 1, false);
        int subVassal = wb.addCiv("lor", "Lorraine", 90, 90, 90, 0, 1, false);
        int enemy = wb.addCiv("eng", "England", 220, 20, 20, 0, 0, false);

        wb.assignProvinces(player, 0, 0, 1);
        wb.assignProvinces(vTarget, 2, 2);
        wb.assignProvinces(vAbs1, 3, 3, 4);
        wb.assignProvinces(vAbs2, 5, 5, 6);
        wb.assignProvinces(subVassal, 7, 7);
        wb.assignProvinces(enemy, 8, 8, 9);

        wb.setVassal(vTarget, player);
        wb.setVassal(vAbs1, player);
        wb.setVassal(vAbs2, player);
        wb.setVassal(subVassal, vAbs1); // nested sub-vassal

        // Hostile conditions: 0 gold, 0 diplo, -80 relation, 95% liberty desire, active war, stray army, gold, alliance
        CFG.core.getCiv(player).setGold(0);
        CFG.core.getCiv(player).setDiploPoints(0);
        CFG.core.getCiv(vAbs1).setRelationD(player, -80.0f);
        CFG.core.getCiv(vAbs1).setVassalLibertyDesire(95.0f);
        CFG.core.getCiv(vAbs1).setGold(750);
        CFG.core.getCiv(vAbs2).setGold(250);
        CFG.core.getCiv(vTarget).setGold(100);
        CFG.core.getProv(9).updateArmy4(vAbs1, 333); // stray army in enemy prov 9
        CFG.core.getProv(3).updateArmy4(vTarget, 200); // target army already stationed in prov 3

        // Create war between vAbs1 and enemy
        CFG.core.addWarData(vAbs1, enemy);
        CFG.core.getCiv(vAbs1).isAtWarWithCivs.add(enemy);
        CFG.core.getCiv(enemy).isAtWarWithCivs.add(vAbs1);
        CFG.core.getCiv(vAbs1).setRelationWar(enemy, -100.0f);
        CFG.core.getCiv(enemy).setRelationWar(vAbs1, -100.0f);

        // Create Alliance containing player & vAbs1
        Alliance al = new Alliance("TestAlliance");
        al.addCivilization(player);
        al.addCivilization(vAbs1);
        CFG.core.lAlliances.add(al);
        CFG.core.iAlliancesSize = CFG.core.lAlliances.size();
        CFG.core.getCiv(player).setAlliance(CFG.core.iAlliancesSize - 1);
        CFG.core.getCiv(vAbs1).setAlliance(CFG.core.iAlliancesSize - 1);

        // Reject invalid self-merge / target-in-absorbed
        ActionResult badRes = VassalReorgManager.mergeVassals(player, vTarget, Arrays.asList(vTarget, vAbs1));
        assertTrue(!badRes.success, "Must reject target in absorbed list");
        assertEquals(2, CFG.core.getCiv(vAbs1).getNumOfProvs(), "Failed merge must not mutate state");

        ActionResult res = VassalReorgManager.mergeVassals(player, vTarget, Arrays.asList(vAbs1, vAbs2));
        assertTrue(res.success, "Merge must succeed with full freedom: " + res.getMessage());
        assertEquals(4, res.affectedProvinces, "4 provinces should be transferred");
        assertEquals(5, CFG.core.getCiv(vTarget).getNumOfProvs(), "vTarget should own 5 provinces");
        assertEquals(0, CFG.core.getCiv(vAbs1).getNumOfProvs(), "vAbs1 should have 0 provinces");
        assertEquals(0, CFG.core.getCiv(vAbs2).getNumOfProvs(), "vAbs2 should have 0 provinces");
        assertEquals(1100, (int) CFG.core.getCiv(vTarget).getGold(), "Treasury should merge (100+750+250)");
        assertEquals(700, CFG.core.getProv(3).getArmyCivID1(vTarget), "Armies in prov 3 should merge (500+200)");
        assertEquals(333, CFG.core.getProv(9).getArmyCivID1(vTarget), "Stray army in prov 9 should move to vTarget");
        assertTrue(!CFG.core.getCivsAtWar(vAbs1, enemy), "Eliminated vAbs1 must not remain at war");
        assertEquals(0, CFG.core.getWarsSize(), "Empty war should be removed");
        assertEquals(player, CFG.core.getCiv(subVassal).getPuppetOfCiv(), "Sub-vassal must reparent to player");
        assertTrue(CFG.core.getProv(3).getCores().getHaveACore(vTarget), "Target vassal should gain core");
        verifyGlobalInvariants(wb, player);
    }

    private static void testF4_TakeProvincesPartialCapitalAndFullElimination() throws Exception {
        WorldBuilder wb = new WorldBuilder(5);
        int player = wb.addCiv("cas", "Castile", 220, 180, 40, 0, 0, true);
        int v1 = wb.addCiv("nav", "Navarra", 180, 60, 60, 0, 0, false);
        int foreign = wb.addCiv("por", "Portugal", 40, 150, 40, 0, 0, false);

        wb.assignProvinces(player, 0, 0, 1);
        wb.assignProvinces(v1, 2, 2, 3);
        wb.assignProvinces(foreign, 4, 4);
        wb.setVassal(v1, player);

        // Reject taking foreign province
        ActionResult bad = VassalReorgManager.takeProvincesFromVassal(player, Collections.singletonList(4));
        assertTrue(!bad.success, "Must reject taking foreign province");

        // Take v1's capital (prov 2) while prov 3 remains
        ActionResult partial = VassalReorgManager.takeProvincesFromVassal(player, Collections.singletonList(2));
        assertTrue(partial.success, "Partial take including capital must succeed");
        assertEquals(player, CFG.core.getProv(2).getCivId(), "Player should own prov 2");
        assertTrue(!CFG.core.getProv(2).isCapital(), "Former vassal capital must have isCapital()==false");
        assertEquals(3, CFG.core.getCiv(v1).getCapitalProvID(), "Vassal capital must relocate to prov 3");
        assertTrue(CFG.core.getProv(3).isCapital(), "New vassal capital prov 3 must have isCapital()==true");
        verifyGlobalInvariants(wb, player);

        // Take remaining prov 3 -> full elimination of v1
        ActionResult full = VassalReorgManager.takeProvincesFromVassal(player, Collections.singletonList(3));
        assertTrue(full.success, "Taking last province must succeed");
        assertEquals(0, CFG.core.getCiv(v1).getNumOfProvs(), "v1 eliminated");
        assertTrue(!VassalReorgManager.isPlayerVassal(player, v1), "v1 no longer listed as vassal");
        verifyGlobalInvariants(wb, player);
    }

    private static void testF5_TransferBetweenVassals() throws Exception {
        WorldBuilder wb = new WorldBuilder(6);
        int player = wb.addCiv("hab", "Austria", 230, 230, 230, 0, 0, true);
        int v1 = wb.addCiv("boh", "Bohemia", 180, 120, 40, 0, 0, false);
        int v2 = wb.addCiv("hun", "Hungary", 140, 80, 40, 0, 0, false);

        wb.assignProvinces(player, 0, 0, 1);
        wb.assignProvinces(v1, 2, 2, 3);
        wb.assignProvinces(v2, 4, 4, 5);
        wb.setVassal(v1, player);
        wb.setVassal(v2, player);

        // Transfer v1's capital (prov 2) to v2
        ActionResult res = VassalReorgManager.transferProvincesBetweenVassals(player, v2, Collections.singletonList(2));
        assertTrue(res.success, "Transfer between vassals must succeed");
        assertEquals(v2, CFG.core.getProv(2).getCivId(), "Prov 2 should belong to v2");
        assertEquals(3, CFG.core.getCiv(v1).getCapitalProvID(), "v1 capital must move to prov 3");
        assertTrue(CFG.core.getProv(3).isCapital(), "prov 3 isCapital()==true");
        assertTrue(!CFG.core.getProv(2).isCapital(), "prov 2 isCapital()==false");
        verifyGlobalInvariants(wb, player);

        // Transfer remaining prov 3 -> v1 eliminated
        ActionResult res2 = VassalReorgManager.transferProvincesBetweenVassals(player, v2, Collections.singletonList(3));
        assertTrue(res2.success, "Transfer of last province must succeed");
        assertEquals(4, CFG.core.getCiv(v2).getNumOfProvs(), "v2 should have 4 provinces");
        assertEquals(0, CFG.core.getCiv(v1).getNumOfProvs(), "v1 should have 0 provinces");
        verifyGlobalInvariants(wb, player);
    }

    private static void testF6_GiveProvincesAndPlayerSurvivalGuard() throws Exception {
        WorldBuilder wb = new WorldBuilder(5);
        int player = wb.addCiv("mos", "Muscovy", 100, 160, 80, 0, 0, true);
        int v1 = wb.addCiv("rya", "Ryazan", 140, 190, 90, 0, 0, false);

        wb.assignProvinces(player, 0, 0, 1, 2);
        wb.assignProvinces(v1, 3, 3, 4);
        wb.setVassal(v1, player);

        // Must reject giving away ALL player provinces
        ActionResult rejectAll = VassalReorgManager.giveProvincesToVassal(player, v1, Arrays.asList(0, 1, 2));
        assertTrue(!rejectAll.success, "Player survival guard must reject giving away all provinces");
        assertEquals(3, CFG.core.getCiv(player).getNumOfProvs(), "Player must still have 3 provinces");

        // Give away player's capital (prov 0) + prov 1, keeping prov 2
        ActionResult giveCap = VassalReorgManager.giveProvincesToVassal(player, v1, Arrays.asList(0, 1));
        assertTrue(giveCap.success, "Giving subset including capital must succeed");
        assertEquals(1, CFG.core.getCiv(player).getNumOfProvs(), "Player retains 1 province");
        assertEquals(2, CFG.core.getCiv(player).getCapitalProvID(), "Player capital relocated to prov 2");
        assertTrue(CFG.core.getProv(2).isCapital(), "Player new capital prov 2 has isCapital()==true");
        assertTrue(!CFG.core.getProv(0).isCapital(), "Old player capital prov 0 has isCapital()==false");
        assertEquals(v1, CFG.core.getProv(0).getCivId(), "v1 owns prov 0");
        verifyGlobalInvariants(wb, player);
    }

    private static void testF7_DirectAnnexAndLiberate() throws Exception {
        WorldBuilder wb = new WorldBuilder(6);
        int player = wb.addCiv("ott", "Ottomans", 120, 200, 100, 0, 0, true);
        int v1 = wb.addCiv("wal", "Wallachia", 200, 180, 60, 0, 0, false);
        int v2 = wb.addCiv("mol", "Moldavia", 190, 140, 80, 0, 0, false);

        wb.assignProvinces(player, 0, 0, 1);
        wb.assignProvinces(v1, 2, 2, 3);
        wb.assignProvinces(v2, 4, 4, 5);
        wb.setVassal(v1, player);
        wb.setVassal(v2, player);

        // Hostile conditions for direct annex
        CFG.core.getCiv(v1).setRelationD(player, -90.0f);
        CFG.core.getCiv(v1).setVassalLibertyDesire(99.0f);
        ActionResult annexRes = VassalReorgManager.annexVassalDirect(player, v1);
        assertTrue(annexRes.success, "Direct annex must succeed regardless of relations/liberty/timer");
        assertEquals(4, CFG.core.getCiv(player).getNumOfProvs(), "Player should own 4 provinces");
        assertEquals(0, CFG.core.getCiv(v1).getNumOfProvs(), "v1 eliminated");
        verifyGlobalInvariants(wb, player);

        // Liberate v2 (with Alliance cleanup check)
        Alliance al = new Alliance("OttomanBloc");
        al.addCivilization(player);
        al.addCivilization(v2);
        CFG.core.lAlliances.add(al);
        CFG.core.iAlliancesSize = CFG.core.lAlliances.size();
        CFG.core.getCiv(player).setAlliance(CFG.core.iAlliancesSize - 1);
        CFG.core.getCiv(v2).setAlliance(CFG.core.iAlliancesSize - 1);
        CFG.core.getCiv(v2).setVassalLibertyDesire(65.0f);

        ActionResult libRes = VassalReorgManager.liberateVassal(player, v2);
        assertTrue(libRes.success, "Liberate must succeed");
        assertEquals(v2, CFG.core.getCiv(v2).getPuppetOfCiv(), "v2 is now independent");
        assertTrue(!VassalReorgManager.isPlayerVassal(player, v2), "v2 no longer player vassal");
        assertEquals(0, CFG.core.getCiv(v2).getAlliance(), "v2 removed from lord alliance");
        assertTrue(CFG.core.getCiv(v2).getVassalLibertyDesire() == 0.0f, "Liberty desire reset to 0");
        verifyGlobalInvariants(wb, player);
    }

    private static void testF8_SyncReligionIdeologyColor() throws Exception {
        WorldBuilder wb = new WorldBuilder(4);
        int player = wb.addCiv("ger", "Germany", 90, 95, 100, 3, 2, true);
        int v1 = wb.addCiv("bav", "Bavaria", 200, 220, 255, 1, 0, false);

        wb.assignProvinces(player, 0, 0, 1);
        wb.assignProvinces(v1, 2, 2, 3);
        wb.setVassal(v1, player);
        int origR = CFG.core.getCiv(v1).getR();

        // Sync religion only
        ActionResult r1 = VassalReorgManager.syncVassalWithLord(player, v1, true, false, false);
        assertTrue(r1.success, "Sync religion must succeed");
        assertEquals(3, CFG.core.getCiv(v1).getReligionID(), "Religion should match lord");
        assertEquals(0, CFG.core.getCiv(v1).getIdeology(), "Ideology should stay unchanged");
        assertEquals(origR, CFG.core.getCiv(v1).getR(), "Color R should stay unchanged");

        // Sync all vassals (ideology + color)
        ActionResult rAll = VassalReorgManager.syncAllVassalsWithLord(player, false, true, true);
        assertTrue(rAll.success, "Sync all vassals must succeed");
        assertEquals(2, CFG.core.getCiv(v1).getIdeology(), "Ideology should match lord");
        assertEquals(90, CFG.core.getCiv(v1).getR(), "Color R should match lord");
        assertEquals(95, CFG.core.getCiv(v1).getG(), "Color G should match lord");
        assertEquals(100, CFG.core.getCiv(v1).getB(), "Color B should match lord");
        verifyGlobalInvariants(wb, player);
    }

    private static void testF9_CreateVassalAndCandidates() throws Exception {
        WorldBuilder wb = new WorldBuilder(7);
        int player = wb.addCiv("rus", "Russia", 50, 140, 60, 0, 0, true);
        int v1 = wb.addCiv("bel", "Belarus", 100, 190, 120, 0, 0, false);
        int deadCoreCiv = wb.addCiv("cri", "Crimea", 120, 190, 200, 0, 0, false);

        wb.assignProvinces(player, 0, 0, 1, 2, 3, 4);
        wb.assignProvinces(v1, 5, 5, 6);
        wb.setVassal(v1, player);
        CFG.core.getProv(3).buildProvinceCore();
        CFG.core.getProv(3).getCores().addNewCore(deadCoreCiv, 1);

        // Candidate listing checks
        List<CivCandidate> all = VassalReorgManager.getAvailableVassalCandidates(Arrays.asList(3, 4), "", 50);
        assertTrue(all.size() > 0, "Should return available candidates");
        assertTrue("cri".equals(all.get(0).tag) && all.get(0).hasCoreInSelection, "Core-bearing dead civ 'cri' should sort first");
        for (CivCandidate cand : all) {
            assertTrue(!"rus".equals(cand.tag) && !"bel".equals(cand.tag), "Living civ tags must not appear in candidates");
        }

        // Reject living civ tag
        ActionResult badLive = VassalReorgManager.createVassalFromProvinces(player, "bel", Arrays.asList(2), 2);
        assertTrue(!badLive.success, "Must reject living civ tag");

        // Reject releasing all player provinces
        ActionResult badAll = VassalReorgManager.createVassalFromProvinces(player, "ukr", Arrays.asList(0, 1, 2, 3, 4), 2);
        assertTrue(!badAll.success, "Must reject releasing all player provinces");

        // Create from mixed player (3) + vassal (5, 6 -> eliminates v1!)
        ActionResult created1 = VassalReorgManager.createVassalFromProvinces(player, "cri", Arrays.asList(3, 5, 6), 5);
        assertTrue(created1.success, "Create vassal 'cri' must succeed: " + created1.getMessage());
        assertEquals(deadCoreCiv, created1.createdCivID, "Should revive dead civ slot");
        assertEquals(3, CFG.core.getCiv(created1.createdCivID).getNumOfProvs(), "New vassal should own 3 provinces");
        assertEquals(5, CFG.core.getCiv(created1.createdCivID).getCapitalProvID(), "Preferred capital prov 5 should be set");
        assertEquals(0, CFG.core.getCiv(v1).getNumOfProvs(), "v1 lost all provinces and must be eliminated");
        assertTrue(VassalReorgManager.isPlayerVassal(player, created1.createdCivID), "New civ is player's vassal");

        // Create two random ("ran") vassals consecutively without collision
        ActionResult ran1 = VassalReorgManager.createVassalFromProvinces(player, "ran", Collections.singletonList(2), 2);
        ActionResult ran2 = VassalReorgManager.createVassalFromProvinces(player, "ran", Collections.singletonList(4), 4);
        assertTrue(ran1.success && ran2.success,
                "Multiple 'ran' vassals must succeed without collision: ran1=(" + ran1.success + ", " + ran1.getMessage() + "), ran2=(" + ran2.success + ", " + ran2.getMessage() + ")");
        assertTrue(ran1.createdCivID != ran2.createdCivID, "Two 'ran' vassals must have distinct civ IDs");
        assertEquals(1, CFG.core.getCiv(ran1.createdCivID).getNumOfProvs(), "ran1 owns 1 prov");
        assertEquals(1, CFG.core.getCiv(ran2.createdCivID).getNumOfProvs(), "ran2 owns 1 prov");
        assertTrue(!CFG.core.getCiv(ran1.createdCivID).getCivTag().equals(CFG.core.getCiv(ran2.createdCivID).getCivTag()),
                "Random vassals should have distinct tags to avoid Core.releaseVassal bug");
        verifyGlobalInvariants(wb, player);
    }

    private static void testBilingualMessages() {
        CFG.lang = null;
        ActionResult enRes = VassalReorgManager.annexVassalDirect(-1, -1);
        assertTrue(!enRes.success && enRes.getMessage().equals(enRes.messageEn), "Should return English when CFG.lang is null");

        CFG.lang = new LangManager("ua");
        ActionResult uaRes = VassalReorgManager.annexVassalDirect(-1, -1);
        assertTrue(!uaRes.success && uaRes.getMessage().equals(uaRes.messageUa), "Should return Ukrainian when CFG.lang is ua");

        CFG.lang = new LangManager("en");
        CFG.lang.initCivsBundle("en");
    }

    private static void testOccupiedProvinceEdgeCases() throws Exception {
        WorldBuilder wb = new WorldBuilder(7);
        int player = wb.addCiv("spa", "Spain", 220, 180, 30, 0, 0, true);
        int vTarget = wb.addCiv("ara", "Aragon", 200, 120, 40, 0, 0, false);
        int vAbs = wb.addCiv("nap", "Naples", 100, 140, 200, 0, 0, false);
        int enemy = wb.addCiv("tun", "Tunis", 80, 160, 80, 0, 0, false);

        wb.assignProvinces(player, 0, 0, 1);
        wb.assignProvinces(vTarget, 2, 2);
        wb.assignProvinces(vAbs, 3, 3, 4, 5);
        wb.assignProvinces(enemy, 6, 6);
        wb.setVassal(vTarget, player);
        wb.setVassal(vAbs, player);

        // Prov 3 (vAbs capital) is occupied by external enemy; prov 4 is occupied by vTarget
        CFG.core.getProv(3).setCivId(enemy, false);
        CFG.core.getProv(4).setCivId(vTarget, false);

        ActionResult mergeRes = VassalReorgManager.mergeVassals(player, vTarget, Collections.singletonList(vAbs));
        assertTrue(mergeRes.success, "Merge with occupied provinces must succeed");
        assertEquals(enemy, CFG.core.getProv(3).getCivId(), "External enemy keeps occupation control of prov 3");
        assertEquals(vTarget, CFG.core.getProv(3).getTrueOwnerOfProv(), "De jure trueOwner of prov 3 transfers to vTarget");
        assertTrue(!CFG.core.getProv(3).isCapital(), "Eliminated vAbs capital flag cleared even under occupation");
        assertEquals(vTarget, CFG.core.getProv(4).getCivId(), "Friendly occupation resolves to vTarget");
        assertEquals(vTarget, CFG.core.getProv(4).getTrueOwnerOfProv(), "True owner of prov 4 is vTarget");
        assertEquals(0, CFG.core.getCiv(vAbs).getNumOfProvs(), "vAbs eliminated cleanly");
        verifyGlobalInvariants(wb, player);
    }

    private static void testBoundaryRejectionsAndNullLangSafety() throws Exception {
        WorldBuilder wb = new WorldBuilder(6);
        int player = wb.addCiv("swe", "Sweden", 40, 100, 200, 0, 0, true);
        int v1 = wb.addCiv("fin", "Finland", 220, 220, 240, 0, 0, false);

        wb.assignProvinces(player, 0, 0, 1, 2);
        wb.assignProvinces(v1, 3, 3);
        wb.setVassal(v1, player);

        // Mark prov 4 as wasteland and prov 5 as sea
        CFG.core.getProv(4).setWastelandLvl(1);
        Field fSea = Province.class.getDeclaredField("seaProvince");
        fSea.setAccessible(true);
        fSea.setBoolean(CFG.core.getProv(5), true);

        assertTrue(!VassalReorgManager.takeProvincesFromVassal(player, null).success, "Must reject null provIDs");
        assertTrue(!VassalReorgManager.takeProvincesFromVassal(player, Collections.<Integer>emptyList()).success, "Must reject empty provIDs");
        assertTrue(!VassalReorgManager.giveProvincesToVassal(player, v1, Collections.singletonList(4)).success, "Must reject wasteland province");
        assertTrue(!VassalReorgManager.giveProvincesToVassal(player, v1, Collections.singletonList(5)).success, "Must reject sea province");
        assertTrue(!VassalReorgManager.transferProvincesBetweenVassals(player, v1, Collections.singletonList(3)).success, "Must reject self-transfer");
        assertTrue(!VassalReorgManager.liberateVassal(player, player).success, "Must reject liberating self");

        // Test createVassalFromProvinces with preferredCapitalProvID = -1 and CFG.lang == null
        LangManager prevLang = CFG.lang;
        CFG.lang = null;
        try {
            // prov 2 has higher pop than prov 1 (see WorldBuilder: 5000 + pID * 1000)
            ActionResult res = VassalReorgManager.createVassalFromProvinces(player, "nor_custom", Arrays.asList(1, 2), -1);
            assertTrue(res.success && res.createdCivID > 0, "Create vassal must succeed with CFG.lang == null");
            assertEquals(2, CFG.core.getCiv(res.createdCivID).getCapitalProvID(), "Auto-selected capital should be highest pop prov 2");
            assertTrue(CFG.core.getProv(2).isCapital(), "Auto-selected capital must have isCapital()==true");

            ActionResult syncRes = VassalReorgManager.syncVassalWithLord(player, res.createdCivID, true, true, true);
            assertTrue(syncRes.success, "Sync must succeed with CFG.lang == null");
        } finally {
            CFG.lang = prevLang;
        }
        verifyGlobalInvariants(wb, player);
    }

    public static void main(String[] args) throws Exception {
        initHeadlessGdxAndManagers();

        testF1_ListingAndReconciliation();
        passed++;
        System.out.println("[PASS] testF1_ListingAndReconciliation");

        testF2_F3_MergeVassalsFullFreedomAndCleanup();
        passed++;
        System.out.println("[PASS] testF2_F3_MergeVassalsFullFreedomAndCleanup");

        testF4_TakeProvincesPartialCapitalAndFullElimination();
        passed++;
        System.out.println("[PASS] testF4_TakeProvincesPartialCapitalAndFullElimination");

        testF5_TransferBetweenVassals();
        passed++;
        System.out.println("[PASS] testF5_TransferBetweenVassals");

        testF6_GiveProvincesAndPlayerSurvivalGuard();
        passed++;
        System.out.println("[PASS] testF6_GiveProvincesAndPlayerSurvivalGuard");

        testF7_DirectAnnexAndLiberate();
        passed++;
        System.out.println("[PASS] testF7_DirectAnnexAndLiberate");

        testF8_SyncReligionIdeologyColor();
        passed++;
        System.out.println("[PASS] testF8_SyncReligionIdeologyColor");

        testF9_CreateVassalAndCandidates();
        passed++;
        System.out.println("[PASS] testF9_CreateVassalAndCandidates");

        testBilingualMessages();
        passed++;
        System.out.println("[PASS] testBilingualMessages");

        testOccupiedProvinceEdgeCases();
        passed++;
        System.out.println("[PASS] testOccupiedProvinceEdgeCases");

        testBoundaryRejectionsAndNullLangSafety();
        passed++;
        System.out.println("[PASS] testBoundaryRejectionsAndNullLangSafety");

        System.out.println("M1 UNIT TESTS SUMMARY: passed=" + passed + ", failed=" + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }
}
