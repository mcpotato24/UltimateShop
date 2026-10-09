package cn.superiormc.ultimateshop.gui.dialog;

import cn.superiormc.ultimateshop.objects.menus.BuyMoreQuantity;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

public final class DialogInfoCustomActionPolicy {

    private static final Set<String> PLAIN_BUY_MORE_KEYS = Set.of("type", "shop", "item", "buy-more-menu");

    private DialogInfoCustomActionPolicy() {
    }

    public static boolean isSelectAmountDisabled(String rawBinding) {
        if (rawBinding == null) {
            return false;
        }
        for (String token : rawBinding.split(";;")) {
            if ("NEVER".equalsIgnoreCase(token.trim())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isNativeQuantityControlAvailable(boolean buyMore,
                                                           boolean hasMenu,
                                                           boolean hasSelectAmountBinding,
                                                           String rawSelectAmountBinding) {
        return buyMore && hasMenu && hasSelectAmountBinding && !isSelectAmountDisabled(rawSelectAmountBinding);
    }

    public static boolean isHiddenFromDialogInfo(ConfigurationSection actionSection) {
        return actionSection != null && !actionSection.getBoolean("show-in-dialog-info", true);
    }

    public static boolean isDuplicateQuantityAction(ConfigurationSection actionSection,
                                                    Function<String, ConfigurationSection> menuLookup) {
        if (actionSection == null) {
            return false;
        }
        List<ConfigurationSection> singles = new ArrayList<>();
        for (String key : actionSection.getKeys(false)) {
            ConfigurationSection child = actionSection.getConfigurationSection(key);
            if (child == null) {
                continue;
            }
            // ObjectAction runs every child section, so a named section is a real gated effect.
            if (!key.matches("\\d+")) {
                return false;
            }
            singles.add(child);
        }
        if (singles.isEmpty()) {
            return false;
        }
        for (ConfigurationSection single : singles) {
            if (!isPlainCurrentProductBuyMore(single)) {
                return false;
            }
        }
        for (ConfigurationSection single : singles) {
            if (isStackBuyMoreSingle(single, menuLookup)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isPlainCurrentProductBuyMore(ConfigurationSection single) {
        if (!"buy_more_menu".equalsIgnoreCase(single.getString("type", "").trim())) {
            return false;
        }
        if (!"{shop}".equals(single.getString("shop")) || !"{item}".equals(single.getString("item"))) {
            return false;
        }
        // Gates like click-type/apply/fail-type change when the menu opens, so only bare entries duplicate.
        for (String key : single.getKeys(false)) {
            if (!PLAIN_BUY_MORE_KEYS.contains(key)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isStackBuyMoreSingle(ConfigurationSection single,
                                                Function<String, ConfigurationSection> menuLookup) {
        ConfigurationSection inline = single.getConfigurationSection("buy-more-menu");
        String menuFile = inline == null ? null : inline.getString("menu", null);
        ConfigurationSection menuConfigs = null;
        if (menuFile != null && !menuFile.trim().isEmpty()) {
            // Unknown target file fails open: never hide what we cannot classify.
            if (menuLookup == null) {
                return true;
            }
            try {
                menuConfigs = menuLookup.apply(menuFile.trim());
            } catch (RuntimeException ignored) {
                return true;
            }
            if (menuConfigs == null) {
                return true;
            }
        }
        return BuyMoreQuantity.isStackConfigured(BuyMoreQuantity.resolveQuantityMode(inline, menuConfigs));
    }

    public static boolean shouldShowInInfo(ConfigurationSection actionSection,
                                           boolean nativeAvailable,
                                           Function<String, ConfigurationSection> menuLookup) {
        if (isHiddenFromDialogInfo(actionSection)) {
            return false;
        }
        return !nativeAvailable || !isDuplicateQuantityAction(actionSection, menuLookup);
    }
}
