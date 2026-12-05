package cn.superiormc.ultimateshop.gui.dialog;

import cn.superiormc.ultimateshop.api.ShopHelper;
import cn.superiormc.ultimateshop.gui.DialogGUI;
import cn.superiormc.ultimateshop.gui.ProductUIModel;
import cn.superiormc.ultimateshop.gui.inv.ShopGUI;
import cn.superiormc.ultimateshop.managers.CacheManager;
import cn.superiormc.ultimateshop.managers.ConfigManager;
import cn.superiormc.ultimateshop.managers.LanguageManager;
import cn.superiormc.ultimateshop.UltimateShop;
import cn.superiormc.ultimateshop.managers.MenuStatusManager;
import cn.superiormc.ultimateshop.methods.ProductTradeStatus;
import cn.superiormc.ultimateshop.objects.ObjectThingRun;
import cn.superiormc.ultimateshop.objects.buttons.ObjectItem;
import cn.superiormc.ultimateshop.objects.items.ObjectAction;
import cn.superiormc.ultimateshop.objects.menus.MenuSender;
import cn.superiormc.ultimateshop.objects.menus.ObjectMenu;
import cn.superiormc.ultimateshop.objects.menus.ObjectMoreMenu;
import cn.superiormc.ultimateshop.utils.CommonUtil;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class DialogInfoGUI extends DialogGUI {

    private final ObjectItem item;

    private final ObjectMoreMenu menu;

    private final int amount;

    private final int buyAmount;

    private final int sellAmount;

    private final boolean enableBuyMore;

    private final Runnable backAction;

    private final List<ProductUIModel.Action> extraActions;

    public DialogInfoGUI(Player player, ObjectItem item) {
        this(player, item, null);
    }

    public DialogInfoGUI(Player player, ObjectItem item, String amount) {
        this(player, item, amount, null);
    }

    public DialogInfoGUI(Player player, ObjectItem item, String amount, Runnable backAction) {
        this(player, item, amount, backAction, null);
    }

    public DialogInfoGUI(
        Player player,
        ObjectItem item,
        String amount,
        Runnable backAction,
        List<ProductUIModel.Action> extraActions) {
        this(player, item, amount, backAction, extraActions, item.getBuyMoreMenu());
    }

    public DialogInfoGUI(
        Player player,
        ObjectItem item,
        String amount,
        Runnable backAction,
        List<ProductUIModel.Action> extraActions,
        ObjectMoreMenu menu) {
        super(player);
        this.extraActions = extraActions == null ? null : List.copyOf(extraActions);
        this.backAction = backAction;
        this.item = item;
        this.menu = menu;
        // Presence keeps NONE bound for inventory; only documented NEVER disables natively.
        boolean hasSelectAmount = ConfigManager.configManager.containsClickAction("select-amount");
        String rawSelectAmount = ConfigManager.configManager.getString("menu.click-event.select-amount", "NONE");
        this.enableBuyMore = DialogInfoCustomActionPolicy.isNativeQuantityControlAvailable(
                item.getBuyMore(), menu != null, hasSelectAmount, rawSelectAmount);
        this.buyAmount = amount == null ? item.getDefaultBuyAmount() : getAmount(amount);
        this.sellAmount = amount == null ? item.getDefaultSellAmount() : getAmount(amount);
        this.amount = item.getBuyPrice().empty ? sellAmount : buyAmount;
    }

    @Override
    public void constructGUI() {
        ObjectMenu sourceMenu = item.getShopObject().getShopMenuObject();
        if (CacheManager.cacheManager.getObjectCache(player) == null) {
            LanguageManager.languageManager.sendStringText(
                player, "error.player-not-found", "player", player.getName());
            return;
        }
        String itemName = item.getDisplayName(player);
        String title =
            ConfigManager.configManager.getMenuRendererText(
                sourceMenu == null ? null : sourceMenu.getConfig(),
                player, "dialog", "info.title", "", "item-name", itemName, "amount", String.valueOf(amount));
        DialogView.Builder builder = DialogView.builder(title);
        builder.keepOpenAfterAction(
            ConfigManager.configManager.getMenuRendererBoolean(
                sourceMenu == null ? null : sourceMenu.getConfig(),
                "dialog", "not-auto-close", true));
        ItemStack displayItem = item.getDisplayItem(player);
        if (ConfigManager.configManager.getMenuRendererBoolean(
            sourceMenu == null ? null : sourceMenu.getConfig(),
            "dialog", "info.display-item", true)
            && !displayItem.getType().isAir()) {
            builder.item(displayItem);
        }
        List<String> content =
            ShopHelper.getProductInfoContent(player, item, buyAmount, sellAmount, "dialog");
        if (!content.isEmpty()) {
            builder.body(String.join("\n", content));
        }
        ProductUIModel model = new ProductUIModel(item.getShopObject().getShopMenuObject(), player, "dialog");
        List<ProductUIModel.Action> actions = new ArrayList<>();
        if (extraActions == null) {
            actions.addAll(model.getPrimaryActions(item));
            actions.addAll(model.getExtraActions(item));
        } else {
            actions.addAll(extraActions);
        }
        for (ProductUIModel.Action action : actions) {
            builder.action(
                DialogAction.of(
                "product_" + action.id(),
                action.label(),
                response -> {
                    if (item.isVisibleInMenu("dialog")
                        && item.canDisplay(MenuSender.of(player, "dialog"))) {
                        action.execute(item, player, buyAmount, sellAmount);
                    }
                }));
        }
        if (enableBuyMore) {
            builder.action(DialogAction.of("amount",
                    ConfigManager.configManager.getMenuRendererText(
                            sourceMenu == null ? null : sourceMenu.getConfig(),
                            player, "dialog", "info.buttons.buy-more", "", "item-name", itemName),
                    response -> new DialogBuyMoreGUI(player, item, this, amount, menu).openGUI(true)));
        }
        addCustomActions(builder);
        builder.action(
            DialogAction.of(
            "back",
            ConfigManager.configManager.getMenuRendererText(
                sourceMenu == null ? null : sourceMenu.getConfig(),
                player, "dialog", "info.buttons.back", ""),
            response -> {
                if (backAction != null) {
                    backAction.run();
                } else if (!MenuStatusManager.menuStatusManager.openPreviousGUI(player, null, item.getShop())) {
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

    Runnable getBackAction() {
        return backAction;
    }

    List<ProductUIModel.Action> getExtraActions() {
        return extraActions;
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
        } catch (Throwable e) {
            realAmount = 1;
        }
        return realAmount;
    }
}
