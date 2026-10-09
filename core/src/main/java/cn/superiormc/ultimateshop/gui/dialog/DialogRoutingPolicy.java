package cn.superiormc.ultimateshop.gui.dialog;

public final class DialogRoutingPolicy {

    private DialogRoutingPolicy() {
    }

    public static String normalizeSearchKeyword(String input, String clearKeyword) {
        String trimmed = input == null ? "" : input.trim();
        if (trimmed.equalsIgnoreCase("clear")) {
            return "";
        }
        String clear = clearKeyword == null ? "" : clearKeyword.trim();
        if (!clear.isEmpty() && trimmed.equalsIgnoreCase(clear)) {
            return "";
        }
        return trimmed;
    }

    public static boolean useInventoryResultsView(String configured) {
        return "inventory".equalsIgnoreCase(configured == null ? "" : configured.trim());
    }

    public static boolean usePurchaseProductAction(String configured) {
        return "purchase".equalsIgnoreCase(configured == null ? "" : configured.trim());
    }
}
