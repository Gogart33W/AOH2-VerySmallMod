package age.of.civilizations2.jakowski.lukasz.Menus.Options;

import age.of.civilizations2.jakowski.lukasz.Button.Classic.Button_Classic;
import age.of.civilizations2.jakowski.lukasz.Button.MenuElemUI;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.IMGManager;
import age.of.civilizations2.jakowski.lukasz.Images;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.MenuManager;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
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
                        ? "Шаблон налаштувань нової гри збережено! (Агресивність: " + Math.round(GameCalendar.AI_AGGRESSIVENESS * 100.0f) + "%)"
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
                try {
                    GameCalendar.AI_AGGRESSIVENESS = Float.parseFloat(m.get("AI_AGGRESSIVENESS"));
                    GameCalendar.AI_AGGRESSIVENESS_DEFAULT = GameCalendar.AI_AGGRESSIVENESS;
                } catch (Exception ignored) {}
            }
            if (m.containsKey("GAME_SPEED")) try { GameCalendar.GAME_SPEED = Float.parseFloat(m.get("GAME_SPEED")); } catch (Exception ignored) {}
            if (m.containsKey("ENABLE_COLONIZATION")) try { GameCalendar.ENABLE_COLONIZATION = Boolean.parseBoolean(m.get("ENABLE_COLONIZATION")); } catch (Exception ignored) {}
            if (m.containsKey("ENABLE_COLONIZATION_NEUTRAL_PROVINCES")) try { GameCalendar.ENABLE_COLONIZATION_NEUTRAL_PROVINCES = Boolean.parseBoolean(m.get("ENABLE_COLONIZATION_NEUTRAL_PROVINCES")); } catch (Exception ignored) {}

            if (m.containsKey("DIFFICULTY")) try { CFG.DIFFICULTY = Integer.parseInt(m.get("DIFFICULTY")); } catch (Exception ignored) {}
            if (m.containsKey("FOG_OF_WAR")) try { CFG.FOG_OF_WAR = Integer.parseInt(m.get("FOG_OF_WAR")); } catch (Exception ignored) {}
            if (m.containsKey("FILL_THE_MAP")) try { CFG.FILL_THE_MAP = Boolean.parseBoolean(m.get("FILL_THE_MAP")); } catch (Exception ignored) {}
            if (m.containsKey("RANDOM_PLACEMENT")) try { CFG.RANDOM_PLACEMENT = Boolean.parseBoolean(m.get("RANDOM_PLACEMENT")); } catch (Exception ignored) {}
            if (m.containsKey("RANDOM_FILL")) try { CFG.RANDOM_FILL = Boolean.parseBoolean(m.get("RANDOM_FILL")); } catch (Exception ignored) {}
            if (m.containsKey("SANDBOX_MODE")) try { CFG.SANDBOX_MODE = Boolean.parseBoolean(m.get("SANDBOX_MODE")); } catch (Exception ignored) {}
            if (m.containsKey("TOTAL_WARMODE")) try { CFG.TOTAL_WARMODE = Boolean.parseBoolean(m.get("TOTAL_WARMODE")); } catch (Exception ignored) {}
            if (m.containsKey("REBELS_POWER")) try { CFG.REBELS_POWER = Float.parseFloat(m.get("REBELS_POWER")); } catch (Exception ignored) {}
            if (m.containsKey("AGE_OF_CHAOS_MODE")) try { CFG.AGE_OF_CHAOS_MODE = Boolean.parseBoolean(m.get("AGE_OF_CHAOS_MODE")); } catch (Exception ignored) {}
            if (m.containsKey("AGE_OF_CHAOS_TURNS")) try { CFG.AGE_OF_CHAOS_TURNS = Integer.parseInt(m.get("AGE_OF_CHAOS_TURNS")); } catch (Exception ignored) {}
            if (m.containsKey("ARMY_RETREAT")) try { CFG.ARMY_RETREAT = Float.parseFloat(m.get("ARMY_RETREAT")); } catch (Exception ignored) {}
            if (m.containsKey("USE_NEW_DECLARE_WAR_SYSTEM")) try { CFG.USE_NEW_DECLARE_WAR_SYSTEM = Boolean.parseBoolean(m.get("USE_NEW_DECLARE_WAR_SYSTEM")); } catch (Exception ignored) {}
            if (m.containsKey("USE_OLD_DECLARE_WAR_CHANGE_100")) try { CFG.USE_OLD_DECLARE_WAR_CHANGE_100 = Integer.parseInt(m.get("USE_OLD_DECLARE_WAR_CHANGE_100")); } catch (Exception ignored) {}
            if (m.containsKey("ENABLE_NUKES")) try { CFG.ENABLE_NUKES = Boolean.parseBoolean(m.get("ENABLE_NUKES")); } catch (Exception ignored) {}
            if (m.containsKey("MIN_ARMY_REQUIRED_TO_ATTACK")) try { CFG.MIN_ARMY_REQUIRED_TO_ATTACK = Integer.parseInt(m.get("MIN_ARMY_REQUIRED_TO_ATTACK")); } catch (Exception ignored) {}
            if (m.containsKey("PROPOSE_ALLIANCE_CHANCE_100")) try { CFG.PROPOSE_ALLIANCE_CHANCE_100 = Integer.parseInt(m.get("PROPOSE_ALLIANCE_CHANCE_100")); } catch (Exception ignored) {}
            if (m.containsKey("MAX_PROVINCES_FOR_ALLIANCE_PROPOSAL")) try { CFG.MAX_PROVINCES_FOR_ALLIANCE_PROPOSAL = Integer.parseInt(m.get("MAX_PROVINCES_FOR_ALLIANCE_PROPOSAL")); } catch (Exception ignored) {}
            if (m.containsKey("CAPITULATION")) try { CFG.CAPITULATION = Float.parseFloat(m.get("CAPITULATION")); } catch (Exception ignored) {}
            if (m.containsKey("AI_UNIONS_ENABLED")) try { CFG.AI_UNIONS_ENABLED = Boolean.parseBoolean(m.get("AI_UNIONS_ENABLED")); } catch (Exception ignored) {}
            if (m.containsKey("AI_CONQUER_VASSALS")) try { CFG.AI_CONQUER_VASSALS = Boolean.parseBoolean(m.get("AI_CONQUER_VASSALS")); } catch (Exception ignored) {}
            if (m.containsKey("AI_CONQUER_OWN_VASSALS_IF_OVER")) try { CFG.AI_CONQUER_OWN_VASSALS_IF_OVER = Integer.parseInt(m.get("AI_CONQUER_OWN_VASSALS_IF_OVER")); } catch (Exception ignored) {}
            if (m.containsKey("TECHNOLOGY_LEVEL_BONUS_ARMY_DEFENSE")) try { CFG.TECHNOLOGY_LEVEL_BONUS_ARMY_DEFENSE = Integer.parseInt(m.get("TECHNOLOGY_LEVEL_BONUS_ARMY_DEFENSE")); } catch (Exception ignored) {}
            if (m.containsKey("TECHNOLOGY_LEVEL_BONUS_ARMY_ATTACK")) try { CFG.TECHNOLOGY_LEVEL_BONUS_ARMY_ATTACK = Integer.parseInt(m.get("TECHNOLOGY_LEVEL_BONUS_ARMY_ATTACK")); } catch (Exception ignored) {}
            if (m.containsKey("AI_VASSALS_CAN_DECLARE_WARS")) try { CFG.AI_VASSALS_CAN_DECLARE_WARS = Boolean.parseBoolean(m.get("AI_VASSALS_CAN_DECLARE_WARS")); } catch (Exception ignored) {}
            if (m.containsKey("POPULATION_GROWTH_RATE")) try { CFG.POPULATION_GROWTH_RATE = Float.parseFloat(m.get("POPULATION_GROWTH_RATE")); } catch (Exception ignored) {}
            if (m.containsKey("ECONOMY_GROWTH_RATE")) try { CFG.ECONOMY_GROWTH_RATE = Float.parseFloat(m.get("ECONOMY_GROWTH_RATE")); } catch (Exception ignored) {}
            if (m.containsKey("MOVEMENT_POINTS_EXTRA")) try { CFG.MOVEMENT_POINTS_EXTRA = Integer.parseInt(m.get("MOVEMENT_POINTS_EXTRA")); } catch (Exception ignored) {}
            if (m.containsKey("MOVEMENT_POINTS_MAX_MODIFIER")) try { CFG.MOVEMENT_POINTS_MAX_MODIFIER = Float.parseFloat(m.get("MOVEMENT_POINTS_MAX_MODIFIER")); } catch (Exception ignored) {}
            if (m.containsKey("DIPLOMACY_POINTS_EXTRA")) try { CFG.DIPLOMACY_POINTS_EXTRA = Integer.parseInt(m.get("DIPLOMACY_POINTS_EXTRA")); } catch (Exception ignored) {}
            if (m.containsKey("SANDBOX_MODE_AI")) try { CFG.SANDBOX_MODE_AI = Boolean.parseBoolean(m.get("SANDBOX_MODE_AI")); } catch (Exception ignored) {}
            if (m.containsKey("BUILD_NUKES_EXTRA_COST")) try { CFG.BUILD_NUKES_EXTRA_COST = Integer.parseInt(m.get("BUILD_NUKES_EXTRA_COST")); } catch (Exception ignored) {}
            if (m.containsKey("PLUNDER_MODIFIER")) try { CFG.PLUNDER_MODIFIER = Float.parseFloat(m.get("PLUNDER_MODIFIER")); } catch (Exception ignored) {}
            if (m.containsKey("AI_PLUNDER_ENABLED")) try { CFG.AI_PLUNDER_ENABLED = Boolean.parseBoolean(m.get("AI_PLUNDER_ENABLED")); } catch (Exception ignored) {}
            if (m.containsKey("WAR_CANT_BE_DECLARED_IN_FIRST_X_TURNS")) try { CFG.WAR_CANT_BE_DECLARED_IN_FIRST_X_TURNS = Integer.parseInt(m.get("WAR_CANT_BE_DECLARED_IN_FIRST_X_TURNS")); } catch (Exception ignored) {}
            if (m.containsKey("PEACE_TREATY_VICTORY_POINTS_MODIFIER")) try { CFG.PEACE_TREATY_VICTORY_POINTS_MODIFIER = Float.parseFloat(m.get("PEACE_TREATY_VICTORY_POINTS_MODIFIER")); } catch (Exception ignored) {}
            if (m.containsKey("NUKES_REQUIRED_TECH_LVL")) try { CFG.NUKES_REQUIRED_TECH_LVL = Float.parseFloat(m.get("NUKES_REQUIRED_TECH_LVL")); } catch (Exception ignored) {}
            if (m.containsKey("ASSIMILATION_SPEED_MODIFIER")) try { CFG.ASSIMILATION_SPEED_MODIFIER = Float.parseFloat(m.get("ASSIMILATION_SPEED_MODIFIER")); } catch (Exception ignored) {}
            if (m.containsKey("ASSIMILATION_COST_MODIFIER")) try { CFG.ASSIMILATION_COST_MODIFIER = Float.parseFloat(m.get("ASSIMILATION_COST_MODIFIER")); } catch (Exception ignored) {}
            if (m.containsKey("VASSALS_CAN_DECLARE_INDEPENDENCE")) try { CFG.VASSALS_CAN_DECLARE_INDEPENDENCE = Boolean.parseBoolean(m.get("VASSALS_CAN_DECLARE_INDEPENDENCE")); } catch (Exception ignored) {}
            if (m.containsKey("NUKES_MIN_YEAR_ENABLED")) try { CFG.NUKES_MIN_YEAR_ENABLED = Boolean.parseBoolean(m.get("NUKES_MIN_YEAR_ENABLED")); } catch (Exception ignored) {}
            if (m.containsKey("COLONIZATION_AUTO_EXPAND_CHANCE")) try { CFG.COLONIZATION_AUTO_EXPAND_CHANCE = Integer.parseInt(m.get("COLONIZATION_AUTO_EXPAND_CHANCE")); } catch (Exception ignored) {}
            if (m.containsKey("GET_SPY_MESSAGE_ABOUT_AI_PREPARING_FOR_WAR_CHANCE_1000")) try { CFG.GET_SPY_MESSAGE_ABOUT_AI_PREPARING_FOR_WAR_CHANCE_1000 = Integer.parseInt(m.get("GET_SPY_MESSAGE_ABOUT_AI_PREPARING_FOR_WAR_CHANCE_1000")); } catch (Exception ignored) {}
            if (m.containsKey("LEADERS_CAN_DIE")) try { CFG.LEADERS_CAN_DIE = Boolean.parseBoolean(m.get("LEADERS_CAN_DIE")); } catch (Exception ignored) {}
            if (m.containsKey("INGAME_WORLD_EDITOR")) try { CFG.INGAME_WORLD_EDITOR = Boolean.parseBoolean(m.get("INGAME_WORLD_EDITOR")); } catch (Exception ignored) {}
            if (m.containsKey("NUKES_TOP_CIVS")) try { CFG.NUKES_TOP_CIVS = Integer.parseInt(m.get("NUKES_TOP_CIVS")); } catch (Exception ignored) {}
            if (m.containsKey("DISABLE_DISEASES")) try { CFG.DISABLE_DISEASES = Boolean.parseBoolean(m.get("DISABLE_DISEASES")); } catch (Exception ignored) {}

            if (showToast && CFG.toastM != null && CFG.lang != null) {
                boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                String msg = isUkr
                        ? "Шаблон нової гри завантажено! (Агресивність: " + Math.round(GameCalendar.AI_AGGRESSIVENESS * 100.0f) + "%)"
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

    private static boolean presetAppliedOnFirstOpen = false;
    private static Menu lastPatchedMenu = null;
    private static int lastSaveBtnID = -1;
    private static int lastLoadBtnID = -1;

    public static void onNewGameOptionsVisible(Menu menu, boolean visible) {
        if (!visible) return;
        onNewGameOptionsVisible(menu);
    }

    public static void onNewGameOptionsVisible(Menu menu) {
        if (menu == null) return;
        try {
            if (!presetAppliedOnFirstOpen && hasPreset()) {
                presetAppliedOnFirstOpen = true;
                if (loadPreset(false)) {
                    if (rebuildCreateNewGameOptions()) {
                        return;
                    }
                }
            }

            if (menu == lastPatchedMenu && lastSaveBtnID >= 0 && lastSaveBtnID < menu.getMenuElemsSize()) {
                return;
            }

            boolean isUkr = CFG.lang != null && "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
            int elemsSize = menu.getMenuElemsSize();
            int startY = CFG.PADD * 2;
            int btnX = CFG.PADD;
            int btnW = Math.max(120, menu.getWidthM() - CFG.PADD * 2);
            if (elemsSize > 0) {
                MenuElemUI last = menu.getMenuElem(elemsSize - 1);
                startY = last.getPosY() + last.getHeightE() + CFG.PADD * 2;
                btnX = Math.max(CFG.PADD, last.getPosXE());
                btnW = Math.max(120, last.getWidthE());
            }
            int btnH = Math.max(CFG.BUTTON_H * 4 / 5, CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 4);
            int gap = CFG.PADD;
            int halfW = (btnW - gap) / 2;

            String saveTxt = isUkr ? "Зберегти пресет" : "Save Preset";
            String loadTxt = isUkr ? "Завантажити пресет" : "Load Preset";

            MenuElemUI saveBtn = new PresetActionButton(saveTxt, btnX, startY, halfW, btnH, new Color(0.16f, 0.36f, 0.22f, 0.96f), CFG.COLOR_POSITIVE);
            MenuElemUI loadBtn = new PresetActionButton(loadTxt, btnX + halfW + gap, startY, btnW - halfW - gap, btnH, new Color(0.16f, 0.26f, 0.42f, 0.96f), CFG.COLOR_GOLD);

            menu.menuElem.add(saveBtn);
            lastSaveBtnID = menu.menuElem.size() - 1;
            menu.menuElem.add(loadBtn);
            lastLoadBtnID = menu.menuElem.size() - 1;
            lastPatchedMenu = menu;
            menu.updateScrollable();
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
        }
    }

    public static boolean handleNewGameOptionsClick(Menu menu, int iID) {
        if (menu == null || menu != lastPatchedMenu) return false;
        if (iID == lastSaveBtnID) {
            savePreset(true);
            return true;
        }
        if (iID == lastLoadBtnID) {
            if (loadPreset(true)) {
                rebuildCreateNewGameOptions();
            } else if (CFG.toastM != null && CFG.lang != null) {
                boolean isUkr = "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
                CFG.toastM.addM(isUkr ? "Збереженого пресету ще немає!" : "No saved preset found yet!", CFG.COLOR_NEGATIVE_2);
                CFG.toastM.setTimeInView(3000);
            }
            return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    public static boolean rebuildCreateNewGameOptions() {
        try {
            if (CFG.menus == null) return false;
            Field fMenus = MenuManager.class.getDeclaredField("menus");
            fMenus.setAccessible(true);
            List<List<Menu>> allMenus = (List<List<Menu>>) fMenus.get(CFG.menus);
            int viewID = CFG.menus.getFromViewID();
            if (allMenus == null || viewID < 0 || viewID >= allMenus.size()) return false;
            int idx = CFG.menus.CREATE_NEW_GAME_OPTIONS;
            List<Menu> viewList = allMenus.get(viewID);
            if (viewList == null || idx < 0 || idx >= viewList.size()) return false;

            Menu_CreateNewGame_Options2 fresh = new Menu_CreateNewGame_Options2();
            viewList.set(idx, fresh);
            lastPatchedMenu = null;
            lastSaveBtnID = -1;
            lastLoadBtnID = -1;
            fresh.setVisibleM(true);
            return true;
        } catch (Exception ex) {
            CFG.exceptionStack(ex);
            return false;
        }
    }

    private static class PresetActionButton extends Button_Classic {
        private final Color bgColor;
        private final Color borderColor;

        PresetActionButton(String text, int x, int y, int w, int h, Color bgColor, Color borderColor) {
            super(text, CFG.FONT_BOLD_SMALL, x, y, w, h, true);
            this.bgColor = bgColor;
            this.borderColor = borderColor;
        }

        @Override
        public void drawButtonBGE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive) {
            int x = this.getPosXE() + iTranslateX;
            int y = this.getPosY() + iTranslateY;
            int w = this.getWidthE();
            int h = this.getHeightE();
            if (isActive) {
                oSB.setColor(new Color(Math.min(1f, bgColor.r + 0.08f), Math.min(1f, bgColor.g + 0.08f), Math.min(1f, bgColor.b + 0.08f), 0.98f));
            } else {
                oSB.setColor(bgColor);
            }
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, h);
            oSB.setColor(borderColor);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, 1);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y + h - 1, w, 1);
            oSB.setColor(Color.WHITE);
        }
    }
}
