package cn.superiormc.ultimateshop.gui.dialog;

import cn.superiormc.ultimateshop.gui.inv.BuyMoreGUI;
import cn.superiormc.ultimateshop.managers.ConfigManager;
import cn.superiormc.ultimateshop.objects.buttons.ObjectItem;
import cn.superiormc.ultimateshop.objects.menus.ObjectMenu;
import cn.superiormc.ultimateshop.objects.menus.ObjectMoreMenu;
import org.bukkit.entity.Player;

public final class DialogProductRouter {

    private DialogProductRouter() {
    }

    public static void openProduct(Player player, ObjectMenu sourceMenu, ObjectItem item) {
        if (player == null || item == null) {
            return;
        }
        if (isPurchaseAction(sourceMenu) && canOpenPurchaseInventory(item)) {
            BuyMoreGUI.openInventoryGUI(player, item, item.getBuyMoreMenu());
            return;
        }
        new DialogInfoGUI(player, item).openGUI(true);
    }

    static boolean isPurchaseAction(ObjectMenu sourceMenu) {
        String configured = sourceMenu == null ? null : sourceMenu.getString("dialog.product-action", "info");
        return DialogRoutingPolicy.usePurchaseProductAction(configured);
    }

    private static boolean canOpenPurchaseInventory(ObjectItem item) {
        return canOpenPurchaseInventory(item,
                ConfigManager.configManager.getBoolean("menu.buy-more-menu.not-open-when-invalid"));
    }

    static boolean canOpenPurchaseInventory(ObjectItem item, boolean rejectInvalid) {
        if (item == null || item.empty || !item.getBuyMore()) {
            return false;
        }
        ObjectMoreMenu moreMenu = item.getBuyMoreMenu();
        if (moreMenu == null || moreMenu.getConfig() == null) {
            return false;
        }
        return !rejectInvalid || !moreMenu.isInvalid();
    }
}
