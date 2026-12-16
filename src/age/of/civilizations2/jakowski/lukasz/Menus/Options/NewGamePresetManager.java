package age.of.civilizations2.jakowski.lukasz.Menus.Options;

import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.HashMap;
import java.util.Map;

/**
 * NewGamePresetManager - зберігає та автоматично підвантажує пресет налаштувань нової партії
 * (агресивність ШІ, ядерна зброя, туман війни, складність, швидкість, васали, колонізація тощо),
 * щоб не доводилося налаштовувати їх перед кожною новою грою.
 */
public class NewGamePresetManager {
    private static final String PRESET_FILE = "new_game_preset.cfg";

    public static boolean hasPreset() {
        try {
            return new File(PRESET_FILE).exists();
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void savePreset(boolean showToast) {
        try {
            FileWriter w = new FileWriter(PRESET_FILE);
            w.write("AI_AGGRESSIVENESS=" + GameCalendar.AI_AGGRESSIVENESS + "\n");
            w.write("GAME_SPEED=" + GameCalendar.GAME_SPEED + "\n");
            w.write("ENABLE_COLONIZATION=" + GameCalendar.ENABLE_COLONIZATION + "\n");
            w.write("ENABLE_COLONIZATION_NEUTRAL_PROVINCES=" + GameCalendar.ENABLE_COLONIZATION_NEUTRAL_PROVINCES + "\n");

            w.write("DIFFICULTY=" + CFG.DIFFICULTY + "\n");
            w.write("FOG_OF_WAR=" + CFG.FOG_OF_WAR + "\n");
            w.write("FILL_THE_MAP=" + CFG.FILL_THE_MAP + "\n");
            w.write("RANDOM_PLACEMENT=" + CFG.RANDOM_PLACEMENT + "\n");
            w.write("RANDOM_FILL=" + CFG.RANDOM_FILL + "\n");
            w.write("SANDBOX_MODE=" + CFG.SANDBOX_MODE + "\n");
            w.write("TOTAL_WARMODE=" + CFG.TOTAL_WARMODE + "\n");
            w.write("REBELS_POWER=" + CFG.REBELS_POWER + "\n");
            w.write("AGE_OF_CHAOS_MODE=" + CFG.AGE_OF_CHAOS_MODE + "\n");
            w.write("AGE_OF_CHAOS_TURNS=" + CFG.AGE_OF_CHAOS_TURNS + "\n");
            w.write("ARMY_RETREAT=" + CFG.ARMY_RETREAT + "\n");
            w.write("USE_NEW_DECLARE_WAR_SYSTEM=" + CFG.USE_NEW_DECLARE_WAR_SYSTEM + "\n");
            w.write("USE_OLD_DECLARE_WAR_CHANGE_100=" + CFG.USE_OLD_DECLARE_WAR_CHANGE_100 + "\n");
            w.write("ENABLE_NUKES=" + CFG.ENABLE_NUKES + "\n");
            w.write("MIN_ARMY_REQUIRED_TO_ATTACK=" + CFG.MIN_ARMY_REQUIRED_TO_ATTACK + "\n");
            w.write("PROPOSE_ALLIANCE_CHANCE_100=" + CFG.PROPOSE_ALLIANCE_CHANCE_100 + "\n");
            w.write("MAX_PROVINCES_FOR_ALLIANCE_PROPOSAL=" + CFG.MAX_PROVINCES_FOR_ALLIANCE_PROPOSAL + "\n");
            w.write("CAPITULATION=" + CFG.CAPITULATION + "\n");
            w.write("AI_UNIONS_ENABLED=" + CFG.AI_UNIONS_ENABLED + "\n");
            w.write("AI_CONQUER_VASSALS=" + CFG.AI_CONQUER_VASSALS + "\n");
            w.write("AI_CONQUER_OWN_VASSALS_IF_OVER=" + CFG.AI_CONQUER_OWN_VASSALS_IF_OVER + "\n");
            w.write("TECHNOLOGY_LEVEL_BONUS_ARMY_DEFENSE=" + CFG.TECHNOLOGY_LEVEL_BONUS_ARMY_DEFENSE + "\n");
            w.write("TECHNOLOGY_LEVEL_BONUS_ARMY_ATTACK=" + CFG.TECHNOLOGY_LEVEL_BONUS_ARMY_ATTACK + "\n");
            w.write("AI_VASSALS_CAN_DECLARE_WARS=" + CFG.AI_VASSALS_CAN_DECLARE_WARS + "\n");
            w.write("POPULATION_GROWTH_RATE=" + CFG.POPULATION_GROWTH_RATE + "\n");
            w.write("ECONOMY_GROWTH_RATE=" + CFG.ECONOMY_GROWTH_RATE + "\n");
            w.write("MOVEMENT_POINTS_EXTRA=" + CFG.MOVEMENT_POINTS_EXTRA + "\n");
            w.write("MOVEMENT_POINTS_MAX_MODIFIER=" + CFG.MOVEMENT_POINTS_MAX_MODIFIER + "\n");
            w.write("DIPLOMACY_POINTS_EXTRA=" + CFG.DIPLOMACY_POINTS_EXTRA + "\n");
            w.write("SANDBOX_MODE_AI=" + CFG.SANDBOX_MODE_AI + "\n");
            w.write("BUILD_NUKES_EXTRA_COST=" + CFG.BUILD_NUKES_EXTRA_COST + "\n");
            w.write("PLUNDER_MODIFIER=" + CFG.PLUNDER_MODIFIER + "\n");
            w.write("AI_PLUNDER_ENABLED=" + CFG.AI_PLUNDER_ENABLED + "\n");
            w.write("WAR_CANT_BE_DECLARED_IN_FIRST_X_TURNS=" + CFG.WAR_CANT_BE_DECLARED_IN_FIRST_X_TURNS + "\n");
            w.write("PEACE_TREATY_VICTORY_POINTS_MODIFIER=" + CFG.PEACE_TREATY_VICTORY_POINTS_MODIFIER + "\n");
            w.write("NUKES_REQUIRED_TECH_LVL=" + CFG.NUKES_REQUIRED_TECH_LVL + "\n");
            w.write("ASSIMILATION_SPEED_MODIFIER=" + CFG.ASSIMILATION_SPEED_MODIFIER + "\n");
            w.write("ASSIMILATION_COST_MODIFIER=" + CFG.ASSIMILATION_COST_MODIFIER + "\n");
            w.write("VASSALS_CAN_DECLARE_INDEPENDENCE=" + CFG.VASSALS_CAN_DECLARE_INDEPENDENCE + "\n");
            w.write("NUKES_MIN_YEAR_ENABLED=" + CFG.NUKES_MIN_YEAR_ENABLED + "\n");
            w.write("COLONIZATION_AUTO_EXPAND_CHANCE=" + CFG.COLONIZATION_AUTO_EXPAND_CHANCE + "\n");
            w.write("GET_SPY_MESSAGE_ABOUT_AI_PREPARING_FOR_WAR_CHANCE_1000=" + CFG.GET_SPY_MESSAGE_ABOUT_AI_PREPARING_FOR_WAR_CHANCE_1000 + "\n");
            w.write("LEADERS_CAN_DIE=" + CFG.LEADERS_CAN_DIE + "\n");
            w.write("INGAME_WORLD_EDITOR=" + CFG.INGAME_WORLD_EDITOR + "\n");
            w.write("NUKES_TOP_CIVS=" + CFG.NUKES_TOP_CIVS + "\n");
            w.write("DISABLE_DISEASES=" + CFG.DISABLE_DISEASES + "\n");
            w.close();

            GameCalendar.AI_AGGRESSIVENESS_DEFAULT = GameCalendar.AI_AGGRESSIVENESS;

            if (showToast && CFG.toastM != null && CFG.lang != null) {
                boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                String msg = isUkr
                        ? "Пресет налаштувань нової гри збережено! (Агресивність: " + Math.round(GameCalendar.AI_AGGRESSIVENESS * 100.0f) + "%)"
                        : "New Game Preset saved! (AI Aggressiveness: " + Math.round(GameCalendar.AI_AGGRESSIVENESS * 100.0f) + "%)";
                CFG.toastM.addM(msg, CFG.COLOR_POSITIVE);
                CFG.toastM.setTimeInView(4000);
                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
            }
        } catch (Exception ignored) {
        }
    }

    public static boolean loadPreset(boolean showToast) {
        try {
            File f = new File(PRESET_FILE);
            if (!f.exists()) return false;
            Map<String, String> m = new HashMap<String, String>();
            BufferedReader r = new BufferedReader(new FileReader(f));
            String line;
            while ((line = r.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq > 0) {
                    m.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
                }
            }
            r.close();

            if (m.containsKey("AI_AGGRESSIVENESS")) {
                GameCalendar.AI_AGGRESSIVENESS = Float.parseFloat(m.get("AI_AGGRESSIVENESS"));
                GameCalendar.AI_AGGRESSIVENESS_DEFAULT = GameCalendar.AI_AGGRESSIVENESS;
            }
            if (m.containsKey("GAME_SPEED")) GameCalendar.GAME_SPEED = Float.parseFloat(m.get("GAME_SPEED"));
            if (m.containsKey("ENABLE_COLONIZATION")) GameCalendar.ENABLE_COLONIZATION = Boolean.parseBoolean(m.get("ENABLE_COLONIZATION"));
            if (m.containsKey("ENABLE_COLONIZATION_NEUTRAL_PROVINCES")) GameCalendar.ENABLE_COLONIZATION_NEUTRAL_PROVINCES = Boolean.parseBoolean(m.get("ENABLE_COLONIZATION_NEUTRAL_PROVINCES"));

            if (m.containsKey("DIFFICULTY")) CFG.DIFFICULTY = Integer.parseInt(m.get("DIFFICULTY"));
            if (m.containsKey("FOG_OF_WAR")) CFG.FOG_OF_WAR = Integer.parseInt(m.get("FOG_OF_WAR"));
            if (m.containsKey("FILL_THE_MAP")) CFG.FILL_THE_MAP = Boolean.parseBoolean(m.get("FILL_THE_MAP"));
            if (m.containsKey("RANDOM_PLACEMENT")) CFG.RANDOM_PLACEMENT = Boolean.parseBoolean(m.get("RANDOM_PLACEMENT"));
            if (m.containsKey("RANDOM_FILL")) CFG.RANDOM_FILL = Boolean.parseBoolean(m.get("RANDOM_FILL"));
            if (m.containsKey("SANDBOX_MODE")) CFG.SANDBOX_MODE = Boolean.parseBoolean(m.get("SANDBOX_MODE"));
            if (m.containsKey("TOTAL_WARMODE")) CFG.TOTAL_WARMODE = Boolean.parseBoolean(m.get("TOTAL_WARMODE"));
            if (m.containsKey("REBELS_POWER")) CFG.REBELS_POWER = Float.parseFloat(m.get("REBELS_POWER"));
            if (m.containsKey("AGE_OF_CHAOS_MODE")) CFG.AGE_OF_CHAOS_MODE = Boolean.parseBoolean(m.get("AGE_OF_CHAOS_MODE"));
            if (m.containsKey("AGE_OF_CHAOS_TURNS")) CFG.AGE_OF_CHAOS_TURNS = Integer.parseInt(m.get("AGE_OF_CHAOS_TURNS"));
            if (m.containsKey("ARMY_RETREAT")) CFG.ARMY_RETREAT = Float.parseFloat(m.get("ARMY_RETREAT"));
            if (m.containsKey("USE_NEW_DECLARE_WAR_SYSTEM")) CFG.USE_NEW_DECLARE_WAR_SYSTEM = Boolean.parseBoolean(m.get("USE_NEW_DECLARE_WAR_SYSTEM"));
            if (m.containsKey("USE_OLD_DECLARE_WAR_CHANGE_100")) CFG.USE_OLD_DECLARE_WAR_CHANGE_100 = Integer.parseInt(m.get("USE_OLD_DECLARE_WAR_CHANGE_100"));
            if (m.containsKey("ENABLE_NUKES")) CFG.ENABLE_NUKES = Boolean.parseBoolean(m.get("ENABLE_NUKES"));
            if (m.containsKey("MIN_ARMY_REQUIRED_TO_ATTACK")) CFG.MIN_ARMY_REQUIRED_TO_ATTACK = Integer.parseInt(m.get("MIN_ARMY_REQUIRED_TO_ATTACK"));
            if (m.containsKey("PROPOSE_ALLIANCE_CHANCE_100")) CFG.PROPOSE_ALLIANCE_CHANCE_100 = Integer.parseInt(m.get("PROPOSE_ALLIANCE_CHANCE_100"));
            if (m.containsKey("MAX_PROVINCES_FOR_ALLIANCE_PROPOSAL")) CFG.MAX_PROVINCES_FOR_ALLIANCE_PROPOSAL = Integer.parseInt(m.get("MAX_PROVINCES_FOR_ALLIANCE_PROPOSAL"));
            if (m.containsKey("CAPITULATION")) CFG.CAPITULATION = Float.parseFloat(m.get("CAPITULATION"));
            if (m.containsKey("AI_UNIONS_ENABLED")) CFG.AI_UNIONS_ENABLED = Boolean.parseBoolean(m.get("AI_UNIONS_ENABLED"));
            if (m.containsKey("AI_CONQUER_VASSALS")) CFG.AI_CONQUER_VASSALS = Boolean.parseBoolean(m.get("AI_CONQUER_VASSALS"));
            if (m.containsKey("AI_CONQUER_OWN_VASSALS_IF_OVER")) CFG.AI_CONQUER_OWN_VASSALS_IF_OVER = Integer.parseInt(m.get("AI_CONQUER_OWN_VASSALS_IF_OVER"));
            if (m.containsKey("TECHNOLOGY_LEVEL_BONUS_ARMY_DEFENSE")) CFG.TECHNOLOGY_LEVEL_BONUS_ARMY_DEFENSE = Integer.parseInt(m.get("TECHNOLOGY_LEVEL_BONUS_ARMY_DEFENSE"));
            if (m.containsKey("TECHNOLOGY_LEVEL_BONUS_ARMY_ATTACK")) CFG.TECHNOLOGY_LEVEL_BONUS_ARMY_ATTACK = Integer.parseInt(m.get("TECHNOLOGY_LEVEL_BONUS_ARMY_ATTACK"));
            if (m.containsKey("AI_VASSALS_CAN_DECLARE_WARS")) CFG.AI_VASSALS_CAN_DECLARE_WARS = Boolean.parseBoolean(m.get("AI_VASSALS_CAN_DECLARE_WARS"));
            if (m.containsKey("POPULATION_GROWTH_RATE")) CFG.POPULATION_GROWTH_RATE = Float.parseFloat(m.get("POPULATION_GROWTH_RATE"));
            if (m.containsKey("ECONOMY_GROWTH_RATE")) CFG.ECONOMY_GROWTH_RATE = Float.parseFloat(m.get("ECONOMY_GROWTH_RATE"));
            if (m.containsKey("MOVEMENT_POINTS_EXTRA")) CFG.MOVEMENT_POINTS_EXTRA = Integer.parseInt(m.get("MOVEMENT_POINTS_EXTRA"));
            if (m.containsKey("MOVEMENT_POINTS_MAX_MODIFIER")) CFG.MOVEMENT_POINTS_MAX_MODIFIER = Float.parseFloat(m.get("MOVEMENT_POINTS_MAX_MODIFIER"));
            if (m.containsKey("DIPLOMACY_POINTS_EXTRA")) CFG.DIPLOMACY_POINTS_EXTRA = Integer.parseInt(m.get("DIPLOMACY_POINTS_EXTRA"));
            if (m.containsKey("SANDBOX_MODE_AI")) CFG.SANDBOX_MODE_AI = Boolean.parseBoolean(m.get("SANDBOX_MODE_AI"));
            if (m.containsKey("BUILD_NUKES_EXTRA_COST")) CFG.BUILD_NUKES_EXTRA_COST = Integer.parseInt(m.get("BUILD_NUKES_EXTRA_COST"));
            if (m.containsKey("PLUNDER_MODIFIER")) CFG.PLUNDER_MODIFIER = Float.parseFloat(m.get("PLUNDER_MODIFIER"));
            if (m.containsKey("AI_PLUNDER_ENABLED")) CFG.AI_PLUNDER_ENABLED = Boolean.parseBoolean(m.get("AI_PLUNDER_ENABLED"));
            if (m.containsKey("WAR_CANT_BE_DECLARED_IN_FIRST_X_TURNS")) CFG.WAR_CANT_BE_DECLARED_IN_FIRST_X_TURNS = Integer.parseInt(m.get("WAR_CANT_BE_DECLARED_IN_FIRST_X_TURNS"));
            if (m.containsKey("PEACE_TREATY_VICTORY_POINTS_MODIFIER")) CFG.PEACE_TREATY_VICTORY_POINTS_MODIFIER = Float.parseFloat(m.get("PEACE_TREATY_VICTORY_POINTS_MODIFIER"));
            if (m.containsKey("NUKES_REQUIRED_TECH_LVL")) CFG.NUKES_REQUIRED_TECH_LVL = Float.parseFloat(m.get("NUKES_REQUIRED_TECH_LVL"));
            if (m.containsKey("ASSIMILATION_SPEED_MODIFIER")) CFG.ASSIMILATION_SPEED_MODIFIER = Float.parseFloat(m.get("ASSIMILATION_SPEED_MODIFIER"));
            if (m.containsKey("ASSIMILATION_COST_MODIFIER")) CFG.ASSIMILATION_COST_MODIFIER = Float.parseFloat(m.get("ASSIMILATION_COST_MODIFIER"));
            if (m.containsKey("VASSALS_CAN_DECLARE_INDEPENDENCE")) CFG.VASSALS_CAN_DECLARE_INDEPENDENCE = Boolean.parseBoolean(m.get("VASSALS_CAN_DECLARE_INDEPENDENCE"));
            if (m.containsKey("NUKES_MIN_YEAR_ENABLED")) CFG.NUKES_MIN_YEAR_ENABLED = Boolean.parseBoolean(m.get("NUKES_MIN_YEAR_ENABLED"));
            if (m.containsKey("COLONIZATION_AUTO_EXPAND_CHANCE")) CFG.COLONIZATION_AUTO_EXPAND_CHANCE = Integer.parseInt(m.get("COLONIZATION_AUTO_EXPAND_CHANCE"));
            if (m.containsKey("GET_SPY_MESSAGE_ABOUT_AI_PREPARING_FOR_WAR_CHANCE_1000")) CFG.GET_SPY_MESSAGE_ABOUT_AI_PREPARING_FOR_WAR_CHANCE_1000 = Integer.parseInt(m.get("GET_SPY_MESSAGE_ABOUT_AI_PREPARING_FOR_WAR_CHANCE_1000"));
            if (m.containsKey("LEADERS_CAN_DIE")) CFG.LEADERS_CAN_DIE = Boolean.parseBoolean(m.get("LEADERS_CAN_DIE"));
            if (m.containsKey("INGAME_WORLD_EDITOR")) CFG.INGAME_WORLD_EDITOR = Boolean.parseBoolean(m.get("INGAME_WORLD_EDITOR"));
            if (m.containsKey("NUKES_TOP_CIVS")) CFG.NUKES_TOP_CIVS = Integer.parseInt(m.get("NUKES_TOP_CIVS"));
            if (m.containsKey("DISABLE_DISEASES")) CFG.DISABLE_DISEASES = Boolean.parseBoolean(m.get("DISABLE_DISEASES"));

            if (showToast && CFG.toastM != null && CFG.lang != null) {
                boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                String msg = isUkr
                        ? "Пресет нової гри завантажено! (Агресивність: " + Math.round(GameCalendar.AI_AGGRESSIVENESS * 100.0f) + "%)"
                        : "New Game Preset loaded! (AI Aggressiveness: " + Math.round(GameCalendar.AI_AGGRESSIVENESS * 100.0f) + "%)";
                CFG.toastM.addM(msg, CFG.COLOR_POSITIVE);
                CFG.toastM.setTimeInView(3500);
                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }
}
