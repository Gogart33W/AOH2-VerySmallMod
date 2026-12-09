package age.of.civilizations2.jakowski.lukasz.Menus.Empire;

import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.FormableCivs_GameData;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.GameManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AIGoalManager - стратегічні цілі та характери держав під керуванням ШІ:
 * - Кожна держава отримує реалістичний характер (Агресивна, Збалансована, Мирна, Альянс).
 * - Сильні держави, що мають формовані цивілізації (без хаосу в Німеччині на 70 мінорів),
 *   ставлять за мету сформувати нову державу через завоювання або мирну васалізацію.
 * - Середні та малі держави будують економіку або оборонні альянси.
 */
public class AIGoalManager {
    public enum Personality {
        EXPANSIONIST,
        BALANCED,
        DEVELOPER,
        ALLIANCE_BUILDER
    }

    public enum GoalType {
        FORM_CIVILIZATION,
        CONQUER_CLAIMS,
        DEVELOP_ECONOMY,
        BUILD_ALLIANCE
    }

    public static class AIGoal {
        public int civID;
        public Personality personality = Personality.BALANCED;
        public GoalType goalType = GoalType.DEVELOP_ECONOMY;
        public String formTargetTag = "";
        public String formTargetName = "";
        public List<Integer> targetProvIDs = new ArrayList<Integer>();
        public int lastUpdatedTurn = 0;
        public int cycleCursor = 0;
    }

    private static final Map<Integer, AIGoal> civGoals = new ConcurrentHashMap<Integer, AIGoal>();
    private static int lastGlobalWarActionTurn = -10;

    public static AIGoal getGoal(int civID) {
        AIGoal g = civGoals.get(civID);
        if (g == null) {
            g = assignGoalForCiv(civID);
        }
        return g;
    }

    public static void updateTurn() {
        try {
            if (CFG.core == null) return;
            if (GameCalendar.TURNID % 5 != 2) return;

            int playerCivID = -1;
            try {
                if (CFG.core.getPlayer(CFG.PLAYER_TURN_ID) != null) {
                    playerCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
                }
            } catch (Exception ignored) {
            }

            int civsSize = CFG.core.getCivsSize();
            for (int civID = 1; civID < civsSize; civID++) {
                if (civID == playerCivID) continue;
                if (CFG.core.getCiv(civID) == null || CFG.core.getCiv(civID).getNumOfProvs() <= 0) {
                    civGoals.remove(civID);
                    continue;
                }

                AIGoal goal = civGoals.get(civID);
                if (goal == null || (GameCalendar.TURNID - goal.lastUpdatedTurn) >= 25) {
                    goal = assignGoalForCiv(civID);
                }

                if (goal != null && !CFG.core.getCiv(civID).getIsPlayer()) {
                    executeGoalStep(civID, goal);
                }
            }
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    private static Personality determinePersonality(int civID) {
        int numProvs = CFG.core.getCiv(civID).getNumOfProvs();
        int seed = Math.abs((civID * 37 + numProvs * 13) % 100);
        if (numProvs >= 15) {
            if (seed < 40) return Personality.EXPANSIONIST;
            if (seed < 75) return Personality.BALANCED;
            if (seed < 90) return Personality.ALLIANCE_BUILDER;
            return Personality.DEVELOPER;
        } else if (numProvs >= 5) {
            if (seed < 20) return Personality.EXPANSIONIST;
            if (seed < 50) return Personality.BALANCED;
            if (seed < 78) return Personality.ALLIANCE_BUILDER;
            return Personality.DEVELOPER;
        } else {
            // Дрібні держави (як 70 князівств у Німеччині) переважно розвиваються або шукають союзів
            if (seed < 10) return Personality.EXPANSIONIST;
            if (seed < 30) return Personality.BALANCED;
            if (seed < 65) return Personality.ALLIANCE_BUILDER;
            return Personality.DEVELOPER;
        }
    }

    private static AIGoal assignGoalForCiv(int civID) {
        AIGoal goal = new AIGoal();
        goal.civID = civID;
        goal.lastUpdatedTurn = GameCalendar.TURNID;
        try {
            if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize() || CFG.core.getCiv(civID) == null) {
                return goal;
            }
            int numProvs = CFG.core.getCiv(civID).getNumOfProvs();
            if (numProvs <= 0) return goal;

            AIGoal prev = civGoals.get(civID);
            goal.personality = (prev != null) ? prev.personality : determinePersonality(civID);

            boolean isVassal = (CFG.core.getCiv(civID).getPuppetOfCiv() != civID);
            EmpireStabilityManager.EmpireStats stats = EmpireStabilityManager.getStats(civID);

            if (isVassal || stats.isOverextended) {
                goal.goalType = GoalType.DEVELOP_ECONOMY;
                civGoals.put(civID, goal);
                return goal;
            }

            // 1. Перевірка формованої цивілізації (тільки якщо держава достатньо сильна, >= 4 пров.)
            if (numProvs >= 4 && CFG.core.getCiv(civID).getTagsCanFormCSize() > 0 && goal.personality != Personality.DEVELOPER) {
                FormableCivs_GameData prevData = CFG.formableCivs_GameData;
                try {
                    String bestTag = null;
                    List<Integer> bestMissing = null;
                    float bestRatio = 0.0f;

                    int tagsCount = CFG.core.getCiv(civID).getTagsCanFormCSize();
                    for (int t = 0; t < tagsCount; t++) {
                        String tag = CFG.core.getCiv(civID).getTagsCanFormC(t);
                        if (!CFG.doesNotExists_FormableCiv(tag)) continue;
                        CFG.loadFormableCiv_GameData(tag);
                        if (CFG.formableCivs_GameData == null) continue;

                        int totalReq = 0;
                        int owned = 0;
                        List<Integer> missing = new ArrayList<Integer>();
                        int fSize = CFG.formableCivs_GameData.getProvincesSize();
                        for (int p = 0; p < fSize; p++) {
                            int pID = CFG.formableCivs_GameData.getProvinceID(p);
                            if (pID < 0 || CFG.core.getProv(pID) == null || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;
                            totalReq++;
                            int owner = CFG.core.getProv(pID).getCivId();
                            if (owner == civID || (owner > 0 && owner < CFG.core.getCivsSize() && CFG.core.getCiv(owner).getPuppetOfCiv() == civID)) {
                                owned++;
                            } else {
                                missing.add(pID);
                            }
                        }
                        if (totalReq > 0 && !missing.isEmpty()) {
                            float ratio = (float)owned / (float)totalReq;
                            if (ratio >= 0.25f && ratio > bestRatio) {
                                bestRatio = ratio;
                                bestTag = tag;
                                bestMissing = missing;
                            }
                        }
                    }

                    if (bestTag != null && bestMissing != null) {
                        goal.goalType = GoalType.FORM_CIVILIZATION;
                        goal.formTargetTag = bestTag;
                        goal.formTargetName = CFG.lang.getCiv(bestTag);
                        goal.targetProvIDs = bestMissing;
                        civGoals.put(civID, goal);
                        return goal;
                    }
                } finally {
                    CFG.formableCivs_GameData = prevData;
                }
            }

            // 2. Будівництво альянсу
            if (goal.personality == Personality.ALLIANCE_BUILDER && CFG.core.getCiv(civID).getAlliance() <= 0) {
                goal.goalType = GoalType.BUILD_ALLIANCE;
                civGoals.put(civID, goal);
                return goal;
            }

            // 3. Експансія / претензії (якщо характер агресивний або збалансований і є запас ліміту)
            if ((goal.personality == Personality.EXPANSIONIST || goal.personality == Personality.BALANCED)
                    && stats.govLoad < (int)(stats.capacity * 0.90f)) {
                List<Integer> claims = findNeighborTargetProvinces(civID, goal.personality == Personality.EXPANSIONIST ? 5 : 3);
                if (!claims.isEmpty()) {
                    goal.goalType = GoalType.CONQUER_CLAIMS;
                    goal.targetProvIDs = claims;
                    civGoals.put(civID, goal);
                    return goal;
                }
            }

            // 4. За замовчуванням — мирний розвиток економіки
            goal.goalType = GoalType.DEVELOP_ECONOMY;
            civGoals.put(civID, goal);
        } catch (Exception ignored) {
        }
        return goal;
    }

    private static List<Integer> findNeighborTargetProvinces(int civID, int maxCount) {
        List<Integer> targets = new ArrayList<Integer>();
        try {
            int numProvs = CFG.core.getCiv(civID).getNumOfProvs();
            int myArmy = CFG.core.getCiv(civID).getNumberOfUnits();
            for (int i = 0; i < numProvs && targets.size() < maxCount; i++) {
                int pID = CFG.core.getCiv(civID).getProvID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                int nSize = CFG.core.getProv(pID).getNeighProvincesSize();
                for (int j = 0; j < nSize && targets.size() < maxCount; j++) {
                    int nID = CFG.core.getProv(pID).getNeighProvinces(j);
                    if (nID < 0 || CFG.core.getProv(nID) == null) continue;
                    if (CFG.core.getProv(nID).getSeaProv() || CFG.core.getProv(nID).getWastelandLvl() >= 0) continue;
                    int owner = CFG.core.getProv(nID).getCivId();
                    if (owner <= 0 || owner == civID || owner >= CFG.core.getCivsSize()) continue;
                    if (CFG.core.getCiv(owner).getPuppetOfCiv() == civID) continue;
                    if (CFG.core.getCivsInAlliance(civID, owner)) continue;
                    if (CFG.core.getCiv(civID).getRelationD(owner) >= 35.0f) continue;

                    // Не ставимо за мету значно сильнішого сусіда
                    int theirArmy = CFG.core.getCiv(owner).getNumberOfUnits();
                    if (theirArmy > Math.max(1500, myArmy * 1.4f)) continue;

                    if (!targets.contains(nID)) {
                        targets.add(nID);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return targets;
    }

    private static void executeGoalStep(int civID, AIGoal goal) {
        try {
            if (CFG.core.getCiv(civID).isAtWarC()) return;

            if (goal.goalType == GoalType.BUILD_ALLIANCE && CFG.core.getCiv(civID).getAlliance() <= 0) {
                // Шукає дружнього сусіда для оборонного пакту / альянсу
                int numProvs = CFG.core.getCiv(civID).getNumOfProvs();
                for (int i = 0; i < numProvs; i++) {
                    int pID = CFG.core.getCiv(civID).getProvID(i);
                    if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                    for (int j = 0; j < CFG.core.getProv(pID).getNeighProvincesSize(); j++) {
                        int nID = CFG.core.getProv(pID).getNeighProvinces(j);
                        if (nID < 0 || CFG.core.getProv(nID) == null) continue;
                        int nCiv = CFG.core.getProv(nID).getCivId();
                        if (nCiv > 0 && nCiv != civID && nCiv < CFG.core.getCivsSize()
                                && !CFG.core.getCiv(nCiv).getIsPlayer()
                                && CFG.core.getCiv(nCiv).getPuppetOfCiv() == nCiv
                                && CFG.core.getCiv(civID).getRelationD(nCiv) >= 35.0f
                                && CFG.core.getCiv(civID).getDiploPoints() >= 15) {
                            GameManager.sendAllianceProposal(civID, nCiv);
                            return;
                        }
                    }
                }
            } else if (goal.goalType == GoalType.FORM_CIVILIZATION || goal.goalType == GoalType.CONQUER_CLAIMS) {
                if (goal.targetProvIDs.isEmpty()) return;
                // Знаходимо першу ще не нашу цільову провінцію
                int targetProv = -1;
                int targetOwner = -1;
                for (int pID : goal.targetProvIDs) {
                    if (pID >= 0 && CFG.core.getProv(pID) != null) {
                        int o = CFG.core.getProv(pID).getCivId();
                        if (o > 0 && o != civID && CFG.core.getCiv(o).getPuppetOfCiv() != civID) {
                            targetProv = pID;
                            targetOwner = o;
                            break;
                        }
                    }
                }
                if (targetOwner <= 0 || targetOwner >= CFG.core.getCivsSize()) return;
                if (CFG.core.getCivsInAlliance(civID, targetOwner) || CFG.core.getCivTruce(civID, targetOwner) > 0) return;

                // Якщо ціль слабка і дружня — спроба мирної васалізації
                long myEco = CFG.core.getCiv(civID).countEco_WithoutOccupied();
                long theirEco = Math.max(1L, CFG.core.getCiv(targetOwner).countEco_WithoutOccupied());
                float rel = CFG.core.getCiv(targetOwner).getRelationD(civID);
                if (!CFG.core.getCiv(targetOwner).getIsPlayer()
                        && CFG.core.getCiv(targetOwner).getPuppetOfCiv() == targetOwner
                        && rel >= 50.0f && myEco >= theirEco * 4L
                        && CFG.core.getCiv(civID).getDiploPoints() >= 15) {
                    GameManager.sendOfferVassalizationProposal(civID, targetOwner, 0);
                    return;
                }

                // Якщо ціль слабша по армії та не має перемир'я (і не частіше 1 разу на 15 ходів глобально)
                if (GameCalendar.TURNID - lastGlobalWarActionTurn >= 15
                        && GameCalendar.TURNID > CFG.WAR_CANT_BE_DECLARED_IN_FIRST_X_TURNS
                        && CFG.core.getCiv(civID).getNumberOfUnits() >= Math.max(1200, CFG.core.getCiv(targetOwner).getNumberOfUnits() * 1.35f)
                        && rel < 15.0f
                        && CFG.oR.nextInt(100) < 20) {
                    lastGlobalWarActionTurn = GameCalendar.TURNID;
                    CFG.core.declareWar(civID, targetOwner, false);
                }
            } else if (goal.goalType == GoalType.DEVELOP_ECONOMY) {
                long gold = CFG.core.getCiv(civID).getGold();
                if (gold >= 1500L) {
                    int capProv = CFG.core.getCiv(civID).getCapitalProvID();
                    if (capProv >= 0 && CFG.core.getProv(capProv) != null && CFG.core.getProv(capProv).getCivId() == civID) {
                        int maxG = GameManager.invest_MaxEconomy_Gold(capProv, civID);
                        int toInvest = (int)Math.min((long)maxG, gold / 3L);
                        if (toInvest >= 150) {
                            GameManager.invest(capProv, civID, toInvest);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static String getPersonalityName(Personality p, boolean isUkr) {
        switch (p) {
            case EXPANSIONIST: return isUkr ? "Агресивна" : "Expansionist";
            case ALLIANCE_BUILDER: return isUkr ? "Альянси" : "Alliance Builder";
            case DEVELOPER: return isUkr ? "Мирний розвиток" : "Peaceful Developer";
            default: return isUkr ? "Збалансована" : "Balanced";
        }
    }

    public static String getGoalShortLabel(AIGoal g, boolean isUkr) {
        if (g == null) return isUkr ? "Розвиток" : "Develop";
        switch (g.goalType) {
            case FORM_CIVILIZATION:
                return (isUkr ? "Сформувати: " : "Form: ") + g.formTargetName;
            case CONQUER_CLAIMS:
                return (isUkr ? "Експансія (" : "Expand (") + g.targetProvIDs.size() + (isUkr ? " пров.)" : " prov.)");
            case BUILD_ALLIANCE:
                return isUkr ? "Оборонний альянс" : "Defensive Alliance";
            default:
                return isUkr ? "Економіка й мир" : "Economy & Peace";
        }
    }
}
