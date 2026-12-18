package age.of.civilizations2.jakowski.lukasz.Menus.Empire;

import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AIRecruitManager - керує забороною призову для підконтрольного ШІ гравця:
 * 1) Глобальна заборона призову (ШІ лише керує наявними арміями, не чіпаючи населення й економіку).
 * 2) Вибіркова заборона по провінціях на карті (напр. захист столиці та індустріальних центрів).
 */
public class AIRecruitManager {
    private static final String CONFIG_FILE = "ai_recruit_control.cfg";

    public static volatile boolean blockPlayerAIRecruit = false;
    public static volatile boolean selectForbiddenMode = false;
    public static final Set<Integer> forbiddenRecruitProvs = ConcurrentHashMap.newKeySet();

    private static volatile boolean loaded = false;
    private static volatile int lastTurnSeen = -1;

    static {
        loadConfig();
    }

    public static void loadConfig() {
        if (loaded) return;
        loaded = true;
        try {
            File f = new File(CONFIG_FILE);
            if (!f.exists()) return;
            BufferedReader r = new BufferedReader(new FileReader(f));
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("blockAll=")) {
                    blockPlayerAIRecruit = Boolean.parseBoolean(line.substring(9).trim());
                } else if (line.startsWith("forbidden=")) {
                    String raw = line.substring(10).trim();
                    if (!raw.isEmpty()) {
                        String[] parts = raw.split(",");
                        for (String p : parts) {
                            try {
                                int pID = Integer.parseInt(p.trim());
                                if (pID >= 0) forbiddenRecruitProvs.add(pID);
                            } catch (Exception ignored) {
                            }
                        }
                    }
                }
            }
            r.close();
        } catch (Exception ignored) {
        }
    }

    public static void saveConfig() {
        try {
            FileWriter w = new FileWriter(CONFIG_FILE);
            w.write("blockAll=" + blockPlayerAIRecruit + "\n");
            StringBuilder sb = new StringBuilder();
            boolean first = true;
            for (Integer pID : forbiddenRecruitProvs) {
                if (!first) sb.append(",");
                sb.append(pID);
                first = false;
            }
            w.write("forbidden=" + sb.toString() + "\n");
            w.close();
        } catch (Exception ignored) {
        }
    }

    /**
     * Викликається з Civilization.recruitArmy_AI(nProvinceID, nArmy) для гравця.
     */
    public static boolean isRecruitBlocked(int civID, int provID) {
        loadConfig();
        int turn = GameCalendar.TURNID;
        if (lastTurnSeen > 0 && turn < lastTurnSeen) {
            // При початку нової партії очищаємо прив'язані до карти заборонені провінції
            if (turn <= 2) {
                forbiddenRecruitProvs.clear();
                selectForbiddenMode = false;
                saveConfig();
            }
        }
        lastTurnSeen = turn;

        if (blockPlayerAIRecruit) {
            return true;
        }
        return forbiddenRecruitProvs.contains(provID);
    }

    public static void toggleGlobalBlock() {
        blockPlayerAIRecruit = !blockPlayerAIRecruit;
        if (blockPlayerAIRecruit) {
            selectForbiddenMode = false;
        }
        saveConfig();
        try {
            boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
            String msg = blockPlayerAIRecruit
                    ? (isUkr ? "Призив ШІ для вашої країни ЗАБОРОНЕНО (ШІ лише керує наявними арміями)" : "AI recruitment DISABLED for your country (AI only moves existing armies)")
                    : (isUkr ? "Призив ШІ ДОЗВОЛЕНО (окрім вибраних заборонених провінцій)" : "AI recruitment ENABLED (except forbidden provinces)");
            CFG.toastM.addM(msg, blockPlayerAIRecruit ? CFG.COLOR_GOLD : CFG.COLOR_POSITIVE);
            CFG.toastM.setTimeInView(3800);
            CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
        } catch (Exception ignored) {
        }
    }

    public static void toggleSelectMode() {
        selectForbiddenMode = !selectForbiddenMode;
        try {
            boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
            if (selectForbiddenMode) {
                String msg = isUkr
                        ? "Клікайте по СВОЇХ провінціях на карті, щоб заборонити/дозволити там призив ШІ"
                        : "Click YOUR provinces on the map to forbid/allow AI recruitment there";
                CFG.toastM.addM(msg, CFG.COLOR_GOLD);
                CFG.toastM.setTimeInView(4000);
            }
            CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
        } catch (Exception ignored) {
        }
    }

    public static void toggleForbiddenProvince(int provID, int playerCivID) {
        if (provID < 0 || CFG.core == null || provID >= CFG.core.getProvinSize() || CFG.core.getProv(provID) == null) {
            return;
        }
        if (CFG.core.getProv(provID).getSeaProv() || CFG.core.getProv(provID).getWastelandLvl() >= 0) {
            return;
        }
        boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
        if (CFG.core.getProv(provID).getCivId() != playerCivID) {
            try {
                CFG.toastM.addM(isUkr ? "Можна вибирати тільки СВОЇ провінції!" : "You can only select YOUR own provinces!", CFG.COLOR_NEGATIVE_2);
                CFG.toastM.setTimeInView(2200);
            } catch (Exception ignored) {
            }
            return;
        }

        String pName = CFG.core.getProv(provID).getName();
        if (forbiddenRecruitProvs.contains(provID)) {
            forbiddenRecruitProvs.remove(provID);
            saveConfig();
            try {
                CFG.toastM.addM((isUkr ? "Дозволено призив ШІ: " : "AI recruit allowed: ") + pName, CFG.COLOR_POSITIVE);
                CFG.toastM.setTimeInView(2000);
                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
            } catch (Exception ignored) {
            }
        } else {
            forbiddenRecruitProvs.add(provID);
            saveConfig();
            try {
                CFG.toastM.addM((isUkr ? "ЗАБОРОНЕНО призив ШІ: " : "AI recruit FORBIDDEN: ") + pName, CFG.COLOR_NEGATIVE_2);
                CFG.toastM.setTimeInView(2000);
                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
            } catch (Exception ignored) {
            }
        }
    }

    public static void clearForbiddenProvinces() {
        forbiddenRecruitProvs.clear();
        saveConfig();
        try {
            boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
            CFG.toastM.addM(isUkr ? "Список заборонених для призову провінцій очищено." : "Forbidden recruitment provinces cleared.", CFG.COLOR_POSITIVE);
            CFG.toastM.setTimeInView(2500);
            CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
        } catch (Exception ignored) {
        }
    }
}
