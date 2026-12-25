package age.of.civilizations2.jakowski.lukasz.Menus.Options;

import age.of.civilizations2.jakowski.lukasz.Button.Classic.Button_Classic;
import age.of.civilizations2.jakowski.lukasz.Button.MenuElemUI;
import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.GameCalendar;
import age.of.civilizations2.jakowski.lukasz.IMGManager;
import age.of.civilizations2.jakowski.lukasz.Images;
import age.of.civilizations2.jakowski.lukasz.Menu;
import age.of.civilizations2.jakowski.lukasz.MenuManager;
import age.of.civilizations2.jakowski.lukasz.Renderer;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import age.of.civilizations2.jakowski.lukasz.Title.TitleM_TextSmall;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Menu_InGame_GameSettings - налаштування всіх параметрів партії безпосередньо під час гри
 * (складність, туман війни, швидкість, агресивність ШІ, повстанці, Ера Хаосу, ядерна зброя,
 * дипломатія, васали, колонізація, пресети).
 */
public class Menu_InGame_GameSettings extends Menu {
    private static Menu_InGame_GameSettings instance = null;
    private static int menuID = -1;

    public static void open() {
        try {
            if (CFG.menus == null) return;
            boolean needsRegister = (instance == null || menuID < 0);
            if (instance == null) {
                instance = new Menu_InGame_GameSettings();
            }
            try {
                Field fMenus = MenuManager.class.getDeclaredField("menus");
                fMenus.setAccessible(true);
                @SuppressWarnings("unchecked")
                List<List<Menu>> allM = (List<List<Menu>>) fMenus.get(CFG.menus);
                if (allM != null && CFG.menus.IN_GAME_MENU >= 0 && CFG.menus.IN_GAME_MENU < allM.size()) {
                    List<Menu> viewMenus = allM.get(CFG.menus.IN_GAME_MENU);
                    if (menuID < 0 || menuID >= viewMenus.size() || viewMenus.get(menuID) != instance) {
                        needsRegister = true;
                    }
                }
            } catch (Throwable ignored) {
            }
            if (needsRegister) {
                menuID = CFG.menus.addNewMenuToViewID(CFG.menus.IN_GAME_MENU, instance);
            }
            instance.rebuild();
            instance.setVisibleM(true);
            if (menuID >= 0) {
                CFG.menus.setOrderOfMenuID(menuID);
            }
        } catch (Throwable ex) {
            CFG.exceptionStack(ex);
        }
    }

    public static void close() {
        if (instance != null) {
            instance.setVisibleM(false);
        }
    }

    public static boolean isOpen() {
        return instance != null && instance.getVisibleM();
    }

    public Menu_InGame_GameSettings() {
        this.rebuild();
        super.setVisibleM(false);
    }

    public void rebuild() {
        final boolean isUkr = CFG.lang != null && "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
        int gw = Math.max(800, CFG.GAMEWIDTH);
        int gh = Math.max(600, CFG.GAMEHEIGHT);
        int menuW = Math.min(gw - CFG.PADD * 8, Math.max(520, (int) (CFG.CIV_INFO_MENU_WIDTH * 1.9f)));
        int titleH = Math.max(CFG.BUTTON_H * 3 / 4, CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 4);
        int rowH = Math.max(CFG.BUTTON_H * 7 / 10, CFG.TEXT_HEIGHT_DEFAULT + CFG.PADD * 4);
        int maxMenuH = Math.min(gh - titleH - CFG.BUTTON_H, Math.max(360, (int) (gh * 0.78f)));
        int pad = CFG.PADD;
        int innerW = menuW - pad * 2;
        int stepBtnW = Math.max(rowH, CFG.BUTTON_W * 2 / 3);

        List<MenuElemUI> elems = new ArrayList<MenuElemUI>();
        int y = pad;

        // Верхня панель: Зберегти пресет / Завантажити пресет / Закрити
        int topBtnW = (innerW - pad * 2) / 3;
        elems.add(new SettingButton(isUkr ? "Зберегти пресет" : "Save Preset", pad, y, topBtnW, rowH,
                new Color(0.16f, 0.36f, 0.22f, 0.96f), CFG.COLOR_POSITIVE) {
            @Override
            public void actionElem(int iID) {
                NewGamePresetManager.savePreset(true);
                rebuild();
            }
        });
        elems.add(new SettingButton(isUkr ? "Завантажити пресет" : "Load Preset", pad * 2 + topBtnW, y, topBtnW, rowH,
                new Color(0.16f, 0.26f, 0.42f, 0.96f), CFG.COLOR_GOLD) {
            @Override
            public void actionElem(int iID) {
                if (NewGamePresetManager.loadPreset(true)) {
                    rebuild();
                } else {
                    CFG.toastM.addM(isUkr ? "Збереженого пресету ще немає!" : "No saved preset found!", CFG.COLOR_NEGATIVE_2);
                    CFG.toastM.setTimeInView(3000);
                }
            }
        });
        elems.add(new SettingButton(isUkr ? "✕ Закрити" : "✕ Close", pad * 3 + topBtnW * 2, y, innerW - topBtnW * 2 - pad * 2, rowH,
                new Color(0.38f, 0.16f, 0.18f, 0.96f), CFG.COLOR_NEGATIVE_2) {
            @Override
            public void actionElem(int iID) {
                close();
                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
            }
        });
        y += rowH + pad * 2;

        // 1. Складність
        String[] diffNamesUkr = { "Новачок", "Звичайна", "Важка", "Дуже важка", "Божевільна" };
        String[] diffNamesEn = { "Beginner", "Normal", "Hard", "Very Hard", "Insane" };
        int dIdx = Math.max(0, Math.min(4, CFG.DIFFICULTY));
        addCycleRow(elems, pad, y, innerW, rowH,
                (isUkr ? "Складність: " : "Difficulty: ") + (isUkr ? diffNamesUkr[dIdx] : diffNamesEn[dIdx]),
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.DIFFICULTY = (CFG.DIFFICULTY + 1) % 5;
                    }
                });
        y += rowH + pad;

        // 2. Туман війни
        String fogStr;
        if (CFG.FOG_OF_WAR == 0) fogStr = isUkr ? "Вимкнено" : "Off";
        else if (CFG.FOG_OF_WAR == 1) fogStr = isUkr ? "Класичний" : "Classic";
        else fogStr = isUkr ? "Дослідження" : "Discovery";
        addCycleRow(elems, pad, y, innerW, rowH,
                (isUkr ? "Туман війни: " : "Fog of War: ") + fogStr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.FOG_OF_WAR = (CFG.FOG_OF_WAR + 1) % 3;
                    }
                });
        y += rowH + pad;

        // 3. Швидкість гри
        y = addStepperRow(elems, pad, y, innerW, rowH, stepBtnW,
                (isUkr ? "Швидкість гри: " : "Game Speed: ") + Math.round(GameCalendar.GAME_SPEED * 100.0f) + "%",
                new Runnable() {
                    @Override
                    public void run() {
                        GameCalendar.GAME_SPEED = Math.max(0.25f, Math.round((GameCalendar.GAME_SPEED - 0.25f) * 100.0f) / 100.0f);
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        GameCalendar.GAME_SPEED = Math.min(3.0f, Math.round((GameCalendar.GAME_SPEED + 0.25f) * 100.0f) / 100.0f);
                    }
                });

        // 4. Агресивність ШІ
        y = addStepperRow(elems, pad, y, innerW, rowH, stepBtnW,
                (isUkr ? "Агресивність ШІ: " : "AI Aggressiveness: ") + Math.round(GameCalendar.AI_AGGRESSIVENESS * 100.0f) + "%",
                new Runnable() {
                    @Override
                    public void run() {
                        GameCalendar.AI_AGGRESSIVENESS = Math.max(0.0f, Math.round((GameCalendar.AI_AGGRESSIVENESS - 0.25f) * 100.0f) / 100.0f);
                        GameCalendar.AI_AGGRESSIVENESS_DEFAULT = GameCalendar.AI_AGGRESSIVENESS;
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        GameCalendar.AI_AGGRESSIVENESS = Math.min(4.0f, Math.round((GameCalendar.AI_AGGRESSIVENESS + 0.25f) * 100.0f) / 100.0f);
                        GameCalendar.AI_AGGRESSIVENESS_DEFAULT = GameCalendar.AI_AGGRESSIVENESS;
                    }
                });

        // 5. Сила повстанців
        y = addStepperRow(elems, pad, y, innerW, rowH, stepBtnW,
                (isUkr ? "Сила повстанців: " : "Rebels Power: ") + Math.round(CFG.REBELS_POWER * 100.0f) + "%",
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.REBELS_POWER = Math.max(0.0f, Math.round((CFG.REBELS_POWER - 0.25f) * 100.0f) / 100.0f);
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.REBELS_POWER = Math.min(3.0f, Math.round((CFG.REBELS_POWER + 0.25f) * 100.0f) / 100.0f);
                    }
                });

        // 6. Ера Хаосу
        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Ера Хаосу" : "Age of Chaos", CFG.AGE_OF_CHAOS_MODE, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.AGE_OF_CHAOS_MODE = !CFG.AGE_OF_CHAOS_MODE;
                    }
                });

        // 7. Ера Хаосу: Ходи
        y = addStepperRow(elems, pad, y, innerW, rowH, stepBtnW,
                (isUkr ? "Ера Хаосу (ходи): " : "Age of Chaos (turns): ") + CFG.AGE_OF_CHAOS_TURNS,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.AGE_OF_CHAOS_TURNS = Math.max(10, CFG.AGE_OF_CHAOS_TURNS - 25);
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.AGE_OF_CHAOS_TURNS = Math.min(500, CFG.AGE_OF_CHAOS_TURNS + 25);
                    }
                });

        // 8. Відступ армії
        y = addStepperRow(elems, pad, y, innerW, rowH, stepBtnW,
                (isUkr ? "Відступ армії: " : "Army Retreat: ") + Math.round(CFG.ARMY_RETREAT * 100.0f) + "%",
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.ARMY_RETREAT = Math.max(0.0f, Math.round((CFG.ARMY_RETREAT - 0.10f) * 100.0f) / 100.0f);
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.ARMY_RETREAT = Math.min(1.0f, Math.round((CFG.ARMY_RETREAT + 0.10f) * 100.0f) / 100.0f);
                    }
                });

        // 9. Капітуляція
        y = addStepperRow(elems, pad, y, innerW, rowH, stepBtnW,
                (isUkr ? "Капітуляція: " : "Capitulation: ") + Math.round(CFG.CAPITULATION * 100.0f) + "%",
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.CAPITULATION = Math.max(0.0f, Math.round((CFG.CAPITULATION - 0.10f) * 100.0f) / 100.0f);
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.CAPITULATION = Math.min(1.0f, Math.round((CFG.CAPITULATION + 0.10f) * 100.0f) / 100.0f);
                    }
                });

        // 10. Перемикачі війни, ядерної зброї, дипломатії, васалів, колонізації
        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Ядерна зброя" : "Enable Nukes", CFG.ENABLE_NUKES, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.ENABLE_NUKES = !CFG.ENABLE_NUKES;
                    }
                });
        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Нова система оголошення війни" : "New Declare War System", CFG.USE_NEW_DECLARE_WAR_SYSTEM, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.USE_NEW_DECLARE_WAR_SYSTEM = !CFG.USE_NEW_DECLARE_WAR_SYSTEM;
                    }
                });
        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Тотальна війна" : "Total War Mode", CFG.TOTAL_WARMODE, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.TOTAL_WARMODE = !CFG.TOTAL_WARMODE;
                    }
                });
        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Колонізація" : "Colonization", GameCalendar.ENABLE_COLONIZATION, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        GameCalendar.ENABLE_COLONIZATION = !GameCalendar.ENABLE_COLONIZATION;
                    }
                });
        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Колонізація нейтральних" : "Colonize Neutral Provinces", GameCalendar.ENABLE_COLONIZATION_NEUTRAL_PROVINCES, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        GameCalendar.ENABLE_COLONIZATION_NEUTRAL_PROVINCES = !GameCalendar.ENABLE_COLONIZATION_NEUTRAL_PROVINCES;
                    }
                });
        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Васали оголошують війни" : "Vassals Can Declare Wars", CFG.AI_VASSALS_CAN_DECLARE_WARS, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.AI_VASSALS_CAN_DECLARE_WARS = !CFG.AI_VASSALS_CAN_DECLARE_WARS;
                    }
                });
        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Васали проголошують незалежність" : "Vassals Declare Independence", CFG.VASSALS_CAN_DECLARE_INDEPENDENCE, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.VASSALS_CAN_DECLARE_INDEPENDENCE = !CFG.VASSALS_CAN_DECLARE_INDEPENDENCE;
                    }
                });
        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Унії ШІ" : "AI Unions", CFG.AI_UNIONS_ENABLED, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.AI_UNIONS_ENABLED = !CFG.AI_UNIONS_ENABLED;
                    }
                });
        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "ШІ завойовує васалів" : "AI Conquers Vassals", CFG.AI_CONQUER_VASSALS, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.AI_CONQUER_VASSALS = !CFG.AI_CONQUER_VASSALS;
                    }
                });

        // Економіка, населення, асиміляція
        y = addStepperRow(elems, pad, y, innerW, rowH, stepBtnW,
                (isUkr ? "Ріст населення: " : "Population Growth: ") + Math.round(CFG.POPULATION_GROWTH_RATE * 100.0f) + "%",
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.POPULATION_GROWTH_RATE = Math.max(0.25f, Math.round((CFG.POPULATION_GROWTH_RATE - 0.25f) * 100.0f) / 100.0f);
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.POPULATION_GROWTH_RATE = Math.min(3.0f, Math.round((CFG.POPULATION_GROWTH_RATE + 0.25f) * 100.0f) / 100.0f);
                    }
                });
        y = addStepperRow(elems, pad, y, innerW, rowH, stepBtnW,
                (isUkr ? "Ріст економіки: " : "Economy Growth: ") + Math.round(CFG.ECONOMY_GROWTH_RATE * 100.0f) + "%",
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.ECONOMY_GROWTH_RATE = Math.max(0.25f, Math.round((CFG.ECONOMY_GROWTH_RATE - 0.25f) * 100.0f) / 100.0f);
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.ECONOMY_GROWTH_RATE = Math.min(3.0f, Math.round((CFG.ECONOMY_GROWTH_RATE + 0.25f) * 100.0f) / 100.0f);
                    }
                });
        y = addStepperRow(elems, pad, y, innerW, rowH, stepBtnW,
                (isUkr ? "Швидкість асиміляції: " : "Assimilation Speed: ") + Math.round(CFG.ASSIMILATION_SPEED_MODIFIER * 100.0f) + "%",
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.ASSIMILATION_SPEED_MODIFIER = Math.max(0.25f, Math.round((CFG.ASSIMILATION_SPEED_MODIFIER - 0.25f) * 100.0f) / 100.0f);
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.ASSIMILATION_SPEED_MODIFIER = Math.min(3.0f, Math.round((CFG.ASSIMILATION_SPEED_MODIFIER + 0.25f) * 100.0f) / 100.0f);
                    }
                });

        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Смерть лідерів" : "Leaders Can Die", CFG.LEADERS_CAN_DIE, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.LEADERS_CAN_DIE = !CFG.LEADERS_CAN_DIE;
                    }
                });
        y = addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Вимкнути хвороби" : "Disable Diseases", CFG.DISABLE_DISEASES, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.DISABLE_DISEASES = !CFG.DISABLE_DISEASES;
                    }
                });
        addToggleRow(elems, pad, y, innerW, rowH,
                isUkr ? "Редактор світу в грі" : "In-Game World Editor", CFG.INGAME_WORLD_EDITOR, isUkr,
                new Runnable() {
                    @Override
                    public void run() {
                        CFG.INGAME_WORLD_EDITOR = !CFG.INGAME_WORLD_EDITOR;
                    }
                });

        int posX = (gw - menuW) / 2;
        int posY = (gh - maxMenuH) / 2;
        this.initMenu(
                new TitleM_TextSmall(isUkr ? "Налаштування партії" : "Game Settings", titleH, false, false),
                posX,
                posY,
                menuW,
                maxMenuH,
                elems,
                false,
                true
        );
    }

    private void addCycleRow(List<MenuElemUI> elems, int x, int y, int w, int h, String label, final Runnable onClick) {
        elems.add(new SettingButton(label, x, y, w, h, new Color(0.11f, 0.16f, 0.25f, 0.94f), CFG.COLOR_GOLD) {
            @Override
            public void actionElem(int iID) {
                onClick.run();
                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                rebuild();
            }
        });
    }

    private int addToggleRow(List<MenuElemUI> elems, int x, int y, int w, int h, String label, boolean state, boolean isUkr, final Runnable onToggle) {
        String txt = label + ": " + (state ? (isUkr ? "УВІМК" : "ON") : (isUkr ? "ВИМК" : "OFF"));
        Color bg = state ? new Color(0.13f, 0.26f, 0.19f, 0.94f) : new Color(0.14f, 0.15f, 0.20f, 0.94f);
        Color accent = state ? CFG.COLOR_POSITIVE : CFG.COLOR_NEGATIVE_2;
        elems.add(new SettingButton(txt, x, y, w, h, bg, accent) {
            @Override
            public void actionElem(int iID) {
                onToggle.run();
                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                rebuild();
            }
        });
        return y + h + CFG.PADD;
    }

    private int addStepperRow(List<MenuElemUI> elems, int x, int y, int w, int h, int stepW, String label, final Runnable onMinus, final Runnable onPlus) {
        int gap = CFG.PADD;
        int labelW = Math.max(100, w - stepW * 2 - gap * 2);
        elems.add(new SettingButton("-", x, y, stepW, h, new Color(0.22f, 0.14f, 0.17f, 0.94f), CFG.COLOR_NEGATIVE_2) {
            @Override
            public void actionElem(int iID) {
                onMinus.run();
                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                rebuild();
            }
        });
        elems.add(new SettingButton(label, x + stepW + gap, y, labelW, h, new Color(0.10f, 0.14f, 0.22f, 0.92f), new Color(0.35f, 0.45f, 0.62f, 0.8f)) {
            @Override
            public boolean getIsClickable() {
                return false;
            }
        });
        elems.add(new SettingButton("+", x + stepW + gap + labelW + gap, y, stepW, h, new Color(0.14f, 0.24f, 0.18f, 0.94f), CFG.COLOR_POSITIVE) {
            @Override
            public void actionElem(int iID) {
                onPlus.run();
                CFG.SFXManager.playSound(SFXManager.SFX_CLICK2);
                rebuild();
            }
        });
        return y + h + CFG.PADD;
    }

    @Override
    public void actionEL(int iID) {
        if (iID >= 0 && iID < this.getMenuElemsSize()) {
            this.getMenuElem(iID).actionElem(iID);
        }
    }

    @Override
    public void onBackPressed() {
        close();
    }

    private static class SettingButton extends Button_Classic {
        private final Color bgColor;
        private final Color accent;

        SettingButton(String text, int x, int y, int w, int h, Color bgColor, Color accent) {
            super(text, CFG.FONT_BOLD_SMALL, x, y, w, h, true);
            this.bgColor = bgColor;
            this.accent = accent;
        }

        @Override
        public void drawButtonBGE(SpriteBatch oSB, int iTranslateX, int iTranslateY, boolean isActive) {
            int x = this.getPosXE() + iTranslateX;
            int y = this.getPosY() + iTranslateY;
            int w = this.getWidthE();
            int h = this.getHeightE();
            if (isActive && this.getIsClickable()) {
                oSB.setColor(new Color(Math.min(1f, bgColor.r + 0.07f), Math.min(1f, bgColor.g + 0.07f), Math.min(1f, bgColor.b + 0.07f), 0.98f));
            } else {
                oSB.setColor(bgColor);
            }
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, w, h);
            oSB.setColor(accent);
            IMGManager.getIMG(Images.pix255).draw(oSB, x, y, 3, h);
            oSB.setColor(Color.WHITE);
        }
    }
}
