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
        public List<Integer> targetProvIDs = new java.util.concurrent.CopyOnWriteArrayList<Integer>();
        public int lastUpdatedTurn = 0;
        public int cycleCursor = 0;
    }

    public static final Object FORMABLE_DATA_LOCK = new Object();
    private static final Map<Integer, AIGoal> civGoals = new ConcurrentHashMap<Integer, AIGoal>();
    private static final Map<Integer, Integer> lastWarTurnByCiv = new ConcurrentHashMap<Integer, Integer>();
    private static final Map<String, Integer> warBackoffUntil = new ConcurrentHashMap<String, Integer>();
    private static final Map<String, Integer> peaceOfferCooldownUntil = new ConcurrentHashMap<String, Integer>();
    private static volatile int lastTurnSeen = -1;
    public static volatile int highlightedGoalCivID = -1;

    public static boolean toggleHighlight(int civID) {
        if (highlightedGoalCivID == civID) {
            highlightedGoalCivID = -1;
            return false;
        }
        highlightedGoalCivID = civID;
        return true;
    }

    public static AIGoal getGoal(int civID) {
        if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize()
                || CFG.core.getCiv(civID) == null || CFG.core.getCiv(civID).getNumOfProvs() <= 0) {
            AIGoal empty = new AIGoal();
            empty.civID = civID;
            return empty;
        }
        AIGoal g = civGoals.get(civID);
        if (g == null) {
            g = assignGoalForCiv(civID);
        }
        return g;
    }

    public static void updateTurn() {
        try {
            if (CFG.core == null) return;
            int turn = GameCalendar.TURNID;
            if (lastTurnSeen > 0 && turn < lastTurnSeen) {
                civGoals.clear();
                lastWarTurnByCiv.clear();
                warBackoffUntil.clear();
                peaceOfferCooldownUntil.clear();
                highlightedGoalCivID = -1;
            }
            lastTurnSeen = turn;

            if (turn % 3 != 1) return;

            int civsSize = CFG.core.getCivsSize();
            for (int civID = 1; civID < civsSize; civID++) {
                if (CFG.core.getCiv(civID) == null || CFG.core.getCiv(civID).getNumOfProvs() <= 0) {
                    civGoals.remove(civID);
                    if (highlightedGoalCivID == civID) {
                        highlightedGoalCivID = -1;
                    }
                    continue;
                }
                if (CFG.core.getCiv(civID).getIsPlayer()) {
                    continue;
                }

                // Якщо держава щойно воювала і має перемир'я з кимось — фіксуємо 80-ходовий період охолодження,
                // щоб не лізти в ту саму війну 20 разів по колу одразу після перемир'я
                recordRecentTruceBackoffs(civID);

                AIGoal goal = civGoals.get(civID);
                if (goal == null || (turn - goal.lastUpdatedTurn) >= 25) {
                    goal = assignGoalForCiv(civID);
                }

                if (goal != null) {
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

            if (isVassal) {
                goal.goalType = GoalType.DEVELOP_ECONOMY;
                civGoals.put(civID, goal);
                return goal;
            }

            // 1. Перевірка формованої цивілізації (якщо держава вже обрала мету формування — тримаємо її, навіть при перенапруженні!)
            boolean keepExistingFormable = (prev != null && prev.goalType == GoalType.FORM_CIVILIZATION
                    && !prev.formTargetTag.isEmpty() && CFG.doesNotExists_FormableCiv(prev.formTargetTag));
            if (numProvs >= 3 && CFG.core.getCiv(civID).getTagsCanFormCSize() > 0) {
                synchronized (FORMABLE_DATA_LOCK) {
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
                            if (totalReq > 0 && missing.isEmpty()) {
                                if (age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalManager.canFormCivWithVassals(civID, tag, false)) {
                                    final int fCiv = civID;
                                    final String fTag = tag;
                                    if (com.badlogic.gdx.Gdx.app != null) {
                                        com.badlogic.gdx.Gdx.app.postRunnable(new Runnable() {
                                            @Override
                                            public void run() {
                                                age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalManager.formCivForAI(fCiv, fTag);
                                            }
                                        });
                                    }
                                    goal.goalType = GoalType.DEVELOP_ECONOMY;
                                    civGoals.put(civID, goal);
                                    return goal;
                                }
                            }
                            if (totalReq > 0 && !missing.isEmpty()) {
                                float ratio = (float)owned / (float)totalReq;
                                boolean wasTarget = keepExistingFormable && tag.equals(prev.formTargetTag);
                                boolean allowedByPers = (goal.personality != Personality.DEVELOPER) || ratio >= 0.45f || wasTarget;
                                float minRatio = wasTarget ? 0.18f : 0.20f;
                                if (allowedByPers && ratio >= minRatio && (ratio > bestRatio || wasTarget)) {
                                    bestRatio = wasTarget ? Math.max(ratio, 0.99f) : ratio;
                                    bestTag = tag;
                                    bestMissing = missing;
                                }
                            }
                        }

                        if (bestTag != null && bestMissing != null) {
                            // Перевіряємо, чи має держава реальні шанси проти хоча б одного власника потрібних земель
                            long myPower = getTotalBlocPower(civID);
                            boolean anyRealisticTarget = (bestRatio >= 0.55f);
                            if (!anyRealisticTarget) {
                                for (int pID : bestMissing) {
                                    if (pID >= 0 && CFG.core.getProv(pID) != null) {
                                        int o = CFG.core.getProv(pID).getCivId();
                                        if (o > 0 && o != civID && o < CFG.core.getCivsSize()) {
                                            if (getTotalBlocPower(o) <= (long)(myPower * 1.50)) {
                                                anyRealisticTarget = true;
                                                break;
                                            }
                                        }
                                    }
                                }
                            }
                            if (anyRealisticTarget) {
                                goal.goalType = GoalType.FORM_CIVILIZATION;
                                goal.formTargetTag = bestTag;
                                goal.formTargetName = CFG.lang.getCiv(bestTag);
                                goal.targetProvIDs = new java.util.concurrent.CopyOnWriteArrayList<Integer>(bestMissing);
                                civGoals.put(civID, goal);
                                return goal;
                            }
                        }
                    } finally {
                        CFG.formableCivs_GameData = prevData;
                    }
                }
            }

            boolean internalUnrest = (stats.highUnrestProvs >= Math.max(4, numProvs / 5) || stats.avgHappiPct < 52);
            boolean severeOverextension = (stats.govLoad > (int)(stats.capacity * 1.25f));

            // 2. Будівництво альянсу
            if (goal.personality == Personality.ALLIANCE_BUILDER && CFG.core.getCiv(civID).getAlliance() <= 0) {
                goal.goalType = GoalType.BUILD_ALLIANCE;
                civGoals.put(civID, goal);
                return goal;
            }

            // 3. Експансія / претензії (лише коли країна стабільна й має запас ліміту)
            boolean allowClaims = EmpireStabilityManager.wildChaosMode
                    || GameCalendar.AI_AGGRESSIVENESS >= 0.35f
                    || (goal.personality == Personality.EXPANSIONIST && GameCalendar.AI_AGGRESSIVENESS > 0.0f);
            if (!internalUnrest && !severeOverextension && allowClaims
                    && (goal.personality == Personality.EXPANSIONIST || goal.personality == Personality.BALANCED)
                    && stats.govLoad < (int)(stats.capacity * 0.90f)) {
                List<Integer> claims = findNeighborTargetProvinces(civID, goal.personality == Personality.EXPANSIONIST ? 5 : 3);
                if (!claims.isEmpty()) {
                    goal.goalType = GoalType.CONQUER_CLAIMS;
                    goal.targetProvIDs = new java.util.concurrent.CopyOnWriteArrayList<Integer>(claims);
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
            long myPower = getTotalBlocPower(civID);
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

                    Integer backoff = warBackoffUntil.get(civID + "_" + owner);
                    if (backoff != null && GameCalendar.TURNID < backoff) continue;

                    // Не ставимо за мету значно сильнішого сусіда (враховуючи васалів, союзників та економіку)
                    long theirPower = getTotalBlocPower(owner);
                    if ((double)theirPower > (double)myPower * 1.15) continue;

                    if (!targets.contains(nID)) {
                        targets.add(nID);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return targets;
    }

    private static void executeGoalStep(final int civID, AIGoal goal) {
        try {
            if (CFG.core.getCiv(civID).isAtWarC()) {
                trySendGoalAchievedPeace(civID, goal);
                return;
            }
            if (CFG.core.getCiv(civID).getPuppetOfCiv() != civID) return;

            if (goal.goalType == GoalType.BUILD_ALLIANCE && CFG.core.getCiv(civID).getAlliance() <= 0) {
                // Шукає дружнього сусіда, активно покращує стосунки й пропонує альянс
                int bestNeighbor = -1;
                float bestRel = -999.0f;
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
                                && CFG.core.getCiv(nCiv).getPuppetOfCiv() == nCiv) {
                            float rel = CFG.core.getCiv(civID).getRelationD(nCiv);
                            if (rel > bestRel && rel > -20.0f) {
                                bestRel = rel;
                                bestNeighbor = nCiv;
                            }
                        }
                    }
                }
                if (bestNeighbor > 0) {
                    if (bestRel < 35.0f) {
                        CFG.core.getCiv(civID).setRelationD(bestNeighbor, Math.min(100.0f, bestRel + 6.0f));
                        CFG.core.getCiv(bestNeighbor).setRelationD(civID, Math.min(100.0f, CFG.core.getCiv(bestNeighbor).getRelationD(civID) + 6.0f));
                    } else if (CFG.core.getCiv(civID).getDiploPoints() >= 10) {
                        GameManager.sendAllianceProposal(bestNeighbor, civID);
                    }
                }
            } else if (goal.goalType == GoalType.FORM_CIVILIZATION || goal.goalType == GoalType.CONQUER_CLAIMS) {
                if (goal.targetProvIDs.isEmpty()) return;
                // Якщо ШІ вже зібрав усі потрібні землі для формування — формує державу!
                if (goal.goalType == GoalType.FORM_CIVILIZATION && !goal.formTargetTag.isEmpty()) {
                    if (age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalManager.canFormCivWithVassals(civID, goal.formTargetTag, true)) {
                        final int fCiv = civID;
                        final String fTag = goal.formTargetTag;
                        if (com.badlogic.gdx.Gdx.app != null) {
                            com.badlogic.gdx.Gdx.app.postRunnable(new Runnable() {
                                @Override
                                public void run() {
                                    age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalManager.formCivForAI(fCiv, fTag);
                                }
                            });
                        }
                        goal.goalType = GoalType.DEVELOP_ECONOMY;
                        goal.targetProvIDs.clear();
                        return;
                    }

                    // Якщо держава перенапружена або всередині бунти — НЕ кидаємо мету формування,
                    // а спершу стабілізуємо країну (економіка, асиміляція, рішення), щоб потім продовжити!
                    EmpireStabilityManager.EmpireStats curStats = EmpireStabilityManager.getStats(civID);
                    int nProvs = CFG.core.getCiv(civID).getNumOfProvs();
                    boolean needsConsolidation = curStats.isOverextended
                            || curStats.highUnrestProvs >= Math.max(4, nProvs / 5)
                            || curStats.avgHappiPct < 55;
                    if (needsConsolidation) {
                        stabilizeAndBuildCapacity(civID);
                        return;
                    }
                }
                // Знаходимо доступну ціль серед бажаних провінцій (не союзник, без перемир'я і без таймауту)
                long myPower = getTotalBlocPower(civID);
                int targetOwner = -1;
                int tooStrongOwner = -1;
                for (int pID : goal.targetProvIDs) {
                    if (pID >= 0 && CFG.core.getProv(pID) != null) {
                        int o = CFG.core.getProv(pID).getCivId();
                        if (o > 0 && o != civID && o < CFG.core.getCivsSize() && CFG.core.getCiv(o).getPuppetOfCiv() != civID) {
                            if (CFG.core.getCivsInAlliance(civID, o) || CFG.core.getCivsAreAllied(civID, o)) continue;
                            Integer bUntil = warBackoffUntil.get(civID + "_" + o);
                            if (bUntil != null && GameCalendar.TURNID < bUntil) continue;
                            if (CFG.core.getCivTruce(civID, o) > 0) continue;
                            if ((double)getTotalBlocPower(o) <= (double)myPower * 1.35) {
                                targetOwner = o;
                                break;
                            } else if (tooStrongOwner < 0) {
                                tooStrongOwner = o;
                            }
                        }
                    }
                }
                if (targetOwner <= 0) targetOwner = tooStrongOwner;
                if (targetOwner <= 0 || targetOwner >= CFG.core.getCivsSize()) return;
                if (CFG.core.getCivsInAlliance(civID, targetOwner) || CFG.core.getCivsAreAllied(civID, targetOwner)) return;

                long myEco = CFG.core.getCiv(civID).countEco_WithoutOccupied();
                long theirEco = Math.max(1L, CFG.core.getCiv(targetOwner).countEco_WithoutOccupied());
                float rel = CFG.core.getCiv(targetOwner).getRelationD(civID);

                // Якщо ціль набагато слабша і не ворожа — зближуємося для мирної васалізації
                double reqRatio = age.of.civilizations2.jakowski.lukasz.GameValues.GameValues.gvAiDiplomacy.OFFER_VASSALIZATION_BUDGET_RATIO_TO_ACCEPT;
                if (reqRatio <= 0.0) reqRatio = 5.0;
                if (!CFG.core.getCiv(targetOwner).getIsPlayer()
                        && CFG.core.getCiv(targetOwner).getPuppetOfCiv() == targetOwner
                        && (double)myEco >= (double)theirEco * reqRatio && rel >= 20.0f) {
                    if (rel < 52.0f) {
                        CFG.core.getCiv(targetOwner).setRelationD(civID, Math.min(100.0f, rel + 6.0f));
                        CFG.core.getCiv(civID).setRelationD(targetOwner, Math.min(100.0f, CFG.core.getCiv(civID).getRelationD(targetOwner) + 6.0f));
                    } else if (CFG.core.getCiv(civID).getDiploPoints() >= 10) {
                        GameManager.sendOfferVassalizationProposal(targetOwner, civID, 0);
                    }
                    return;
                }

                // Інакше готуємося до силового повернення земель: спершу реально оцінюємо сили обох блоків (з васалами та союзниками!)
                long theirPower = getTotalBlocPower(targetOwner);
                if ((double)theirPower > (double)myPower * 1.35) {
                    // Ціль поки занадто сильна: для FORM_CIVILIZATION не кидаємо мрію, а нарощуємо економіку; для дрібних претензій — змінюємо мету
                    if (goal.goalType == GoalType.FORM_CIVILIZATION) {
                        int capProv = CFG.core.getCiv(civID).getCapitalProvID();
                        if (capProv >= 0 && CFG.core.getProv(capProv) != null && CFG.core.getCiv(civID).getGold() > 350L) {
                            GameManager.invest(capProv, civID, (int)Math.min(1000L, CFG.core.getCiv(civID).getGold() / 3L));
                        }
                    } else {
                        goal.goalType = (goal.personality == Personality.ALLIANCE_BUILDER) ? GoalType.BUILD_ALLIANCE : GoalType.DEVELOP_ECONOMY;
                        goal.targetProvIDs.clear();
                    }
                    return;
                }

                Integer backoffUntil = warBackoffUntil.get(civID + "_" + targetOwner);
                if (backoffUntil != null && GameCalendar.TURNID < backoffUntil) {
                    return;
                }

                boolean wild = EmpireStabilityManager.wildChaosMode;
                if (!wild && GameCalendar.AI_AGGRESSIVENESS <= 0.0f) {
                    return;
                }

                if (rel > -25.0f) {
                    float drop = wild ? 8.0f : (8.0f * Math.max(0.25f, Math.min(1.0f, GameCalendar.AI_AGGRESSIVENESS)));
                    int chance = (goal.goalType == GoalType.FORM_CIVILIZATION) ? 55 : 35;
                    if (wild || CFG.oR.nextInt(100) < chance) {
                        CFG.core.getCiv(civID).setRelationD(targetOwner, Math.max(-100.0f, rel - drop));
                        CFG.core.getCiv(targetOwner).setRelationD(civID, Math.max(-100.0f, CFG.core.getCiv(targetOwner).getRelationD(civID) - drop));
                    }
                }

                if (CFG.core.getCivTruce(civID, targetOwner) > 0) return;
                Integer lastWar = lastWarTurnByCiv.get(civID);
                int minWarCooldown = wild
                        ? 35
                        : Math.max(35, (int)(55.0f / Math.max(0.05f, GameCalendar.AI_AGGRESSIVENESS)));
                if (lastWar != null && (GameCalendar.TURNID - lastWar) < minWarCooldown) return;

                int warChance1000 = wild
                        ? 300
                        : Math.max(1, Math.min(250, Math.round(60.0f * GameCalendar.AI_AGGRESSIVENESS)));

                if (GameCalendar.TURNID > CFG.WAR_CANT_BE_DECLARED_IN_FIRST_X_TURNS
                        && (double)myPower >= (double)theirPower * 1.35
                        && CFG.core.getCiv(civID).getNumberOfUnits() >= Math.max(1200, (int)(CFG.core.getCiv(targetOwner).getNumberOfUnits() * 1.25f))
                        && rel <= 0.0f
                        && CFG.oR.nextInt(1000) < warChance1000) {
                    lastWarTurnByCiv.put(civID, GameCalendar.TURNID);
                    warBackoffUntil.put(civID + "_" + targetOwner, GameCalendar.TURNID + 80);
                    final int finalTargetOwner = targetOwner;
                    if (com.badlogic.gdx.Gdx.app != null) {
                        com.badlogic.gdx.Gdx.app.postRunnable(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    CFG.core.declareWar(civID, finalTargetOwner, false);
                                } catch (Exception ignored) {
                                }
                            }
                        });
                    } else {
                        CFG.core.declareWar(civID, targetOwner, false);
                    }
                }
            } else if (goal.goalType == GoalType.DEVELOP_ECONOMY) {
                long gold = CFG.core.getCiv(civID).getGold();
                if (gold >= 800L) {
                    int capProv = CFG.core.getCiv(civID).getCapitalProvID();
                    if (capProv >= 0 && CFG.core.getProv(capProv) != null && CFG.core.getProv(capProv).getCivId() == civID) {
                        int maxG = GameManager.invest_MaxEconomy_Gold(capProv, civID);
                        int toInvest = (int)Math.min((long)maxG, gold / 3L);
                        if (toInvest >= 100) {
                            GameManager.invest(capProv, civID, toInvest);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void stabilizeAndBuildCapacity(int civID) {
        try {
            if (CFG.core == null || CFG.core.getCiv(civID) == null) return;
            // 1. Вживаємо державні заходи стабілізації, якщо є ресурси
            EmpireStabilityManager.executeDecision(civID, EmpireStabilityManager.DEC_INTEGRATION, true);
            EmpireStabilityManager.executeDecision(civID, EmpireStabilityManager.DEC_TAX_RELIEF, true);
            // 2. Вкладаємо золото в економіку столиці для зростання ліміту управління
            int capProv = CFG.core.getCiv(civID).getCapitalProvID();
            if (capProv >= 0 && CFG.core.getProv(capProv) != null && CFG.core.getCiv(civID).getGold() > 350L) {
                GameManager.invest(capProv, civID, (int)Math.min(1200L, CFG.core.getCiv(civID).getGold() / 3L));
            }
            // 3. Асимілюємо найнестабільнішу провінцію
            int nProvs = CFG.core.getCiv(civID).getNumOfProvs();
            int worstProv = -1;
            float worstStab = 0.90f;
            for (int i = 0; i < nProvs; i++) {
                int pID = CFG.core.getCiv(civID).getProvID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null || CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).isOccupied()) continue;
                float st = CFG.core.getProv(pID).getProviStability();
                if (st < worstStab && !CFG.core.getCiv(civID).isAssimilateOrganized(pID)) {
                    worstStab = st;
                    worstProv = pID;
                }
            }
            if (worstProv >= 0 && CFG.core.getCiv(civID).getDiploPoints() >= 4) {
                int cost = GameManager.assimilateCost(worstProv, 20);
                if (CFG.core.getCiv(civID).getGold() >= cost) {
                    CFG.core.getCiv(civID).setGold(CFG.core.getCiv(civID).getGold() - cost);
                    if (!GameManager.addAssimilateFree(civID, worstProv, 20)) {
                        CFG.core.getCiv(civID).setGold(CFG.core.getCiv(civID).getGold() + cost);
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

    private static long getTotalBlocPower(int civID) {
        long power = 0L;
        try {
            if (civID <= 0 || civID >= CFG.core.getCivsSize()) return 1L;
            int rootID = civID;
            int lord = CFG.core.getCiv(civID).getPuppetOfCiv();
            if (lord > 0 && lord < CFG.core.getCivsSize() && CFG.core.getCiv(lord).getNumOfProvs() > 0) {
                rootID = lord;
            }

            java.util.HashSet<Integer> bloc = new java.util.HashSet<Integer>();
            bloc.add(civID);
            bloc.add(rootID);

            int totalCivs = CFG.core.getCivsSize();
            for (int c = 1; c < totalCivs; c++) {
                if (CFG.core.getCiv(c).getNumOfProvs() <= 0) continue;
                if (CFG.core.getCiv(c).getPuppetOfCiv() == rootID) {
                    bloc.add(c);
                }
            }

            int allianceID = CFG.core.getCiv(rootID).getAlliance();
            if (allianceID > 0 && CFG.core.getAlliance(allianceID) != null) {
                int aSize = CFG.core.getAlliance(allianceID).getCivilizationsSize();
                for (int i = 0; i < aSize; i++) {
                    int ally = CFG.core.getAlliance(allianceID).getCivilization(i);
                    if (ally > 0 && ally < totalCivs && CFG.core.getCiv(ally).getNumOfProvs() > 0) {
                        bloc.add(ally);
                    }
                }
            }

            for (Integer m : bloc) {
                if (m <= 0 || m >= totalCivs) continue;
                if (CFG.core.getCiv(m).getNumOfProvs() <= 0) continue;
                power += Math.max(0L, (long)CFG.core.getCiv(m).getNumberOfUnits());
                power += Math.max(0L, (long)CFG.core.getCiv(m).countEco_WithoutOccupied() / 60L);
            }
        } catch (Exception ignored) {
        }
        return Math.max(1L, power);
    }

    private static void recordRecentTruceBackoffs(int civID) {
        try {
            int totalCivs = CFG.core.getCivsSize();
            for (int o = 1; o < totalCivs; o++) {
                if (o == civID) continue;
                if (CFG.core.getCiv(o).getNumOfProvs() <= 0) continue;
                if (CFG.core.getCivTruce(civID, o) > 0) {
                    String key = civID + "_" + o;
                    Integer existing = warBackoffUntil.get(key);
                    if (existing == null || existing < GameCalendar.TURNID) {
                        warBackoffUntil.put(key, GameCalendar.TURNID + 80);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Коли ШІ вже досяг своїх цілей війни (або війна зайшла в глухий кут із його перевагою),
     * він сам ініціює реалістичні мирні переговори за своїми вимогами, не чекаючи 100% окупації.
     */
    private static void trySendGoalAchievedPeace(final int civID, AIGoal goal) {
        try {
            if (CFG.core == null || CFG.core.getCiv(civID) == null) return;
            if (CFG.core.getCiv(civID).getPuppetOfCiv() != civID) return;

            int warsSize = CFG.core.getWarsSize();
            for (int w = 0; w < warsSize; w++) {
                age.of.civilizations2.jakowski.lukasz.War_GameData war = CFG.core.getWar(w);
                if (war == null || war.rebelsWar) continue;

                final boolean isAgg = war.getIsAggressor(civID);
                final boolean isDef = war.getIsDefender(civID);
                if (!isAgg && !isDef) continue;

                // Пропозицію миру від імені сторони робить лідер війни або лідер альянсу
                int warLeaderID = isAgg
                        ? (war.getAggressorsSize() > 0 ? war.getAggressorID(0).getCivID() : -1)
                        : (war.getDefendersSize() > 0 ? war.getDefenderID(0).getCivID() : -1);
                int alID = CFG.core.getCiv(civID).getAlliance();
                boolean isSideLeader = (warLeaderID == civID) || (alID > 0 && AllianceManager.getAllianceLeader(alID) == civID);
                if (!isSideLeader) continue;

                String cdKey = civID + "_" + w;
                Integer cdUntil = peaceOfferCooldownUntil.get(cdKey);
                if (cdUntil != null && GameCalendar.TURNID < cdUntil) continue;

                int myScore = isAgg ? war.getWarScore_AggressorsInProvinceValue() : war.getWarScore_DefendersInProvinceValue();
                if (myScore <= 0) continue;

                boolean goalAchieved = false;
                if (goal != null && !goal.targetProvIDs.isEmpty()
                        && (goal.goalType == GoalType.FORM_CIVILIZATION || goal.goalType == GoalType.CONQUER_CLAIMS)) {
                    int enemyGoalProvs = 0;
                    int occupiedGoalProvs = 0;
                    for (int pID : goal.targetProvIDs) {
                        if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                        int trueOwner = CFG.core.getProv(pID).getTrueOwnerOfProv();
                        boolean enemyOwns = isAgg ? war.getIsInDefenders(trueOwner) : war.getIsInAggressors(trueOwner);
                        if (enemyOwns) {
                            enemyGoalProvs++;
                            int curCtrl = CFG.core.getProv(pID).getCivId();
                            boolean ourSideCtrl = isAgg ? war.getIsInAggressors(curCtrl) : war.getIsInDefenders(curCtrl);
                            if (ourSideCtrl) {
                                occupiedGoalProvs++;
                            }
                        }
                    }
                    if (enemyGoalProvs > 0 && (occupiedGoalProvs == enemyGoalProvs || (occupiedGoalProvs >= 2 && occupiedGoalProvs * 10 >= enemyGoalProvs * 8))) {
                        goalAchieved = true;
                    }
                }

                boolean stalemateWin = (!goalAchieved
                        && war.getWarTurnID() > 0
                        && (GameCalendar.TURNID - war.getWarTurnID()) >= 30
                        && (GameCalendar.TURNID - war.iLastTurn_ConqueredProvince) >= 18
                        && myScore >= 10);

                if (goalAchieved || stalemateWin) {
                    peaceOfferCooldownUntil.put(cdKey, GameCalendar.TURNID + 18);
                    final int warID = w;
                    if (com.badlogic.gdx.Gdx.app != null) {
                        com.badlogic.gdx.Gdx.app.postRunnable(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    if (CFG.menus == null || CFG.core == null || warID >= CFG.core.getWarsSize()) return;
                                    if (CFG.menus.getViewID() == CFG.menus.INGAME_PEACE_TREATY || CFG.menus.getViewID() == CFG.menus.INGAME_PEACE_TREATY_RESPONSE) return;
                                    age.of.civilizations2.jakowski.lukasz.War_GameData curWar = CFG.core.getWar(warID);
                                    if (curWar == null || (!curWar.getIsAggressor(civID) && !curWar.getIsDefender(civID))) return;

                                    age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Data prevPT = CFG.peaceTreatyData;
                                    try {
                                        age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Data pt =
                                                new age.of.civilizations2.jakowski.lukasz.Civilizations.PeaceT.PeaceTreaty_Data(warID, isAgg);
                                        CFG.peaceTreatyData = pt;
                                        pt.AIUseVictoryPoints(!isAgg);
                                        if (pt.peaceTreatyGD != null) {
                                            GameManager.sendPeaceTreaty(isAgg, civID, pt.peaceTreatyGD);
                                        }
                                    } finally {
                                        CFG.peaceTreatyData = prevPT;
                                    }
                                } catch (Exception ignored) {
                                }
                            }
                        });
                    }
                    break;
                }
            }
        } catch (Exception ignored) {
        }
    }
}
