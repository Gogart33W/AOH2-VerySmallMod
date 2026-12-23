package age.of.civilizations2.jakowski.lukasz.Menus.Vassal;

import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Civilization;
import age.of.civilizations2.jakowski.lukasz.Files.FileManager;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.GameValues.GameValues;
import age.of.civilizations2.jakowski.lukasz.HistoryLog.HistoryLog_Annexation;
import age.of.civilizations2.jakowski.lukasz.HistoryLog.HistoryLog_IsNotVassal;
import age.of.civilizations2.jakowski.lukasz.HistoryLog.HistoryLog_IsVassal;
import age.of.civilizations2.jakowski.lukasz.Province;
import age.of.civilizations2.jakowski.lukasz.Save.Save_Civ_GameData;
import age.of.civilizations2.jakowski.lukasz.Vassal_GameData;
import age.of.civilizations2.jakowski.lukasz.War_GameData;
import com.badlogic.gdx.Gdx;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * VassalReorgManager — headless-safe full-freedom backend for vassal and territory
 * reorganization (F1–F9):
 * - Vassal listing & reconciliation (F1)
 * - Atomic army-safe province transfers & capital/elimination invariants (F2)
 * - Merge vassals, take provinces, transfer between vassals, give provinces to vassal (F3–F6)
 * - Direct annexation, liberation, religion/ideology/color sync, create vassal from provinces (F7–F9)
 *
 * Imposes zero gold, diplomacy point, relation, cooldown timer, liberty desire, peace, or adjacency restrictions.
 */
public class VassalReorgManager {

    public static class ActionResult {
        public final boolean success;
        public final String messageEn;
        public final String messageUa;
        public final int affectedProvinces;
        public final int createdCivID;

        public ActionResult(boolean success, String messageEn, String messageUa, int affectedProvinces, int createdCivID) {
            this.success = success;
            this.messageEn = messageEn;
            this.messageUa = messageUa;
            this.affectedProvinces = affectedProvinces;
            this.createdCivID = createdCivID;
        }

        public String getMessage() {
            return isUkrainian() ? messageUa : messageEn;
        }
    }

    public static class CivCandidate {
        public final String tag;
        public final String displayName;
        public final boolean hasCoreInSelection;

        public CivCandidate(String tag, String displayName, boolean hasCoreInSelection) {
            this.tag = tag;
            this.displayName = displayName;
            this.hasCoreInSelection = hasCoreInSelection;
        }
    }

    private static ActionResult fail(String en, String ua) {
        return new ActionResult(false, en, ua, 0, -1);
    }

    private static ActionResult ok(String en, String ua, int affectedProvinces, int createdCivID) {
        return new ActionResult(true, en, ua, affectedProvinces, createdCivID);
    }

    public static boolean isUkrainian() {
        try {
            return CFG.lang != null && "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean isValidCivID(int civID) {
        return CFG.core != null
                && civID > 0
                && civID < CFG.core.getCivsSize()
                && CFG.core.getCiv(civID) != null;
    }

    private static boolean isValidProvID(int provID) {
        return CFG.core != null
                && provID >= 0
                && provID < CFG.core.getProvinSize()
                && CFG.core.getProv(provID) != null;
    }

    private static boolean isLandClaimableProvince(Province p) {
        return p != null && !p.getSeaProv() && p.getWastelandLvl() < 0;
    }

    private static String safeCivName(int civID) {
        if (!isValidCivID(civID)) {
            return "#" + civID;
        }
        String name = CFG.core.getCiv(civID).getCivName();
        if (name != null && !name.isEmpty()) {
            return name;
        }
        String tag = CFG.core.getCiv(civID).getCivTag();
        return (tag != null && !tag.isEmpty()) ? tag : ("#" + civID);
    }

    // -------------------------------------------------------------------------
    // F1: Vassal Listing & Reconciliation
    // -------------------------------------------------------------------------

    public static boolean isPlayerVassal(int playerCivID, int civID) {
        if (!isValidCivID(playerCivID) || !isValidCivID(civID) || playerCivID == civID) {
            return false;
        }
        Civilization c = CFG.core.getCiv(civID);
        return c.getNumOfProvs() > 0 && c.getPuppetOfCiv() == playerCivID;
    }

    public static void reconcileVassalList(int lordCivID) {
        if (!isValidCivID(lordCivID)) {
            return;
        }
        Civilization lord = CFG.core.getCiv(lordCivID);
        if (lord.civGD != null && lord.civGD.vassals != null) {
            for (int idx = lord.civGD.vassals.size() - 1; idx >= 0; idx--) {
                Vassal_GameData vg = lord.civGD.vassals.get(idx);
                if (vg == null) {
                    lord.civGD.vassals.remove(idx);
                    continue;
                }
                int vID = vg.iCivID;
                if (!isValidCivID(vID)
                        || vID == lordCivID
                        || CFG.core.getCiv(vID).getNumOfProvs() <= 0
                        || CFG.core.getCiv(vID).getPuppetOfCiv() != lordCivID) {
                    lord.civGD.vassals.remove(idx);
                }
            }
            lord.civGD.iVassalsSize = lord.civGD.vassals.size();
        }

        int civsSize = CFG.core.getCivsSize();
        for (int i = 1; i < civsSize; i++) {
            if (i == lordCivID) continue;
            Civilization c = CFG.core.getCiv(i);
            if (c == null) continue;
            if (c.getNumOfProvs() <= 0) {
                if (c.getPuppetOfCiv() == lordCivID) {
                    c.setPuppetOfCivId(i);
                    lord.removeVassalN(i);
                }
                continue;
            }
            if (c.getPuppetOfCiv() == lordCivID) {
                lord.addVassalN(i);
            }
        }
        if (lord.civGD != null && lord.civGD.vassals != null) {
            lord.civGD.iVassalsSize = lord.civGD.vassals.size();
        }
    }

    public static List<Integer> getPlayerVassals(int playerCivID) {
        List<Integer> result = new ArrayList<Integer>();
        if (!isValidCivID(playerCivID)) {
            return result;
        }
        reconcileVassalList(playerCivID);
        int civsSize = CFG.core.getCivsSize();
        for (int i = 1; i < civsSize; i++) {
            if (isPlayerVassal(playerCivID, i)) {
                result.add(i);
            }
        }
        return result;
    }

    // -------------------------------------------------------------------------
    // F2: Atomic Province Transfer, Capital & Elimination Invariants
    // -------------------------------------------------------------------------

    private static void transferProvinceAtomic(int provID, int oldOwnerID, int newOwnerID,
                                               boolean mergeArmies, boolean addCore, boolean resetRevRisk) {
        Province p = CFG.core.getProv(provID);
        if (p == null || oldOwnerID == newOwnerID) {
            return;
        }

        int oldOwnerArmy = (oldOwnerID > 0) ? p.getArmyCivID1(oldOwnerID) : 0;
        int newOwnerArmy = (newOwnerID > 0) ? p.getArmyCivID1(newOwnerID) : 0;

        if (oldOwnerID > 0) {
            p.updateArmy4(oldOwnerID, 0);
        }
        if (newOwnerID > 0) {
            p.updateArmy4(newOwnerID, 0);
        }

        if (p.isCapital() || (isValidCivID(oldOwnerID) && CFG.core.getCiv(oldOwnerID).getCapitalProvID() == provID)) {
            p.setIsCapital(false);
            p.removeCapitalCityIcon();
        }

        p.setTrueOwnerOfProv(newOwnerID);
        p.setCivId(newOwnerID, false);

        if (mergeArmies) {
            int combined = oldOwnerArmy + newOwnerArmy;
            if (combined > 0) {
                p.updateArmy4(newOwnerID, combined);
            }
        } else {
            if (newOwnerArmy > 0) {
                p.updateArmy4(newOwnerID, newOwnerArmy);
            }
            if (oldOwnerArmy > 0 && oldOwnerID > 0) {
                p.updateArmy4(oldOwnerID, oldOwnerArmy);
            }
        }

        if (addCore) {
            if (p.getCores() == null) {
                p.buildProvinceCore();
            }
            if (p.getCores() != null && !p.getCores().getHaveACore(newOwnerID)) {
                p.getCores().addNewCore(newOwnerID, GameCalendar.TURNID);
            }
        }
        if (resetRevRisk) {
            p.setRevRisk(0.0f);
        }
    }

    private static void ensureValidCapital(int civID) {
        if (!isValidCivID(civID)) {
            return;
        }
        Civilization civ = CFG.core.getCiv(civID);
        if (civ.getNumOfProvs() <= 0) {
            civ.setCapitalProvID(-1);
            return;
        }
        int cap = civ.getCapitalProvID();
        Province capProv = isValidProvID(cap) ? CFG.core.getProv(cap) : null;
        if (capProv == null || capProv.getCivId() != civID) {
            CFG.core.moveCapitalToTheLargestCity(civID);
            cap = civ.getCapitalProvID();
            capProv = isValidProvID(cap) ? CFG.core.getProv(cap) : null;
        }
        if (capProv == null || capProv.getCivId() != civID) {
            int fallback = civ.getProvID(0);
            if (isValidProvID(fallback)) {
                civ.setCapitalProvID(fallback);
                cap = fallback;
            }
        }
        int numProvs = civ.getNumOfProvs();
        for (int i = 0; i < numProvs; i++) {
            int pID = civ.getProvID(i);
            if (!isValidProvID(pID)) continue;
            Province p = CFG.core.getProv(pID);
            if (pID == cap) {
                p.setIsCapital(true);
            } else if (p.isCapital()) {
                p.setIsCapital(false);
                p.removeCapitalCityIcon();
            }
        }
    }

    private static void cleanCivWars(int civID) {
        if (!isValidCivID(civID)) {
            return;
        }
        Civilization civ = CFG.core.getCiv(civID);
        for (int w = CFG.core.getWarsSize() - 1; w >= 0; w--) {
            War_GameData war = CFG.core.getWar(w);
            if (war == null) continue;
            if (war.getIsInAggressors(civID)) {
                war.removeAggressor(civID);
            }
            if (war.getIsInDefenders(civID)) {
                war.removeDefender(civID);
            }
            if (war.getAggressorsSize() <= 0 || war.getDefendersSize() <= 0) {
                CFG.core.removeWarData(w);
            }
        }
        if (civ.isAtWarWithCivs != null) {
            civ.isAtWarWithCivs.clear();
        }
        int civsSize = CFG.core.getCivsSize();
        for (int c = 1; c < civsSize; c++) {
            if (c == civID) continue;
            Civilization other = CFG.core.getCiv(c);
            if (other == null) continue;
            if (other.isAtWarWithCivs != null) {
                other.isAtWarWithCivs.remove(Integer.valueOf(civID));
            }
            if (CFG.core.getCivsAtWar(civID, c)) {
                CFG.core.whitePeace(civID, c);
            }
        }
    }

    private static void clearCivTransientQueues(Civilization civ) {
        if (civ == null) return;
        try { civ.clearMoveUnits(); } catch (Exception ignored) {}
        try { civ.clearMoveUnits_Plunder(); } catch (Exception ignored) {}
        try { civ.clearMigrate(); } catch (Exception ignored) {}
        try { civ.clearRegroupArmy(); } catch (Exception ignored) {}
        try { civ.clearRecruitArmy(); } catch (Exception ignored) {}
        if (civ.recruitArmy != null) {
            civ.recruitArmy.clear();
        }
        civ.recruitArmySize = 0;
    }

    private static void eliminateVassal(int playerCivID, int eliminatedCivID, int recipientCivID) {
        if (!isValidCivID(eliminatedCivID)) {
            return;
        }
        Civilization elim = CFG.core.getCiv(eliminatedCivID);
        int provCount = CFG.core.getProvinSize();

        // 1. Ensure no map province retains eliminatedCivID as controller, trueOwner, capital, or army holder
        for (int pID = 0; pID < provCount; pID++) {
            Province p = CFG.core.getProv(pID);
            if (p == null) continue;

            if (p.getCivId() == eliminatedCivID) {
                if (isValidCivID(recipientCivID) && recipientCivID != eliminatedCivID) {
                    if (p.getTrueOwnerOfProv() == eliminatedCivID) {
                        transferProvinceAtomic(pID, eliminatedCivID, recipientCivID, true, true, true);
                    } else {
                        // Was occupying a third party's province: transfer occupation control while preserving trueOwner
                        int elimArmy = p.getArmyCivID1(eliminatedCivID);
                        int recArmy = p.getArmyCivID1(recipientCivID);
                        p.updateArmy4(eliminatedCivID, 0);
                        p.updateArmy4(recipientCivID, 0);
                        if (p.isCapital()) {
                            p.setIsCapital(false);
                            p.removeCapitalCityIcon();
                        }
                        p.setCivId(recipientCivID, false);
                        if (elimArmy + recArmy > 0) {
                            p.updateArmy4(recipientCivID, elimArmy + recArmy);
                        }
                    }
                }
            } else if (p.getTrueOwnerOfProv() == eliminatedCivID) {
                if (isValidCivID(recipientCivID) && recipientCivID != eliminatedCivID) {
                    p.setTrueOwnerOfProv(recipientCivID);
                }
                if (p.isCapital() && p.getCivId() != eliminatedCivID) {
                    // Only clear if it belonged to eliminatedCivID's capital record
                    if (elim.getCapitalProvID() == pID) {
                        p.setIsCapital(false);
                        p.removeCapitalCityIcon();
                    }
                }
            }

            // Merge any remaining stray armies on any province into recipientCivID (or clear if invalid)
            int strayArmy = p.getArmyCivID1(eliminatedCivID);
            if (strayArmy > 0) {
                p.updateArmy4(eliminatedCivID, 0);
                if (isValidCivID(recipientCivID) && recipientCivID != eliminatedCivID) {
                    int recArmy = p.getArmyCivID1(recipientCivID);
                    p.updateArmy4(recipientCivID, recArmy + strayArmy);
                }
            }
        }

        // 2. Transfer positive treasury & clear queues
        if (isValidCivID(recipientCivID) && recipientCivID != eliminatedCivID && elim.getGold() > 0) {
            Civilization rec = CFG.core.getCiv(recipientCivID);
            rec.setGold(rec.getGold() + elim.getGold());
            elim.setGold(0L);
        }
        clearCivTransientQueues(elim);
        elim.setNumberOfUnits(0);

        // 3. Re-parent any sub-vassals of eliminatedCivID directly to playerCivID
        int civsSize = CFG.core.getCivsSize();
        for (int c = 1; c < civsSize; c++) {
            if (c == eliminatedCivID || c == playerCivID) continue;
            Civilization sub = CFG.core.getCiv(c);
            if (sub != null && sub.getNumOfProvs() > 0 && sub.getPuppetOfCiv() == eliminatedCivID) {
                if (isValidCivID(playerCivID)) {
                    sub.setPuppetOfCivId(playerCivID);
                    VassalManager.registerVassalStart(c, playerCivID);
                } else {
                    sub.setPuppetOfCivId(c);
                }
            }
        }
        if (elim.civGD != null && elim.civGD.vassals != null) {
            elim.civGD.vassals.clear();
            elim.civGD.iVassalsSize = 0;
        }

        // 4. Clean wars & alliances & vassal record
        cleanCivWars(eliminatedCivID);
        elim.setCapitalProvID(-1);
        elim.setVassalLibertyDesire(0.0f);
        elim.setPuppetOfCivId(eliminatedCivID);
        if (isValidCivID(playerCivID)) {
            CFG.core.getCiv(playerCivID).removeVassalN(eliminatedCivID);
        }
        VassalManager.onVassalLiberated(eliminatedCivID);
        VassalManager.saveVassalTimers();

        // 5. Rebuild units & empty regions
        elim.updateNumberOfUnits();
        elim.clearCivRegions();
        if (CFG.map != null && CFG.map.getMpB() != null) {
            CFG.core.buildCivilizationRegions(eliminatedCivID);
            CFG.core.buildCivilizationsRegions_TextOver(eliminatedCivID);
        }
    }

    private static void rebuildCivStateAndUI(int playerCivID, Collection<Integer> affectedCivs, Collection<Integer> affectedProvs) {
        if (CFG.core == null) return;
        boolean canBuildRegions = (CFG.map != null && CFG.map.getMpB() != null);
        for (Integer cID : affectedCivs) {
            if (!isValidCivID(cID)) continue;
            Civilization c = CFG.core.getCiv(cID);
            c.updateNumberOfUnits();
            if (canBuildRegions) {
                CFG.core.buildCivilizationRegions(cID);
                CFG.core.buildCivilizationsRegions_TextOver(cID);
            } else if (c.getNumOfProvs() <= 0) {
                c.clearCivRegions();
            }
        }

        if (CFG.FOG_OF_WAR > 0 && isValidCivID(playerCivID)) {
            try {
                int pIdx = CFG.core.getPlayerIDbyCivID(playerCivID);
                if (pIdx >= 0 && affectedProvs != null) {
                    for (Integer pID : affectedProvs) {
                        if (isValidProvID(pID)) {
                            CFG.core.getProv(pID).updateFogOfWar(pIdx);
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        refreshMapAndMenus(playerCivID);
    }

    private static void refreshMapAndMenus(int playerCivID) {
        try {
            if (CFG.map != null && CFG.map.getMpB() != null) {
                CFG.map.getMpB().updateWorldMap_Shaders();
            }
        } catch (Exception ignored) {}

        try {
            if (CFG.menus != null) {
                if (isValidCivID(playerCivID)) {
                    CFG.menus.updateInGameTopAll(playerCivID);
                }
                if (CFG.menus.getVisibleInGame_Tribute()) {
                    CFG.menus.rebuildInGame_Tribute();
                }
            }
        } catch (Exception ignored) {}

        try {
            if (CFG.core != null && CFG.menus != null) {
                CFG.core.checkProvinceActionMenu();
            }
        } catch (Exception ignored) {}
    }

    // -------------------------------------------------------------------------
    // F3: Merge Vassals (Full Freedom)
    // -------------------------------------------------------------------------

    public static ActionResult mergeVassals(int playerCivID, int targetVassalID, Collection<Integer> absorbedVassalIDs) {
        if (CFG.core == null || !isValidCivID(playerCivID)) {
            return fail("Invalid player civilization.", "Недійсна цивілізація гравця.");
        }
        if (!isPlayerVassal(playerCivID, targetVassalID)) {
            return fail("Target civilization is not an active vassal of the player.",
                    "Цільова держава не є активним васалом гравця.");
        }
        if (absorbedVassalIDs == null || absorbedVassalIDs.isEmpty()) {
            return fail("No vassals selected to absorb.", "Не обрано жодного васала для об'єднання.");
        }

        Set<Integer> cleanAbsorbed = new LinkedHashSet<Integer>();
        for (Integer idObj : absorbedVassalIDs) {
            if (idObj == null) {
                return fail("Invalid vassal entry in selection.", "Недійсний запис васала у виборі.");
            }
            int vID = idObj.intValue();
            if (vID == playerCivID || vID == targetVassalID || !isPlayerVassal(playerCivID, vID)) {
                return fail("All absorbed civilizations must be distinct active vassals of the player.",
                        "Усі поглинуті держави мають бути окремими активними васалами гравця.");
            }
            cleanAbsorbed.add(vID);
        }
        if (cleanAbsorbed.isEmpty()) {
            return fail("No valid vassals selected to absorb.", "Не обрано жодного дійсного васала.");
        }

        int totalAffected = 0;
        Set<Integer> affectedCivs = new LinkedHashSet<Integer>();
        List<Integer> affectedProvs = new ArrayList<Integer>();
        affectedCivs.add(targetVassalID);

        int provCount = CFG.core.getProvinSize();
        for (int srcVassalID : cleanAbsorbed) {
            affectedCivs.add(srcVassalID);
            for (int pID = 0; pID < provCount; pID++) {
                Province p = CFG.core.getProv(pID);
                if (!isLandClaimableProvince(p)) continue;
                int ctrl = p.getCivId();
                int trueOwner = p.getTrueOwnerOfProv();
                if (ctrl != srcVassalID && trueOwner != srcVassalID) continue;

                if (trueOwner == srcVassalID && ctrl != srcVassalID) {
                    // Occupied by someone else
                    if (p.isCapital() && CFG.core.getCiv(srcVassalID).getCapitalProvID() == pID) {
                        p.setIsCapital(false);
                        p.removeCapitalCityIcon();
                    }
                    if (ctrl == targetVassalID || ctrl == playerCivID || isPlayerVassal(playerCivID, ctrl)) {
                        // Friendly occupation — resolve directly to targetVassalID
                        int occArmy = p.getArmyCivID1(ctrl);
                        int srcArmy = p.getArmyCivID1(srcVassalID);
                        int dstArmy = p.getArmyCivID1(targetVassalID);
                        p.updateArmy4(ctrl, 0);
                        p.updateArmy4(srcVassalID, 0);
                        p.updateArmy4(targetVassalID, 0);
                        p.setTrueOwnerOfProv(targetVassalID);
                        p.setCivId(targetVassalID, false);
                        if (ctrl == targetVassalID) {
                            if (dstArmy + srcArmy > 0) p.updateArmy4(targetVassalID, dstArmy + srcArmy);
                        } else {
                            if (dstArmy + srcArmy > 0) p.updateArmy4(targetVassalID, dstArmy + srcArmy);
                            if (occArmy > 0) p.updateArmy4(ctrl, occArmy);
                        }
                        if (p.getCores() != null && !p.getCores().getHaveACore(targetVassalID)) {
                            p.getCores().addNewCore(targetVassalID, GameCalendar.TURNID);
                        }
                        p.setRevRisk(0.0f);
                    } else {
                        // External enemy occupies srcVassal's province: preserve enemy control, update de jure owner
                        p.setTrueOwnerOfProv(targetVassalID);
                    }
                    affectedProvs.add(pID);
                    totalAffected++;
                } else if (ctrl == srcVassalID && trueOwner != srcVassalID) {
                    // srcVassal is occupying another civ's province -> pass occupation to targetVassalID
                    int srcArmy = p.getArmyCivID1(srcVassalID);
                    int dstArmy = p.getArmyCivID1(targetVassalID);
                    p.updateArmy4(srcVassalID, 0);
                    p.updateArmy4(targetVassalID, 0);
                    if (p.isCapital()) {
                        p.setIsCapital(false);
                        p.removeCapitalCityIcon();
                    }
                    p.setCivId(targetVassalID, false);
                    if (srcArmy + dstArmy > 0) {
                        p.updateArmy4(targetVassalID, srcArmy + dstArmy);
                    }
                    affectedProvs.add(pID);
                    totalAffected++;
                } else {
                    // Standard province owned and controlled by srcVassalID
                    transferProvinceAtomic(pID, srcVassalID, targetVassalID, true, true, true);
                    affectedProvs.add(pID);
                    totalAffected++;
                }
            }
            eliminateVassal(playerCivID, srcVassalID, targetVassalID);
        }

        // Ensure targetVassal remains player's vassal and has valid capital
        Civilization target = CFG.core.getCiv(targetVassalID);
        if (target.getPuppetOfCiv() != playerCivID) {
            target.setPuppetOfCivId(playerCivID);
        }
        reconcileVassalList(playerCivID);
        ensureValidCapital(targetVassalID);
        rebuildCivStateAndUI(playerCivID, affectedCivs, affectedProvs);

        String targetName = safeCivName(targetVassalID);
        return ok(
                "Merged " + cleanAbsorbed.size() + " vassal(s) into " + targetName + " (" + totalAffected + " prov.).",
                "Об'єднано васалів (" + cleanAbsorbed.size() + ") у склад " + targetName + " (" + totalAffected + " пров.).",
                totalAffected,
                -1
        );
    }

    // -------------------------------------------------------------------------
    // F4: Take Provinces from Vassal(s) to Player (Full Freedom)
    // -------------------------------------------------------------------------

    public static ActionResult takeProvincesFromVassal(int playerCivID, Collection<Integer> provIDs) {
        if (CFG.core == null || !isValidCivID(playerCivID)) {
            return fail("Invalid player civilization.", "Недійсна цивілізація гравця.");
        }
        if (provIDs == null || provIDs.isEmpty()) {
            return fail("No provinces selected.", "Не обрано жодної провінції.");
        }

        List<Integer> validProvs = new ArrayList<Integer>(new LinkedHashSet<Integer>(provIDs));
        for (int pID : validProvs) {
            if (!isValidProvID(pID)) {
                return fail("Invalid province ID in selection.", "Недійсний ID провінції у виборі.");
            }
            Province p = CFG.core.getProv(pID);
            if (!isLandClaimableProvince(p)) {
                return fail("Selected province is not a claimable land province.",
                        "Обрана провінція не є сухопутною.");
            }
            int ctrl = p.getCivId();
            int trueOwner = p.getTrueOwnerOfProv();
            boolean eligible = isPlayerVassal(playerCivID, ctrl)
                    || (ctrl == playerCivID && isPlayerVassal(playerCivID, trueOwner));
            if (!eligible) {
                return fail("All selected provinces must belong to your vassals.",
                        "Усі обрані провінції повинні належати вашим васалам.");
            }
        }

        Set<Integer> affectedVassals = new LinkedHashSet<Integer>();
        for (int pID : validProvs) {
            Province p = CFG.core.getProv(pID);
            int ctrl = p.getCivId();
            int trueOwner = p.getTrueOwnerOfProv();
            int srcVassal = isPlayerVassal(playerCivID, ctrl) ? ctrl : trueOwner;
            affectedVassals.add(srcVassal);

            if (ctrl == playerCivID && trueOwner == srcVassal) {
                if (p.isCapital() && CFG.core.getCiv(srcVassal).getCapitalProvID() == pID) {
                    p.setIsCapital(false);
                    p.removeCapitalCityIcon();
                }
                p.setTrueOwnerOfProv(playerCivID);
                p.setRevRisk(0.0f);
            } else {
                transferProvinceAtomic(pID, ctrl, playerCivID, false, false, true);
            }
        }

        for (int vassalID : affectedVassals) {
            Civilization v = CFG.core.getCiv(vassalID);
            if (v.getNumOfProvs() <= 0) {
                eliminateVassal(playerCivID, vassalID, playerCivID);
            } else {
                ensureValidCapital(vassalID);
            }
        }

        ensureValidCapital(playerCivID);
        reconcileVassalList(playerCivID);

        Set<Integer> allAffected = new LinkedHashSet<Integer>(affectedVassals);
        allAffected.add(playerCivID);
        rebuildCivStateAndUI(playerCivID, allAffected, validProvs);

        return ok(
                "Took " + validProvs.size() + " province(s) from vassal(s).",
                "Забрано провінцій у васала(ів): " + validProvs.size() + ".",
                validProvs.size(),
                -1
        );
    }

    // -------------------------------------------------------------------------
    // F5: Transfer Provinces Between Vassals (Full Freedom)
    // -------------------------------------------------------------------------

    public static ActionResult transferProvincesBetweenVassals(int playerCivID, int dstVassalID, Collection<Integer> provIDs) {
        if (CFG.core == null || !isValidCivID(playerCivID)) {
            return fail("Invalid player civilization.", "Недійсна цивілізація гравця.");
        }
        if (!isPlayerVassal(playerCivID, dstVassalID)) {
            return fail("Destination civilization is not an active vassal of the player.",
                    "Цільова держава не є активним васалом гравця.");
        }
        if (provIDs == null || provIDs.isEmpty()) {
            return fail("No provinces selected.", "Не обрано жодної провінції.");
        }

        List<Integer> validProvs = new ArrayList<Integer>(new LinkedHashSet<Integer>(provIDs));
        for (int pID : validProvs) {
            if (!isValidProvID(pID)) {
                return fail("Invalid province ID in selection.", "Недійсний ID провінції у виборі.");
            }
            Province p = CFG.core.getProv(pID);
            if (!isLandClaimableProvince(p)) {
                return fail("Selected province is not a claimable land province.",
                        "Обрана провінція не є сухопутною.");
            }
            int owner = p.getCivId();
            if (owner == dstVassalID || !isPlayerVassal(playerCivID, owner)) {
                return fail("Selected provinces must belong to another vassal of the player.",
                        "Обрані провінції мають належати іншому васалу гравця.");
            }
        }

        Set<Integer> srcVassals = new LinkedHashSet<Integer>();
        for (int pID : validProvs) {
            Province p = CFG.core.getProv(pID);
            int srcVassal = p.getCivId();
            srcVassals.add(srcVassal);
            transferProvinceAtomic(pID, srcVassal, dstVassalID, false, false, true);
        }

        for (int srcID : srcVassals) {
            if (CFG.core.getCiv(srcID).getNumOfProvs() <= 0) {
                eliminateVassal(playerCivID, srcID, dstVassalID);
            } else {
                ensureValidCapital(srcID);
            }
        }

        ensureValidCapital(dstVassalID);
        reconcileVassalList(playerCivID);

        Set<Integer> allAffected = new LinkedHashSet<Integer>(srcVassals);
        allAffected.add(dstVassalID);
        rebuildCivStateAndUI(playerCivID, allAffected, validProvs);

        return ok(
                "Transferred " + validProvs.size() + " province(s) to " + safeCivName(dstVassalID) + ".",
                "Передано " + validProvs.size() + " провінцій васалу " + safeCivName(dstVassalID) + ".",
                validProvs.size(),
                -1
        );
    }

    // -------------------------------------------------------------------------
    // F6: Give Own Provinces to Vassal (Full Freedom + Player Survival Guard)
    // -------------------------------------------------------------------------

    public static ActionResult giveProvincesToVassal(int playerCivID, int dstVassalID, Collection<Integer> provIDs) {
        if (CFG.core == null || !isValidCivID(playerCivID)) {
            return fail("Invalid player civilization.", "Недійсна цивілізація гравця.");
        }
        if (!isPlayerVassal(playerCivID, dstVassalID)) {
            return fail("Destination civilization is not an active vassal of the player.",
                    "Цільова держава не є активним васалом гравця.");
        }
        if (provIDs == null || provIDs.isEmpty()) {
            return fail("No provinces selected.", "Не обрано жодної провінції.");
        }

        List<Integer> validProvs = new ArrayList<Integer>(new LinkedHashSet<Integer>(provIDs));
        for (int pID : validProvs) {
            if (!isValidProvID(pID)) {
                return fail("Invalid province ID in selection.", "Недійсний ID провінції у виборі.");
            }
            Province p = CFG.core.getProv(pID);
            if (!isLandClaimableProvince(p)) {
                return fail("Selected province is not a claimable land province.",
                        "Обрана провінція не є сухопутною.");
            }
            if (p.getCivId() != playerCivID) {
                return fail("All selected provinces must be controlled by the player.",
                        "Усі обрані провінції мають належати гравцю.");
            }
        }

        int playerProvs = CFG.core.getCiv(playerCivID).getNumOfProvs();
        if (validProvs.size() >= playerProvs) {
            return fail("Cannot give away all your provinces: you must retain at least 1 province.",
                    "Не можна віддати всі свої провінції: має залишитися щонайменше 1 провінція.");
        }

        for (int pID : validProvs) {
            transferProvinceAtomic(pID, playerCivID, dstVassalID, false, false, true);
        }

        ensureValidCapital(playerCivID);
        ensureValidCapital(dstVassalID);
        reconcileVassalList(playerCivID);

        List<Integer> affectedCivs = new ArrayList<Integer>(2);
        affectedCivs.add(playerCivID);
        affectedCivs.add(dstVassalID);
        rebuildCivStateAndUI(playerCivID, affectedCivs, validProvs);

        return ok(
                "Gave " + validProvs.size() + " province(s) to " + safeCivName(dstVassalID) + ".",
                "Передано " + validProvs.size() + " власних провінцій васалу " + safeCivName(dstVassalID) + ".",
                validProvs.size(),
                -1
        );
    }

    // -------------------------------------------------------------------------
    // F7: Direct Annexation & Liberation (Full Freedom)
    // -------------------------------------------------------------------------

    public static ActionResult annexVassalDirect(int playerCivID, int vassalID) {
        if (CFG.core == null || !isValidCivID(playerCivID)) {
            return fail("Invalid player civilization.", "Недійсна цивілізація гравця.");
        }
        if (!isPlayerVassal(playerCivID, vassalID)) {
            return fail("Target civilization is not an active vassal of the player.",
                    "Обрана держава не є активним васалом гравця.");
        }

        String vassalName = safeCivName(vassalID);
        int affected = 0;
        List<Integer> affectedProvs = new ArrayList<Integer>();
        int provCount = CFG.core.getProvinSize();

        for (int pID = 0; pID < provCount; pID++) {
            Province p = CFG.core.getProv(pID);
            if (!isLandClaimableProvince(p)) continue;
            int ctrl = p.getCivId();
            int trueOwner = p.getTrueOwnerOfProv();
            if (ctrl != vassalID && trueOwner != vassalID) continue;

            if (trueOwner == vassalID && ctrl != vassalID) {
                if (p.isCapital() && CFG.core.getCiv(vassalID).getCapitalProvID() == pID) {
                    p.setIsCapital(false);
                    p.removeCapitalCityIcon();
                }
                if (ctrl == playerCivID || isPlayerVassal(playerCivID, ctrl)) {
                    int occArmy = p.getArmyCivID1(ctrl);
                    int vArmy = p.getArmyCivID1(vassalID);
                    int pArmy = p.getArmyCivID1(playerCivID);
                    p.updateArmy4(ctrl, 0);
                    p.updateArmy4(vassalID, 0);
                    p.updateArmy4(playerCivID, 0);
                    p.setTrueOwnerOfProv(playerCivID);
                    p.setCivId(playerCivID, false);
                    if (ctrl == playerCivID) {
                        if (pArmy + vArmy > 0) p.updateArmy4(playerCivID, pArmy + vArmy);
                    } else {
                        if (pArmy + vArmy > 0) p.updateArmy4(playerCivID, pArmy + vArmy);
                        if (occArmy > 0) p.updateArmy4(ctrl, occArmy);
                    }
                    if (p.getCores() != null && !p.getCores().getHaveACore(playerCivID)) {
                        p.getCores().addNewCore(playerCivID, GameCalendar.TURNID);
                    }
                    p.setHappi(Math.min(1.0f, p.getHappi() * 1.05f));
                    p.setRevRisk(0.0f);
                } else {
                    p.setTrueOwnerOfProv(playerCivID);
                }
                affectedProvs.add(pID);
                affected++;
            } else if (ctrl == vassalID && trueOwner != vassalID) {
                int vArmy = p.getArmyCivID1(vassalID);
                int pArmy = p.getArmyCivID1(playerCivID);
                p.updateArmy4(vassalID, 0);
                p.updateArmy4(playerCivID, 0);
                if (p.isCapital()) {
                    p.setIsCapital(false);
                    p.removeCapitalCityIcon();
                }
                p.setCivId(playerCivID, false);
                if (vArmy + pArmy > 0) {
                    p.updateArmy4(playerCivID, vArmy + pArmy);
                }
                affectedProvs.add(pID);
                affected++;
            } else {
                transferProvinceAtomic(pID, vassalID, playerCivID, true, true, true);
                p.setHappi(Math.min(1.0f, p.getHappi() * 1.05f));
                affectedProvs.add(pID);
                affected++;
            }
        }

        eliminateVassal(playerCivID, vassalID, playerCivID);
        ensureValidCapital(playerCivID);
        reconcileVassalList(playerCivID);

        if (CFG.historyManager != null) {
            try {
                CFG.historyManager.addHistoryLog(new HistoryLog_Annexation(vassalID, playerCivID));
            } catch (Exception ignored) {}
        }

        List<Integer> affectedCivs = new ArrayList<Integer>(2);
        affectedCivs.add(playerCivID);
        affectedCivs.add(vassalID);
        rebuildCivStateAndUI(playerCivID, affectedCivs, affectedProvs);

        return ok(
                "Annexed vassal " + vassalName + " (" + affected + " prov.).",
                "Приєднано васала " + vassalName + " (" + affected + " пров.).",
                affected,
                -1
        );
    }

    public static ActionResult liberateVassal(int playerCivID, int vassalID) {
        if (CFG.core == null || !isValidCivID(playerCivID)) {
            return fail("Invalid player civilization.", "Недійсна цивілізація гравця.");
        }
        if (!isPlayerVassal(playerCivID, vassalID)) {
            return fail("Target civilization is not an active vassal of the player.",
                    "Обрана держава не є активним васалом гравця.");
        }

        Civilization vassal = CFG.core.getCiv(vassalID);
        String vassalName = safeCivName(vassalID);

        vassal.setPuppetOfCivId(vassalID);
        CFG.core.getCiv(playerCivID).removeVassalN(vassalID);
        vassal.setVassalLibertyDesire(0.0f);
        VassalManager.onVassalLiberated(vassalID);
        VassalManager.saveVassalTimers();

        if (CFG.gameAction != null) {
            try {
                if (CFG.core.getMilitaryAccess(playerCivID, vassalID) <= 0) {
                    CFG.gameAction.accessLost_UpdateArmies(vassalID, playerCivID);
                }
                if (CFG.core.getMilitaryAccess(vassalID, playerCivID) <= 0) {
                    CFG.gameAction.accessLost_UpdateArmies(playerCivID, vassalID);
                }
            } catch (Exception ignored) {}

            if (CFG.FOG_OF_WAR > 0) {
                try {
                    int pLord = CFG.core.getPlayerIDbyCivID(playerCivID);
                    if (pLord >= 0) CFG.gameAction.buildFogOfWar(pLord);
                    int pVas = CFG.core.getPlayerIDbyCivID(vassalID);
                    if (pVas >= 0) CFG.gameAction.buildFogOfWar(pVas);
                } catch (Exception ignored) {}
            }
        }

        if (CFG.historyManager != null) {
            try {
                CFG.historyManager.addHistoryLog(new HistoryLog_IsNotVassal(playerCivID, vassalID));
            } catch (Exception ignored) {}
        }

        reconcileVassalList(playerCivID);
        refreshMapAndMenus(playerCivID);

        return ok(
                "Liberated vassal " + vassalName + ".",
                "Звільнено васала " + vassalName + ".",
                0,
                -1
        );
    }

    // -------------------------------------------------------------------------
    // F8: Synchronize Religion / Ideology / Color with Lord
    // -------------------------------------------------------------------------

    private static void setIdeologySafe(Civilization civ, int ideologyID) {
        if (civ == null) return;
        if (CFG.oAI != null && CFG.ideologiesMgr != null) {
            try {
                civ.setIdeology(ideologyID);
                return;
            } catch (Exception ignored) {}
        }
        try {
            Field f = Civilization.class.getDeclaredField("ideologyID");
            f.setAccessible(true);
            f.setInt(civ, ideologyID);
        } catch (Exception ignored) {}
    }

    private static void setCivTagSafe(Civilization civ, String tag) {
        if (civ == null || tag == null) return;
        if (CFG.lang != null) {
            try {
                civ.setCivTag(tag);
                return;
            } catch (Exception ignored) {}
        }
        if (civ.civGD != null) {
            civ.civGD.sCivTag = tag;
        }
    }

    public static ActionResult syncVassalWithLord(int playerCivID, final int vassalID,
                                                    boolean syncReligion, boolean syncIdeology, boolean syncColor) {
        if (CFG.core == null || !isValidCivID(playerCivID)) {
            return fail("Invalid player civilization.", "Недійсна цивілізація гравця.");
        }
        if (!isPlayerVassal(playerCivID, vassalID)) {
            return fail("Target civilization is not an active vassal of the player.",
                    "Обрана держава не є активним васалом гравця.");
        }
        if (!syncReligion && !syncIdeology && !syncColor) {
            return fail("No synchronization options selected.", "Не обрано жодного параметра синхронізації.");
        }

        Civilization lord = CFG.core.getCiv(playerCivID);
        Civilization vassal = CFG.core.getCiv(vassalID);

        if (syncReligion) {
            vassal.setReligionID(lord.getReligionID());
        }

        if (syncIdeology) {
            int lordIdeology = lord.getIdeology();
            setIdeologySafe(vassal, lordIdeology);

            String currentTag = vassal.getCivTag();
            if (CFG.ideologiesMgr != null && currentTag != null && !currentTag.contains(";")) {
                try {
                    String desiredExtraTag = CFG.ideologiesMgr.getIdeologyID(lordIdeology).getExtraTag();
                    String realTag = CFG.ideologiesMgr.getRealTag(currentTag);
                    String targetTag = realTag + desiredExtraTag;
                    if (!currentTag.equals(targetTag)) {
                        setCivTagSafe(vassal, targetTag);
                        if (Gdx.app != null) {
                            try {
                                Gdx.app.postRunnable(new Runnable() {
                                    @Override
                                    public void run() {
                                        try {
                                            if (isValidCivID(vassalID)) {
                                                CFG.core.getCiv(vassalID).loadFlag();
                                            }
                                        } catch (Exception ignored) {}
                                    }
                                });
                            } catch (Exception ignored) {}
                        }
                    }
                } catch (Exception ignored) {}
            }
            VassalManager.syncVassalAllianceWithLord(playerCivID, vassalID);
        }

        if (syncColor) {
            vassal.setR(lord.getR());
            vassal.setG(lord.getG());
            vassal.setB(lord.getB());
            if (Gdx.app != null) {
                try {
                    Gdx.app.postRunnable(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (CFG.map != null && CFG.map.getMpB() != null) {
                                    CFG.map.getMpB().updateWorldMap_Shaders();
                                }
                            } catch (Exception ignored) {}
                        }
                    });
                } catch (Exception ignored) {}
            }
        }

        refreshMapAndMenus(playerCivID);
        String vName = safeCivName(vassalID);
        return ok(
                "Synchronized " + vName + " with lord.",
                "Синхронізовано державу " + vName + " із сюзереном.",
                vassal.getNumOfProvs(),
                -1
        );
    }

    public static ActionResult syncAllVassalsWithLord(int playerCivID,
                                                        boolean syncReligion, boolean syncIdeology, boolean syncColor) {
        if (CFG.core == null || !isValidCivID(playerCivID)) {
            return fail("Invalid player civilization.", "Недійсна цивілізація гравця.");
        }
        if (!syncReligion && !syncIdeology && !syncColor) {
            return fail("No synchronization options selected.", "Не обрано жодного параметра синхронізації.");
        }

        List<Integer> vassals = getPlayerVassals(playerCivID);
        if (vassals.isEmpty()) {
            return fail("No active vassals to synchronize.", "Немає активних васалів для синхронізації.");
        }

        int totalProvs = 0;
        for (int vID : vassals) {
            ActionResult res = syncVassalWithLord(playerCivID, vID, syncReligion, syncIdeology, syncColor);
            if (res.success) {
                totalProvs += res.affectedProvinces;
            }
        }

        return ok(
                "Synchronized " + vassals.size() + " vassal(s) with lord.",
                "Синхронізовано васалів (" + vassals.size() + ") із сюзереном.",
                totalProvs,
                -1
        );
    }

    // -------------------------------------------------------------------------
    // F9: Create New Vassal from Selected Provinces & Candidate Tag Listing
    // -------------------------------------------------------------------------

    private static String extractRealTag(String tag) {
        if (tag == null) return "";
        if (CFG.ideologiesMgr != null) {
            try {
                return CFG.ideologiesMgr.getRealTag(tag);
            } catch (Exception ignored) {}
        }
        int idx = tag.indexOf('_');
        return (idx > 0) ? tag.substring(0, idx) : tag;
    }

    private static boolean appendCivToCoreFallback(String tag, int r, int g, int b, int religionID, int groupID) {
        try {
            int newID = CFG.core.getCivsSize();
            Save_Civ_GameData gd = new Save_Civ_GameData();
            gd.sCivTag = tag;
            String localizedName = tag;
            if (CFG.lang != null) {
                try {
                    String n = CFG.lang.getCiv(tag);
                    if (n != null && !n.isEmpty()) {
                        localizedName = n;
                    }
                } catch (Exception ignored) {
                    try {
                        String ranName = CFG.lang.getCiv("ran");
                        if (ranName != null && !ranName.isEmpty() && tag.startsWith("ran")) {
                            localizedName = ranName;
                        }
                    } catch (Exception ignored2) {}
                }
            }
            gd.sCivName = localizedName;
            gd.iR = (short) r;
            gd.iG = (short) g;
            gd.iB = (short) b;
            gd.iReligionID = religionID;
            gd.iGroupID = groupID;
            gd.capitalProvinceID = -1;
            gd.puppetOfCivID = newID;

            Civilization newCiv = new Civilization(gd, newID);
            newCiv.setCivId(newID);
            if (newCiv.getCivName() == null || newCiv.getCivName().isEmpty()) {
                newCiv.setCivName(localizedName);
            }

            Field lCivsField = CFG.core.getClass().getDeclaredField("lCivs");
            lCivsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<Civilization> lCivs = (List<Civilization>) lCivsField.get(CFG.core);
            lCivs.add(newCiv);

            Field iCivsSizeField = CFG.core.getClass().getDeclaredField("iCivsSize");
            iCivsSizeField.setAccessible(true);
            iCivsSizeField.setInt(CFG.core, lCivs.size());

            try {
                newCiv.buildDiplomacy(true);
                for (int i = 0; i < lCivs.size(); i++) {
                    if (lCivs.get(i) != null) {
                        lCivs.get(i).updateDiplomacy_AfterAddingCivilization();
                    }
                }
            } catch (Exception ignored) {}
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String generateUniqueRandomTag() {
        Set<String> existing = new HashSet<String>();
        if (CFG.core != null) {
            for (int i = 1; i < CFG.core.getCivsSize(); i++) {
                Civilization c = CFG.core.getCiv(i);
                if (c != null && c.getCivTag() != null) {
                    existing.add(c.getCivTag());
                }
            }
        }
        if (!existing.contains("ran")) {
            return "ran";
        }
        try {
            String extra = CFG.extraRandomTag();
            if (extra != null && !extra.isEmpty() && !existing.contains(extra)) {
                return extra;
            }
        } catch (Exception ignored) {}
        int n = 1;
        while (existing.contains("ran" + n)) {
            n++;
        }
        return "ran" + n;
    }

    public static ActionResult createVassalFromProvinces(int playerCivID, String civTag,
                                                         Collection<Integer> provIDs, int preferredCapitalProvID) {
        if (CFG.core == null || !isValidCivID(playerCivID)) {
            return fail("Invalid player civilization.", "Недійсна цивілізація гравця.");
        }
        if (provIDs == null || provIDs.isEmpty()) {
            return fail("No provinces selected.", "Не обрано жодної провінції.");
        }

        List<Integer> validProvs = new ArrayList<Integer>(new LinkedHashSet<Integer>(provIDs));
        int playerProvsSelected = 0;
        for (int pID : validProvs) {
            if (!isValidProvID(pID)) {
                return fail("Invalid province ID in selection.", "Недійсний ID провінції у виборі.");
            }
            Province p = CFG.core.getProv(pID);
            if (!isLandClaimableProvince(p)) {
                return fail("Selected province is not a claimable land province.",
                        "Обрана провінція не є сухопутною.");
            }
            int owner = p.getCivId();
            if (owner != playerCivID && !isPlayerVassal(playerCivID, owner)) {
                return fail("Selected provinces must belong to you or your vassals.",
                        "Обрані провінції мають належати вам або вашим васалам.");
            }
            if (owner == playerCivID) {
                playerProvsSelected++;
            }
        }

        int playerTotalProvs = CFG.core.getCiv(playerCivID).getNumOfProvs();
        if (playerProvsSelected >= playerTotalProvs) {
            return fail("Cannot release all player provinces: you must retain at least 1 province.",
                    "Неможливо передати всі провінції гравця новому васалу: має залишитися щонайменше 1 провінція.");
        }

        String reqTag = (civTag == null) ? "" : civTag.trim();
        boolean isRandom = reqTag.isEmpty() || "ran".equalsIgnoreCase(reqTag);
        String reqRealTag = isRandom ? "" : extractRealTag(reqTag);

        int reviveCivID = -1;
        if (!isRandom) {
            int civsSize = CFG.core.getCivsSize();
            for (int i = 1; i < civsSize; i++) {
                Civilization c = CFG.core.getCiv(i);
                if (c == null || c.getCivTag() == null) continue;
                String cTag = c.getCivTag();
                String cReal = extractRealTag(cTag);
                if (cTag.equals(reqTag) || (!reqRealTag.isEmpty() && cReal.equals(reqRealTag))) {
                    if (c.getNumOfProvs() > 0) {
                        return fail("Civilization '" + reqTag + "' is already active on the map.",
                                "Цивілізація '" + reqTag + "' вже існує на мапі.");
                    }
                    if (reviveCivID < 0) {
                        reviveCivID = i;
                    }
                }
            }
        }

        // Choose capital among validProvs
        int capProvID = -1;
        if (preferredCapitalProvID >= 0 && validProvs.contains(preferredCapitalProvID)) {
            capProvID = preferredCapitalProvID;
        } else {
            int bestPop = Integer.MIN_VALUE;
            for (int pID : validProvs) {
                Province p = CFG.core.getProv(pID);
                int pop = (p.getPop() != null) ? p.getPop().getPops() : 0;
                if (pop > bestPop || capProvID < 0) {
                    bestPop = pop;
                    capProvID = pID;
                }
            }
        }

        int newCivID = -1;
        Civilization lord = CFG.core.getCiv(playerCivID);

        if (reviveCivID > 0) {
            newCivID = reviveCivID;
            Civilization rev = CFG.core.getCiv(newCivID);
            clearCivTransientQueues(rev);
            rev.setNumberOfUnits(0);
            cleanCivWars(newCivID);
            VassalManager.onVassalLiberated(newCivID);
            if (!reqTag.equals(rev.getCivTag())) {
                setCivTagSafe(rev, reqTag);
            }
        } else {
            String createTag = isRandom ? "ran" : reqTag;
            int beforeSize = CFG.core.getCivsSize();
            boolean createdViaCore = false;
            if (CFG.lang != null && CFG.ideologiesMgr != null && CFG.oAI != null && CFG.palletManager != null) {
                try {
                    if (CFG.lCreateScenario_TechnologyBContinents == null) {
                        CFG.initCreateScenario_TechnologyLevelsByContinents_Civ();
                    }
                    CFG.core.createScenarioAddCivilization(createTag, -1, false, true, true);
                    if (CFG.core.getCivsSize() > beforeSize) {
                        newCivID = CFG.core.getCivsSize() - 1;
                        createdViaCore = true;
                        if (isRandom) {
                            // Avoid "ran" tag collision if another civ already has "ran"
                            boolean hasRanBefore = false;
                            for (int i = 1; i < newCivID; i++) {
                                Civilization prev = CFG.core.getCiv(i);
                                if (prev != null && "ran".equals(prev.getCivTag())) {
                                    hasRanBefore = true;
                                    break;
                                }
                            }
                            if (hasRanBefore) {
                                String uniqueRan = generateUniqueRandomTag();
                                Civilization nc = CFG.core.getCiv(newCivID);
                                if (nc.civGD != null) {
                                    nc.civGD.sCivTag = uniqueRan;
                                }
                            }
                        }
                    }
                } catch (Exception ignored) {
                    if (CFG.core.getCivsSize() > beforeSize) {
                        newCivID = CFG.core.getCivsSize() - 1;
                        createdViaCore = true;
                    }
                }
            }

            if (!createdViaCore) {
                String fallbackTag = isRandom ? generateUniqueRandomTag() : reqTag;
                boolean okFallback = appendCivToCoreFallback(
                        fallbackTag,
                        lord.getR(), lord.getG(), lord.getB(),
                        lord.getReligionID(), lord.getGroupID()
                );
                if (!okFallback || CFG.core.getCivsSize() <= beforeSize) {
                    return fail("Failed to create civilization entry.",
                            "Не вдалося створити запис нової цивілізації.");
                }
                newCivID = CFG.core.getCivsSize() - 1;
            }
        }

        // Transfer all selected provinces cleanly to newCivID
        Set<Integer> affectedCivs = new LinkedHashSet<Integer>();
        affectedCivs.add(newCivID);
        affectedCivs.add(playerCivID);

        for (int pID : validProvs) {
            Province p = CFG.core.getProv(pID);
            int oldOwner = p.getCivId();
            affectedCivs.add(oldOwner);
            transferProvinceAtomic(pID, oldOwner, newCivID, false, true, true);
        }

        Civilization newCiv = CFG.core.getCiv(newCivID);
        if (isValidProvID(capProvID) && CFG.core.getProv(capProvID).getCivId() == newCivID) {
            newCiv.setCapitalProvID(capProvID);
            CFG.core.getProv(capProvID).setIsCapital(true);
        }

        // Fix capitals or eliminate source vassals that lost all provinces
        for (int oldOwner : affectedCivs) {
            if (oldOwner == newCivID) continue;
            if (oldOwner == playerCivID) {
                ensureValidCapital(playerCivID);
            } else if (isValidCivID(oldOwner)) {
                if (CFG.core.getCiv(oldOwner).getNumOfProvs() <= 0) {
                    eliminateVassal(playerCivID, oldOwner, newCivID);
                } else {
                    ensureValidCapital(oldOwner);
                }
            }
        }

        // Bind vassalage & sync with lord
        newCiv.setPuppetOfCivId(playerCivID);
        lord.addVassalN(newCivID);
        newCiv.setVassalLibertyDesire(0.0f);
        try {
            newCiv.setGold(Math.max(newCiv.getGold(), (long) GameValues.gvVassal.RELEASED_VASSAL_MIN_GOLD));
            newCiv.setTechLevel(lord.getTechLevel() * GameValues.gvVassal.RELEASE_VASSAL_PERC_OF_TECH_BASE);
            float relMin = (float) GameValues.gvVassal.CREATE_VASSAL_STARTING_RELATION_MIN;
            CFG.core.setCivRelationOfCivB(playerCivID, newCivID, Math.max(CFG.core.getCivRelationOfCivB(playerCivID, newCivID), relMin));
            CFG.core.setCivRelationOfCivB(newCivID, playerCivID, Math.max(CFG.core.getCivRelationOfCivB(newCivID, playerCivID), relMin));
        } catch (Exception ignored) {}

        VassalManager.registerVassalStart(newCivID, playerCivID);
        syncVassalWithLord(playerCivID, newCivID, true, true, true);
        VassalManager.saveVassalTimers();

        ensureValidCapital(newCivID);
        reconcileVassalList(playerCivID);

        if (CFG.gameAction != null) {
            try {
                CFG.gameAction.updateCivsHappiness(newCivID);
                CFG.gameAction.updateCivsMovementPoints(newCivID);
                CFG.gameAction.updateCivsDiploPoints(newCivID);
                CFG.gameAction.buildRank_Score(newCivID);
                CFG.gameAction.buildRank_Score(playerCivID);
                CFG.gameAction.buildRank_Positions();
            } catch (Exception ignored) {}
        }

        if (CFG.historyManager != null) {
            try {
                CFG.historyManager.addHistoryLog(new HistoryLog_IsVassal(playerCivID, newCivID));
            } catch (Exception ignored) {}
        }

        rebuildCivStateAndUI(playerCivID, affectedCivs, validProvs);

        String createdName = safeCivName(newCivID);
        return ok(
                "Created vassal " + createdName + " (" + validProvs.size() + " prov.).",
                "Створено васала " + createdName + " (" + validProvs.size() + " пров.).",
                validProvs.size(),
                newCivID
        );
    }

    private static List<String> readTagListFile(String relativePath) {
        List<String> tags = new ArrayList<String>();
        String content = null;
        try {
            if (Gdx.files != null) {
                content = FileManager.loadFile(relativePath).readString();
            }
        } catch (Exception ignored) {}

        if (content == null) {
            try {
                File f = new File(relativePath);
                if (f.exists() && f.isFile()) {
                    BufferedReader br = new BufferedReader(new FileReader(f));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }
                    br.close();
                    content = sb.toString();
                }
            } catch (Exception ignored) {}
        }

        if (content != null && !content.isEmpty()) {
            String[] parts = content.split(";");
            for (String raw : parts) {
                String t = raw.trim();
                if (!t.isEmpty()) {
                    tags.add(t);
                }
            }
        }
        return tags;
    }

    public static List<CivCandidate> getAvailableVassalCandidates(Collection<Integer> provIDs, String searchQuery, int limit) {
        Set<String> livingRealTags = new HashSet<String>();
        Map<String, Integer> deadRealTagToCivID = new HashMap<String, Integer>();

        if (CFG.core != null) {
            int civsSize = CFG.core.getCivsSize();
            for (int i = 1; i < civsSize; i++) {
                Civilization c = CFG.core.getCiv(i);
                if (c == null || c.getCivTag() == null) continue;
                String tag = c.getCivTag();
                String realTag = extractRealTag(tag);
                if (c.getNumOfProvs() > 0) {
                    livingRealTags.add(tag);
                    if (!realTag.isEmpty()) {
                        livingRealTags.add(realTag);
                    }
                } else if (!"ran".equalsIgnoreCase(tag) && !realTag.isEmpty()) {
                    if (!deadRealTagToCivID.containsKey(realTag)) {
                        deadRealTagToCivID.put(realTag, i);
                    }
                }
            }
        }

        Set<String> coreRealTagsInSelection = new HashSet<String>();
        if (provIDs != null && CFG.core != null) {
            for (Integer pIDObj : provIDs) {
                if (pIDObj == null) continue;
                int pID = pIDObj.intValue();
                if (!isValidProvID(pID)) continue;
                Province p = CFG.core.getProv(pID);
                if (p.getCores() == null) continue;
                int cSize = p.getCores().getCivsSize();
                for (int k = 0; k < cSize; k++) {
                    int coreCivID = p.getCores().getCivID(k);
                    if (isValidCivID(coreCivID)) {
                        String cTag = CFG.core.getCiv(coreCivID).getCivTag();
                        if (cTag != null && !cTag.isEmpty()) {
                            coreRealTagsInSelection.add(extractRealTag(cTag));
                        }
                    }
                }
            }
        }

        // Collect unique candidates keyed by realTag
        Map<String, String> realTagToBestTag = new LinkedHashMap<String, String>();

        // 1. Dead civs already present in CFG.core
        if (CFG.core != null) {
            for (Map.Entry<String, Integer> e : deadRealTagToCivID.entrySet()) {
                String realTag = e.getKey();
                if (!livingRealTags.contains(realTag) && !realTagToBestTag.containsKey(realTag)) {
                    realTagToBestTag.put(realTag, realTag);
                }
            }
        }

        // 2. Tags from game files
        List<String> fileTags = new ArrayList<String>();
        fileTags.addAll(readTagListFile("game/civilizations/Age_of_Civilizations"));
        fileTags.addAll(readTagListFile("game/civilizations_editor/Age_of_Civilizations"));

        for (String t : fileTags) {
            if ("ran".equalsIgnoreCase(t)) continue;
            String realTag = extractRealTag(t);
            if (realTag.isEmpty()) continue;
            if (livingRealTags.contains(t) || livingRealTags.contains(realTag)) continue;
            if (!realTagToBestTag.containsKey(realTag) || t.equals(realTag)) {
                realTagToBestTag.put(realTag, t);
            }
        }

        String q = (searchQuery == null) ? "" : searchQuery.trim().toLowerCase();
        List<CivCandidate> candidates = new ArrayList<CivCandidate>();

        for (Map.Entry<String, String> e : realTagToBestTag.entrySet()) {
            String realTag = e.getKey();
            String tag = e.getValue();
            if (tag == null || tag.isEmpty()) continue;

            String name = tag;
            if (CFG.lang != null) {
                try {
                    String localized = CFG.lang.getCiv(tag);
                    if (localized != null && !localized.isEmpty()) {
                        name = localized;
                    }
                } catch (Exception ignored) {}
            } else if (deadRealTagToCivID.containsKey(realTag) && CFG.core != null) {
                String civName = CFG.core.getCiv(deadRealTagToCivID.get(realTag)).getCivName();
                if (civName != null && !civName.isEmpty()) {
                    name = civName;
                }
            }

            if (!q.isEmpty()) {
                if (!name.toLowerCase().contains(q) && !tag.toLowerCase().contains(q)) {
                    continue;
                }
            }

            boolean hasCore = coreRealTagsInSelection.contains(realTag);
            candidates.add(new CivCandidate(tag, name, hasCore));
        }

        Collections.sort(candidates, new Comparator<CivCandidate>() {
            @Override
            public int compare(CivCandidate a, CivCandidate b) {
                if (a.hasCoreInSelection != b.hasCoreInSelection) {
                    return a.hasCoreInSelection ? -1 : 1;
                }
                return a.displayName.compareToIgnoreCase(b.displayName);
            }
        });

        if (limit > 0 && candidates.size() > limit) {
            return new ArrayList<CivCandidate>(candidates.subList(0, limit));
        }
        return candidates;
    }
}
