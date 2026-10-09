package cn.superiormc.ultimateshop.gui.dialog;

import cn.superiormc.ultimateshop.gui.DialogGUI;
import cn.superiormc.ultimateshop.gui.inv.BuyMoreGUI;
import cn.superiormc.ultimateshop.gui.inv.ShopGUI;
import cn.superiormc.ultimateshop.managers.CacheManager;
import cn.superiormc.ultimateshop.managers.ConfigManager;
import cn.superiormc.ultimateshop.managers.LanguageManager;
import cn.superiormc.ultimateshop.managers.MenuStatusManager;
import cn.superiormc.ultimateshop.objects.buttons.ObjectItem;
import cn.superiormc.ultimateshop.objects.menus.ObjectMenu;
import org.bukkit.entity.Player;

public class DialogBuyMoreGUI extends DialogGUI {
    private final ObjectItem item;

    private final DialogInfoGUI parentInfo;

    private final int initialAmount;

    public DialogBuyMoreGUI(Player player, ObjectItem item) {
        this(player, item, null, 1);
    }

    public DialogBuyMoreGUI(Player player, ObjectItem item, DialogInfoGUI parentInfo, int initialAmount) {
        super(player);
        this.item = item;
        this.parentInfo = parentInfo;
        this.initialAmount = Math.max(1, initialAmount);
    }

    @Override
    public void openGUI(boolean reopen) {
        if (item != null && BuyMoreGUI.shouldRedirectStackEntry(item.getBuyMoreMenu())) {
            // Stack intent never uses the dialog number input, eligible or
            // not: unit math here would silently mistrade stacks.
            BuyMoreGUI.openStackOrFallback(player, item, item.getBuyMoreMenu());
            return;
        }
        super.openGUI(reopen);
    }

    @Override
    public void constructGUI() {
        if (CacheManager.cacheManager.getObjectCache(player) == null) {
            LanguageManager.languageManager.sendStringText(player, "error.player-not-found", "player", player.getName());
            return;
        }
        int max = item.getBuyMoreMenu().getSection().getInt("max-amount", 64);
        int initial = Math.max(1, Math.min(max, initialAmount));
        String title = getDialogText("buy-more.title", "item-name", item.getDisplayName(player));
        String label = getDialogText("buy-more.input");
        String confirm = getDialogText("buy-more.buttons.confirm", "item-name", item.getDisplayName(player));
        DialogView.Builder builder = DialogView.builder(title);
        if (ConfigManager.configManager.getBoolean("menu.dialog.buy-more.display-item")) {
            builder.item(item.getDisplayItem(player));
        }
        dialog = builder.input(DialogInput.number("amount", label, 1, max, 1, initial))
                .action(DialogAction.of("confirm", confirm, response -> {
                    Float amount = response.getFloat("amount");
                    new DialogInfoGUI(player, item,
                            String.valueOf(amount == null ? 1 : Math.max(1, amount.intValue()))).openGUI(true);
                }))
                .action(DialogAction.of("back", getDialogText("info.buttons.back"), response -> {
                    if (parentInfo != null) {
                        parentInfo.openGUI(true);
                        return;
                    }
                    if (!MenuStatusManager.menuStatusManager.openPreviousGUI(player, null, item.getShop())) {
                        ShopGUI.openGUI(player, item.getShopObject(), false, true);
                    }
                }))
                .build();
    }

    @Override
    public ObjectMenu getMenu() { return item.getBuyMoreMenu(); }
}
