package cn.superiormc.ultimateshop.gui.dialog;

import cn.superiormc.ultimateshop.UltimateShop;
import cn.superiormc.ultimateshop.gui.DialogGUI;
import cn.superiormc.ultimateshop.gui.inv.ShopGUI;
import cn.superiormc.ultimateshop.managers.CacheManager;
import cn.superiormc.ultimateshop.managers.ConfigManager;
import cn.superiormc.ultimateshop.managers.LanguageManager;
import cn.superiormc.ultimateshop.managers.MenuStatusManager;
import cn.superiormc.ultimateshop.methods.ModifyDisplayItem;
import cn.superiormc.ultimateshop.methods.Product.BuyProductMethod;
import cn.superiormc.ultimateshop.methods.Product.SellProductMethod;
import cn.superiormc.ultimateshop.methods.ProductTradeStatus;
import cn.superiormc.ultimateshop.objects.ObjectThingRun;
import cn.superiormc.ultimateshop.objects.buttons.ObjectItem;
import cn.superiormc.ultimateshop.objects.items.ObjectAction;
import cn.superiormc.ultimateshop.objects.menus.ObjectMenu;
import cn.superiormc.ultimateshop.objects.menus.ObjectMoreMenu;
import cn.superiormc.ultimateshop.utils.CommonUtil;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class DialogInfoGUI extends DialogGUI {

    private final ObjectItem item;

    private final ObjectMoreMenu menu;

    private final int amount;

    private final boolean enableBuyMore;

    public DialogInfoGUI(Player player, ObjectItem item) {
        this(player, item, "1");
    }

    public DialogInfoGUI(Player player, ObjectItem item, String amount) {
        super(player);
        this.item = item;
        this.menu = item.getBuyMoreMenu();
        // Presence keeps NONE bound for inventory; only documented NEVER disables natively.
        boolean hasSelectAmount = ConfigManager.configManager.containsClickAction("select-amount");
        String rawSelectAmount = ConfigManager.configManager.getString("menu.click-event.select-amount", "NONE");
        this.enableBuyMore = DialogInfoCustomActionPolicy.isNativeQuantityControlAvailable(
                item.getBuyMore(), menu != null, hasSelectAmount, rawSelectAmount);
        this.amount = getAmount(amount);
    }

    @Override
    public void constructGUI() {
        if (CacheManager.cacheManager.getObjectCache(player) == null) {
            LanguageManager.languageManager.sendStringText(player, "error.player-not-found", "player", player.getName());
            return;
        }
        String itemName = item.getDisplayName(player);
        String title = getDialogText("info.title", "item-name", itemName, "amount", String.valueOf(amount));
        DialogView.Builder builder = DialogView.builder(title);
        builder.keepOpenAfterAction(ConfigManager.configManager.getBoolean("menu.dialog.not-auto-close"));
        ItemStack displayItem = item.getDisplayItem(player);
        if (ConfigManager.configManager.getBoolean("menu.dialog.info.display-item") &&
                !displayItem.getType().isAir()) {
            builder.item(displayItem);
        }
        List<String> content = new ArrayList<>();
        if (displayItem.hasItemMeta()) {
            List<String> lore = UltimateShop.methodUtil.getItemLore(displayItem.getItemMeta());
            if (lore != null) content.addAll(lore);
        }
        content.addAll(ModifyDisplayItem.getModifiedLore(player, amount, item, false, true, "general"));
        if (!content.isEmpty()) {
            builder.body(String.join("\n", content));
        }
        boolean b = ConfigManager.configManager.getBoolean("placeholder.click.enabled");
        if (!item.getBuyPrice().empty) {
            builder.action(DialogAction.of("buy",
                    getDialogText("info.buttons.buy", "item-name", itemName), response -> BuyProductMethod.startBuy(item, player, !b, false, amount)));
        }
        if (!item.getRawSellPrice().empty) {
            builder.action(DialogAction.of("sell", getDialogText("info.buttons.sell", "item-name", itemName),
                    response -> {
                        if (!item.openPriceModifierMenu(player)) {
                            SellProductMethod.startSell(item, player, !b, false, amount);
                        }
                    }));
            if (ConfigManager.configManager.containsClickAction("sell-all") && item.isEnableSellAll()) {
                builder.action(DialogAction.of("sell_all", getDialogText("info.buttons.sell-all", "item-name", itemName),
                        response -> {
                            if (!item.openPriceModifierMenu(player)) {
                                int maxAmount = menu == null
                                        ? 64
                                        : menu.getSection().getInt("max-amount", 64);
                                SellProductMethod.startSell(item, player, !b, false, true,
                                        maxAmount);
                            }
                        }));
            }
        }
        if (enableBuyMore) {
            builder.action(DialogAction.of("amount", getDialogText("info.buttons.buy-more", "item-name", itemName),
                    response -> new DialogBuyMoreGUI(player, item, this, amount).openGUI(true)));
        }
        addCustomActions(builder);
        builder.action(DialogAction.of("back", getDialogText("info.buttons.back"), response -> {
            if (!MenuStatusManager.menuStatusManager.openPreviousGUI(player, null, item.getShop())) {
                ShopGUI.openGUI(player, item.getShopObject(), false, true);
            }
        }));
        dialog = builder.build();
    }

    private void addCustomActions(DialogView.Builder builder) {
        for (ClickType type : ClickType.values()) {
            String actionType = ConfigManager.configManager.getClickAction(type, item);
            if (CommonUtil.containsAnyString(actionType, "buy", "sell", "buy-or-sell", "sell-all", "select-amount")) continue;
            ConfigurationSection section = ConfigManager.configManager.getSection("menu.click-event-actions." + actionType);
            if (section == null || section.getBoolean("buy-only", false) && item.getBuyPrice().empty
                    || section.getBoolean("sell-only", false) && item.getSellPrice().empty) continue;
            // Native quantity input already covers plain buy_more_menu duplicates; stacks stay distinct.
            if (!DialogInfoCustomActionPolicy.shouldShowInInfo(section, enableBuyMore, this::lookupBuyMoreMenuConfigs)) continue;
            // Per-click callback: the same action bound twice keeps both buttons with their own ClickType.
            builder.action(DialogAction.of("click_" + type.name(), section.getString("display-name", actionType), response -> {
                ObjectAction action = new ObjectAction(section, item);
                action.runAllActions(new ObjectThingRun(player, type));
                if (action.getLastTradeStatus() != null && action.getLastTradeStatus().getStatus() != ProductTradeStatus.Status.DONE) {
                    item.getFailAction().runAllActions(new ObjectThingRun(player, type));
                }
            }));
        }
    }

    @Override
    public ObjectMenu getMenu() {
        return menu;
    }

    private ConfigurationSection lookupBuyMoreMenuConfigs(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return null;
        }
        try {
            File file = new File(UltimateShop.instance.getDataFolder(),
                    ObjectMenu.BUY_MORE_MENU_FOLDER + "/" + fileName.trim() + ".yml");
            if (!file.isFile()) {
                return null;
            }
            return YamlConfiguration.loadConfiguration(file);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    public int getAmount(String amountString) {
        if (!enableBuyMore) {
            return 1;
        }
        int realAmount;
        try {
            realAmount = Integer.parseInt(amountString);
            if (realAmount < 1) {
                realAmount = 1;
            } else if (realAmount > menu.getSection().getInt("max-amount", 64)) {
                realAmount = Math.max(1, menu.getSection().getInt("max-amount", 64));
            }
        }
        catch (Throwable e) {
            realAmount = 1;
        }
        return realAmount;
    }
}
