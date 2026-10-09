package cn.superiormc.ultimateshop.objects.menus;

import cn.superiormc.ultimateshop.managers.HookManager;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.util.function.Function;
import java.util.regex.Pattern;

public final class HookStackIdentity {

    public static final String CRAFTENGINE_PLUGIN = "CraftEngine";

    private static final Pattern NAMESPACE_PATTERN = Pattern.compile("[a-z0-9._-]+");

    private static final Pattern PATH_PATTERN = Pattern.compile("[a-z0-9/._-]+");

    private HookStackIdentity() {
    }

    public static boolean isValidCraftEngineHookId(String raw) {
        if (raw == null || raw.isEmpty()) {
            return false;
        }
        int separator = raw.indexOf(";;");
        if (separator <= 0 || separator + 2 >= raw.length()) {
            return false;
        }
        if (raw.indexOf(";;", separator + 2) != -1) {
            return false;
        }
        String namespace = raw.substring(0, separator);
        String path = raw.substring(separator + 2);
        return NAMESPACE_PATTERN.matcher(namespace).matches()
                && PATH_PATTERN.matcher(path).matches();
    }

    public static boolean isCraftEngineHookProductSection(ConfigurationSection productSection) {
        if (productSection == null) {
            return false;
        }
        if (!CRAFTENGINE_PLUGIN.equals(productSection.getString("hook-plugin"))) {
            return false;
        }
        if (!isValidCraftEngineHookId(productSection.getString("hook-item"))) {
            return false;
        }
        for (String key : productSection.getKeys(false)) {
            if (!ALLOWED_HOOK_PRODUCT_KEYS.contains(key)) {
                return false;
            }
        }
        if (productSection.contains("give-item") && !productSection.getBoolean("give-item", true)) {
            return false;
        }
        if (productSection.contains("take") && !productSection.getBoolean("take", true)) {
            return false;
        }
        Integer amount = BuyMoreQuantity.strictIntOrNull(productSection, "amount");
        if (amount == null) {
            return !productSection.contains("amount");
        }
        return amount == 1;
    }

    // Provider IDs survive metadata overrides, so identity alone cannot validate them.
    private static final java.util.Set<String> ALLOWED_HOOK_PRODUCT_KEYS = java.util.Set.of(
            "hook-plugin",
            "hook-item",
            "amount",
            "name",
            "lore",
            "give-item",
            "take"
    );

    public static boolean isCraftEngineHookDisplaySection(ConfigurationSection displaySection,
                                                          String expectedPlugin,
                                                          String expectedId) {
        if (displaySection == null) {
            return true;
        }
        if (expectedPlugin == null || expectedId == null) {
            return false;
        }
        if (!expectedPlugin.equals(displaySection.getString("hook-plugin"))) {
            return false;
        }
        if (!expectedId.equals(displaySection.getString("hook-item"))) {
            return false;
        }
        for (String key : displaySection.getKeys(false)) {
            if (!ALLOWED_HOOK_DISPLAY_KEYS.contains(key)) {
                return false;
            }
        }
        if (displaySection.contains("amount")) {
            Integer amount = BuyMoreQuantity.strictIntOrNull(displaySection, "amount");
            if (amount == null || amount != 1) {
                return false;
            }
        }
        return true;
    }

    private static final java.util.Set<String> ALLOWED_HOOK_DISPLAY_KEYS = java.util.Set.of(
            "hook-plugin",
            "hook-item",
            "amount",
            "name",
            "lore"
    );

    public static boolean isIdentityMatch(String configuredId, String resolvedId) {
        return configuredId != null && configuredId.equals(resolvedId);
    }

    public static String resolveHookItemId(String pluginName, ItemStack stack) {
        if (pluginName == null || stack == null) {
            return null;
        }
        try {
            HookManager manager = HookManager.hookManager;
            if (manager == null) {
                return null;
            }
            return manager.getHookItemID(pluginName, stack);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    public static boolean isHookDisplayStackEligible(String configuredId,
                                                     ItemStack raw,
                                                     Function<ItemStack, String> idResolver,
                                                     boolean checkAmount) {
        if (configuredId == null || raw == null || idResolver == null) {
            return false;
        }
        try {
            if (raw.getType() == Material.AIR) {
                return false;
            }
            if (raw.getMaxStackSize() <= 1) {
                return false;
            }
            if (checkAmount && raw.getAmount() != 1) {
                return false;
            }
            return isIdentityMatch(configuredId, idResolver.apply(raw));
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
