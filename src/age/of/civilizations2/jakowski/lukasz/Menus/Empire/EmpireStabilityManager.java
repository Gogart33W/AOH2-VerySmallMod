package age.of.civilizations2.jakowski.lukasz.Menus.Empire;

import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.GameValues.GameValues;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import com.badlogic.gdx.Gdx;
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
    private static final Map<Integer, Integer> destabilizeCooldownUntil = new ConcurrentHashMap<Integer, Integer>();

    public static class EmpireStats {
        public int numProvs;
        public int capacity;
        public int overPct;
        public int subjugatedPct;
        public int avgHappiPct;
        public int highUnrestProvs;
        public int maxRevRiskPct;
        public boolean isOverextended;
        public boolean poorLiving;
    }

    static {
        applyBalanceValues();
    }

    /**
     * Застосовує збалансовані пороги асиміляції та повстань.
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
                // Повстання спалахують активніше, якщо в провінції низьке щастя або стабільність
                GameValues.gvRebels.RISE_REVOLT_RISK_IN_PROVINCE_IF_HAPPINESS_BELOW = 0.62f;
                GameValues.gvRebels.RISE_REVOLT_RISK_IN_PROVINCE_IF_STABILITY_BELOW = 0.72f;
                GameValues.gvRebels.START_UPRAISE_IGNITE_REV_RISK_VALUE = 0.55f;
                GameValues.gvRebels.START_UPRAISE_IGNITE_RANDOM_CHANCE_100 = 55;
            }
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    /**
     * Повертає ліміт ефективного управління (кількість провінцій без штрафу перенапруження).
     * Базово ~65 + бонус від технологій (до ~175-200 у пізній грі).
     */
    public static int getGovernanceCapacity(int civID) {
        try {
            if (CFG.core == null || CFG.core.getCiv(civID) == null) {
                return 80;
            }
            float tech = Math.max(0.0f, CFG.core.getCiv(civID).getTechLevel());
            return 65 + Math.round(tech * 75.0f);
        } catch (Exception ex) {
            return 80;
        }
    }

    /**
     * Повертає зведену статистику стабільності імперії для відображення в інтерфейсі.
     */
    public static EmpireStats getStats(int civID) {
        EmpireStats stats = new EmpireStats();
        stats.capacity = getGovernanceCapacity(civID);
        stats.avgHappiPct = 100;
        try {
            if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize() || CFG.core.getCiv(civID) == null) {
                return stats;
            }
            int numProvs = CFG.core.getCiv(civID).getNumOfProvs();
            stats.numProvs = numProvs;
            if (numProvs > stats.capacity) {
                stats.isOverextended = true;
                stats.overPct = Math.round(((float)(numProvs - stats.capacity) / (float)stats.capacity) * 100.0f);
            }

            long totalPop = 0L;
            long unassimilatedPop = 0L;
            double sumHappi = 0.0;
            int validProvs = 0;

            for (int i = 0; i < numProvs; i++) {
                int pID = CFG.core.getCiv(civID).getProvID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;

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
        return Math.max(2500, Math.min(35000, 1200 + numProvs * 150));
    }

    public static int getDestabilizeDiploCost() {
        return 100; // 10.0 очок дипломатії
    }

    public static int getDestabilizeCooldownLeft(int targetCivID) {
        Integer until = destabilizeCooldownUntil.get(targetCivID);
        if (until == null) return 0;
        return Math.max(0, until - GameCalendar.TURNID);
    }

    /**
     * Дипломатично-диверсійна дія: дороге таємне підбурювання поневолених і вразливих провінцій іншої держави.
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

            // Не можна дестабілізувати власного васала або союзника по альянсу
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

            int cd = getDestabilizeCooldownLeft(targetCivID);
            if (cd > 0) {
                CFG.toastM.addM(isUkr ? ("Зачекайте ще " + cd + " х. перед новою дестабілізацією!") : ("Wait " + cd + " more turns before destabilizing again!"), CFG.COLOR_GOLD);
                return false;
            }

            int goldCost = getDestabilizeGoldCost(targetCivID);
            int diploCost = getDestabilizeDiploCost();

            if (CFG.core.getCiv(actorCivID).getGold() < goldCost) {
                CFG.toastM.addM(isUkr ? ("Недостатньо золота! Потрібно: " + CFG.getNumberWthSpaces("" + goldCost)) : ("Not enough gold! Need: " + CFG.getNumberWthSpaces("" + goldCost)), CFG.COLOR_NEGATIVE_2);
                return false;
            }
            if (CFG.core.getCiv(actorCivID).getDiploPoints() < diploCost) {
                CFG.toastM.addM(isUkr ? "Недостатньо очок дипломатії (потрібно 10.0)!" : "Not enough diplomacy points (need 10.0)!", CFG.COLOR_NEGATIVE_2);
                return false;
            }

            // Списуємо ресурси та різко погіршуємо стосунки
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

            int maxAffected = Math.max(3, Math.min(12, numProvs / 6));
            int affected = Math.min(maxAffected, candidates.size());
            boolean vulnerableEmpire = targetStats.isOverextended || targetStats.poorLiving || targetStats.subjugatedPct >= 25;
            float riskBoostBase = targetStats.isOverextended ? 0.14f : (vulnerableEmpire ? 0.09f : 0.04f);
            float happiDropBase = targetStats.isOverextended ? 0.08f : (vulnerableEmpire ? 0.05f : 0.03f);

            for (int i = 0; i < affected; i++) {
                int pID = candidates.get(i);
                float curHappi = CFG.core.getProv(pID).getHappi();
                float curRev = CFG.core.getProv(pID).getRevRisk();
                boolean hasCore = (CFG.core.getProv(pID).getCores() != null && CFG.core.getProv(pID).getCores().getHaveACore(targetCivID));
                float mult = hasCore ? 0.75f : 1.25f;

                CFG.core.getProv(pID).setHappi(Math.max(0.05f, curHappi - happiDropBase * mult));
                CFG.core.getProv(pID).setRevRisk(Math.min(1.0f, curRev + riskBoostBase * mult));
            }

            destabilizeCooldownUntil.put(targetCivID, GameCalendar.TURNID + 20);
            CFG.menus.updateInGameTopAll(actorCivID);
            CFG.SFXManager.playSound(SFXManager.SFX_CLICK3);

            String targetName = CFG.core.getCiv(targetCivID).getCivName();
            String msg = isUkr
                    ? ("Підривна операція в " + targetName + ": заворушення у " + affected + " пров." + (vulnerableEmpire ? "" : " (слабкий ефект — держава стабільна)"))
                    : ("Covert operation in " + targetName + ": unrest in " + affected + " prov." + (vulnerableEmpire ? "" : " (weak effect — empire is stable)"));
            CFG.toastM.addM(msg, vulnerableEmpire ? CFG.COLOR_POSITIVE : CFG.COLOR_GOLD);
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
        float overRatio = (numProvs > capacity)
                ? ((float)(numProvs - capacity) / (float)capacity)
                : 0.0f;

        long totalPop = 0L;
        long unassimilatedPop = 0L;
        double sumHappi = 0.0;
        int validProvs = 0;

        for (int i = 0; i < numProvs; i++) {
            int pID = CFG.core.getCiv(civID).getProvID(i);
            if (pID < 0 || CFG.core.getProv(pID) == null) continue;
            if (CFG.core.getProv(pID).getSeaProv() || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;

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

            // Провінції з іншою релігією, низькою стабільністю або без національного ядра бунтують сильніше
            float localUnrestFactor = 0.0f;
            if (stab < 0.85f) {
                localUnrestFactor += (0.85f - stab) * 1.2f;
            }
            if (!hasCore) {
                localUnrestFactor += 0.35f;
            }
            if (diffReligion) {
                localUnrestFactor += 0.30f;
            }
            if (happi < 0.65f) {
                localUnrestFactor += (0.65f - happi) * 1.4f;
            }

            // Якщо імперія перенапружена (overRatio > 0.4) — навіть старі околиці відчувають тиск
            if (overRatio > 0.40f && localUnrestFactor < 0.15f && happi < 0.72f) {
                localUnrestFactor = (overRatio - 0.40f) * 0.25f;
            }

            if (localUnrestFactor <= 0.05f) {
                continue;
            }

            // Гарнізон армії частково стримує ризик повстання
            int pop = Math.max(1, CFG.core.getProv(pID).getPop().getPops());
            int garrison = CFG.core.getProv(pID).getArmyCivID1(civID);
            float garrisonSuppression = Math.min(0.75f, (float)garrison / Math.max(100.0f, (float)pop * 0.015f));

            // 1. Падіння щастя при перенапруженні та опорі народів
            if (isOverextended && (stab < 0.85f || !hasCore || diffReligion)) {
                float happiDrain = (0.0025f + overRatio * 0.0035f) * localUnrestFactor;
                happiDrain = Math.min(0.02f, happiDrain);
                CFG.core.getProv(pID).setHappi(Math.max(0.05f, happi - happiDrain));
            }

            // 2. Зростання ризику повстання (revRisk)
            float riskGain = (0.004f + empirePressure * 0.012f) * localUnrestFactor * (1.0f - garrisonSuppression);
            if (poorLiving || happi < 0.58f) {
                riskGain *= 1.5f;
            }
            riskGain = Math.min(0.045f, riskGain);

            if (riskGain > 0.0005f) {
                CFG.core.getProv(pID).setRevRisk(Math.min(1.0f, revRisk + riskGain));
            }
        }

        // Раз на 10 ходів попереджаємо гравця про перенапруження на головному потоці UI
        if (isPlayer && !CFG.SPECTATOR_MODE && isOverextended && (GameCalendar.TURNID % 10 == 1)) {
            final int overPct = Math.round(overRatio * 100.0f);
            final int subPct = Math.round(subjugatedRatio * 100.0f);
            final int capFinal = capacity;
            if (Gdx.app != null) {
                try {
                    Gdx.app.postRunnable(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                boolean isUkr = CFG.lang.get("LANGUAGENAME").equalsIgnoreCase("Українська");
                                String msg = isUkr
                                        ? ("Перенапруження імперії: " + numProvs + " / " + capFinal + " пров. (+" + overPct + "% | поневол.: " + subPct + "%)")
                                        : ("Imperial Overextension: " + numProvs + " / " + capFinal + " prov. (+" + overPct + "% | subjugated: " + subPct + "%)");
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
}
