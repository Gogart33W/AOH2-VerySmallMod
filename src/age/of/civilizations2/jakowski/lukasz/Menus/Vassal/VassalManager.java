package age.of.civilizations2.jakowski.lukasz.Menus.Vassal;

import age.of.civilizations2.jakowski.lukasz.Alliance;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.GameValues.GameValues;
import age.of.civilizations2.jakowski.lukasz.HistoryLog.HistoryLog_Annexation;
import age.of.civilizations2.jakowski.lukasz.Menus.Empire.EmpireStabilityManager;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import com.badlogic.gdx.Gdx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * VassalManager - менеджер механік васалітету:
 * 1. Синхронізація релігії, державного устрою (ідеології) та альянсів васалів із сюзереном.
 * 2. Точний облік дати та ходу набуття статусу васала.
 * 3. Перевірка вимог для мирної анексії васалів.
 * 4. Налаштування порогів пропозиції васалізації (стосунки 50.0, коефіцієнт бюджету 5.0).
 */
public class VassalManager {
    public static boolean absorbVassalProvsOnForm = false;

    // Потокобезпечне збереження року та ходу початку васалітету для кожної держави
    private static final Map<Integer, Integer> vassalStartYear = new ConcurrentHashMap<Integer, Integer>();
    private static final Map<Integer, Integer> vassalStartTurn = new ConcurrentHashMap<Integer, Integer>();
    private static final Map<Integer, Integer> knownLords = new ConcurrentHashMap<Integer, Integer>();
    private static final Map<Integer, Integer> voluntaryOfferCooldownUntil = new ConcurrentHashMap<Integer, Integer>();

    static {
        applyDiplomacyValues();
    }

    /**
     * Встановлює необхідні пороги для пропозиції васалізації:
     * стосунки >= 50.0, коефіцієнт бюджету = 3.5,
     * а також запобігає падінню стабільності (асиміляції) через хвороби (STABILITY_DISEASE = 0.0).
     */
    public static void applyDiplomacyValues() {
        try {
            if (GameValues.gvAiDiplomacy != null) {
                GameValues.gvAiDiplomacy.OFFER_VASSALIZATION_BUDGET_RATIO_TO_ACCEPT = 5.0f;
                GameValues.gvAiDiplomacy.OFFER_VASSALIZATION_MIN_RELATION = 50.0f;
            }
            if (GameValues.gvStability != null) {
                GameValues.gvStability.STABILITY_DISEASE = 0.0f;
            }
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    /**
     * Синхронізує релігію, державний устрій та альянси усіх васалів із їхніми сюзеренами по всьому світу.
     * Також оновлює точний облік початку васалітету.
     */
    private static boolean timersLoaded = false;
    private static int lastTimerTurnSeen = -1;

    public static void saveVassalTimers() {
        try {
            java.io.FileWriter w = new java.io.FileWriter("vassal_timers.cfg");
            for (Map.Entry<Integer, Integer> e : knownLords.entrySet()) {
                int v = e.getKey();
                int l = e.getValue();
                int st = vassalStartTurn.containsKey(v) ? vassalStartTurn.get(v) : 1;
                int sy = vassalStartYear.containsKey(v) ? vassalStartYear.get(v) : GameCalendar.currYear;
                w.write(v + "=" + l + ":" + st + ":" + sy + "\n");
            }
            w.close();
        } catch (Exception ignored) {
        }
    }

    private static void loadVassalTimers() {
        try {
            java.io.File f = new java.io.File("vassal_timers.cfg");
            if (!f.exists()) return;
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(f));
            String line;
            while ((line = r.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq > 0) {
                    int v = Integer.parseInt(line.substring(0, eq).trim());
                    String[] parts = line.substring(eq + 1).trim().split(":");
                    if (parts.length == 3) {
                        int l = Integer.parseInt(parts[0]);
                        int st = Integer.parseInt(parts[1]);
                        int sy = Integer.parseInt(parts[2]);
                        knownLords.put(v, l);
                        vassalStartTurn.put(v, st);
                        vassalStartYear.put(v, sy);
                    }
                }
            }
            r.close();
        } catch (Exception ignored) {
        }
    }

    public static void syncAllVassals() {
        try {
            applyDiplomacyValues();
            int turn = GameCalendar.TURNID;
            if (lastTimerTurnSeen > 0 && turn < lastTimerTurnSeen) {
                knownLords.clear();
                vassalStartTurn.clear();
                vassalStartYear.clear();
                voluntaryOfferCooldownUntil.clear();
                timersLoaded = false;
            }
            lastTimerTurnSeen = turn;
            if (turn <= 2 && !timersLoaded) {
                timersLoaded = true;
                saveVassalTimers();
            } else if (turn > 2 && !timersLoaded) {
                timersLoaded = true;
                loadVassalTimers();
            }
            java.util.HashSet<Integer> aliveOrOccupied = new java.util.HashSet<Integer>();
            int totalProvs = CFG.core.getProvinSize();
            for (int p = 0; p < totalProvs; p++) {
                if (CFG.core.getProv(p) == null) continue;
                int cOwn = CFG.core.getProv(p).getCivId();
                if (cOwn > 0) aliveOrOccupied.add(cOwn);
                int tOwn = CFG.core.getProv(p).getTrueOwnerOfProv();
                if (tOwn > 0) aliveOrOccupied.add(tOwn);
            }
            boolean timersChanged = false;
            for (int i = 1; i < CFG.core.getCivsSize(); i++) {
                if (CFG.core.getCiv(i) == null) continue;
                boolean hasAnyLand = (CFG.core.getCiv(i).getNumOfProvs() > 0) || aliveOrOccupied.contains(i);
                if (!hasAnyLand) {
                    knownLords.remove(i);
                    vassalStartYear.remove(i);
                    vassalStartTurn.remove(i);
                    continue;
                }
                int lordID = CFG.core.getCiv(i).getPuppetOfCiv();
                // Якщо васала повністю окупували / капітулювали (numOfProvs == 0), не дозволяємо скинути його васалітет
                if ((lordID <= 0 || lordID == i) && CFG.core.getCiv(i).getNumOfProvs() <= 0) {
                    Integer savedLord = knownLords.get(i);
                    if (savedLord != null && savedLord > 0 && savedLord != i && savedLord < CFG.core.getCivsSize()
                            && CFG.core.getCiv(savedLord) != null
                            && (CFG.core.getCiv(savedLord).getNumOfProvs() > 0 || aliveOrOccupied.contains(savedLord))) {
                        CFG.core.getCiv(i).setPuppetOfCivId(savedLord);
                        lordID = savedLord;
                    }
                }
                boolean lordAlive = (lordID > 0 && lordID != i && lordID < CFG.core.getCivsSize()
                        && CFG.core.getCiv(lordID) != null
                        && (CFG.core.getCiv(lordID).getNumOfProvs() > 0 || aliveOrOccupied.contains(lordID)));
                if (lordAlive) {
                    // Якщо сам сюзерен є чиїмось васалом — піднімаємося до найвищого незалежного сюзерена
                    int topLord = lordID;
                    int steps = 0;
                    while (steps < 20) {
                        int parent = CFG.core.getCiv(topLord).getPuppetOfCiv();
                        if (parent <= 0 || parent >= CFG.core.getCivsSize() || parent == topLord || parent == i) {
                            break;
                        }
                        if (CFG.core.getCiv(parent) == null || (CFG.core.getCiv(parent).getNumOfProvs() <= 0 && !aliveOrOccupied.contains(parent))) {
                            break;
                        }
                        topLord = parent;
                        steps++;
                    }
                    if (topLord != lordID) {
                        CFG.core.getCiv(i).setPuppetOfCivId(topLord);
                        lordID = topLord;
                    }

                    Integer lastLord = knownLords.get(i);
                    if (lastLord == null || lastLord.intValue() != lordID) {
                        // Зафіксовано новий васалітет
                        knownLords.put(i, lordID);
                        if (GameCalendar.TURNID <= 2) {
                            // Якщо це початок гри — васал від старту сценарію
                            vassalStartTurn.put(i, 1);
                            vassalStartYear.put(i, GameCalendar.currYear);
                        } else {
                            // Якщо набуто статус під час гри — фіксуємо точний поточний хід і рік
                            vassalStartTurn.put(i, GameCalendar.TURNID);
                            vassalStartYear.put(i, GameCalendar.currYear);
                        }
                        timersChanged = true;
                    }
                    if (CFG.core.getCiv(i).getNumOfProvs() > 0 && CFG.core.getCiv(lordID).getNumOfProvs() > 0) {
                        syncVassalWithLord(lordID, i);
                    }
                } else {
                    if (lordID > 0 && lordID != i && (lordID >= CFG.core.getCivsSize() || CFG.core.getCiv(lordID) == null || (CFG.core.getCiv(lordID).getNumOfProvs() <= 0 && !aliveOrOccupied.contains(lordID)))) {
                        CFG.core.getCiv(i).setPuppetOfCivId(i);
                        onVassalLiberated(i);
                    }
                    if (knownLords.remove(i) != null) {
                        timersChanged = true;
                    }
                    vassalStartYear.remove(i);
                    vassalStartTurn.remove(i);
                }
            }
            if (timersChanged) {
                saveVassalTimers();
            }

            if (GameCalendar.TURNID >= 12 && GameCalendar.TURNID % 8 == 3) {
                checkVoluntaryVassalOffers();
            }

            // Гарантія: союзники по альянсу не можуть воювати одне з одним за жодних обставин
            enforceAlliancePeace();
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    /**
     * Забороняє війни між союзниками: якщо двоє учасників одного альянсу опинилися у війні,
     * миттєво відновлюється білий мир і нормалізуються стосунки.
     */
    private static void enforceAlliancePeace() {
        try {
            if (CFG.core == null) return;
            int allSize = CFG.core.getAlliancesSize();
            for (int a = 1; a < allSize; a++) {
                Alliance al = CFG.core.getAlliance(a);
                if (al == null || al.getCivilizationsSize() < 2) continue;
                int mSize = al.getCivilizationsSize();
                for (int i = 0; i < mSize; i++) {
                    int c1 = al.getCivilization(i);
                    if (c1 <= 0 || c1 >= CFG.core.getCivsSize() || CFG.core.getCiv(c1) == null || CFG.core.getCiv(c1).getNumOfProvs() <= 0) continue;
                    for (int j = i + 1; j < mSize; j++) {
                        int c2 = al.getCivilization(j);
                        if (c2 <= 0 || c2 >= CFG.core.getCivsSize() || CFG.core.getCiv(c2) == null || CFG.core.getCiv(c2).getNumOfProvs() <= 0) continue;
                        if (CFG.core.getCivsAtWar(c1, c2)) {
                            CFG.core.whitePeace(c1, c2);
                            for (int w = CFG.core.getWarsSize() - 1; w >= 0; w--) {
                                age.of.civilizations2.jakowski.lukasz.War_GameData war = CFG.core.getWar(w);
                                if (war == null) continue;
                                boolean opp1 = war.getIsInAggressors(c1) && war.getIsInDefenders(c2);
                                boolean opp2 = war.getIsInAggressors(c2) && war.getIsInDefenders(c1);
                                if (!opp1 && !opp2) continue;
                                int toRemove = (!CFG.core.getCiv(c2).getIsPlayer()) ? c2 : c1;
                                if (war.getIsInAggressors(toRemove)) {
                                    war.removeAggressor(toRemove);
                                } else {
                                    war.removeDefender(toRemove);
                                }
                                if (war.getAggressorsSize() <= 0 || war.getDefendersSize() <= 0) {
                                    CFG.core.removeWarData(w);
                                }
                            }
                            if (CFG.core.getCiv(c1).getRelationD(c2) < 25.0f) {
                                CFG.core.getCiv(c1).setRelationD(c2, 25.0f);
                                CFG.core.getCiv(c2).setRelationD(c1, 25.0f);
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Перевіряє, чи хоче якась слабша сусідня держава добровільно стати васалом гравця
     * завдяки сильному економічному зростанню, процвітанню та добрим стосункам.
     */
    private static void checkVoluntaryVassalOffers() {
        try {
            if (CFG.SPECTATOR_MODE || CFG.core == null || CFG.core.getPlayer(CFG.PLAYER_TURN_ID) == null) {
                return;
            }
            int playerCivID = CFG.core.getPlayer(CFG.PLAYER_TURN_ID).getCivId();
            if (playerCivID <= 0 || playerCivID >= CFG.core.getCivsSize()) {
                return;
            }
            if (CFG.core.getCiv(playerCivID).isAtWarC()) {
                return;
            }

            int playerProvs = CFG.core.getCiv(playerCivID).getNumOfProvs();
            long playerEco = CFG.core.getCiv(playerCivID).countEco_WithoutOccupied();
            if (playerProvs < 4 || playerEco < 3000L) {
                return;
            }

            int prosperity = EmpireStabilityManager.getProsperityPct(playerCivID);
            if (prosperity < 92) {
                return; // Слабка економіка не приваблює сусідів
            }

            for (int cID = 1; cID < CFG.core.getCivsSize(); cID++) {
                if (cID == playerCivID || CFG.core.getCiv(cID) == null) continue;
                int cProvs = CFG.core.getCiv(cID).getNumOfProvs();
                if (cProvs <= 0) continue;
                if (CFG.core.getCiv(cID).getPuppetOfCiv() != cID) continue; // Вже чийсь васал
                if (CFG.core.getCiv(cID).isAtWarC() || CFG.core.getCivsAtWar(playerCivID, cID)) continue;

                Integer cdUntil = voluntaryOfferCooldownUntil.get(cID);
                if (cdUntil != null && GameCalendar.TURNID < cdUntil) continue;

                // Повинен бути значно меншим і слабшим економічно
                if (cProvs >= playerProvs || cProvs > Math.max(4, playerProvs / 3)) continue;
                long cEco = Math.max(1L, CFG.core.getCiv(cID).countEco_WithoutOccupied());
                if (playerEco < cEco * 4L) continue;

                // Хороші стосунки (>= 50)
                float rel = CFG.core.getCiv(cID).getRelationD(playerCivID);
                if (rel < 50.0f) continue;

                // Повинен межувати з гравцем по суші
                if (!bordersCiv(cID, playerCivID)) continue;

                // Шанс запиту (10% - 25%)
                int chance = 10;
                if (rel >= 70.0f) chance += 5;
                if (prosperity >= 108) chance += 5;
                if (playerEco >= cEco * 10L) chance += 5;

                if (CFG.oR.nextInt(100) < chance) {
                    voluntaryOfferCooldownUntil.put(cID, GameCalendar.TURNID + 40);
                    final int offerCivID = cID;
                    if (Gdx.app != null) {
                        Gdx.app.postRunnable(new Runnable() {
                            @Override
                            public void run() {
                                Menu_VassalRequest.open(offerCivID);
                            }
                        });
                    }
                    break; // Не більше 1 пропозиції за раз
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static boolean bordersCiv(int civA, int civB) {
        try {
            int provsA = CFG.core.getCiv(civA).getNumOfProvs();
            for (int i = 0; i < provsA; i++) {
                int pID = CFG.core.getCiv(civA).getProvID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                int nSize = CFG.core.getProv(pID).getNeighProvincesSize();
                for (int j = 0; j < nSize; j++) {
                    int nID = CFG.core.getProv(pID).getNeighProvinces(j);
                    if (nID >= 0 && CFG.core.getProv(nID) != null && CFG.core.getProv(nID).getCivId() == civB) {
                        return true;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    /**
     * Повна синхронізація конкретного васала із сюзереном:
     * - Релігія
     * - Державний устрій (ідеологія, тег)
     * - Альянс
     */
    public static void syncVassalWithLord(int lordCivID, final int vassalCivID) {
        try {
            if (CFG.core == null) return;
            if (lordCivID <= 0 || vassalCivID <= 0 || lordCivID == vassalCivID) return;
            if (lordCivID >= CFG.core.getCivsSize() || vassalCivID >= CFG.core.getCivsSize()) return;
            if (CFG.core.getCiv(lordCivID) == null || CFG.core.getCiv(vassalCivID) == null) return;
            if (CFG.core.getCiv(lordCivID).getNumOfProvs() <= 0 || CFG.core.getCiv(vassalCivID).getNumOfProvs() <= 0) return;

            // 1. Синхронізація релігії
            int lordReligion = CFG.core.getCiv(lordCivID).getReligionID();
            if (CFG.core.getCiv(vassalCivID).getReligionID() != lordReligion) {
                CFG.core.getCiv(vassalCivID).setReligionID(lordReligion);
            }

            // 2. Синхронізація державного устрою (ідеології)
            if (CFG.ideologiesMgr != null && CFG.oAI != null) {
                int lordIdeology = CFG.core.getCiv(lordCivID).getIdeology();
                String desiredExtraTag = CFG.ideologiesMgr.getIdeologyID(lordIdeology).getExtraTag();
                String currentTag = CFG.core.getCiv(vassalCivID).getCivTag();
                if (currentTag != null) {
                    boolean tagMatches = desiredExtraTag.isEmpty()
                            ? !currentTag.contains("_")
                            : currentTag.endsWith(desiredExtraTag);

                    if (!currentTag.contains(";") && (CFG.core.getCiv(vassalCivID).getIdeology() != lordIdeology || !tagMatches)) {
                        String realTag = CFG.ideologiesMgr.getRealTag(currentTag);
                        String targetTag = realTag + desiredExtraTag;

                        // Встановлюємо ідеологію безпосередньо в об'єкт цивілізації
                        CFG.core.getCiv(vassalCivID).setIdeology(lordIdeology);

                        // Оновлюємо тег цивілізації
                        if (!currentTag.equals(targetTag)) {
                            if (CFG.lang != null) {
                                CFG.core.getCiv(vassalCivID).setCivTag(targetTag);
                            } else if (CFG.core.getCiv(vassalCivID).civGD != null) {
                                CFG.core.getCiv(vassalCivID).civGD.sCivTag = targetTag;
                            }
                            // Перезавантажуємо прапор виключно на головному OpenGL потоці LibGDX
                            if (Gdx.app != null) {
                                try {
                                    Gdx.app.postRunnable(new Runnable() {
                                        @Override
                                        public void run() {
                                            try {
                                                if (CFG.core != null && vassalCivID > 0 && vassalCivID < CFG.core.getCivsSize()) {
                                                    CFG.core.getCiv(vassalCivID).loadFlag();
                                                }
                                            } catch (Exception ignored) {
                                            }
                                        }
                                    });
                                } catch (Exception ignored) {
                                }
                            }
                        }

                        // Гарантуємо, що id ідеології встановлено вірно
                        CFG.core.getCiv(vassalCivID).setIdeology(lordIdeology);
                    }
                }
            }

            // 3. Синхронізація альянсу
            syncVassalAllianceWithLord(lordCivID, vassalCivID);

            // 4. Синхронізація кольору васала з кольором сюзерена (наприклад, при формуванні нової держави)
            int lR = CFG.core.getCiv(lordCivID).getR();
            int lG = CFG.core.getCiv(lordCivID).getG();
            int lB = CFG.core.getCiv(lordCivID).getB();
            if (CFG.core.getCiv(vassalCivID).getR() != lR
                    || CFG.core.getCiv(vassalCivID).getG() != lG
                    || CFG.core.getCiv(vassalCivID).getB() != lB) {
                CFG.core.getCiv(vassalCivID).setR(lR);
                CFG.core.getCiv(vassalCivID).setG(lG);
                CFG.core.getCiv(vassalCivID).setB(lB);
                if (Gdx.app != null) {
                    try {
                        Gdx.app.postRunnable(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    if (CFG.map != null && CFG.map.getMpB() != null) {
                                        CFG.map.getMpB().updateWorldMap_Shaders();
                                    }
                                } catch (Exception ignored) {
                                }
                            }
                        });
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    /**
     * Синхронізує альянс васала із альянсом сюзерена:
     * Якщо сюзерен в альянсі — васал обов'язково входить у той же альянс.
     * Якщо сюзерен не в альянсі — васал не може перебувати в альянсі самостійно.
     */
    public static void syncVassalAllianceWithLord(int lordCivID, int vassalCivID) {
        try {
            if (lordCivID <= 0 || vassalCivID <= 0 || lordCivID == vassalCivID) return;
            if (lordCivID >= CFG.core.getCivsSize() || vassalCivID >= CFG.core.getCivsSize()) return;

            int lordAlliance = CFG.core.getCiv(lordCivID).getAlliance();
            int vassalAlliance = CFG.core.getCiv(vassalCivID).getAlliance();

            if (lordAlliance > 0 && lordAlliance < CFG.core.getAlliancesSize()) {
                if (vassalAlliance != lordAlliance) {
                    if (vassalAlliance > 0 && vassalAlliance < CFG.core.getAlliancesSize()) {
                        Alliance oldAll = CFG.core.getAlliance(vassalAlliance);
                        if (oldAll != null) {
                            oldAll.removeCivilization(vassalCivID);
                        }
                    }
                    Alliance targetAll = CFG.core.getAlliance(lordAlliance);
                    if (targetAll != null) {
                        targetAll.addCivilization(vassalCivID);
                        CFG.core.getCiv(vassalCivID).setAlliance(lordAlliance);
                    }
                }
            } else if (lordAlliance == 0 && vassalAlliance > 0) {
                if (vassalAlliance < CFG.core.getAlliancesSize()) {
                    Alliance oldAll = CFG.core.getAlliance(vassalAlliance);
                    if (oldAll != null) {
                        oldAll.removeCivilization(vassalCivID);
                    }
                }
                CFG.core.getCiv(vassalCivID).setAlliance(0);
            }
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    /**
     * Синхронізує всіх васалів вказаного сюзерена.
     */
    public static void syncVassalsWithLord(int lordCivID) {
        try {
            if (lordCivID <= 0 || lordCivID >= CFG.core.getCivsSize()) return;
            for (int i = 1; i < CFG.core.getCivsSize(); i++) {
                if (i == lordCivID) continue;
                if (CFG.core.getCiv(i).getNumOfProvs() <= 0) continue;
                if (CFG.core.getCiv(i).getPuppetOfCiv() == lordCivID) {
                    syncVassalWithLord(lordCivID, i);
                }
            }
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    /**
     * Реєструє початок васалітету (наприклад, при прийнятті пропозиції васалізації).
     */
    public static void registerVassalStart(int vassalCivID, int lordCivID) {
        knownLords.put(vassalCivID, lordCivID);
        vassalStartTurn.put(vassalCivID, GameCalendar.TURNID);
        vassalStartYear.put(vassalCivID, GameCalendar.currYear);
    }

    /**
     * Викликається при звільненні васала.
     */
    public static void onVassalLiberated(int vassalCivID) {
        knownLords.remove(vassalCivID);
        vassalStartTurn.remove(vassalCivID);
        vassalStartYear.remove(vassalCivID);
        try {
            if (CFG.core != null && vassalCivID > 0 && vassalCivID < CFG.core.getCivsSize() && CFG.core.getCiv(vassalCivID) != null) {
                int vassalAlliance = CFG.core.getCiv(vassalCivID).getAlliance();
                if (vassalAlliance > 0 && vassalAlliance < CFG.core.getAlliancesSize() && CFG.core.getAlliance(vassalAlliance) != null) {
                    CFG.core.getAlliance(vassalAlliance).removeCivilization(vassalCivID);
                }
                CFG.core.getCiv(vassalCivID).setAlliance(0);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Отримує кількість повних років васалітету від моменту набуття статусу васала.
     */
    public static int getVassalYears(int vassalCivID) {
        try {
            if (!vassalStartYear.containsKey(vassalCivID)) {
                int currentLord = CFG.core.getCiv(vassalCivID).getPuppetOfCiv();
                registerVassalStart(vassalCivID, currentLord);
                return 0;
            }
            int startYear = vassalStartYear.get(vassalCivID);
            return Math.max(0, GameCalendar.currYear - startYear);
        } catch (Exception ex) {
            return 0;
        }
    }

    /**
     * Отримує кількість ходів від моменту набуття статусу васала.
     */
    public static int getVassalTurns(int vassalCivID) {
        try {
            if (!vassalStartTurn.containsKey(vassalCivID)) {
                int currentLord = CFG.core.getCiv(vassalCivID).getPuppetOfCiv();
                registerVassalStart(vassalCivID, currentLord);
                return 0;
            }
            int startTurn = vassalStartTurn.get(vassalCivID);
            return Math.max(0, GameCalendar.TURNID - startTurn);
        } catch (Exception ex) {
            return 0;
        }
    }

    /**
     * Клас зі статусом виконання вимог для анексії.
     */
    public static class AnnexationStatus {
        public boolean canAnnex = false;

        public float relation = 0.0f;
        public float reqRelation = 50.0f;
        public boolean relationOk = false;

        public int yearsAsVassal = 0;
        public int reqYears = 5;
        public int turnsAsVassal = 0;
        public int reqTurns = 50;
        public boolean yearsOk = false;

        public float libertyDesire = 0.0f;
        public float maxLibertyDesire = 50.0f;
        public boolean libertyDesireOk = false;

        public boolean peaceOk = false;

        public String getSummaryText(boolean isUkr) {
            StringBuilder sb = new StringBuilder();
            if (isUkr) {
                sb.append("Вимоги для мирного приєднання:\n");
                sb.append(relationOk ? "[+] " : "[-] ")
                  .append("Стосунки: ").append(CFG.getPrecision2(relation, 10))
                  .append(" / +").append((int)reqRelation).append("\n");
                sb.append(yearsOk ? "[+] " : "[-] ")
                  .append("Термін васалітету: ").append(yearsAsVassal)
                  .append(" / ").append(reqYears).append(" р. (").append(turnsAsVassal).append(" / ").append(reqTurns).append(" х.)\n");
                sb.append(libertyDesireOk ? "[+] " : "[-] ")
                  .append("Бажання свободи: ").append(CFG.getPrecision2(libertyDesire, 10))
                  .append("% / <").append((int)maxLibertyDesire).append("%\n");
                sb.append(peaceOk ? "[+] " : "[-] ")
                  .append("Стан миру: ").append(peaceOk ? "Мир" : "Війна");
            } else {
                sb.append("Peaceful annexation requirements:\n");
                sb.append(relationOk ? "[+] " : "[-] ")
                  .append("Relations: ").append(CFG.getPrecision2(relation, 10))
                  .append(" / +").append((int)reqRelation).append("\n");
                sb.append(yearsOk ? "[+] " : "[-] ")
                  .append("Vassal duration: ").append(yearsAsVassal)
                  .append(" / ").append(reqYears).append(" yrs (").append(turnsAsVassal).append(" / ").append(reqTurns).append(" turns)\n");
                sb.append(libertyDesireOk ? "[+] " : "[-] ")
                  .append("Liberty desire: ").append(CFG.getPrecision2(libertyDesire, 10))
                  .append("% / <").append((int)maxLibertyDesire).append("%\n");
                sb.append(peaceOk ? "[+] " : "[-] ")
                  .append("Peace status: ").append(peaceOk ? "Peace" : "At War");
            }
            return sb.toString();
        }
    }

    /**
     * Повна перевірка можливості мирного приєднання васала.
     */
    public static AnnexationStatus checkAnnexation(int lordCivID, int vassalCivID) {
        AnnexationStatus status = new AnnexationStatus();
        try {
            if (lordCivID <= 0 || vassalCivID <= 0 || lordCivID == vassalCivID) {
                return status;
            }
            if (CFG.core.getCiv(vassalCivID).getPuppetOfCiv() != lordCivID) {
                return status;
            }
            if (CFG.core.getCiv(vassalCivID).getNumOfProvs() <= 0) {
                return status;
            }

            // 1. Перевірка стосунків (>= 50)
            status.relation = CFG.core.getCiv(vassalCivID).getRelationD(lordCivID);
            status.relationOk = (status.relation >= status.reqRelation);

            // 2. Перевірка тривалості васалітету (>= 5 років або >= 50 ходів)
            status.yearsAsVassal = getVassalYears(vassalCivID);
            status.turnsAsVassal = getVassalTurns(vassalCivID);
            status.yearsOk = (status.yearsAsVassal >= status.reqYears || status.turnsAsVassal >= status.reqTurns);

            // 3. Бажання свободи (< 50%)
            status.libertyDesire = CFG.core.getCiv(vassalCivID).getVassalLibertyDesire();
            status.libertyDesireOk = (status.libertyDesire < status.maxLibertyDesire);

            // 4. Стан миру
            boolean lordAtWar = CFG.core.getCiv(lordCivID).isAtWarC();
            boolean vassalAtWar = CFG.core.getCiv(vassalCivID).isAtWarC();
            boolean warBetweenThem = CFG.core.getCivsAtWar(lordCivID, vassalCivID);
            status.peaceOk = (!lordAtWar && !vassalAtWar && !warBetweenThem);

            status.canAnnex = status.relationOk && status.yearsOk && status.libertyDesireOk && status.peaceOk;
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
        return status;
    }

    /**
     * Виконує мирне приєднання васала.
     */
    public static boolean performAnnexation(int lordCivID, int vassalCivID) {
        try {
            AnnexationStatus status = checkAnnexation(lordCivID, vassalCivID);
            if (!status.canAnnex) {
                boolean isUkr = CFG.lang.get("LANGUAGENAME").equalsIgnoreCase("Українська");
                String reason = isUkr ? "Не всі вимоги виконано для мирного приєднання!" : "Annexation requirements not met!";
                CFG.toastM.addM(reason, CFG.COLOR_NEGATIVE_2);
                return false;
            }

            String vassalName = CFG.core.getCiv(vassalCivID).getCivName();
            int totalProvs = CFG.core.getCiv(vassalCivID).getNumOfProvs();

            // Збираємо провінції, якими реально володіє васал (не окуповані)
            ArrayList<Integer> vassalProvs = new ArrayList<Integer>();
            for (int i = 0; i < CFG.core.getProvinSize(); ++i) {
                if (CFG.core.getProv(i).getCivId() == vassalCivID && !CFG.core.getProv(i).isOccupied()) {
                    vassalProvs.add(i);
                }
            }

            for (int i = 0; i < vassalProvs.size(); ++i) {
                int provID = vassalProvs.get(i);

                int nArmyNewOwnerArmy = CFG.core.getProv(provID).getArmyCivID1(lordCivID);
                int vassalArmy = CFG.core.getProv(provID).getArmyCivID1(vassalCivID);

                // Очищаємо застарілі записи армій
                CFG.core.getProv(provID).updateArmy4(vassalCivID, 0);
                CFG.core.getProv(provID).updateArmy4(lordCivID, 0);

                // Передаємо право власності та контроль сюзерену, одразу видаємо національне ядро при мирній анексії
                CFG.core.getProv(provID).setTrueOwnerOfProv(lordCivID);
                CFG.core.getProv(provID).setCivId(lordCivID, false);
                if (CFG.core.getProv(provID).getCores() != null && !CFG.core.getProv(provID).getCores().getHaveACore(lordCivID)) {
                    CFG.core.getProv(provID).getCores().addNewCore(lordCivID, GameCalendar.TURNID);
                }

                // Покращуємо щастя і прибираємо ризик повстання
                CFG.core.getProv(provID).setHappi(Math.min(1.0f, CFG.core.getProv(provID).getHappi() * 1.05f));
                CFG.core.getProv(provID).setRevRisk(0.0f);

                // Інтегруємо армію васала до складу збройних сил сюзерена
                CFG.core.getProv(provID).updateArmy4(lordCivID, nArmyNewOwnerArmy + vassalArmy);
            }

            // Інтегруємо або розпускаємо будь-які залишки армії васала за межами його кордонів
            for (int p = 0; p < CFG.core.getProvinSize(); ++p) {
                int vArmy = CFG.core.getProv(p).getArmyCivID1(vassalCivID);
                if (vArmy > 0) {
                    CFG.core.getProv(p).updateArmy4(vassalCivID, 0);
                    int lArmy = CFG.core.getProv(p).getArmyCivID1(lordCivID);
                    CFG.core.getProv(p).updateArmy4(lordCivID, lArmy + vArmy);
                }
            }

            // Оновлюємо стан цивілізацій
            CFG.core.getCiv(vassalCivID).setNumberOfUnits(0);
            CFG.core.getCiv(vassalCivID).updateNumberOfUnits();
            CFG.core.getCiv(lordCivID).updateNumberOfUnits();

            // Перераховуємо регіони обох цивілізацій (спочатку геометрію регіонів, потім текст)
            CFG.core.buildCivilizationRegions(vassalCivID);
            CFG.core.buildCivilizationRegions(lordCivID);
            CFG.core.buildCivilizationsRegions_TextOver(vassalCivID);
            CFG.core.buildCivilizationsRegions_TextOver(lordCivID);

            CFG.core.getCiv(vassalCivID).setPuppetOfCivId(vassalCivID);
            CFG.core.getCiv(lordCivID).removeVassalN(vassalCivID);
            onVassalLiberated(vassalCivID);
            knownLords.remove(vassalCivID);
            vassalStartYear.remove(vassalCivID);
            vassalStartTurn.remove(vassalCivID);
            saveVassalTimers();

            CFG.historyManager.addHistoryLog(new HistoryLog_Annexation(vassalCivID, lordCivID));

            // Баланс загрози (Агресивна експансія): сусіди відчувають занепокоєння
            try {
                for (int pID : vassalProvs) {
                    for (int n = 0; n < CFG.core.getProv(pID).getNeighProvincesSize(); ++n) {
                        int neighProv = CFG.core.getProv(pID).getNeighProvinces(n);
                        int neighCiv = CFG.core.getProv(neighProv).getCivId();
                        if (neighCiv > 0 && neighCiv != lordCivID && neighCiv != vassalCivID) {
                            if (CFG.core.getCiv(neighCiv).getPuppetOfCiv() != lordCivID) {
                                float curRel = CFG.core.getCiv(neighCiv).getRelationD(lordCivID);
                                CFG.core.getCiv(neighCiv).setRelationD(lordCivID, Math.max(-100.0f, curRel - 6.0f));
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }

            // Оновлюємо туман війни лише для нових приєднаних провінцій
            int tPlayerID = CFG.core.getPlayerIDbyCivID(lordCivID);
            if (tPlayerID >= 0 && CFG.FOG_OF_WAR > 0) {
                for (int pID : vassalProvs) {
                    CFG.core.getProv(pID).updateFogOfWar(tPlayerID);
                }
            }

            // Закриваємо всі меню дипломатії та дії з цивілізаціями, скидаємо активні виділення
            try {
                CFG.menus.setVisible_InGame_CivInfo(false);
                if (CFG.menus.INGAME_CIV_ACTIONS >= 0 && CFG.menus.getInGame_Civ_Info_Actions() != null) {
                    CFG.menus.getInGame_Civ_Info_Actions().actionCloseMenu();
                    CFG.menus.getInGame_Civ_Info_Actions().setVisibleM(false);
                }
                CFG.menus.setVisible_InGame_Civ_Opinions(false);
                CFG.menus.setVisible_InGame_Civ_Decisions(false);
            } catch (Exception ignored) {
            }

            CFG.setActiveCivInfoId(0);
            CFG.core.setActiveProvID(-1);

            CFG.map.getMpB().updateWorldMap_Shaders();
            CFG.menus.updateInGameTopAll(lordCivID);
            CFG.core.checkProvinceActionMenu();

            if (CFG.menus.getVisibleInGame_Tribute()) {
                CFG.menus.rebuildInGame_Tribute();
            }

            CFG.SFXManager.playSound(SFXManager.SFX_CLICK3);

            boolean isUkr = CFG.lang.get("LANGUAGENAME").equalsIgnoreCase("Українська");
            String msg = (isUkr ? "Васала мирно приєднано: " : "Vassal peacefully annexed: ") + vassalName + " (" + totalProvs + (isUkr ? " пров.)" : " prov.)");
            CFG.toastM.addM(msg, CFG.COLOR_POSITIVE);
            CFG.toastM.setTimeInView(4500);
            return true;
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
            return false;
        }
    }

    public static boolean isControlledForFormable(int civID, int owner) {
        if (owner == civID) return true;
        if (owner <= 0 || CFG.core == null || owner >= CFG.core.getCivsSize() || CFG.core.getCiv(owner) == null) return false;
        if (CFG.core.getCiv(owner).getPuppetOfCiv() == civID) return true;
        return CFG.core.getCivsInAlliance(civID, owner) || CFG.core.getCivsAreAllied(civID, owner);
    }

    /**
     * Перевіряє, чи володіє держава, її васали або союзники всіма провінціями для формування цивілізації.
     */
    public static boolean ownAllProvincesWithVassals(int civID) {
        try {
            if (CFG.formableCivs_GameData == null || CFG.core == null) return false;
            int size = CFG.formableCivs_GameData.getProvincesSize();
            for (int i = 0; i < size; i++) {
                int pID = CFG.formableCivs_GameData.getProvinceID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                if (CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;
                int owner = CFG.core.getProv(pID).getCivId();
                if (!isControlledForFormable(civID, owner)) {
                    return false;
                }
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * Повертає кількість провінцій, що належать державі, її васалам або союзникам для поточної формованої цивілізації.
     */
    public static int countFormableProvincesWithVassals(int civID) {
        int count = 0;
        try {
            if (CFG.formableCivs_GameData == null || CFG.core == null) return 0;
            int size = CFG.formableCivs_GameData.getProvincesSize();
            for (int i = 0; i < size; i++) {
                int pID = CFG.formableCivs_GameData.getProvinceID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                if (CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;
                int owner = CFG.core.getProv(pID).getCivId();
                if (isControlledForFormable(civID, owner)) {
                    count++;
                }
            }
        } catch (Exception ignored) {
        }
        return count;
    }

    /**
     * Перевіряє можливість сформувати країну з урахуванням провінцій васалів.
     */
    public static boolean canFormCivWithVassals(int civID, String tag, boolean loadData) {
        synchronized (age.of.civilizations2.jakowski.lukasz.Menus.Empire.AIGoalManager.FORMABLE_DATA_LOCK) {
            try {
                if (!CFG.doesNotExists_FormableCiv(tag)) return false;
                if (!CFG.core.isAtPeace(civID)) return false;
                if (CFG.core.getCiv(civID).getGold() < (long)GameValues.gvFormCiv.COST_OF_FORM_CIVILIZATION_GOLD) return false;
                if (CFG.core.getCiv(civID).getDiploPoints() < GameValues.gvFormCiv.COST_OF_FORM_CIVILIZATION_DIPLOMACY_POINTS) return false;
                if (CFG.core.getCiv(civID).getCivId() != CFG.core.getCiv(civID).getPuppetOfCiv()) return false;

                if (loadData) {
                    CFG.loadFormableCiv_GameData(tag);
                }
                boolean ok = ownAllProvincesWithVassals(civID);
                if (loadData && !ok) {
                    CFG.formableCivs_GameData = null;
                }
                return ok;
            } catch (Exception ex) {
                return false;
            }
        }
    }

    /**
     * Формує цивілізацію, дозволяючи зарахувати провінції васалів:
     * - Якщо absorbVassalProvsOnForm == true: потрібні провінції васалів приєднуються до гравця
     *   (і якщо васал втрачає всі провінції — він зникає без фантомного васалітету).
     * - Якщо absorbVassalProvsOnForm == false: васали зберігають свої провінції.
     * - У будь-якому разі оновлює колір усіх васалів під нову сформовану державу.
     */
    public static boolean formCivWithVassals(int civID) {
        synchronized (age.of.civilizations2.jakowski.lukasz.Menus.Empire.AIGoalManager.FORMABLE_DATA_LOCK) {
            try {
            if (CFG.formableCivs_GameData == null || CFG.core == null) return false;
            String tag = CFG.formableCivs_GameData.getFormableCivTag();
            if (CFG.canFormACiv(civID, tag, false) && !absorbVassalProvsOnForm) {
                boolean res = CFG.formCiv(civID);
                if (res) {
                    syncVassalsWithLord(civID);
                    CFG.map.getMpB().updateWorldMap_Shaders();
                }
                return res;
            }
            if (!canFormCivWithVassals(civID, tag, false)) {
                return false;
            }

            int origCapital = CFG.core.getCiv(civID).getCapitalProvID();
            Map<Integer, Integer> savedVassalOwners = new HashMap<Integer, Integer>();
            Map<Integer, Integer> savedAllyOwners = new HashMap<Integer, Integer>();
            int size = CFG.formableCivs_GameData.getProvincesSize();
            for (int i = 0; i < size; i++) {
                int pID = CFG.formableCivs_GameData.getProvinceID(i);
                if (pID < 0 || CFG.core.getProv(pID) == null) continue;
                if (CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;
                int owner = CFG.core.getProv(pID).getCivId();
                if (owner != civID && owner > 0 && owner < CFG.core.getCivsSize()) {
                    if (CFG.core.getCiv(owner).getPuppetOfCiv() == civID) {
                        savedVassalOwners.put(pID, owner);
                        CFG.core.getProv(pID).setCivId(civID, false);
                    } else if (CFG.core.getCivsInAlliance(civID, owner) || CFG.core.getCivsAreAllied(civID, owner)) {
                        savedAllyOwners.put(pID, owner);
                        CFG.core.getProv(pID).setCivId(civID, false);
                    }
                }
            }

            boolean formed = CFG.formCiv(civID);

            // Провінції союзників ЗАВЖДИ залишаються у союзників (незалежно від тумблера)
            for (Map.Entry<Integer, Integer> entry : savedAllyOwners.entrySet()) {
                CFG.core.getProv(entry.getKey()).setCivId(entry.getValue(), false);
                CFG.core.getProv(entry.getKey()).setIsCapital(false);
            }
            if (formed && origCapital >= 0 && savedAllyOwners.containsKey(CFG.core.getCiv(civID).getCapitalProvID())) {
                CFG.core.getCiv(civID).setCapitalProvID(origCapital);
                CFG.core.getProv(origCapital).setIsCapital(true);
            }
            for (Integer aID : new java.util.HashSet<Integer>(savedAllyOwners.values())) {
                CFG.core.buildCivilizationRegions(aID);
                CFG.core.buildCivilizationsRegions_TextOver(aID);
            }

            if (formed && absorbVassalProvsOnForm) {
                // Постійно приєднуємо потрібні провінції васалів до нової держави
                double absorbedLoad = 0.0;
                for (Map.Entry<Integer, Integer> entry : savedVassalOwners.entrySet()) {
                    int pID = entry.getKey();
                    int vID = entry.getValue();
                    int lordArmy = CFG.core.getProv(pID).getArmyCivID1(civID);
                    int vArmy = CFG.core.getProv(pID).getArmyCivID1(vID);
                    CFG.core.getProv(pID).updateArmy4(vID, 0);
                    CFG.core.getProv(pID).updateArmy4(civID, lordArmy + vArmy);
                    CFG.core.getProv(pID).setTrueOwnerOfProv(civID);
                    CFG.core.getProv(pID).setCivId(civID, false);
                    CFG.core.getProv(pID).setRevRisk(0.0f);
                    if (CFG.core.getProv(pID).getCores() != null && !CFG.core.getProv(pID).getCores().getHaveACore(civID)) {
                        CFG.core.getProv(pID).getCores().addNewCore(civID, GameCalendar.TURNID);
                    }
                    absorbedLoad += EmpireStabilityManager.getProvinceGovernanceCost(civID, pID);
                }
                if (absorbedLoad > 0.0) {
                    EmpireStabilityManager.addFormableCapacityBonus(civID, (int)Math.round(absorbedLoad));
                }
                // Перевіряємо кожного зачепленого васала: якщо провінцій 0 — повністю прибираємо фантомного васала
                for (Integer vID : new java.util.HashSet<Integer>(savedVassalOwners.values())) {
                    CFG.core.getCiv(vID).updateNumberOfUnits();
                    if (CFG.core.getCiv(vID).getNumOfProvs() <= 0) {
                        for (int p = 0; p < CFG.core.getProvinSize(); p++) {
                            int remArmy = CFG.core.getProv(p).getArmyCivID1(vID);
                            if (remArmy > 0) {
                                CFG.core.getProv(p).updateArmy4(vID, 0);
                                CFG.core.getProv(p).updateArmy4(civID, CFG.core.getProv(p).getArmyCivID1(civID) + remArmy);
                            }
                        }
                        CFG.core.getCiv(vID).setNumberOfUnits(0);
                        CFG.core.getCiv(vID).setPuppetOfCivId(vID);
                        CFG.core.getCiv(civID).removeVassalN(vID);
                        onVassalLiberated(vID);
                    } else {
                        int vCap = CFG.core.getCiv(vID).getCapitalProvID();
                        if (vCap < 0 || CFG.core.getProv(vCap) == null || CFG.core.getProv(vCap).getCivId() != vID) {
                            int newCap = CFG.core.getCiv(vID).getProvID(0);
                            if (newCap >= 0 && CFG.core.getProv(newCap) != null) {
                                CFG.core.getCiv(vID).setCapitalProvID(newCap);
                                CFG.core.getProv(newCap).setIsCapital(true);
                            }
                        }
                    }
                    CFG.core.buildCivilizationRegions(vID);
                    CFG.core.buildCivilizationsRegions_TextOver(vID);
                }
                CFG.core.getCiv(civID).updateNumberOfUnits();
            } else {
                // Залишаємо провінції васалам
                for (Map.Entry<Integer, Integer> entry : savedVassalOwners.entrySet()) {
                    CFG.core.getProv(entry.getKey()).setCivId(entry.getValue(), false);
                    CFG.core.getProv(entry.getKey()).setIsCapital(false);
                }
                if (formed && origCapital >= 0 && savedVassalOwners.containsKey(CFG.core.getCiv(civID).getCapitalProvID())) {
                    CFG.core.getCiv(civID).setCapitalProvID(origCapital);
                    CFG.core.getProv(origCapital).setIsCapital(true);
                }
                for (Integer vID : new java.util.HashSet<Integer>(savedVassalOwners.values())) {
                    CFG.core.buildCivilizationRegions(vID);
                    CFG.core.buildCivilizationsRegions_TextOver(vID);
                }
            }

            if (formed) {
                CFG.core.buildCivilizationRegions(civID);
                CFG.core.buildCivilizationsRegions_TextOver(civID);
                syncVassalsWithLord(civID);
                CFG.menus.updateInGameTopAll(civID);
                CFG.map.getMpB().updateWorldMap_Shaders();

                boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                String newName = CFG.core.getCiv(civID).getCivName();
                CFG.toastM.addM((isUkr ? "Сформовано державу: " : "Formed civilization: ") + newName + "!", CFG.COLOR_POSITIVE);
                CFG.toastM.setTimeInView(4500);
            }
            return formed;
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
            return false;
        }
        }
    }

    /**
     * Формує цивілізацію для ШІ (включно з провінціями його васалів, якщо вони тримають частину земель).
     */
    public static boolean formCivForAI(int civID, String tag) {
        synchronized (age.of.civilizations2.jakowski.lukasz.Menus.Empire.AIGoalManager.FORMABLE_DATA_LOCK) {
            age.of.civilizations2.jakowski.lukasz.FormableCivs_GameData prevData = CFG.formableCivs_GameData;
            try {
                if (CFG.core == null || civID <= 0 || civID >= CFG.core.getCivsSize()) return false;
                if (CFG.core.getCiv(civID) == null || CFG.core.getCiv(civID).getIsPlayer()) return false;
                if (!canFormCivWithVassals(civID, tag, true)) return false;

                int origCapital = CFG.core.getCiv(civID).getCapitalProvID();
                Map<Integer, Integer> savedVassalOwners = new HashMap<Integer, Integer>();
                Map<Integer, Integer> savedAllyOwners = new HashMap<Integer, Integer>();
                int size = CFG.formableCivs_GameData.getProvincesSize();
                for (int i = 0; i < size; i++) {
                    int pID = CFG.formableCivs_GameData.getProvinceID(i);
                    if (pID < 0 || CFG.core.getProv(pID) == null || CFG.core.getProv(pID).getWastelandLvl() >= 0) continue;
                    int owner = CFG.core.getProv(pID).getCivId();
                    if (owner != civID && owner > 0 && owner < CFG.core.getCivsSize()) {
                        if (CFG.core.getCiv(owner).getPuppetOfCiv() == civID) {
                            savedVassalOwners.put(pID, owner);
                            CFG.core.getProv(pID).setCivId(civID, false);
                        } else if (CFG.core.getCivsInAlliance(civID, owner) || CFG.core.getCivsAreAllied(civID, owner)) {
                            savedAllyOwners.put(pID, owner);
                            CFG.core.getProv(pID).setCivId(civID, false);
                        }
                    }
                }

                boolean formed = CFG.formCiv(civID);
                for (Map.Entry<Integer, Integer> entry : savedAllyOwners.entrySet()) {
                    CFG.core.getProv(entry.getKey()).setCivId(entry.getValue(), false);
                    CFG.core.getProv(entry.getKey()).setIsCapital(false);
                }
                if (formed && origCapital >= 0 && savedAllyOwners.containsKey(CFG.core.getCiv(civID).getCapitalProvID())) {
                    CFG.core.getCiv(civID).setCapitalProvID(origCapital);
                    CFG.core.getProv(origCapital).setIsCapital(true);
                }
                for (Integer aID : new java.util.HashSet<Integer>(savedAllyOwners.values())) {
                    CFG.core.buildCivilizationRegions(aID);
                    CFG.core.buildCivilizationsRegions_TextOver(aID);
                }
                if (formed) {
                    double absorbedLoad = 0.0;
                    for (Map.Entry<Integer, Integer> entry : savedVassalOwners.entrySet()) {
                        int pID = entry.getKey();
                        int vID = entry.getValue();
                        int lordArmy = CFG.core.getProv(pID).getArmyCivID1(civID);
                        int vArmy = CFG.core.getProv(pID).getArmyCivID1(vID);
                        CFG.core.getProv(pID).updateArmy4(vID, 0);
                        CFG.core.getProv(pID).updateArmy4(civID, lordArmy + vArmy);
                        CFG.core.getProv(pID).setTrueOwnerOfProv(civID);
                        CFG.core.getProv(pID).setCivId(civID, false);
                        CFG.core.getProv(pID).setRevRisk(0.0f);
                        if (CFG.core.getProv(pID).getCores() != null && !CFG.core.getProv(pID).getCores().getHaveACore(civID)) {
                            CFG.core.getProv(pID).getCores().addNewCore(civID, GameCalendar.TURNID);
                        }
                        absorbedLoad += EmpireStabilityManager.getProvinceGovernanceCost(civID, pID);
                    }
                    if (absorbedLoad > 0.0) {
                        EmpireStabilityManager.addFormableCapacityBonus(civID, (int)Math.round(absorbedLoad));
                    }
                    for (Integer vID : new java.util.HashSet<Integer>(savedVassalOwners.values())) {
                        CFG.core.getCiv(vID).updateNumberOfUnits();
                        if (CFG.core.getCiv(vID).getNumOfProvs() <= 0) {
                            for (int p = 0; p < CFG.core.getProvinSize(); p++) {
                                int remArmy = CFG.core.getProv(p).getArmyCivID1(vID);
                                if (remArmy > 0) {
                                    CFG.core.getProv(p).updateArmy4(vID, 0);
                                    CFG.core.getProv(p).updateArmy4(civID, CFG.core.getProv(p).getArmyCivID1(civID) + remArmy);
                                }
                            }
                            CFG.core.getCiv(vID).setNumberOfUnits(0);
                            CFG.core.getCiv(vID).setPuppetOfCivId(vID);
                            CFG.core.getCiv(civID).removeVassalN(vID);
                            onVassalLiberated(vID);
                        } else {
                            int vCap = CFG.core.getCiv(vID).getCapitalProvID();
                            if (vCap < 0 || CFG.core.getProv(vCap) == null || CFG.core.getProv(vCap).getCivId() != vID) {
                                int newCap = CFG.core.getCiv(vID).getProvID(0);
                                if (newCap >= 0 && CFG.core.getProv(newCap) != null) {
                                    CFG.core.getCiv(vID).setCapitalProvID(newCap);
                                    CFG.core.getProv(newCap).setIsCapital(true);
                                }
                            }
                        }
                        CFG.core.buildCivilizationRegions(vID);
                        CFG.core.buildCivilizationsRegions_TextOver(vID);
                    }
                    CFG.core.getCiv(civID).updateNumberOfUnits();
                    CFG.core.buildCivilizationRegions(civID);
                    CFG.core.buildCivilizationsRegions_TextOver(civID);
                    syncVassalsWithLord(civID);
                    CFG.map.getMpB().updateWorldMap_Shaders();
                } else {
                    for (Map.Entry<Integer, Integer> entry : savedVassalOwners.entrySet()) {
                        CFG.core.getProv(entry.getKey()).setCivId(entry.getValue(), false);
                    }
                }
                return formed;
            } catch (Exception ignored) {
                return false;
            } finally {
                CFG.formableCivs_GameData = prevData;
            }
        }
    }
}
