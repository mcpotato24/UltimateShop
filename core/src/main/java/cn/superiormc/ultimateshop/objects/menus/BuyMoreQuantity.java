package cn.superiormc.ultimateshop.objects.menus;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Shared quantity math for both buy-more modes. The selection counts entries
 * (units normally, stacks in stack mode) while the pipeline always takes the
 * multiplied trade amount once, so all delta/multiplication math stays in
 * {@code long} and config parsing stays strict (malformed never coerces).
 */
public final class BuyMoreQuantity {

    public static final int MIN_SELECTION = 1;

    public static final int DEFAULT_MAX_AMOUNT = 64;

    public static final int DEFAULT_STACK_SIZE = 64;

    /**
     * Existing pipeline cap ({@code multi >= 10000} becomes {@code 9999}).
     * Stack configs above it are invalid, never silently capped trades.
     */
    public static final int TRANSACTION_UNIT_CAP = 9999;

    public static final String MODE_ITEMS = "items";

    public static final String MODE_STACKS = "stacks";

    /** Sentinel for a present-but-malformed numeric option. Always invalid. */
    private static final int MALFORMED = Integer.MIN_VALUE;

    private BuyMoreQuantity() {
    }

    public static int validMaxAmount(int maxAmount) {
        return maxAmount < MIN_SELECTION ? DEFAULT_MAX_AMOUNT : maxAmount;
    }

    public static int validStackSize(int stackSize) {
        return stackSize < MIN_SELECTION ? DEFAULT_STACK_SIZE : stackSize;
    }

    public static int clampSelected(int selected, int maxAmount) {
        int max = validMaxAmount(maxAmount);
        if (selected < MIN_SELECTION) {
            return MIN_SELECTION;
        }
        if (selected > max) {
            return max;
        }
        return selected;
    }

    /** Old overshoot clamp, computed in {@code long} against huge deltas. */
    public static int legacyClampSelection(long value, int maxAmount) {
        if (value < MIN_SELECTION) {
            return MIN_SELECTION;
        }
        if (value >= maxAmount) {
            return maxAmount;
        }
        return (int) value;
    }

    public static boolean isValidSelection(long value, int maxAmount) {
        return value >= MIN_SELECTION && value <= validMaxAmount(maxAmount);
    }

    /** Shown only when the exact result lands in 1..max and changes selection. */
    public static boolean isSelectionChangeAllowed(int current, long target, int maxAmount) {
        return isValidSelection(target, maxAmount) && target != current;
    }

    public static long applyDelta(int current, long delta) {
        return (long) current + delta;
    }

    public static long tradeAmountLong(int selected, int stackSize, int maxAmount) {
        return (long) clampSelected(selected, maxAmount) * (long) validStackSize(stackSize);
    }

    /** Never wraps; over-{@code int} math falls back to the clamped selection. */
    public static int tradeAmount(int selected, int stackSize, int maxAmount, boolean stackMode) {
        int clamped = clampSelected(selected, maxAmount);
        if (!stackMode) {
            return clamped;
        }
        long trade = (long) clamped * (long) validStackSize(stackSize);
        if (trade < MIN_SELECTION || trade > Integer.MAX_VALUE) {
            return clamped;
        }
        return (int) trade;
    }

    public static boolean isStackMode(String quantityMode, int rawStackSize, int rawMaxAmount) {
        if (!isStackConfigured(quantityMode)) {
            return false;
        }
        if (rawStackSize < MIN_SELECTION || rawMaxAmount < MIN_SELECTION) {
            return false;
        }
        return (long) rawMaxAmount * (long) rawStackSize <= TRANSACTION_UNIT_CAP;
    }

    /** Stack intent, whether or not the surrounding config is valid. */
    public static boolean isStackConfigured(String quantityMode) {
        return MODE_STACKS.equalsIgnoreCase(quantityMode == null ? "" : quantityMode.trim());
    }

    /** Coherent selection cap for a stack size: {@code floor(9999 / size)}. */
    public static int coherentSelectedCap(int stackSize) {
        return TRANSACTION_UNIT_CAP / validStackSize(stackSize);
    }

    /** Null when absent or malformed; only integral numbers/exact strings. */
    public static Integer strictIntOrNull(ConfigurationSection section, String key) {
        if (section == null || !section.contains(key)) {
            return null;
        }
        Object raw = section.get(key);
        if (raw instanceof Integer value) {
            return value;
        }
        if (raw instanceof Long value) {
            return value < Integer.MIN_VALUE || value > Integer.MAX_VALUE ? null : value.intValue();
        }
        if (raw instanceof Short || raw instanceof Byte) {
            return ((Number) raw).intValue();
        }
        if (raw instanceof Number) {
            return null;
        }
        if (raw instanceof String text) {
            String trimmed = text.trim();
            if (!trimmed.matches("-?\\d+")) {
                return null;
            }
            try {
                long parsed = Long.parseLong(trimmed);
                return parsed < Integer.MIN_VALUE || parsed > Integer.MAX_VALUE ? null : (int) parsed;
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    /** Inline override wins, menu yaml is the fallback. */
    public static String resolveQuantityMode(ConfigurationSection inlineSection, ConfigurationSection menuSection) {
        String inline = getStringOrNull(inlineSection, "quantity-mode");
        if (inline != null) {
            return inline;
        }
        String fromMenu = getStringOrNull(menuSection, "quantity-mode");
        return fromMenu == null ? MODE_ITEMS : fromMenu;
    }

    public static int resolveRawStackSize(ConfigurationSection inlineSection, ConfigurationSection menuSection) {
        Integer inline = strictIntOrNull(inlineSection, "stack-size");
        if (inline != null) {
            return inline;
        }
        if (inlineSection != null && inlineSection.contains("stack-size")) {
            return MALFORMED;
        }
        Integer fromMenu = strictIntOrNull(menuSection, "stack-size");
        if (fromMenu != null) {
            return fromMenu;
        }
        if (menuSection != null && menuSection.contains("stack-size")) {
            return MALFORMED;
        }
        return DEFAULT_STACK_SIZE;
    }

    /** Malformed present values stay invalid so stacks stay disabled. */
    public static int resolveRawMaxAmount(ConfigurationSection inlineSection, ConfigurationSection menuSection) {
        Integer inline = strictIntOrNull(inlineSection, "max-amount");
        if (inline != null) {
            return inline;
        }
        if (inlineSection != null && inlineSection.contains("max-amount")) {
            return MALFORMED;
        }
        Integer fromMenu = strictIntOrNull(menuSection, "max-amount");
        if (fromMenu != null) {
            return fromMenu;
        }
        if (menuSection != null && menuSection.contains("max-amount")) {
            return MALFORMED;
        }
        return DEFAULT_MAX_AMOUNT;
    }

    /** Normal max keeps the old source exactly: inline section, default 64. */
    public static int resolveNormalMaxAmount(ConfigurationSection inlineSection) {
        Integer value = strictIntOrNull(inlineSection, "max-amount");
        return value == null ? DEFAULT_MAX_AMOUNT : value;
    }

    /** Absent means stacks-only: enabled for stacks, legacy clamp otherwise. */
    public static boolean resolveHideInvalidAmountButtons(ConfigurationSection inlineSection,
                                                           ConfigurationSection menuSection,
                                                           boolean stackMode) {
        if (inlineSection != null && inlineSection.contains("hide-invalid-amount-buttons")) {
            return inlineSection.getBoolean("hide-invalid-amount-buttons", stackMode);
        }
        if (menuSection != null && menuSection.contains("hide-invalid-amount-buttons")) {
            return menuSection.getBoolean("hide-invalid-amount-buttons", stackMode);
        }
        return stackMode;
    }

    private static String getStringOrNull(ConfigurationSection section, String key) {
        if (section == null || !section.contains(key)) {
            return null;
        }
        return section.getString(key);
    }

    // Plain vanilla only: a multiplier must never exponentiate bundle contents.
    // Amount must be absent (default 1) or strict numeric 1: no expressions.
    public static boolean isPlainVanillaProductSection(ConfigurationSection productSection) {
        if (productSection == null) {
            return false;
        }
        if (resolveVanillaMaterial(productSection) == null) {
            return false;
        }
        for (String key : REJECTED_PRODUCT_KEYS) {
            if (productSection.contains(key)) {
                return false;
            }
        }
        if (productSection.contains("give-item") && !productSection.getBoolean("give-item", true)) {
            return false;
        }
        if (productSection.contains("take") && !productSection.getBoolean("take", true)) {
            return false;
        }
        Integer amount = strictIntOrNull(productSection, "amount");
        if (amount == null) {
            return !productSection.contains("amount");
        }
        return amount == 1;
    }

    // Same parsing as item building: raw upper-cased key, no trim. Padded or
    // saved-lookup keys resolve null and reject.
    public static Material resolveVanillaMaterial(ConfigurationSection section) {
        if (section == null) {
            return null;
        }
        String raw = section.getString("material");
        if (raw == null) {
            return null;
        }
        return Material.getMaterial(raw.toUpperCase(Locale.ROOT));
    }

    private static final String[] REJECTED_PRODUCT_KEYS = {
            "item",
            "hook-plugin", "hook-item", "hook-item-type",
            "match-item", "match-placeholder",
            "economy-plugin", "economy-type",
            "custom-type",
            "min-amount", "max-amount",
            "max-stack",
            "component", "nbt", "change-item", "plugin-enchants"
    };

    // Missing section displays the first product itself, the cleanest case.
    // A present material must resolve vanilla too: saved display keys reject.
    public static boolean isPlainVanillaDisplaySection(ConfigurationSection displaySection) {
        if (displaySection == null) {
            return true;
        }
        for (String key : REJECTED_DISPLAY_KEYS) {
            if (displaySection.contains(key)) {
                return false;
            }
        }
        if (displaySection.contains("material") && resolveVanillaMaterial(displaySection) == null) {
            return false;
        }
        if (displaySection.contains("amount")) {
            Integer amount = strictIntOrNull(displaySection, "amount");
            if (amount == null || amount != 1) {
                return false;
            }
        }
        return true;
    }

    private static final String[] REJECTED_DISPLAY_KEYS = {
            "item",
            "hook-plugin", "hook-item",
            "match-item", "match-placeholder"
    };

    /** Dynamic in stack size; name untouched, source list never mutated. */
    public static String stackLoreLine(int stackSize) {
        return "<!italic><gray>x" + validStackSize(stackSize) + "</gray>";
    }

    /** Appends the suffix to a copy; catalog/product data stays untouched. */
    public static List<String> withStackLoreLine(List<String> sourceLore, int stackSize) {
        List<String> result = sourceLore == null ? new ArrayList<>() : new ArrayList<>(sourceLore);
        result.add(stackLoreLine(stackSize));
        return result;
    }
}
