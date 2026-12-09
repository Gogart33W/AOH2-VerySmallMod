package age.of.civilizations2.jakowski.lukasz.Menus.Empire;

import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.GameManager;
import age.of.civilizations2.jakowski.lukasz.GameValues.GameValues;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import com.badlogic.gdx.Gdx;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * EmpireStabilityManager - механіка імперського перенапруження, опору поневолених народів
 * та збалансованої асиміляції:
 *
 * 1. Кожна держава має ліміт ефективного управління (залежить від рівня технологій).
 *    Для компактних держав (наприклад, об'єднання Німеччини в 1440 році) ліміту достатньо.
 * 2. При виході за ліміт (гігантські імперії) зростає перенапруження:
 *    - Асиміляція стає значно дорожчою та повільнішою на відстані й при масовому розширенні.
 *    - У неасимільованих, некорінних та іновірних провінціях падає щастя і зростає ризик повстань.
 *    - Якщо в країні погане життя (низьке щастя або війна), поневолені народи швидко готують бунт.
 * 3. Васали не навантажують ліміт управління сюзерена, що робить васалізацію вигідною альтернативою.
 */
public class EmpireStabilityManager {
    private static final Map<Integer, Integer> startingBaselineCap = new ConcurrentHashMap<Integer, Integer>();
    private static final Map<Integer, Integer> startingBaselineDynCap = new ConcurrentHashMap<Integer, Integer>();
    private static final Map<Integer, Integer> formableBonusCap = new ConcurrentHashMap<Integer, Integer>();
    private static final Map<Integer, Integer> provRebellionImmunityUntil = new ConcurrentHashMap<Integer, Integer>();
    private static final Map<Integer, Integer> lastKnownProvOwner = new ConcurrentHashMap<Integer, Integer>();
    private static String loadedBaselineKey = "";
    private static String cachedScenarioKey = "";
    private static int lastTurnSeen = -1;

    public static class EmpireStats {
        public int numProvs;
        public int govLoad;
        public int capacity;
        public int overPct;
        public int subjugatedPct;
        public int avgHappiPct;
        public int prosperityPct;
        public int highUnrestProvs;
        public int maxRevRiskPct;
        public boolean isOverextended;
        public boolean poorLiving;
    }

    static {
        applyBalanceValues();
    }

    /**
     * Застосовує збалансовані пороги асиміляції та реалістичних національно-визвольних повстань.
     */
    public static void applyBalanceValues() {
        try {
            if (GameValues.gvAssimilate != null) {
                // Асиміляція стає дорожчою на відстані та при великій кількості провінцій одночасно
                GameValues.gvAssimilate.COST_OF_ASSIMILATE_MODIFIER_DISTANCE = 2.5f;
                GameValues.gvAssimilate.COST_OF_ASSIMILATE_MODIFIER_CIV_ASSIMILATION_IN_PROGRESS = 0.20f;
                GameValues.gvAssimilate.ASSIMILATION_INSTABILITY_PENALTY = 0.45f;
                GameValues.gvAssimilate.ASSIMILATION_REVOLUTION_RISK_PENALTY = 0.20f;
                GameValues.gvAssimilate.ASSIMILATION_FINAL_MULTIPLIER = 0.55f;
            }
            if (GameValues.gvRebels != null) {
                // Повстають насамперед поневолені народи (за ядрами та історичними тегами), а не громадянська війна
                // і без нескінченної рекурсії повстань всередині новостворених країн
                GameValues.gvRebels.RISE_REVOLT_RISK_IN_PROVINCE_IF_HAPPINESS_BELOW = 0.55f;
                GameValues.gvRebels.RISE_REVOLT_RISK_IN_PROVINCE_IF_STABILITY_BELOW = 0.65f;
                GameValues.gvRebels.START_UPRAISE_IGNITE_REV_RISK_VALUE = 0.68f;
                GameValues.gvRebels.START_UPRAISE_IGNITE_RANDOM_CHANCE_100 = 28;
                GameValues.gvRebels.UPDATE_IGNITE_EVERY_X_TURNS = 8;
                GameValues.gvRebels.REBELS_WON_MAX_REV_RISK = 0.0f;
                GameValues.gvRebels.REBELS_WON_MIN_HAPPINESS = 0.72f;
                GameValues.gvRebels.UPRISING_FROM_CORES_CHANCE_100 = 95;
                GameValues.gvRebels.UPRISING_FROM_SUGGESTED_CIVS_CHANCE_100 = 90;
                GameValues.gvRebels.CIVIL_WAR_PROVINCES_REV_RISK = 0.90f;
            }
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    private static String getScenarioBaselineKey() {
        if (!cachedScenarioKey.isEmpty() && GameCalendar.TURNID > 2) {
            return cachedScenarioKey;
        }
        try {
            int provsSize = (CFG.core != null) ? CFG.core.getProvinSize() : 0;
            String startYear = "0";
            try {
                String y = GameCalendar.getDate_ByTurnIDOnlyYear(1);
                if (y != null && !y.trim().isEmpty()) {
                    startYear = y.trim().replaceAll("[^a-zA-Z0-9_-]", "");
                }
            } catch (Exception ignored) {
            }
            cachedScenarioKey = "empire_baseline_v2_p" + provsSize + "_y" + startYear + ".cfg";
            return cachedScenarioKey;
        } catch (Exception ignored) {
            return "empire_baseline_default.cfg";
        }
    }

    private static void recordCurrentAsBaseline(String key) {
        startingBaselineCap.clear();
        startingBaselineDynCap.clear();
        int civsSize = CFG.core.getCivsSize();
        for (int c = 1; c < civsSize; c++) {
            if (CFG.core.getCiv(c) != null && CFG.core.getCiv(c).getNumOfProvs() > 0) {
                int startProvs = CFG.core.getCiv(c).getNumOfProvs();
                int startDyn = computeDynamicCapacity(c);
                startingBaselineCap.put(c, startProvs);
                startingBaselineDynCap.put(c, startDyn);
            }
        }
        loadedBaselineKey = key;
        saveBaselineFile(key);
    }

    /**
     * Фіксує стартовий ліміт ЛИШЕ при створенні нової гри (TURNID <= 2),
     * або підвантажує збережений стартовий ліміт конкретного сценарію без перезапису на пізніх ходах.
     */
    public static void ensureBaseline() {
        try {
            if (CFG.core == null) return;
            int turn = GameCalendar.TURNID;
            if (lastTurnSeen > 0 && turn < lastTurnSeen) {
                // Почато нову гру або завантажено інше збереження в тій самій сесії
                loadedBaselineKey = "";
                cachedScenarioKey = "";
                startingBaselineCap.clear();
                startingBaselineDynCap.clear();
            }
            lastTurnSeen = turn;

            String key = getScenarioBaselineKey();
            if (turn <= 2) {
                if (!key.equals(loadedBaselineKey) || startingBaselineCap.isEmpty()) {
                    recordCurrentAsBaseline(key);
                }
            } else if (!key.equals(loadedBaselineKey)) {
                loadedBaselineKey = key;
                loadBaselineFile(key);
                if (startingBaselineCap.isEmpty()) {
                    // Якщо для цього сценарію ще немає файлу бази — фіксуємо один раз
                    recordCurrentAsBaseline(key);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void saveBaselineFile(String fileName) {
        try {
            File f = new File(fileName);
            FileWriter w = new FileWriter(f);
            for (Map.Entry<Integer, Integer> e : startingBaselineCap.entrySet()) {
                int dyn = startingBaselineDynCap.containsKey(e.getKey()) ? startingBaselineDynCap.get(e.getKey()) : 0;
                w.write(e.getKey() + "=" + e.getValue() + ":" + dyn + "\n");
            }
            w.close();
        } catch (Exception ignored) {
        }
    }

    private static void loadBaselineFile(String fileName) {
        try {
            startingBaselineCap.clear();
            startingBaselineDynCap.clear();
            File f = new File(fileName);
            if (!f.exists()) return;
            BufferedReader r = new BufferedReader(new FileReader(f));
            String line;
            while ((line = r.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq > 0) {
                    int c = Integer.parseInt(line.substring(0, eq).trim());
                    String val = line.substring(eq + 1).trim();
                    int colon = val.indexOf(':');
                    if (colon > 0) {
                        int v = Integer.parseInt(val.substring(0, colon).trim());
                        int d = Integer.parseInt(val.substring(colon + 1).trim());
                        startingBaselineCap.put(c, v);
                        startingBaselineDynCap.put(c, d);
                    } else {
                        int v = Integer.parseInt(val);
                        startingBaselineCap.put(c, v);
                        startingBaselineDynCap.put(c, 0);
                    }
                }
            }
            r.close();
        } catch (Exception ignored) {
        }
    }

    private static int computeDynamicCapacity(int civID) {
        int numProvs = CFG.core.getCiv(civID).getNumOfProvs();
        long coreEco = 0L;
        long totalEco = Math.max(0L, CFG.core.getCiv(civID).countEco_WithoutOccupied());
        for (int i = 0; i < numProvs; i++) {
            int pID = CFG.core.getCiv(civID).getProvID(i);
            if (pID < 0 || CFG.core.getProv(pID) == null) continue;
            if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;
            if (CFG.core.getProv(pID).isOccupied()) continue;

            // Імунітет 50 ходів після повстання: ризик бунту лишається 0
            Integer immuneUntil = provRebellionImmunityUntil.get(pID);
            if (immuneUntil != null && GameCalendar.TURNID < immuneUntil) {
                if (CFG.core.getProv(pID).getRevRisk() > 0.0f) {
                    CFG.core.getProv(pID).setRevRisk(0.0f);
                }
                continue;
            }

            boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(civID));
            float stab = CFG.core.getProv(pID).getProviStability();
            if (hasCore && stab >= 0.85f) {
                coreEco += Math.max(0, CFG.core.getProv(pID).getEco());
            }
        }
        long effectiveEco = (coreEco > 0L) ? coreEco : (totalEco / 2L);

        long pop = Math.max(1L, CFG.core.getCiv(civID).countPop());
        float tech = Math.max(0.0f, CFG.core.getCiv(civID).getTechLevel());
        float dev = Math.max(0.0f, CFG.core.getCiv(civID).fAverageDevelopment);

        double rawEcoCap = Math.sqrt((double)Math.max(1L, effectiveEco)) * 0.25;
        float adminEff = 0.70f + tech * 0.65f + dev * 0.55f;

        double ecoPerPop = (double)totalEco / (double)pop;
        float prosperityMult = Math.max(0.95f, Math.min(1.15f, 0.95f + (float)ecoPerPop * 0.6f));

        return Math.max(3, (int)Math.round(rawEcoCap * adminEff * prosperityMult));
    }

    /**
     * Повертає ліміт ефективного управління:
     * на старті партії дорівнює початковим кордонам країни, а далі зростає разом із
     * прокачкою економіки, технологій та розвитку інтегрованих ядер.
     */
    public static void addFormableCapacityBonus(int civID, int bonus) {
        if (civID <= 0 || bonus <= 0) return;
        int cur = formableBonusCap.containsKey(civID) ? formableBonusCap.get(civID) : 0;
        formableBonusCap.put(civID, cur + bonus);
        saveFormBonusFile();
    }

    private static void saveFormBonusFile() {
        try {
            File f = new File("empire_form_bonus.cfg");
            FileWriter w = new FileWriter(f);
            for (Map.Entry<Integer, Integer> e : formableBonusCap.entrySet()) {
                w.write(e.getKey() + "=" + e.getValue() + "\n");
            }
            w.close();
        } catch (Exception ignored) {
        }
    }

    private static void loadFormBonusFile() {
        try {
            File f = new File("empire_form_bonus.cfg");
            if (!f.exists()) return;
            BufferedReader r = new BufferedReader(new FileReader(f));
            String line;
            while ((line = r.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq > 0) {
                    int c = Integer.parseInt(line.substring(0, eq).trim());
                    int v = Integer.parseInt(line.substring(eq + 1).trim());
                    formableBonusCap.put(c, v);
                }
            }
            r.close();
        } catch (Exception ignored) {
        }
    }

    private static boolean formBonusLoaded = false;

    public static int getGovernanceCapacity(int civID) {
        try {
            if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize() || CFG.core.getCiv(civID) == null) {
                return 5;
            }
            if (!formBonusLoaded) {
                formBonusLoaded = true;
                loadFormBonusFile();
            }
            ensureBaseline();
            int dynamicCap = computeDynamicCapacity(civID);
            int formBonus = formableBonusCap.containsKey(civID) ? formableBonusCap.get(civID) : 0;
            Integer baseCap = startingBaselineCap.get(civID);
            if (baseCap != null && baseCap > 0) {
                Integer startDyn = startingBaselineDynCap.get(civID);
                // Якщо старий сейв не мав збереженого startDyn — беремо детерміновану базу (baseCap / 3),
                // щоб перезапуск гри ніколи не скидав уже прокачаний ліміт!
                int dynStart = (startDyn != null && startDyn > 0) ? startDyn : Math.max(3, baseCap / 3);
                int growthBonus = Math.max(0, dynamicCap - dynStart);
                return baseCap + growthBonus + formBonus;
            }
            return dynamicCap + formBonus;
        } catch (Exception ex) {
            return 5;
        }
    }

    public static int getProsperityPct(int civID) {
        try {
            if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize() || CFG.core.getCiv(civID) == null) {
                return 100;
            }
            long eco = Math.max(0L, CFG.core.getCiv(civID).countEco_WithoutOccupied());
            long pop = Math.max(1L, CFG.core.getCiv(civID).countPop());
            double ecoPerPop = (double)eco / (double)pop;
            float prosperityMult = Math.max(0.75f, Math.min(1.25f, 0.85f + (float)ecoPerPop * 1.5f));
            return Math.round(prosperityMult * 100.0f);
        } catch (Exception ignored) {
            return 100;
        }
    }

    private static boolean hasForeignCore(int civID, int pID) {
        try {
            if (CFG.core.getProv(pID).getCores() == null) return false;
            int coresSize = CFG.core.getProv(pID).getCores().getCivsSize();
            for (int c = 0; c < coresSize; c++) {
                int coreCiv = CFG.core.getProv(pID).getCores().getCivID(c);
                if (coreCiv > 0 && coreCiv != civID) {
                    return true;
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public static float getProvinceGovernanceCost(int civID, int pID) {
        boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(civID));
        float stab = CFG.core.getProv(pID).getProviStability();
        if (hasCore && stab >= 0.85f) {
            return 1.00f; // Інтегровані ядра (1 провінція = 1 одиниця управління)
        }
        if (hasCore) {
            return 1.20f; // Ядро з низькою стабільністю
        }
        return 1.50f; // Неінтегрована завойована провінція (+50% навантаження)
    }

    /**
     * Повертає зведену статистику стабільності імперії для відображення в інтерфейсі.
     */
    public static EmpireStats getStats(int civID) {
        EmpireStats stats = new EmpireStats();
        stats.capacity = getGovernanceCapacity(civID);
        stats.prosperityPct = getProsperityPct(civID);
        stats.avgHappiPct = 100;
        try {
            if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize() || CFG.core.getCiv(civID) == null) {
                return stats;
            }
            int numProvs = CFG.core.getCiv(civID).getNumOfProvs();
            stats.numProvs = numProvs;

            long totalPop = 0L;
            long unassimilatedPop = 0L;
            double sumHappi = 0.0;
            double totalGovLoad = 0.0;
            int validProvs = 0;

            for (int i = 0; i < numProvs; i++) {
                int pID = CFG.core.getCiv(civID).getProvID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;
                if (CFG.core.getProv(pID).isOccupied()) continue; // Окуповані провінції не входять у ліміт

                totalGovLoad += getProvinceGovernanceCost(civID, pID);
                int pop = Math.max(1, CFG.core.getProv(pID).getPop().getPops());
                float stab = CFG.core.getProv(pID).getProviStability();
                float revRisk = CFG.core.getProv(pID).getRevRisk();
                int revPct = Math.round(revRisk * 100.0f);
                if (revPct > stats.maxRevRiskPct) {
                    stats.maxRevRiskPct = revPct;
                }
                if (revRisk >= 0.30f) {
                    stats.highUnrestProvs++;
                }
                totalPop += pop;
                unassimilatedPop += (long)(pop * Math.max(0.0f, 1.0f - stab));
                sumHappi += CFG.core.getProv(pID).getHappi();
                validProvs++;
            }

            stats.govLoad = (int)Math.round(totalGovLoad);
            if (stats.govLoad > stats.capacity) {
                stats.isOverextended = true;
                stats.overPct = Math.round(((float)(stats.govLoad - stats.capacity) / (float)stats.capacity) * 100.0f);
            }

            if (totalPop > 0L) {
                float subRatio = Math.min(1.0f, (float)unassimilatedPop / (float)totalPop);
                stats.subjugatedPct = Math.round(subRatio * 100.0f);
            }
            if (validProvs > 0) {
                float avgHappi = (float)(sumHappi / (double)validProvs);
                stats.avgHappiPct = Math.round(avgHappi * 100.0f);
                stats.poorLiving = avgHappi < 0.62f;
            }
        } catch (Exception ignored) {
        }
        return stats;
    }

    public static int getDestabilizeGoldCost(int targetCivID) {
        int numProvs = 10;
        try {
            if (CFG.core != null && targetCivID > 0 && targetCivID < CFG.core.getCivsSize() && CFG.core.getCiv(targetCivID) != null) {
                numProvs = Math.max(1, CFG.core.getCiv(targetCivID).getNumOfProvs());
            }
        } catch (Exception ignored) {
        }
        return Math.max(5000, Math.min(75000, 3000 + numProvs * 350));
    }

    public static int getDestabilizeDiploCost() {
        return 50; // 5.0 очок дипломатії
    }

    public static int getDestabilizeCooldownLeft(int targetCivID) {
        return 0; // Без кулдауну
    }

    /**
     * Дипломатично-диверсійна дія: дорога, але потужна підривна операція без кулдауну.
     */
    public static boolean destabilizeTarget(int actorCivID, int targetCivID) {
        try {
            boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
            if (CFG.core == null || actorCivID <= 0 || targetCivID <= 0 || actorCivID == targetCivID) {
                return false;
            }
            if (actorCivID >= CFG.core.getCivsSize() || targetCivID >= CFG.core.getCivsSize()) {
                return false;
            }
            if (CFG.core.getCiv(targetCivID).getNumOfProvs() <= 0) {
                return false;
            }

            if (CFG.core.getCiv(targetCivID).getPuppetOfCiv() == actorCivID) {
                CFG.toastM.addM(isUkr ? "Не можна дестабілізувати власного васала!" : "Cannot destabilize your own vassal!", CFG.COLOR_NEGATIVE_2);
                return false;
            }
            int actorAll = CFG.core.getCiv(actorCivID).getAlliance();
            int targetAll = CFG.core.getCiv(targetCivID).getAlliance();
            if (actorAll > 0 && actorAll == targetAll) {
                CFG.toastM.addM(isUkr ? "Не можна дестабілізувати союзника по альянсу!" : "Cannot destabilize an alliance member!", CFG.COLOR_NEGATIVE_2);
                return false;
            }

            int goldCost = getDestabilizeGoldCost(targetCivID);
            int diploCost = getDestabilizeDiploCost();

            if (CFG.core.getCiv(actorCivID).getGold() < goldCost) {
                CFG.toastM.addM(isUkr ? ("Недостатньо золота! Потрібно: " + CFG.getNumberWthSpaces("" + goldCost)) : ("Not enough gold! Need: " + CFG.getNumberWthSpaces("" + goldCost)), CFG.COLOR_NEGATIVE_2);
                return false;
            }
            if (CFG.core.getCiv(actorCivID).getDiploPoints() < diploCost) {
                CFG.toastM.addM(isUkr ? "Недостатньо очок дипломатії (потрібно 5.0)!" : "Not enough diplomacy points (need 5.0)!", CFG.COLOR_NEGATIVE_2);
                return false;
            }

            CFG.core.getCiv(actorCivID).setGold(CFG.core.getCiv(actorCivID).getGold() - goldCost);
            CFG.core.getCiv(actorCivID).setDiploPoints(Math.max(0, CFG.core.getCiv(actorCivID).getDiploPoints() - diploCost));
            float curRel = CFG.core.getCiv(targetCivID).getRelationD(actorCivID);
            CFG.core.getCiv(targetCivID).setRelationD(actorCivID, Math.max(-100.0f, curRel - 40.0f));

            EmpireStats targetStats = getStats(targetCivID);
            final Map<Integer, Float> vulnScore = new ConcurrentHashMap<Integer, Float>();
            List<Integer> candidates = new ArrayList<Integer>();

            int numProvs = CFG.core.getCiv(targetCivID).getNumOfProvs();
            for (int i = 0; i < numProvs; i++) {
                int pID = CFG.core.getCiv(targetCivID).getProvID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;

                float stab = CFG.core.getProv(pID).getProviStability();
                float happi = CFG.core.getProv(pID).getHappi();
                float rev = CFG.core.getProv(pID).getRevRisk();
                boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(targetCivID));

                float score = (1.0f - stab) * 2.0f + (1.0f - happi) * 1.5f + rev * 1.2f + (hasCore ? 0.0f : 1.5f);
                vulnScore.put(pID, score);
                candidates.add(pID);
            }

            Collections.sort(candidates, new Comparator<Integer>() {
                @Override
                public int compare(Integer a, Integer b) {
                    return Float.compare(vulnScore.get(b), vulnScore.get(a));
                }
            });

            int maxAffected = Math.max(6, Math.min(35, numProvs / 3));
            int affected = Math.min(maxAffected, candidates.size());
            boolean vulnerableEmpire = targetStats.isOverextended || targetStats.poorLiving || targetStats.subjugatedPct >= 20;
            float riskBoostBase = targetStats.isOverextended ? 0.42f : (vulnerableEmpire ? 0.32f : 0.22f);
            float happiDropBase = targetStats.isOverextended ? 0.24f : (vulnerableEmpire ? 0.18f : 0.12f);

            for (int i = 0; i < affected; i++) {
                int pID = candidates.get(i);
                float curHappi = CFG.core.getProv(pID).getHappi();
                float curRev = CFG.core.getProv(pID).getRevRisk();
                boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(targetCivID));
                float mult = hasCore ? 0.85f : 1.25f;

                CFG.core.getProv(pID).setHappi(Math.max(0.05f, curHappi - happiDropBase * mult));
                CFG.core.getProv(pID).setRevRisk(Math.min(1.0f, curRev + riskBoostBase * mult));
            }

            CFG.menus.updateInGameTopAll(actorCivID);
            CFG.SFXManager.playSound(SFXManager.SFX_CLICK3);

            String targetName = CFG.core.getCiv(targetCivID).getCivName();
            String msg = isUkr
                    ? ("Потужна дестабілізація " + targetName + ": охоплено " + affected + " пров.!")
                    : ("Major destabilization in " + targetName + ": unrest sparked in " + affected + " prov.!");
            CFG.toastM.addM(msg, CFG.COLOR_POSITIVE);
            CFG.toastM.setTimeInView(4500);
            return true;
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
            return false;
        }
    }

    /**
     * Викликається щоходу з GameCalendar.updateDateNextTurn().
     */
    public static void updateTurn() {
        try {
            applyBalanceValues();
            if (CFG.core == null) {
                return;
            }

            int playerCivID = -1;
            try {
                if (CFG.core.getPlayer(CFG.PLAYER_TURN_ID) != null) {
                    playerCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
                }
            } catch (Exception ignored) {
            }

            int civsSize = CFG.core.getCivsSize();
            // Відстежуємо провінції, де щойно відбулося повстання (зміна власника на нову/повстанську державу),
            // скидаємо там revRisk у 0 і видаємо 50 ходів імунітету від повторного бунту
            int provsSize = CFG.core.getProvinSize();
            for (int pID = 0; pID < provsSize; pID++) {
                if (CFG.core.getProv(pID) == null || CFG.core.getProv(pID).getSeaProv()) continue;
                int curOwner = CFG.core.getProv(pID).getCivId();
                Integer prevOwner = lastKnownProvOwner.get(pID);
                if (prevOwner != null && prevOwner.intValue() != curOwner && curOwner > 0) {
                    boolean isRebelOwner = false;
                    try {
                        isRebelOwner = CFG.ideologiesMgr.getIdeologyID(CFG.core.getCiv(curOwner).getIdeology()).REVOLUTIONARY;
                    } catch (Exception ignored) {
                    }
                    if (isRebelOwner || CFG.core.getProv(pID).getRevRisk() >= 0.25f) {
                        provRebellionImmunityUntil.put(pID, GameCalendar.TURNID + 50);
                        CFG.core.getProv(pID).setRevRisk(0.0f);
                        if (CFG.core.getProv(pID).getHappi() < 0.72f) {
                            CFG.core.getProv(pID).setHappi(0.72f);
                        }
                    }
                }
                lastKnownProvOwner.put(pID, curOwner);
            }

            for (int civID = 1; civID < civsSize; civID++) {
                if (CFG.core.getCiv(civID) == null) continue;
                int numProvs = CFG.core.getCiv(civID).getNumOfProvs();
                if (numProvs <= 0) continue;

                processCivilization(civID, numProvs, civID == playerCivID);
            }
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    private static void processCivilization(final int civID, final int numProvs, boolean isPlayer) {
        int capacity = getGovernanceCapacity(civID);
        double totalGovLoad = 0.0;
        long totalPop = 0L;
        long unassimilatedPop = 0L;
        double sumHappi = 0.0;
        int validProvs = 0;

        for (int i = 0; i < numProvs; i++) {
            int pID = CFG.core.getCiv(civID).getProvID(i);
            if (pID < 0 || CFG.core.getProv(pID) == null) continue;
            if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;
            if (CFG.core.getProv(pID).isOccupied()) continue; // Окуповані провінції не входять у ліміт

            totalGovLoad += getProvinceGovernanceCost(civID, pID);
            int pop = Math.max(1, CFG.core.getProv(pID).getPop().getPops());
            float stab = CFG.core.getProv(pID).getProviStability();
            totalPop += pop;
            unassimilatedPop += (long)(pop * Math.max(0.0f, 1.0f - stab));
            sumHappi += CFG.core.getProv(pID).getHappi();
            validProvs++;
        }

        if (validProvs == 0 || totalPop <= 0L) {
            return;
        }

        int govLoad = (int)Math.round(totalGovLoad);
        float overRatio = (govLoad > capacity)
                ? ((float)(govLoad - capacity) / (float)capacity)
                : 0.0f;

        float subjugatedRatio = Math.min(1.0f, (float)unassimilatedPop / (float)totalPop);
        float avgHappi = (float)(sumHappi / (double)validProvs);
        boolean atWar = CFG.core.getCiv(civID).isAtWarC();
        int lordReligion = CFG.core.getCiv(civID).getReligionID();

        // Якщо держава компактна (в межах ліміту) і люди щасливі — штрафів немає
        boolean isOverextended = overRatio > 0.0f;
        boolean poorLiving = avgHappi < 0.62f;

        if (!isOverextended && !poorLiving && subjugatedRatio < 0.35f) {
            return;
        }

        float empirePressure = Math.min(1.5f, overRatio * 0.50f) + subjugatedRatio * 0.35f + (atWar ? 0.12f : 0.0f);

        for (int i = 0; i < numProvs; i++) {
            int pID = CFG.core.getCiv(civID).getProvID(i);
            if (pID < 0 || CFG.core.getProv(pID) == null) continue;
            if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;
            if (CFG.core.getProv(pID).isOccupied()) continue;

            // Імунітет 50 ходів після повстання: ризик бунту лишається 0
            Integer immuneUntil = provRebellionImmunityUntil.get(pID);
            if (immuneUntil != null && GameCalendar.TURNID < immuneUntil) {
                if (CFG.core.getProv(pID).getRevRisk() > 0.0f) {
                    CFG.core.getProv(pID).setRevRisk(0.0f);
                }
                continue;
            }

            float stab = CFG.core.getProv(pID).getProviStability();
            float happi = CFG.core.getProv(pID).getHappi();
            float revRisk = CFG.core.getProv(pID).getRevRisk();
            boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(civID));

            // Перевіряємо, чи провінція має переважно іншу релігію через найбільшу меншину
            boolean diffReligion = false;
            try {
                int natsSize = CFG.core.getProv(pID).getPop().getNatsSize();
                int biggestForeignCiv = -1;
                int biggestForeignPop = 0;
                for (int n = 0; n < natsSize; n++) {
                    int nCiv = CFG.core.getProv(pID).getPop().getCivID(n);
                    if (nCiv > 0 && nCiv != civID && nCiv < CFG.core.getCivsSize()) {
                        int nPop = CFG.core.getProv(pID).getPop().getPopulationID(n);
                        if (nPop > biggestForeignPop) {
                            biggestForeignPop = nPop;
                            biggestForeignCiv = nCiv;
                        }
                    }
                }
                if (biggestForeignCiv > 0 && CFG.core.getCiv(biggestForeignCiv).getReligionID() != lordReligion) {
                    diffReligion = true;
                }
            } catch (Exception ignored) {
            }

            // Провінції з чужими ядрами, іншою релігією, низькою стабільністю або без національного ядра бунтують;
            // Інтегровані рідні землі без чужих ядер не повстають проти власної держави
            boolean fCore = hasForeignCore(civID, pID);
            if (hasCore && !fCore && stab >= 0.85f && !diffReligion && happi >= 0.45f) {
                continue;
            }

            float localUnrestFactor = 0.0f;
            if (stab < 0.85f) {
                localUnrestFactor += (0.85f - stab) * 1.15f;
            }
            if (!hasCore) {
                localUnrestFactor += 0.35f;
            }
            if (fCore) {
                localUnrestFactor += 0.30f;
            }
            if (diffReligion) {
                localUnrestFactor += 0.25f;
            }
            if (happi < 0.58f) {
                localUnrestFactor += (0.58f - happi) * 1.2f;
            }

            if (localUnrestFactor <= 0.05f) {
                continue;
            }

            // Гарнізон армії частково стримує ризик повстання
            int pop = Math.max(1, CFG.core.getProv(pID).getPop().getPops());
            int garrison = CFG.core.getProv(pID).getArmyCivID1(civID);
            float garrisonSuppression = Math.min(0.80f, (float)garrison / Math.max(100.0f, (float)pop * 0.015f));

            // Якщо в провінції високе щастя і є гарнізон (або немає перенапруження) — напруга спадає
            if (happi >= 0.78f && (!isOverextended || garrisonSuppression >= 0.35f) && revRisk > 0.0f) {
                CFG.core.getProv(pID).setRevRisk(Math.max(0.0f, revRisk - 0.012f));
                continue;
            }

            // 1. Падіння щастя при перенапруженні та опорі поневолених народів
            if (isOverextended && (stab < 0.85f || !hasCore || fCore || diffReligion)) {
                float happiDrain = (0.002f + Math.min(0.8f, overRatio) * 0.003f) * localUnrestFactor;
                happiDrain = Math.min(0.015f, happiDrain);
                CFG.core.getProv(pID).setHappi(Math.max(0.05f, happi - happiDrain));
            }

            // 2. Поступове зростання ризику повстання (revRisk)
            float riskGain = (0.003f + Math.min(1.0f, empirePressure) * 0.009f) * localUnrestFactor * (1.0f - garrisonSuppression);
            if (poorLiving || happi < 0.52f) {
                riskGain *= 1.4f;
            }
            riskGain = Math.min(0.025f, riskGain);

            if (riskGain > 0.0005f) {
                CFG.core.getProv(pID).setRevRisk(Math.min(1.0f, revRisk + riskGain));
            }
        }

        // Розумна самостабілізація ШІ: інвестує в економіку для розширення ліміту та асимілює нестабільні провінції
        if (!isPlayer && (isOverextended || poorLiving || subjugatedRatio >= 0.30f) && (GameCalendar.TURNID % 4 == 0)) {
            stabilizeAI(civID, numProvs);
        }

        // Раз на 10 ходів попереджаємо гравця про перенапруження на головному потоці UI
        if (isPlayer && !CFG.SPECTATOR_MODE && isOverextended && (GameCalendar.TURNID % 10 == 1)) {
            final int overPct = Math.round(overRatio * 100.0f);
            final int subPct = Math.round(subjugatedRatio * 100.0f);
            final int capFinal = capacity;
            final int loadFinal = govLoad;
            if (Gdx.app != null) {
                try {
                    Gdx.app.postRunnable(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                                String msg = isUkr
                                        ? ("Перенапруження імперії: " + loadFinal + " / " + capFinal + " (+" + overPct + "% | поневол.: " + subPct + "%)")
                                        : ("Imperial Overextension: " + loadFinal + " / " + capFinal + " (+" + overPct + "% | subjugated: " + subPct + "%)");
                                CFG.toastM.addM(msg, (overPct >= 50) ? CFG.COLOR_NEGATIVE_2 : CFG.COLOR_GOLD);
                                CFG.toastM.setTimeInView(3500);
                            } catch (Exception ignored) {
                            }
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * Допомагає ШІ приводити країну до ладу: інвестує в економіку для підняття ліміту,
     * асимілює бунтівні провінції та заспокоює населення, якщо є вільне золото.
     */
    private static void stabilizeAI(int civID, int numProvs) {
        try {
            if (CFG.core.getCiv(civID).isAtWarC()) {
                return; // Під час війни ШІ витрачає золото на армію
            }
            long gold = CFG.core.getCiv(civID).getGold();
            if (gold < 1200L) {
                return;
            }

            // 1. Знаходимо найкращу корінну провінцію для інвестиції в економіку та найбільш бунтівну для асиміляції
            int bestEcoProv = -1;
            int bestEcoPop = 0;
            int worstUnrestProv = -1;
            float worstScore = 0.0f;

            for (int i = 0; i < numProvs; i++) {
                int pID = CFG.core.getCiv(civID).getProvID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;
                if (CFG.core.getProv(pID).isOccupied()) continue;

                int pop = CFG.core.getProv(pID).getPop().getPops();
                float stab = CFG.core.getProv(pID).getProviStability();
                float rev = CFG.core.getProv(pID).getRevRisk();
                boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(civID));

                if (hasCore && pop > bestEcoPop && !CFG.core.getCiv(civID).isInvestOrganized(pID)) {
                    bestEcoPop = pop;
                    bestEcoProv = pID;
                }
                if (stab < 0.85f && !CFG.core.getCiv(civID).isAssimilateOrganized(pID)) {
                    float score = (1.0f - stab) + rev * 1.5f;
                    if (score > worstScore) {
                        worstScore = score;
                        worstUnrestProv = pID;
                    }
                }
            }

            // 2. Асиміляція найнестабільнішої провінції, якщо є очки дипломатії
            if (worstUnrestProv >= 0 && CFG.core.getCiv(civID).getDiploPoints() >= 10) {
                int assiCost = GameManager.assimilateCost(worstUnrestProv, 20);
                if (gold - assiCost >= 600L) {
                    GameManager.addAssi(civID, worstUnrestProv, 20);
                    gold = CFG.core.getCiv(civID).getGold();
                }
            }

            // 3. Інвестиція в економіку для розширення ліміту управління та зниження безробіття
            if (bestEcoProv >= 0 && gold >= 1500L) {
                int maxGold = GameManager.invest_MaxEconomy_Gold(bestEcoProv, civID);
                int toInvest = (int)Math.min((long)maxGold, gold / 3L);
                if (toInvest >= 150) {
                    GameManager.invest(bestEcoProv, civID, toInvest);
                }
            }
        } catch (Exception ignored) {
        }
    }
}
