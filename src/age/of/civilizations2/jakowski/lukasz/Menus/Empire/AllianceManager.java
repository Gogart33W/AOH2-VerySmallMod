package age.of.civilizations2.jakowski.lukasz.Menus.Empire;

import age.of.civilizations2.jakowski.lukasz.Alliance;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.Menus.AutoDevelop.AutoDevelopManager;
import age.of.civilizations2.jakowski.lukasz.War_GameData;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AllianceManager - система стратегічних альянсів:
 * 1) Кожен альянс має чіткого Лідера (засновник або найсильніша незалежна держава блоку).
 * 2) Кожен альянс має стратегічну Мету / Доктрину (Колективна оборона, Домінування, Економічний союз, Визвольний пакт).
 * 3) Учасники альянсу координують війни разом із Лідером та отримують бонуси доктрини.
 */
public class AllianceManager {
    public enum FactionGoal {
        COLLECTIVE_DEFENSE,
        HEGEMONY,
        ECONOMIC_UNION,
        LIBERATION_BLOC
    }

    public static class FactionData {
        public int allianceID;
        public int leaderCivID = -1;
        public FactionGoal goal = FactionGoal.COLLECTIVE_DEFENSE;
        public int lastUpdatedTurn = 0;
    }

    private static final Map<Integer, FactionData> factions = new ConcurrentHashMap<Integer, FactionData>();
    private static volatile int lastTurnSeen = -1;

    public static FactionData getFactionData(int allianceID) {
        if (CFG.core == null || allianceID <= 0 || allianceID >= CFG.core.getAlliancesSize()) {
            return null;
        }
        Alliance al = CFG.core.getAlliance(allianceID);
        if (al == null || al.getCivilizationsSize() <= 0) {
            return null;
        }
        FactionData fd = factions.get(allianceID);
        if (fd == null) {
            fd = updateFaction(allianceID);
        } else if (!isValidLeader(fd.leaderCivID, allianceID)) {
            fd = updateFaction(allianceID);
        }
        return fd;
    }

    public static int getAllianceLeader(int allianceID) {
        FactionData fd = getFactionData(allianceID);
        return (fd != null) ? fd.leaderCivID : -1;
    }

    private static boolean isValidLeader(int civID, int allianceID) {
        if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize()) return false;
        if (CFG.core.getCiv(civID) == null || CFG.core.getCiv(civID).getNumOfProvs() <= 0) return false;
        if (CFG.core.getCiv(civID).getAlliance() != allianceID) return false;
        return CFG.core.getCiv(civID).getPuppetOfCiv() == civID;
    }

    private static long getMemberPower(int civID) {
        if (civID <= 0 || civID >= CFG.core.getCivsSize() || CFG.core.getCiv(civID) == null) return 0L;
        long eco = Math.max(0L, CFG.core.getCiv(civID).countEco_WithoutOccupied());
        long army = Math.max(0L, (long)CFG.core.getCiv(civID).getNumberOfUnits());
        long provs = Math.max(0L, (long)CFG.core.getCiv(civID).getNumOfProvs());
        return eco + army * 40L + provs * 300L;
    }

    private static FactionGoal determineFactionGoal(int leaderCivID, Alliance al) {
        try {
            AIGoalManager.AIGoal lg = AIGoalManager.getGoal(leaderCivID);
            if (lg != null) {
                if (lg.goalType == AIGoalManager.GoalType.FORM_CIVILIZATION) {
                    return FactionGoal.LIBERATION_BLOC;
                }
                if (lg.personality == AIGoalManager.Personality.EXPANSIONIST) {
                    return FactionGoal.HEGEMONY;
                }
                if (lg.personality == AIGoalManager.Personality.DEVELOPER) {
                    return FactionGoal.ECONOMIC_UNION;
                }
            }
            if (al.getCivilizationsSize() >= 4 && CFG.core.getCiv(leaderCivID).getNumOfProvs() >= 15) {
                return FactionGoal.HEGEMONY;
            }
            if ((leaderCivID + al.getCivilizationsSize()) % 3 == 0) {
                return FactionGoal.ECONOMIC_UNION;
            }
        } catch (Exception ignored) {
        }
        return FactionGoal.COLLECTIVE_DEFENSE;
    }

    private static FactionData updateFaction(int allianceID) {
        FactionData fd = factions.get(allianceID);
        if (fd == null) {
            fd = new FactionData();
            fd.allianceID = allianceID;
        }
        Alliance al = CFG.core.getAlliance(allianceID);
        if (al == null || al.getCivilizationsSize() <= 0) return fd;

        int bestLeader = -1;
        long bestPower = -1L;
        int mSize = al.getCivilizationsSize();
        for (int i = 0; i < mSize; i++) {
            int cID = al.getCivilization(i);
            if (!isValidLeader(cID, allianceID)) continue;
            long p = getMemberPower(cID);
            if (p > bestPower) {
                bestPower = p;
                bestLeader = cID;
            }
        }
        if (bestLeader <= 0) {
            for (int i = 0; i < mSize; i++) {
                int cID = al.getCivilization(i);
                if (cID > 0 && cID < CFG.core.getCivsSize() && CFG.core.getCiv(cID) != null && CFG.core.getCiv(cID).getNumOfProvs() > 0) {
                    bestLeader = cID;
                    break;
                }
            }
        }

        // Якщо поточний лідер ще живий і достатньо сильний — не забираємо лідерство без вагомої причини
        if (isValidLeader(fd.leaderCivID, allianceID) && bestLeader > 0 && fd.leaderCivID != bestLeader) {
            long curPow = getMemberPower(fd.leaderCivID);
            boolean curIsPlayer = CFG.core.getCiv(fd.leaderCivID).getIsPlayer();
            if (curIsPlayer ? (bestPower < curPow * 2.5) : (bestPower < curPow * 1.6)) {
                bestLeader = fd.leaderCivID;
            }
        }

        fd.leaderCivID = bestLeader;
        if (bestLeader > 0 && (fd.lastUpdatedTurn == 0 || (GameCalendar.TURNID - fd.lastUpdatedTurn) >= 24)) {
            fd.goal = determineFactionGoal(bestLeader, al);
            fd.lastUpdatedTurn = GameCalendar.TURNID;
        }
        factions.put(allianceID, fd);
        return fd;
    }

    public static void updateTurn() {
        try {
            if (CFG.core == null) return;
            int turn = GameCalendar.TURNID;
            if (lastTurnSeen > 0 && turn < lastTurnSeen) {
                factions.clear();
            }
            lastTurnSeen = turn;
            if (turn % 4 != 2) return;

            int allSize = CFG.core.getAlliancesSize();
            for (int a = 1; a < allSize; a++) {
                Alliance al = CFG.core.getAlliance(a);
                if (al == null || al.getCivilizationsSize() < 2) {
                    factions.remove(a);
                    continue;
                }
                FactionData fd = updateFaction(a);
                if (fd.leaderCivID <= 0) continue;

                // 1. Солідарність блоку у війні Лідера (усі учасники вступають у війну разом із Лідером)
                if (CFG.core.getCiv(fd.leaderCivID).isAtWarC()) {
                    syncFactionLeaderWars(a, fd.leaderCivID, al);
                }

                // 2. Ефекти доктрини альянсу кожні 12 ходів
                if (turn % 12 == 2) {
                    applyDoctrineEffects(a, fd, al);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void syncFactionLeaderWars(int allianceID, int leaderID, Alliance al) {
        try {
            int warsSize = CFG.core.getWarsSize();
            for (int w = 0; w < warsSize; w++) {
                War_GameData war = CFG.core.getWar(w);
                if (war == null || war.rebelsWar) continue;
                boolean leaderAgg = war.getIsAggressor(leaderID);
                boolean leaderDef = war.getIsDefender(leaderID);
                if (!leaderAgg && !leaderDef) continue;

                int mainEnemy = leaderAgg
                        ? (war.getDefendersSize() > 0 ? war.getDefenderID(0).getCivID() : -1)
                        : (war.getAggressorsSize() > 0 ? war.getAggressorID(0).getCivID() : -1);
                if (mainEnemy <= 0 || mainEnemy >= CFG.core.getCivsSize()
                        || CFG.core.getCiv(mainEnemy) == null || CFG.core.getCiv(mainEnemy).getNumOfProvs() <= 0) {
                    continue;
                }

                int mSize = al.getCivilizationsSize();
                for (int i = 0; i < mSize; i++) {
                    int mID = al.getCivilization(i);
                    if (mID <= 0 || mID == leaderID || mID >= CFG.core.getCivsSize()) continue;
                    if (CFG.core.getCiv(mID) == null || CFG.core.getCiv(mID).getNumOfProvs() <= 0) continue;
                    if (CFG.core.getCiv(mID).getIsPlayer()) continue;
                    if (war.getIsInAggressors(mID) || war.getIsInDefenders(mID)) continue;
                    if (CFG.core.getCivsAtWar(mID, leaderID) || CFG.core.getCivsAtWar(mID, mainEnemy)) continue;

                    // Не втягуємо силоміць, якщо з кимось із ворогів діє перемир'я або це союзник
                    boolean blocked = false;
                    int oppSize = leaderAgg ? war.getDefendersSize() : war.getAggressorsSize();
                    for (int k = 0; k < oppSize; k++) {
                        int oppID = leaderAgg ? war.getDefenderID(k).getCivID() : war.getAggressorID(k).getCivID();
                        if (oppID > 0 && (CFG.core.getCivTruce(mID, oppID) > 0
                                || CFG.core.getCivsInAlliance(mID, oppID)
                                || CFG.core.getCivsAreAllied(mID, oppID))) {
                            blocked = true;
                            break;
                        }
                    }
                    if (blocked) continue;

                    CFG.core.joinWar(mID, mainEnemy, w);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void applyDoctrineEffects(int allianceID, FactionData fd, Alliance al) {
        try {
            int mSize = al.getCivilizationsSize();
            for (int i = 0; i < mSize; i++) {
                int c1 = al.getCivilization(i);
                if (c1 <= 0 || c1 >= CFG.core.getCivsSize() || CFG.core.getCiv(c1) == null || CFG.core.getCiv(c1).getNumOfProvs() <= 0) continue;
                for (int j = i + 1; j < mSize; j++) {
                    int c2 = al.getCivilization(j);
                    if (c2 <= 0 || c2 >= CFG.core.getCivsSize() || CFG.core.getCiv(c2) == null || CFG.core.getCiv(c2).getNumOfProvs() <= 0) continue;
                    float r1 = CFG.core.getCiv(c1).getRelationD(c2);
                    float r2 = CFG.core.getCiv(c2).getRelationD(c1);
                    if (r1 < 85.0f) CFG.core.getCiv(c1).setRelationD(c2, Math.min(100.0f, r1 + 2.0f));
                    if (r2 < 85.0f) CFG.core.getCiv(c2).setRelationD(c1, Math.min(100.0f, r2 + 2.0f));
                }

                int cap = CFG.core.getCiv(c1).getCapitalProvID();
                if (cap >= 0 && CFG.core.getProv(cap) != null && CFG.core.getProv(cap).getCivId() == c1) {
                    if (fd.goal == FactionGoal.ECONOMIC_UNION) {
                        int eco = CFG.core.getProv(cap).getEco();
                        int add = Math.max(2, Math.min(80, eco / 200));
                        CFG.core.getProv(cap).setEco(eco + add);
                    } else if (fd.goal == FactionGoal.COLLECTIVE_DEFENSE) {
                        float st = CFG.core.getProv(cap).getProviStability();
                        if (st < 1.0f) {
                            CFG.core.getProv(cap).setProvinceStability(Math.min(1.0f, st + 0.01f));
                        }
                    }
                }
            }

            // Лідер блоку Домінування може запросити дружнього сусіда тієї ж ідеології
            if (fd.goal == FactionGoal.HEGEMONY && !CFG.core.getCiv(fd.leaderCivID).getIsPlayer() && mSize < 6) {
                int leader = fd.leaderCivID;
                int leaderIdeology = CFG.core.getCiv(leader).getIdeology();
                int cap = CFG.core.getCiv(leader).getCapitalProvID();
                if (cap >= 0 && CFG.core.getProv(cap) != null) {
                    for (int c = 1; c < CFG.core.getCivsSize(); c++) {
                        if (c == leader || CFG.core.getCiv(c) == null || CFG.core.getCiv(c).getNumOfProvs() < 2) continue;
                        if (CFG.core.getCiv(c).getIsPlayer() || CFG.core.getCiv(c).getAlliance() > 0) continue;
                        if (CFG.core.getCiv(c).getPuppetOfCiv() != c) continue;
                        if (CFG.core.getCiv(c).getIdeology() != leaderIdeology) continue;
                        if (CFG.core.getCivsAtWar(leader, c) || CFG.core.getCivTruce(leader, c) > 0) continue;
                        if (CFG.core.getCiv(c).getRelationD(leader) >= 65.0f && CFG.oR.nextInt(100) < 15) {
                            al.addCivilization(c);
                            CFG.core.getCiv(c).setAlliance(allianceID);
                            age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalManager.syncVassalsWithLord(c);
                            break;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static String getGoalName(FactionGoal g, boolean isUkr) {
        if (g == null) return isUkr ? "Колективна оборона" : "Collective Defense";
        switch (g) {
            case HEGEMONY:
                return isUkr ? "Домінування блоку" : "Bloc Hegemony";
            case ECONOMIC_UNION:
                return isUkr ? "Економічний союз" : "Economic Union";
            case LIBERATION_BLOC:
                return isUkr ? "Визвольний пакт" : "Liberation Pact";
            default:
                return isUkr ? "Колективна оборона" : "Collective Defense";
        }
    }

    public static String getGoalDesc(FactionGoal g, boolean isUkr) {
        if (g == null) g = FactionGoal.COLLECTIVE_DEFENSE;
        switch (g) {
            case HEGEMONY:
                return isUkr
                        ? "Розширення впливу блоку, спільні війни та залучення нових союзників тієї ж ідеології."
                        : "Expanding faction hegemony, joint wars, and recruiting ideological allies.";
            case ECONOMIC_UNION:
                return isUkr
                        ? "Спільний ринок: приріст економіки столиць учасників і зміцнення довіри."
                        : "Common market: boosts member capital economy and mutual relations.";
            case LIBERATION_BLOC:
                return isUkr
                        ? "Підтримка національних претензій, повернення ядер та об'єднання земель учасників."
                        : "Supporting member claims, returning lost cores, and national unification.";
            default:
                return isUkr
                        ? "Взаємний захист кордонів, стабілізація тилу та солідарність у війнах Лідера."
                        : "Mutual border defense, stability support, and full war solidarity with the Leader.";
        }
    }
}
