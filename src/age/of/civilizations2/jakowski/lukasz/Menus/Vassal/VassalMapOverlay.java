package age.of.civilizations2.jakowski.lukasz.Menus.Vassal;

import age.of.civilizations2.jakowski.lukasz.CFG;
import age.of.civilizations2.jakowski.lukasz.Civilization;
import age.of.civilizations2.jakowski.lukasz.MenuManager;
import age.of.civilizations2.jakowski.lukasz.Province;
import age.of.civilizations2.jakowski.lukasz.Render;
import age.of.civilizations2.jakowski.lukasz.RenderProvince;
import age.of.civilizations2.jakowski.lukasz.SFXManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Interactive map selection state, eligibility validator, and Render.oRenderer
 * Proxy overlay for vassal province management.
 */
public class VassalMapOverlay {

    public enum SelectionMode {
        NONE,
        TAKE_PROVINCES,      // eligible: owned by any player vassal
        TRANSFER_TO_VASSAL,  // eligible: owned by any player vassal != targetVassalID
        GIVE_TO_VASSAL,      // eligible: owned by player (keeping >= 1 player province)
        CREATE_VASSAL        // eligible: owned by player or player's vassal (keeping >= 1 player province)
    }

    public interface SelectionListener {
        void onSelectionChanged(int selectedCount, int lastProvID, String statusMessage);
    }

    private static SelectionMode activeMode = SelectionMode.NONE;
    private static int activePlayerCivID = -1;
    private static int activeTargetVassalID = -1;
    private static SelectionListener activeListener = null;
    private static final LinkedHashSet<Integer> selectedProvinces = new LinkedHashSet<Integer>();

    public static boolean isMapSelectionActive() {
        return activeMode != null && activeMode != SelectionMode.NONE;
    }

    public static void setMode(SelectionMode mode, int playerCivID, int targetVassalID) {
        selectedProvinces.clear();
        if (mode == null || mode == SelectionMode.NONE) {
            activeMode = SelectionMode.NONE;
            activePlayerCivID = -1;
            activeTargetVassalID = -1;
        } else {
            activeMode = mode;
            activePlayerCivID = playerCivID;
            activeTargetVassalID = targetVassalID;
        }
    }

    public static SelectionMode getMode() {
        return activeMode;
    }

    public static int getTargetVassalID() {
        return activeTargetVassalID;
    }

    public static void setListener(SelectionListener listener) {
        activeListener = listener;
    }

    public static boolean isProvinceEligible(int provID) {
        if (!isMapSelectionActive() || activePlayerCivID <= 0 || CFG.core == null) {
            return false;
        }
        if (provID < 0 || provID >= CFG.core.getProvinSize()) {
            return false;
        }
        Province prov = CFG.core.getProv(provID);
        if (prov == null || prov.getSeaProv() || prov.getWastelandLvl() >= 0 || prov.isOccupied()) {
            return false;
        }
        int owner = prov.getCivId();
        if (owner <= 0 || owner >= CFG.core.getCivsSize()) {
            return false;
        }
        Civilization ownerCiv = CFG.core.getCiv(owner);
        if (ownerCiv == null) {
            return false;
        }

        switch (activeMode) {
            case TAKE_PROVINCES:
                return owner != activePlayerCivID && ownerCiv.getPuppetOfCiv() == activePlayerCivID;

            case TRANSFER_TO_VASSAL:
                return activeTargetVassalID > 0
                        && activeTargetVassalID != activePlayerCivID
                        && owner != activePlayerCivID
                        && owner != activeTargetVassalID
                        && ownerCiv.getPuppetOfCiv() == activePlayerCivID;

            case GIVE_TO_VASSAL:
                if (activeTargetVassalID <= 0 || activeTargetVassalID == activePlayerCivID) {
                    return false;
                }
                if (owner != activePlayerCivID) {
                    return false;
                }
                if (selectedProvinces.contains(provID)) {
                    return true;
                }
                return countSelectedPlayerProvinces() + 1 < ownerCiv.getNumOfProvs();

            case CREATE_VASSAL:
                if (owner == activePlayerCivID) {
                    if (selectedProvinces.contains(provID)) {
                        return true;
                    }
                    return countSelectedPlayerProvinces() + 1 < ownerCiv.getNumOfProvs();
                }
                return ownerCiv.getPuppetOfCiv() == activePlayerCivID;

            case NONE:
            default:
                return false;
        }
    }

    public static boolean onMapProvinceClicked(int provID) {
        if (!isMapSelectionActive()) {
            return false;
        }
        if (provID < 0 || CFG.core == null || provID >= CFG.core.getProvinSize()) {
            return false;
        }

        boolean isUkr = isUkrainian();
        if (!isProvinceEligible(provID)) {
            if (selectedProvinces.remove(provID)) {
                notifySelectionChanged(provID, buildStatusMessage(provID, isUkr));
                return true;
            }
            showToast(getIneligibleReason(provID, isUkr), CFG.COLOR_NEGATIVE_2);
            return false;
        }

        if (selectedProvinces.contains(provID)) {
            selectedProvinces.remove(provID);
        } else {
            selectedProvinces.add(provID);
        }

        playClickSfx();
        String status = buildStatusMessage(provID, isUkr);
        notifySelectionChanged(provID, status);
        return true;
    }

    public static List<Integer> getSelectedProvinces() {
        return new ArrayList<Integer>(selectedProvinces);
    }

    public static void clearSelection() {
        selectedProvinces.clear();
        if (activeListener != null) {
            boolean isUkr = isUkrainian();
            String msg = isUkr ? "Обрано провінцій: 0" : "Selected provinces: 0";
            notifySelectionChanged(-1, msg);
        }
    }

    public static void installOverlay() {
        try {
            if (CFG.map == null || CFG.core == null || Gdx.gl == null) {
                return;
            }
            Field f = Render.class.getDeclaredField("oRenderer");
            f.setAccessible(true);
            final Object orig = f.get(null);
            if (orig == null || Proxy.isProxyClass(orig.getClass())) {
                return;
            }
            Class<?> rendererIface = Class.forName("age.of.civilizations2.jakowski.lukasz.Render$Renderer");
            Object proxy = Proxy.newProxyInstance(
                    rendererIface.getClassLoader(),
                    new Class<?>[] { rendererIface },
                    new InvocationHandler() {
                        @Override
                        public Object invoke(Object p, Method method, Object[] args) throws Throwable {
                            String mName = method.getName();
                            if ("drawRenderer".equals(mName) && args != null && args.length == 1 && args[0] instanceof SpriteBatch) {
                                if (isMapSelectionActive()) {
                                    drawVassalSelectionMap((SpriteBatch) args[0]);
                                    return null;
                                }
                            }
                            return method.invoke(orig, args);
                        }
                    }
            );
            f.set(null, proxy);
        } catch (Throwable ignored) {
        }
    }

    public static void deactivate() {
        activeMode = SelectionMode.NONE;
        activePlayerCivID = -1;
        activeTargetVassalID = -1;
        selectedProvinces.clear();
        activeListener = null;
        try {
            if (CFG.map != null && CFG.menus != null && Gdx.gl != null) {
                Render.updateRenderer();
            }
        } catch (Throwable ignored) {
        }
    }

    public static String getHoverDescription(int provID) {
        if (CFG.core == null || provID < 0 || provID >= CFG.core.getProvinSize()) {
            return "";
        }
        Province prov = CFG.core.getProv(provID);
        if (prov == null) {
            return "";
        }
        boolean isUkr = isUkrainian();
        String provName = (prov.getName() != null && !prov.getName().isEmpty()) ? prov.getName() : ("#" + provID);

        if (prov.getSeaProv()) {
            return provName + (isUkr ? " (Море - недоступно)" : " (Sea - unavailable)");
        }
        if (prov.getWastelandLvl() >= 0) {
            return provName + (isUkr ? " (Пустка - недоступно)" : " (Wasteland - unavailable)");
        }

        int owner = prov.getCivId();
        String ownerLabel;
        if (owner == activePlayerCivID) {
            ownerLabel = isUkr ? "Ваша провінція" : "Your province";
        } else if (owner > 0 && owner < CFG.core.getCivsSize() && CFG.core.getCiv(owner) != null) {
            Civilization ownerCiv = CFG.core.getCiv(owner);
            String civName = ownerCiv.getCivName() != null ? ownerCiv.getCivName() : ("Civ #" + owner);
            if (ownerCiv.getPuppetOfCiv() == activePlayerCivID) {
                ownerLabel = (isUkr ? "Васал: " : "Vassal: ") + civName;
            } else {
                ownerLabel = civName;
            }
        } else {
            ownerLabel = isUkr ? "Нейтральна" : "Neutral";
        }

        if (prov.isOccupied()) {
            return provName + " (" + ownerLabel + ") - " + (isUkr ? "Окупована" : "Occupied");
        }
        if (!isMapSelectionActive()) {
            return provName + " (" + ownerLabel + ")";
        }
        if (selectedProvinces.contains(provID)) {
            return provName + " (" + ownerLabel + ") - " + (isUkr ? "[ОБРАНО] Клік: зняти" : "[SELECTED] Click: deselect");
        }
        if (isProvinceEligible(provID)) {
            return provName + " (" + ownerLabel + ") - " + (isUkr ? "Клік: обрати" : "Click: select");
        }
        return provName + " (" + ownerLabel + ") - " + getIneligibleReason(provID, isUkr);
    }

    private static int countSelectedPlayerProvinces() {
        if (CFG.core == null || activePlayerCivID <= 0) {
            return 0;
        }
        int count = 0;
        int provSize = CFG.core.getProvinSize();
        for (Integer pID : selectedProvinces) {
            if (pID == null) {
                continue;
            }
            int id = pID.intValue();
            if (id >= 0 && id < provSize) {
                Province p = CFG.core.getProv(id);
                if (p != null && p.getCivId() == activePlayerCivID) {
                    count++;
                }
            }
        }
        return count;
    }

    private static void drawVassalSelectionMap(SpriteBatch oSB) {
        try {
            if (CFG.core == null || oSB == null) {
                return;
            }
            CFG.core.updateProvincesInView();
            float baseAlpha = (CFG.settingsGD != null ? CFG.settingsGD.PROV_ALPHA / 255.0f : 0.7f) * 0.88f;

            Color cForeign = new Color(0.08f, 0.09f, 0.12f, 0.90f);
            Color cPlayer = new Color(0.18f, 0.48f, 0.88f, baseAlpha);
            Color cTargetVassal = new Color(0.16f, 0.76f, 0.34f, baseAlpha);
            Color cOtherVassal = new Color(0.56f, 0.36f, 0.86f, baseAlpha);
            Color cOccupied = new Color(0.32f, 0.14f, 0.14f, baseAlpha);
            Color cSelected = new Color(0.98f, 0.78f, 0.16f, Math.min(0.95f, baseAlpha + 0.16f));

            int civsSize = CFG.core.getCivsSize();
            int provsSize = CFG.core.getProvinSize();

            for (int i = 0; i < CFG.NUM_OF_PROVINCES_IN_VIEW; i++) {
                int pID = CFG.core.getPIV(i);
                if (pID < 0 || pID >= provsSize) {
                    continue;
                }
                Province prov = CFG.core.getProv(pID);
                if (prov == null || prov.getSeaProv() || prov.getWastelandLvl() >= 0) {
                    continue;
                }

                if (selectedProvinces.contains(pID)) {
                    oSB.setColor(cSelected);
                    prov.drawLandProv(oSB);
                    continue;
                }

                int owner = prov.getCivId();
                boolean isPlayer = (owner == activePlayerCivID);
                boolean isTarget = (activeTargetVassalID > 0 && owner == activeTargetVassalID);
                boolean isOtherVassal = false;
                if (!isPlayer && !isTarget && owner > 0 && owner < civsSize) {
                    Civilization ownerCiv = CFG.core.getCiv(owner);
                    if (ownerCiv != null && ownerCiv.getPuppetOfCiv() == activePlayerCivID) {
                        isOtherVassal = true;
                    }
                }

                if (prov.isOccupied() && (isPlayer || isTarget || isOtherVassal)) {
                    oSB.setColor(cOccupied);
                } else if (isTarget) {
                    oSB.setColor(cTargetVassal);
                } else if (isPlayer) {
                    oSB.setColor(cPlayer);
                } else if (isOtherVassal) {
                    oSB.setColor(cOtherVassal);
                } else {
                    oSB.setColor(cForeign);
                }
                prov.drawLandProv(oSB);
            }

            // Highlight selected province borders on top
            for (int i = 0; i < CFG.NUM_OF_PROVINCES_IN_VIEW; i++) {
                int pID = CFG.core.getPIV(i);
                if (pID >= 0 && pID < provsSize && selectedProvinces.contains(pID)) {
                    Province prov = CFG.core.getProv(pID);
                    if (prov != null) {
                        prov.drawProv_ActiveProv(oSB);
                    }
                }
            }

            try {
                int hov = MenuManager.iHoveredProvinceID;
                if (hov >= 0 && hov < provsSize && isProvinceEligible(hov)) {
                    CFG.core.drawActiveProvince_HoverJust_WithoutDrawingActiveProvince(oSB);
                }
            } catch (Throwable ignored) {
            }

            RenderProvince.drawProvincesBorder_NextPlayer(oSB);
            oSB.setColor(Color.WHITE);
        } catch (Throwable ignored) {
        }
    }

    private static String getIneligibleReason(int provID, boolean isUkr) {
        if (CFG.core == null || provID < 0 || provID >= CFG.core.getProvinSize()) {
            return isUkr ? "Недоступна провінція" : "Invalid province";
        }
        Province prov = CFG.core.getProv(provID);
        if (prov == null) {
            return isUkr ? "Недоступна провінція" : "Invalid province";
        }
        if (prov.getSeaProv()) {
            return isUkr ? "Морська провінція недоступна" : "Sea province cannot be selected";
        }
        if (prov.getWastelandLvl() >= 0) {
            return isUkr ? "Пустка недоступна" : "Wasteland cannot be selected";
        }
        if (prov.isOccupied()) {
            return isUkr ? "Не можна обрати окуповану провінцію" : "Occupied province cannot be selected";
        }

        int owner = prov.getCivId();
        if (owner <= 0 || owner >= CFG.core.getCivsSize() || CFG.core.getCiv(owner) == null) {
            return isUkr ? "Оберіть свою провінцію або провінцію васала" : "Select your own or a vassal's province";
        }
        Civilization ownerCiv = CFG.core.getCiv(owner);

        if (activeMode == SelectionMode.TAKE_PROVINCES) {
            return isUkr ? "Оберіть провінцію вашого васала" : "Select a province owned by your vassal";
        }
        if (activeMode == SelectionMode.TRANSFER_TO_VASSAL) {
            if (activeTargetVassalID <= 0) {
                return isUkr ? "Спочатку оберіть цільового васала" : "Select a target vassal first";
            }
            if (owner == activeTargetVassalID) {
                return isUkr ? "Ця провінція вже належить обраному васалу" : "Province already belongs to target vassal";
            }
            return isUkr ? "Оберіть провінцію іншого васала" : "Select a province owned by another vassal";
        }
        if (activeMode == SelectionMode.GIVE_TO_VASSAL) {
            if (activeTargetVassalID <= 0) {
                return isUkr ? "Спочатку оберіть цільового васала" : "Select a target vassal first";
            }
            if (owner == activePlayerCivID && countSelectedPlayerProvinces() + 1 >= ownerCiv.getNumOfProvs()) {
                return isUkr ? "Потрібно залишити принаймні 1 власну провінцію" : "Must keep at least 1 own province";
            }
            return isUkr ? "Оберіть вашу власну провінцію" : "Select one of your own provinces";
        }
        if (activeMode == SelectionMode.CREATE_VASSAL) {
            if (owner == activePlayerCivID && countSelectedPlayerProvinces() + 1 >= ownerCiv.getNumOfProvs()) {
                return isUkr ? "Потрібно залишити принаймні 1 власну провінцію" : "Must keep at least 1 own province";
            }
            return isUkr ? "Оберіть свою провінцію або провінцію васала" : "Select your own or a vassal's province";
        }
        return isUkr ? "Режим вибору неактивний" : "Selection mode inactive";
    }

    private static String buildStatusMessage(int lastProvID, boolean isUkr) {
        String provName = "";
        if (CFG.core != null && lastProvID >= 0 && lastProvID < CFG.core.getProvinSize()) {
            Province p = CFG.core.getProv(lastProvID);
            if (p != null && p.getName() != null) {
                provName = p.getName();
            }
        }
        int count = selectedProvinces.size();
        if (provName.isEmpty()) {
            return (isUkr ? "Обрано провінцій: " : "Selected provinces: ") + count;
        }
        return (isUkr ? "Обрано провінцій: " : "Selected provinces: ") + count + " (" + provName + ")";
    }

    private static void notifySelectionChanged(int lastProvID, String statusMessage) {
        SelectionListener listener = activeListener;
        if (listener != null) {
            try {
                listener.onSelectionChanged(selectedProvinces.size(), lastProvID, statusMessage);
            } catch (Throwable ignored) {
            }
        }
    }

    private static boolean isUkrainian() {
        try {
            return CFG.lang != null && "Українська".equalsIgnoreCase(CFG.lang.get("LANGUAGENAME"));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void showToast(String msg, Color color) {
        if (msg == null || msg.isEmpty()) {
            return;
        }
        try {
            if (CFG.toastM != null) {
                CFG.toastM.addM(msg, color != null ? color : Color.WHITE);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void playClickSfx() {
        try {
            if (CFG.SFXManager != null && Gdx.app != null) {
                CFG.SFXManager.playSound(SFXManager.SFX_PROVINCE, SFXManager.PERC_VOLUME_SELECT_PROVINCE);
            }
        } catch (Throwable ignored) {
        }
    }
}
