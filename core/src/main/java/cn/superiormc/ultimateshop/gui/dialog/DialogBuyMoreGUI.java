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
import cn.superiormc.ultimateshop.objects.menus.ObjectMoreMenu;
import org.bukkit.entity.Player;

public class DialogBuyMoreGUI extends DialogGUI {

    private final ObjectItem item;

    private final DialogInfoGUI parentInfo;

    private final int initialAmount;

    private final ObjectMoreMenu menu;

    public DialogBuyMoreGUI(Player player, ObjectItem item) {
        this(player, item, null, 1);
    }

    public DialogBuyMoreGUI(Player player, ObjectItem item, ObjectMoreMenu menu) {
        this(player, item, null, 1, menu);
    }

    public DialogBuyMoreGUI(Player player, ObjectItem item, DialogInfoGUI parentInfo, int initialAmount) {
        this(player, item, parentInfo, initialAmount, null);
    }

    DialogBuyMoreGUI(Player player, ObjectItem item, DialogInfoGUI parentInfo, int initialAmount,
                     ObjectMoreMenu menu) {
        super(player);
        this.item = item;
        this.parentInfo = parentInfo;
        this.initialAmount = Math.max(1, initialAmount);
        this.menu = menu != null ? menu : (item == null ? null : item.getBuyMoreMenu());
    }

    @Override
    public void openGUI(boolean reopen) {
        if (item != null && BuyMoreGUI.shouldRedirectStackEntry(menu)) {
            // Stack intent never uses the dialog number input, eligible or
            // not: unit math here would silently mistrade stacks.
            BuyMoreGUI.openStackOrFallback(player, item, menu);
            return;
        }
        super.openGUI(reopen);
    }

    @Override
    public void constructGUI() {
        ObjectMenu sourceMenu = item.getShopObject().getShopMenuObject();
        if (CacheManager.cacheManager.getObjectCache(player) == null) {
            LanguageManager.languageManager.sendStringText(player, "error.player-not-found", "player", player.getName());
            return;
        }
        int max = Math.max(1, menu.getSection().getInt("max-amount", 64));
        int initial = Math.max(1, Math.min(max, initialAmount));
        String title = ConfigManager.configManager.getMenuRendererText(
            sourceMenu == null ? null : sourceMenu.getConfig(),
            player, "dialog", "buy-more.title", "", "item-name", item.getDisplayName(player));
        String label = ConfigManager.configManager.getMenuRendererText(
            sourceMenu == null ? null : sourceMenu.getConfig(),
            player, "dialog", "buy-more.input", "");
        String confirm = ConfigManager.configManager.getMenuRendererText(
            sourceMenu == null ? null : sourceMenu.getConfig(),
            player, "dialog", "buy-more.buttons.confirm", "", "item-name", item.getDisplayName(player));
        DialogView.Builder builder = DialogView.builder(title);
        if (ConfigManager.configManager.getMenuRendererBoolean(
            sourceMenu == null ? null : sourceMenu.getConfig(),
            "dialog", "buy-more.display-item", true)) {
            builder.item(item.getDisplayItem(player));
        }
        dialog = builder.input(DialogInput.number("amount", label, 1, max, 1, initial))
                .action(DialogAction.of("confirm", confirm, response -> {
                    Float amount = response.getFloat("amount");
                    new DialogInfoGUI(player, item,
                            String.valueOf(amount == null ? 1 : Math.max(1, Math.min(max, amount.intValue()))),
                            parentInfo == null ? null : parentInfo.getBackAction(),
                            parentInfo == null ? null : parentInfo.getExtraActions(),
                            menu).openGUI(true);
                }))
                .action(DialogAction.of("back", ConfigManager.configManager.getMenuRendererText(
                        sourceMenu == null ? null : sourceMenu.getConfig(),
                        player, "dialog", "info.buttons.back", ""), response -> {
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
    public ObjectMenu getMenu() {
        return menu;
    }
}
