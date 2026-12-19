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
import java.util.HashMap;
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
    private static final Map<Integer, Integer> warWeariness = new ConcurrentHashMap<Integer, Integer>();
    private static final Map<String, Integer> decisionCooldownUntil = new ConcurrentHashMap<String, Integer>();

    public static final int DEC_TAX_RELIEF = 0;
    public static final int DEC_INTEGRATION = 1;
    public static final int DEC_PACIFICATION = 2;
    public static final int DEC_CONCESSIONS = 3;

    /** false = реалістичний збалансований режим (за замовч.); true = дикий хардкорний режим */
    public static volatile boolean wildChaosMode = false;
    private static volatile boolean modeLoaded = false;
    private static final Object BASELINE_LOCK = new Object();
    private static volatile String loadedBaselineKey = "";
    private static volatile String cachedScenarioKey = "";
    private static volatile int lastTurnSeen = -1;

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
        loadModeConfig();
        applyBalanceValues();
    }

    public static void loadModeConfig() {
        if (modeLoaded) return;
        modeLoaded = true;
        try {
            File f = new File("empire_mode.cfg");
            if (!f.exists()) return;
            BufferedReader r = new BufferedReader(new FileReader(f));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("wildChaosMode=")) {
                    wildChaosMode = Boolean.parseBoolean(line.substring(14).trim());
                }
            }
            r.close();
        } catch (Exception ignored) {
        }
    }

    public static void saveModeConfig() {
        try {
            FileWriter w = new FileWriter("empire_mode.cfg");
            w.write("wildChaosMode=" + wildChaosMode + "\n");
            w.close();
        } catch (Exception ignored) {
        }
    }

    public static void toggleWildChaosMode() {
        wildChaosMode = !wildChaosMode;
        saveModeConfig();
        applyBalanceValues();
        try {
            boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
            String msg = wildChaosMode
                    ? (isUkr ? "Увімкнено ДИКИЙ РЕЖИМ: максимум воєн і хардкорних повстань!" : "WILD CHAOS MODE enabled: intense wars & hardcore rebellions!")
                    : (isUkr ? "Увімкнено РЕАЛІСТИЧНИЙ РЕЖИМ: спокійні війни та чесні повстання." : "REALISTIC MODE enabled: balanced wars & fair rebellions.");
            CFG.toastM.addM(msg, wildChaosMode ? CFG.COLOR_NEGATIVE_2 : CFG.COLOR_POSITIVE);
            CFG.toastM.setTimeInView(4000);
            CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
        } catch (Exception ignored) {
        }
    }

    /**
     * Застосовує пороги асиміляції та повстань відповідно до обраного режиму (Реалістичний або Дикий).
     */
    public static void applyBalanceValues() {
        loadModeConfig();
        try {
            if (GameValues.gvAssimilate != null) {
                GameValues.gvAssimilate.COST_OF_ASSIMILATE_MODIFIER_DISTANCE = wildChaosMode ? 2.5f : 1.8f;
                GameValues.gvAssimilate.COST_OF_ASSIMILATE_MODIFIER_CIV_ASSIMILATION_IN_PROGRESS = wildChaosMode ? 0.20f : 0.14f;
                GameValues.gvAssimilate.ASSIMILATION_INSTABILITY_PENALTY = wildChaosMode ? 0.45f : 0.35f;
                GameValues.gvAssimilate.ASSIMILATION_REVOLUTION_RISK_PENALTY = wildChaosMode ? 0.20f : 0.15f;
                GameValues.gvAssimilate.ASSIMILATION_FINAL_MULTIPLIER = wildChaosMode ? 0.55f : 0.72f;
            }
            if (GameValues.gvRebels != null) {
                if (wildChaosMode) {
                    GameValues.gvRebels.RISE_REVOLT_RISK_IN_PROVINCE_IF_HAPPINESS_BELOW = 0.48f;
                    GameValues.gvRebels.RISE_REVOLT_RISK_IN_PROVINCE_IF_STABILITY_BELOW = 0.65f;
                    GameValues.gvRebels.START_UPRAISE_IGNITE_REV_RISK_VALUE = 0.72f;
                    GameValues.gvRebels.START_UPRAISE_IGNITE_RANDOM_CHANCE_100 = 24;
                    GameValues.gvRebels.START_UPRAISE_MIN_REV_RISK_IN_PROVINCE_TO_JOIN = 0.38f;
                    GameValues.gvRebels.UPDATE_IGNITE_EVERY_X_TURNS = 16;
                    GameValues.gvRebels.CIVIL_WAR_PROVINCES_REV_RISK = 0.90f;
                } else {
                    GameValues.gvRebels.RISE_REVOLT_RISK_IN_PROVINCE_IF_HAPPINESS_BELOW = 0.35f;
                    GameValues.gvRebels.RISE_REVOLT_RISK_IN_PROVINCE_IF_STABILITY_BELOW = 0.50f;
                    GameValues.gvRebels.START_UPRAISE_IGNITE_REV_RISK_VALUE = 0.85f;
                    GameValues.gvRebels.START_UPRAISE_IGNITE_RANDOM_CHANCE_100 = 12;
                    GameValues.gvRebels.START_UPRAISE_MIN_REV_RISK_IN_PROVINCE_TO_JOIN = 0.55f;
                    GameValues.gvRebels.UPDATE_IGNITE_EVERY_X_TURNS = 24;
                    GameValues.gvRebels.CIVIL_WAR_PROVINCES_REV_RISK = 0.95f;
                }
                GameValues.gvRebels.REBELS_WON_MAX_REV_RISK = 0.0f;
                GameValues.gvRebels.REBELS_WON_MIN_HAPPINESS = 0.72f;
                GameValues.gvRebels.UPRISING_FROM_CORES_CHANCE_100 = 100;
                GameValues.gvRebels.UPRISING_FROM_SUGGESTED_CIVS_CHANCE_100 = 100;
            }
            if (GameValues.gvPeaceTreaty != null) {
                GameValues.gvPeaceTreaty.AI_PEACE_TREATY_ACCEPTED_WAR_TURNS = 9999;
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
        synchronized (BASELINE_LOCK) {
            try {
                if (CFG.core == null) return;
                int turn = GameCalendar.TURNID;
                if (lastTurnSeen > 0 && turn < lastTurnSeen) {
                    // Почато нову гру або завантажено інше збереження в тій самій сесії
                    loadedBaselineKey = "";
                    cachedScenarioKey = "";
                    startingBaselineCap.clear();
                    startingBaselineDynCap.clear();
                    formableBonusCap.clear();
                    formBonusLoaded = false;
                    provRebellionImmunityUntil.clear();
                    lastKnownProvOwner.clear();
                    warWeariness.clear();
                    decisionCooldownUntil.clear();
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
        int stableCoreProvs = 0;
        long totalEco = Math.max(0L, CFG.core.getCiv(civID).countEco_WithoutOccupied());
        for (int i = 0; i < numProvs; i++) {
            int pID = CFG.core.getCiv(civID).getProvID(i);
            if (pID < 0 || CFG.core.getProv(pID) == null) continue;
            if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;
            if (CFG.core.getProv(pID).isOccupied()) continue;

            boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(civID));
            float stab = CFG.core.getProv(pID).getProviStability();
            if (hasCore && stab >= 0.85f) {
                coreEco += Math.max(0, CFG.core.getProv(pID).getEco());
                stableCoreProvs++;
            }
        }
        long effectiveEco = (coreEco > 0L) ? coreEco : (totalEco / 2L);

        long pop = Math.max(1L, CFG.core.getCiv(civID).countPop());
        float tech = Math.max(0.0f, CFG.core.getCiv(civID).getTechLevel());
        float dev = Math.max(0.0f, CFG.core.getCiv(civID).fAverageDevelopment);

        // Відчутний ріст від економіки, розвитку, технологій та інтегрованих ядер
        double rawEcoCap = Math.sqrt((double)Math.max(1L, effectiveEco)) * 0.42;
        float adminEff = 0.75f + tech * 0.85f + dev * 0.80f;

        double ecoPerPop = (double)totalEco / (double)pop;
        float prosperityMult = Math.max(0.95f, Math.min(1.22f, 0.95f + (float)ecoPerPop * 0.75f));

        int coreAdminBonus = (int)Math.round(stableCoreProvs * 0.25);
        return Math.max(3, (int)Math.round(rawEcoCap * adminEff * prosperityMult) + coreAdminBonus);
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

    private static volatile boolean formBonusLoaded = false;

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

            if (candidates.isEmpty()) {
                return false;
            }

            CFG.core.getCiv(actorCivID).setGold(CFG.core.getCiv(actorCivID).getGold() - goldCost);
            CFG.core.getCiv(actorCivID).setDiploPoints(Math.max(0, CFG.core.getCiv(actorCivID).getDiploPoints() - diploCost));
            float curRel = CFG.core.getCiv(targetCivID).getRelationD(actorCivID);
            CFG.core.getCiv(targetCivID).setRelationD(actorCivID, Math.max(-100.0f, curRel - 40.0f));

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
                    if (isRebelOwner) {
                        provRebellionImmunityUntil.put(pID, GameCalendar.TURNID + 50);
                        CFG.core.getProv(pID).setRevRisk(0.0f);
                        if (CFG.core.getProv(pID).getHappi() < 0.72f) {
                            CFG.core.getProv(pID).setHappi(0.72f);
                        }
                    }
                }
                lastKnownProvOwner.put(pID, curOwner);
            }

            deduplicateRebelCivs();
            civsSize = CFG.core.getCivsSize();

            for (int civID = 1; civID < civsSize; civID++) {
                if (CFG.core.getCiv(civID) == null) continue;
                int numProvs = CFG.core.getCiv(civID).getNumOfProvs();
                if (numProvs <= 0) {
                    warWeariness.remove(civID);
                    continue;
                }

                int curW = warWeariness.containsKey(civID) ? warWeariness.get(civID) : 0;
                if (CFG.core.getCiv(civID).isAtWarC()) {
                    warWeariness.put(civID, Math.min(100, curW + 1));
                } else if (curW > 0) {
                    warWeariness.put(civID, Math.max(0, curW - 1));
                }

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
        int weariness = getWarWeariness(civID);

        // Якщо держава компактна (в межах ліміту), люди щасливі і немає втоми від війни — штрафів немає
        boolean isOverextended = overRatio > 0.0f;
        boolean poorLiving = avgHappi < 0.62f;

        if (!isOverextended && !poorLiving && subjugatedRatio < 0.35f && weariness < 25) {
            if (!wildChaosMode) {
                for (int i = 0; i < numProvs; i++) {
                    int pID = CFG.core.getCiv(civID).getProvID(i);
                    if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                    boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(civID));
                    if (hasCore && CFG.core.getProv(pID).getProviStability() >= 0.98f && CFG.core.getProv(pID).getRevRisk() > 0.0f) {
                        CFG.core.getProv(pID).setRevRisk(0.0f);
                    }
                }
            }
            return;
        }

        float effectiveOverRatio = wildChaosMode ? overRatio : Math.max(0.0f, overRatio - 0.10f);
        float wearinessPressure = (weariness >= 20) ? Math.min(0.16f, (float)(weariness - 20) * 0.002f) : 0.0f;
        float empirePressure = Math.min(1.5f, effectiveOverRatio * (wildChaosMode ? 0.50f : 0.30f))
                + subjugatedRatio * (wildChaosMode ? 0.35f : 0.20f)
                + (atWar ? (wildChaosMode ? 0.12f : 0.06f) : 0.0f)
                + wearinessPressure;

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

            // У звичайному режимі повністю асимільовані рідні провінції (>= 98% стабільності + ядро) НІКОЛИ не повстають!
            if (!wildChaosMode && hasCore && stab >= 0.98f) {
                if (revRisk > 0.0f) {
                    CFG.core.getProv(pID).setRevRisk(0.0f);
                }
                continue;
            }

            // М'який буфер +10% перенапруження у звичайному режимі для стабільних земель
            if (!wildChaosMode && overRatio <= 0.10f && !poorLiving && stab >= 0.70f) {
                if (revRisk > 0.0f) {
                    CFG.core.getProv(pID).setRevRisk(Math.max(0.0f, revRisk - 0.010f));
                }
                continue;
            }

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

            // Провінції зі стабільністю >= 90% повстають ЛИШЕ у вкрай критичних випадках
            // (екстремальні податки, затяжні війни, критично низьке щастя).
            float taxLvl = CFG.core.getCiv(civID).getTaxationLvl();
            boolean extremeCrisis = (avgHappi < 0.42f || happi < 0.38f || taxLvl >= 0.88f || (atWar && weariness >= 35 && overRatio >= 0.50f));

            if (stab >= 0.90f && !extremeCrisis) {
                if (revRisk > 0.0f) {
                    CFG.core.getProv(pID).setRevRisk(Math.max(0.0f, revRisk - 0.015f));
                }
                continue;
            }

            // Інтегровані рідні землі без чужих ядер та іншої релігії не повстають проти власної держави,
            // якщо немає критичної кризи
            boolean fCore = hasForeignCore(civID, pID);
            if (hasCore && !fCore && stab >= 0.80f && !diffReligion && !extremeCrisis) {
                if (revRisk > 0.0f) {
                    CFG.core.getProv(pID).setRevRisk(Math.max(0.0f, revRisk - 0.012f));
                }
                continue;
            }

            float localUnrestFactor = 0.0f;
            if (stab < 0.90f) {
                localUnrestFactor += (0.90f - stab) * 1.15f;
            }
            if (!hasCore) {
                localUnrestFactor += 0.35f;
            }
            if (fCore && stab < 0.90f) {
                localUnrestFactor += 0.30f;
            }
            if (diffReligion && stab < 0.90f) {
                localUnrestFactor += 0.22f;
            }
            if (happi < 0.55f) {
                localUnrestFactor += (0.55f - happi) * 1.25f;
            }
            if (extremeCrisis) {
                localUnrestFactor += 0.25f;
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
            if (!isOverextended && !poorLiving && stab >= 0.75f && happi >= 0.65f) {
                if (revRisk > 0.0f) {
                    CFG.core.getProv(pID).setRevRisk(Math.max(0.0f, revRisk - 0.008f));
                }
                continue;
            }

            // 1. Падіння щастя при перенапруженні та опорі поневолених народів
            if (isOverextended && effectiveOverRatio > 0.0f && (stab < 0.85f || !hasCore || fCore || diffReligion)) {
                float happiDrain = (wildChaosMode ? (0.002f + Math.min(0.8f, overRatio) * 0.003f) : (0.0008f + Math.min(0.6f, effectiveOverRatio) * 0.0015f)) * localUnrestFactor;
                happiDrain = Math.min(wildChaosMode ? 0.015f : 0.006f, happiDrain);
                CFG.core.getProv(pID).setHappi(Math.max(0.05f, happi - happiDrain));
            }

            // 2. Поступове зростання ризику повстання (revRisk)
            float riskGain = (wildChaosMode ? (0.003f + Math.min(1.0f, empirePressure) * 0.009f) : (0.0012f + Math.min(1.0f, empirePressure) * 0.0045f)) * localUnrestFactor * (1.0f - garrisonSuppression);
            if (poorLiving || happi < 0.52f) {
                riskGain *= wildChaosMode ? 1.4f : 1.2f;
            }
            riskGain = Math.min(wildChaosMode ? 0.025f : 0.008f, riskGain);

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

            // 3. Якщо в ШІ накопичився високий ризик бунту — використовує державні рішення стабілізації
            EmpireStats st = getStats(civID);
            if (st.highUnrestProvs >= 3 && getDecisionCooldownLeft(civID, DEC_INTEGRATION) == 0
                    && gold >= getDecisionGoldCost(civID, DEC_INTEGRATION) + 400L
                    && CFG.core.getCiv(civID).getDiploPoints() >= getDecisionDiploCost(DEC_INTEGRATION)) {
                executeDecision(civID, DEC_INTEGRATION, true);
                gold = CFG.core.getCiv(civID).getGold();
            } else if (st.maxRevRiskPct >= 45 && getDecisionCooldownLeft(civID, DEC_PACIFICATION) == 0
                    && gold >= getDecisionGoldCost(civID, DEC_PACIFICATION) + 300L
                    && CFG.core.getCiv(civID).getDiploPoints() >= getDecisionDiploCost(DEC_PACIFICATION)) {
                executeDecision(civID, DEC_PACIFICATION, true);
                gold = CFG.core.getCiv(civID).getGold();
            } else if (st.avgHappiPct < 65 && getDecisionCooldownLeft(civID, DEC_TAX_RELIEF) == 0
                    && gold >= getDecisionGoldCost(civID, DEC_TAX_RELIEF) + 300L
                    && CFG.core.getCiv(civID).getDiploPoints() >= getDecisionDiploCost(DEC_TAX_RELIEF)) {
                executeDecision(civID, DEC_TAX_RELIEF, true);
                gold = CFG.core.getCiv(civID).getGold();
            }

            // 4. Інвестиція в економіку для розширення ліміту управління та зниження безробіття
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

    public static int getWarWeariness(int civID) {
        Integer w = warWeariness.get(civID);
        return (w != null) ? w : 0;
    }

    /**
     * Гарантує відсутність двійників повстанських країн (напр. дві-три Угорщини одночасно).
     * Усі дублікати з однаковим реальним тегом або назвою зливаються в одну державу.
     */
    private static void deduplicateRebelCivs() {
        try {
            if (CFG.core == null) return;
            int civsSize = CFG.core.getCivsSize();
            Map<String, Integer> primaryNormalByTag = new HashMap<String, Integer>();
            Map<String, Integer> primaryRebelByTag = new HashMap<String, Integer>();

            for (int c = 1; c < civsSize; c++) {
                if (CFG.core.getCiv(c) == null || CFG.core.getCiv(c).getNumOfProvs() <= 0) continue;
                String rawTag = CFG.core.getCiv(c).getCivTag();
                if (rawTag == null || rawTag.isEmpty()) continue;
                String realTag = rawTag;
                try {
                    String rt = CFG.ideologiesMgr.getRealTag(rawTag);
                    if (rt != null && !rt.isEmpty()) realTag = rt;
                } catch (Exception ignored) {
                }
                boolean isRebel = false;
                try {
                    isRebel = CFG.ideologiesMgr.getIdeologyID(CFG.core.getCiv(c).getIdeology()).REVOLUTIONARY;
                } catch (Exception ignored) {
                }
                if (!isRebel && !primaryNormalByTag.containsKey(realTag)) {
                    primaryNormalByTag.put(realTag, c);
                }
            }

            for (int c = 1; c < civsSize; c++) {
                if (CFG.core.getCiv(c) == null || CFG.core.getCiv(c).getNumOfProvs() <= 0) continue;
                if (CFG.core.getCiv(c).getIsPlayer()) continue;
                String rawTag = CFG.core.getCiv(c).getCivTag();
                if (rawTag == null || rawTag.isEmpty()) continue;
                String realTag = rawTag;
                try {
                    String rt = CFG.ideologiesMgr.getRealTag(rawTag);
                    if (rt != null && !rt.isEmpty()) realTag = rt;
                } catch (Exception ignored) {
                }

                boolean isRebel = false;
                try {
                    isRebel = CFG.ideologiesMgr.getIdeologyID(CFG.core.getCiv(c).getIdeology()).REVOLUTIONARY;
                } catch (Exception ignored) {
                }
                if (!isRebel) continue;

                Integer existingRebel = primaryRebelByTag.get(realTag);
                if (existingRebel != null && existingRebel.intValue() != c) {
                    mergeDuplicateCiv(c, existingRebel.intValue(), true);
                } else {
                    Integer existingNormal = primaryNormalByTag.get(realTag);
                    if (existingNormal != null && existingNormal.intValue() != c && !CFG.core.getCiv(c).isAtWarC()) {
                        mergeDuplicateCiv(c, existingNormal.intValue(), false);
                    } else {
                        primaryRebelByTag.put(realTag, c);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void mergeDuplicateCiv(final int dupCivID, final int targetCivID, boolean transferWars) {
        try {
            if (dupCivID <= 0 || targetCivID <= 0 || dupCivID == targetCivID) return;
            if (CFG.core.getCiv(dupCivID) == null || CFG.core.getCiv(targetCivID) == null) return;
            if (CFG.core.getCiv(dupCivID).getIsPlayer()) return;

            if (transferWars && CFG.core.getCiv(dupCivID).isAtWarWithCivs != null) {
                final List<Integer> wars = new ArrayList<Integer>(CFG.core.getCiv(dupCivID).isAtWarWithCivs);
                if (Gdx.app != null) {
                    Gdx.app.postRunnable(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                for (Integer enemy : wars) {
                                    if (enemy > 0 && enemy != targetCivID && CFG.core.getCiv(enemy) != null
                                            && CFG.core.getCiv(enemy).getNumOfProvs() > 0
                                            && !CFG.core.getCivsAtWar(targetCivID, enemy)) {
                                        CFG.core.declareWar(targetCivID, enemy, false);
                                    }
                                }
                            } catch (Exception ignored) {
                            }
                        }
                    });
                }
            }

            List<Integer> provs = new ArrayList<Integer>();
            int nProvs = CFG.core.getCiv(dupCivID).getNumOfProvs();
            for (int i = 0; i < nProvs; i++) {
                provs.add(CFG.core.getCiv(dupCivID).getProvID(i));
            }
            for (Integer pID : provs) {
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                if (CFG.core.getProv(pID).isOccupied() || CFG.core.getProv(pID).getTrueOwnerOfProv() != dupCivID) {
                    continue;
                }
                int tArmy = CFG.core.getProv(pID).getArmyCivID1(targetCivID);
                int dArmy = CFG.core.getProv(pID).getArmyCivID1(dupCivID);
                CFG.core.getProv(pID).updateArmy4(dupCivID, 0);
                CFG.core.getProv(pID).updateArmy4(targetCivID, tArmy + dArmy);
                CFG.core.getProv(pID).setTrueOwnerOfProv(targetCivID);
                CFG.core.getProv(pID).setCivId(targetCivID, false);
                CFG.core.getProv(pID).setRevRisk(0.0f);
                if (CFG.core.getProv(pID).getCores() != null && !CFG.core.getProv(pID).getCores().getHaveACore(targetCivID)) {
                    CFG.core.getProv(pID).getCores().addNewCore(targetCivID, GameCalendar.TURNID);
                }
            }

            if (CFG.core.getCiv(dupCivID).getNumOfProvs() <= 0) {
                CFG.core.getCiv(dupCivID).setPuppetOfCivId(dupCivID);
                age.of.civilizations2.jakowski.lukasz.Menus.Vassal.VassalManager.onVassalLiberated(dupCivID);
            } else {
                int dCap = CFG.core.getCiv(dupCivID).getCapitalProvID();
                if (dCap < 0 || CFG.core.getProv(dCap) == null || CFG.core.getProv(dCap).getCivId() != dupCivID) {
                    int newCap = CFG.core.getCiv(dupCivID).getProvID(0);
                    if (newCap >= 0 && CFG.core.getProv(newCap) != null) {
                        CFG.core.getCiv(dupCivID).setCapitalProvID(newCap);
                        CFG.core.getProv(newCap).setIsCapital(true);
                    }
                }
            }
            CFG.core.getCiv(dupCivID).updateNumberOfUnits();
            CFG.core.getCiv(targetCivID).updateNumberOfUnits();
            CFG.core.buildCivilizationRegions(dupCivID);
            CFG.core.buildCivilizationRegions(targetCivID);
            CFG.core.buildCivilizationsRegions_TextOver(dupCivID);
            CFG.core.buildCivilizationsRegions_TextOver(targetCivID);
        } catch (Exception ignored) {
        }
    }

    public static class EmpireDiagnosis {
        public int calmProvs = 0;
        public int tenseProvs = 0;
        public int revoltProvs = 0;
        public int unassimilatedProvs = 0;
        public int foreignCoreProvs = 0;
        public int diffReligionProvs = 0;
        public int lowHappiProvs = 0;
    }

    public static EmpireDiagnosis getDiagnosis(int civID) {
        EmpireDiagnosis d = new EmpireDiagnosis();
        try {
            if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize() || CFG.core.getCiv(civID) == null) {
                return d;
            }
            int lordRel = CFG.core.getCiv(civID).getReligionID();
            int n = CFG.core.getCiv(civID).getNumOfProvs();
            for (int i = 0; i < n; i++) {
                int pID = CFG.core.getCiv(civID).getProvID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0 || CFG.core.getProv(pID).isOccupied()) continue;
                float stab = CFG.core.getProv(pID).getProviStability();
                float happi = CFG.core.getProv(pID).getHappi();
                float rev = CFG.core.getProv(pID).getRevRisk();
                if (rev >= 0.40f || stab < 0.60f) {
                    d.revoltProvs++;
                } else if (stab < 0.90f || rev >= 0.15f || happi < 0.65f) {
                    d.tenseProvs++;
                } else {
                    d.calmProvs++;
                }
                if (stab < 0.90f) d.unassimilatedProvs++;
                if (hasForeignCore(civID, pID)) d.foreignCoreProvs++;
                int natsSize = CFG.core.getProv(pID).getPop().getNatsSize();
                int biggestForeignCiv = -1;
                int biggestForeignPop = 0;
                for (int k = 0; k < natsSize; k++) {
                    int nCiv = CFG.core.getProv(pID).getPop().getCivID(k);
                    if (nCiv > 0 && nCiv != civID && nCiv < CFG.core.getCivsSize() && CFG.core.getCiv(nCiv) != null) {
                        int nPop = CFG.core.getProv(pID).getPop().getPopulationID(k);
                        if (nPop > biggestForeignPop) {
                            biggestForeignPop = nPop;
                            biggestForeignCiv = nCiv;
                        }
                    }
                }
                if (biggestForeignCiv > 0 && CFG.core.getCiv(biggestForeignCiv).getReligionID() != lordRel) {
                    d.diffReligionProvs++;
                }
                if (happi < 0.65f) d.lowHappiProvs++;
            }
        } catch (Exception ignored) {
        }
        return d;
    }

    public static int getDecisionGoldCost(int civID, int decID) {
        if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize() || CFG.core.getCiv(civID) == null) {
            return 350;
        }
        int numProvs = Math.max(1, CFG.core.getCiv(civID).getNumOfProvs());
        long eco = Math.max(0L, CFG.core.getCiv(civID).countEco_WithoutOccupied());
        EmpireDiagnosis diag = getDiagnosis(civID);
        int troubled = diag.tenseProvs + diag.revoltProvs;
        switch (decID) {
            case DEC_TAX_RELIEF:
                return Math.max(250, Math.min(9000, (int)(eco * 0.012 + troubled * 35)));
            case DEC_INTEGRATION:
                return Math.max(350, Math.min(11000, (int)(eco * 0.015 + diag.unassimilatedProvs * 55)));
            case DEC_PACIFICATION:
                return Math.max(250, Math.min(7000, troubled * 30 + numProvs * 10));
            case DEC_CONCESSIONS:
                return Math.max(250, Math.min(8000, (diag.foreignCoreProvs + diag.revoltProvs) * 45 + numProvs * 12));
            default:
                return 400;
        }
    }

    public static int getDecisionDiploCost(int decID) {
        switch (decID) {
            case DEC_TAX_RELIEF: return 15;
            case DEC_INTEGRATION: return 25;
            case DEC_PACIFICATION: return 10;
            case DEC_CONCESSIONS: return 30;
            default: return 15;
        }
    }

    public static int getDecisionMoveCost(int decID) {
        switch (decID) {
            case DEC_TAX_RELIEF: return 10;
            case DEC_INTEGRATION: return 10;
            case DEC_PACIFICATION: return 20;
            case DEC_CONCESSIONS: return 0;
            default: return 0;
        }
    }

    public static boolean canExecuteDecision(int civID, int decID) {
        if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize() || CFG.core.getCiv(civID) == null) {
            return false;
        }
        if (getDecisionCooldownLeft(civID, decID) > 0) return false;
        if (CFG.core.getCiv(civID).getGold() < getDecisionGoldCost(civID, decID)) return false;
        if (CFG.core.getCiv(civID).getDiploPoints() < getDecisionDiploCost(decID)) return false;
        if (CFG.core.getCiv(civID).getMovemPoints() < getDecisionMoveCost(decID)) return false;
        if (decID == DEC_PACIFICATION && CFG.core.getCiv(civID).getNumberOfUnits() < 800) return false;
        return true;
    }

    public static int getDecisionCooldownLeft(int civID, int decID) {
        Integer until = decisionCooldownUntil.get(civID + "_" + decID);
        if (until == null) return 0;
        return Math.max(0, until - GameCalendar.TURNID);
    }

    public static boolean executeDecision(int civID, int decID, boolean silent) {
        try {
            if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize() || CFG.core.getCiv(civID) == null) {
                return false;
            }
            if (!canExecuteDecision(civID, decID)) {
                return false;
            }
            int goldCost = getDecisionGoldCost(civID, decID);
            int diploCost = getDecisionDiploCost(decID);
            int moveCost = getDecisionMoveCost(decID);

            CFG.core.getCiv(civID).setGold(CFG.core.getCiv(civID).getGold() - goldCost);
            CFG.core.getCiv(civID).setDiploPoints(Math.max(0, CFG.core.getCiv(civID).getDiploPoints() - diploCost));
            if (moveCost > 0) {
                CFG.core.getCiv(civID).setMovementPoints(Math.max(0, CFG.core.getCiv(civID).getMovemPoints() - moveCost));
            }

            int numProvs = CFG.core.getCiv(civID).getNumOfProvs();
            int cd = 15;
            final Map<Integer, Float> scores = new HashMap<Integer, Float>();
            List<Integer> provs = new ArrayList<Integer>();
            for (int i = 0; i < numProvs; i++) {
                int pID = CFG.core.getCiv(civID).getProvID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0 || CFG.core.getProv(pID).isOccupied()) continue;
                float s = CFG.core.getProv(pID).getRevRisk() * 2.0f + (1.0f - CFG.core.getProv(pID).getProviStability()) + (1.0f - CFG.core.getProv(pID).getHappi());
                scores.put(pID, s);
                provs.add(pID);
            }
            Collections.sort(provs, new Comparator<Integer>() {
                @Override
                public int compare(Integer a, Integer b) {
                    return Float.compare(scores.get(b), scores.get(a));
                }
            });

            if (decID == DEC_TAX_RELIEF) {
                cd = 14;
                float tax = CFG.core.getCiv(civID).getTaxationLvl();
                if (tax > 0.22f) {
                    CFG.core.getCiv(civID).setTaxationLvl(Math.max(0.20f, tax - 0.12f));
                }
                int curW = getWarWeariness(civID);
                if (curW > 0) {
                    warWeariness.put(civID, Math.max(0, curW - 8));
                }
                for (Integer pID : provs) {
                    float h = CFG.core.getProv(pID).getHappi();
                    float r = CFG.core.getProv(pID).getRevRisk();
                    if (h < 0.88f) CFG.core.getProv(pID).setHappi(Math.min(1.0f, h + 0.09f));
                    if (r > 0.0f) CFG.core.getProv(pID).setRevRisk(Math.max(0.0f, r - 0.06f));
                }
            } else if (decID == DEC_INTEGRATION) {
                cd = 18;
                int limit = Math.min(12, provs.size());
                for (int i = 0; i < limit; i++) {
                    int pID = provs.get(i);
                    float st = CFG.core.getProv(pID).getProviStability();
                    float r = CFG.core.getProv(pID).getRevRisk();
                    float newStab = Math.min(1.0f, st + 0.08f);
                    CFG.core.getProv(pID).setProvinceStability(newStab);
                    CFG.core.getProv(pID).setRevRisk(Math.max(0.0f, r - 0.10f));
                    if (newStab >= 0.92f && CFG.core.getProv(pID).getCores() != null && !CFG.core.getProv(pID).getCores().getHaveACore(civID)) {
                        CFG.core.getProv(pID).getCores().addNewCore(civID, GameCalendar.TURNID);
                    }
                }
            } else if (decID == DEC_PACIFICATION) {
                cd = 10;
                int limit = Math.min(10, provs.size());
                for (int i = 0; i < limit; i++) {
                    int pID = provs.get(i);
                    float h = CFG.core.getProv(pID).getHappi();
                    float r = CFG.core.getProv(pID).getRevRisk();
                    CFG.core.getProv(pID).setRevRisk(Math.max(0.0f, r - 0.24f));
                    CFG.core.getProv(pID).setHappi(Math.max(0.20f, h - 0.07f));
                    provRebellionImmunityUntil.put(pID, GameCalendar.TURNID + 12);
                }
            } else if (decID == DEC_CONCESSIONS) {
                cd = 25;
                int count = 0;
                for (Integer pID : provs) {
                    if (count >= 12) break;
                    boolean fCore = hasForeignCore(civID, pID);
                    boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(civID));
                    if (fCore || !hasCore || CFG.core.getProv(pID).getRevRisk() > 0.05f) {
                        float h = CFG.core.getProv(pID).getHappi();
                        float r = CFG.core.getProv(pID).getRevRisk();
                        int curEco = CFG.core.getProv(pID).getEco();
                        CFG.core.getProv(pID).setHappi(Math.min(1.0f, h + 0.15f));
                        CFG.core.getProv(pID).setRevRisk(Math.max(0.0f, r - 0.18f));
                        if (curEco > 20) {
                            CFG.core.getProv(pID).setEco(Math.max(20, (int)Math.round(curEco * 0.97)));
                        }
                        provRebellionImmunityUntil.put(pID, GameCalendar.TURNID + 25);
                        count++;
                    }
                }
            }

            decisionCooldownUntil.put(civID + "_" + decID, GameCalendar.TURNID + cd);
            if (!silent) {
                CFG.menus.updateInGameTopAll(civID);
                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                if (CFG.toastM != null && CFG.lang != null) {
                    boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                    String toastMsg;
                    if (decID == DEC_TAX_RELIEF) {
                        toastMsg = isUkr ? "Податки знижено — напруга в провінціях спадає." : "Taxes lowered — unrest is easing.";
                    } else if (decID == DEC_INTEGRATION) {
                        toastMsg = isUkr ? "Програму інтеграції запущено в найнестабільніших землях." : "Integration campaign launched in unstable provinces.";
                    } else if (decID == DEC_PACIFICATION) {
                        toastMsg = isUkr ? "Війська навели порядок у бунтівних провінціях." : "Troops restored order in rebellious provinces.";
                    } else {
                        toastMsg = isUkr ? "Регіональні поступки заспокоїли місцеве населення." : "Regional concessions calmed local unrest.";
                    }
                    CFG.toastM.addM(toastMsg, CFG.COLOR_POSITIVE);
                    CFG.toastM.setTimeInView(3500);
                }
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * Повертає короткий опис настрою та потенційного повстанця в провінції (для панелі стабільності).
     */
    public static String getProvinceUnrestInfo(int civID, int pID, boolean isUkr) {
        try {
            if (pID < 0 || CFG.core.getProv(pID) == null) return "";
            float stab = CFG.core.getProv(pID).getProviStability();
            float happi = CFG.core.getProv(pID).getHappi();
            float rev = CFG.core.getProv(pID).getRevRisk();
            boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(civID));

            String rebelTarget = "";
            if (CFG.core.getProv(pID).getCores() != null) {
                int cSize = CFG.core.getProv(pID).getCores().getCivsSize();
                for (int c = 0; c < cSize; c++) {
                    int cID = CFG.core.getProv(pID).getCores().getCivID(c);
                    if (cID > 0 && cID != civID && cID < CFG.core.getCivsSize() && CFG.core.getCiv(cID) != null) {
                        rebelTarget = CFG.core.getCiv(cID).getCivName();
                        break;
                    }
                }
            }

            List<String> reasons = new ArrayList<String>();
            if (!rebelTarget.isEmpty()) {
                reasons.add((isUkr ? "Опір: " : "Unrest: ") + rebelTarget);
            }
            if (stab < 0.90f) {
                reasons.add(isUkr ? "Нестабільна (<90%)" : "Unstable (<90%)");
            }
            if (!hasCore) {
                reasons.add(isUkr ? "Без ядра" : "Non-core");
            }
            if (happi < 0.55f) {
                reasons.add(isUkr ? "Низьке щастя" : "Low happiness");
            }
            if (rev >= 0.45f) {
                reasons.add(isUkr ? "Загроза бунту!" : "Revolt risk!");
            }

            Integer immune = provRebellionImmunityUntil.get(pID);
            if (immune != null && GameCalendar.TURNID < immune) {
                reasons.add((isUkr ? "Імунітет (" : "Immunity (") + (immune - GameCalendar.TURNID) + (isUkr ? " х.)" : " t.)"));
            }

            if (reasons.isEmpty()) {
                return isUkr ? "Спокійна провінція" : "Calm province";
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < reasons.size(); i++) {
                if (i > 0) sb.append(" | ");
                sb.append(reasons.get(i));
            }
            return sb.toString();
        } catch (Exception ignored) {
            return "";
        }
    }
}
