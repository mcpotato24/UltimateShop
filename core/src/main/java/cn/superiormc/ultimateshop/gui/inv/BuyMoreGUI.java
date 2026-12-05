package cn.superiormc.ultimateshop.gui.inv;

import cn.superiormc.ultimateshop.UltimateShop;
import cn.superiormc.ultimateshop.gui.InvGUI;
import cn.superiormc.ultimateshop.gui.dialog.DialogBuyMoreGUI;
import cn.superiormc.ultimateshop.managers.ConfigManager;
import cn.superiormc.ultimateshop.managers.ErrorManager;
import cn.superiormc.ultimateshop.methods.Product.BuyProductMethod;
import cn.superiormc.ultimateshop.methods.Product.SellProductMethod;
import cn.superiormc.ultimateshop.methods.ProductTradeStatus;
import cn.superiormc.ultimateshop.objects.ObjectThingRun;
import cn.superiormc.ultimateshop.objects.buttons.AbstractButton;
import cn.superiormc.ultimateshop.objects.buttons.ButtonType;
import cn.superiormc.ultimateshop.objects.buttons.ObjectItem;
import cn.superiormc.ultimateshop.objects.buttons.ObjectMoreBuyButton;
import cn.superiormc.ultimateshop.objects.buttons.ObjectMoreDisplayButton;
import cn.superiormc.ultimateshop.objects.buttons.subobjects.ObjectDisplayItemStack;
import cn.superiormc.ultimateshop.objects.items.ObjectAction;
import cn.superiormc.ultimateshop.objects.menus.BuyMoreQuantity;
import cn.superiormc.ultimateshop.objects.menus.MenuSender;
import cn.superiormc.ultimateshop.objects.menus.ObjectMenu;
import cn.superiormc.ultimateshop.objects.menus.ObjectMoreMenu;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

public class BuyMoreGUI extends InvGUI {

    private final ObjectItem item;

    private final ObjectMoreMenu menu;

    private int nowingAmount;

    private BuyMoreGUI(Player owner, ObjectItem item, ObjectMoreMenu menu) {
        super(owner);
        this.item = item;
        this.menu = menu;
        this.nowingAmount = 1;
    }

    @Override
    public void constructGUI() {
        if (menu == null) {
            return;
        }
        setAmount(nowingAmount);
        menuButtons = menu.getMenu(MenuSender.of(player, "inventory"));
        menuItems = getMenuItems(player);
        title = menu.getString("title", "Buy More Menu");
        if (Objects.isNull(inv)) {
            inv = UltimateShop.methodUtil.createNewInv(player, menu.getInt("size", 54), title, this);
        }
        for (int slot : menuButtons.keySet()) {
            inv.setItem(slot, menuItems.get(slot));
        }
    }

    @Override
    public ObjectMenu getMenu() {
        return menu;
    }

    public ObjectItem getProduct() {
        return item;
    }

    public int getAmount() {
        return nowingAmount;
    }

    public int getMaxAmount() {
        return Math.max(1, menu.getSection().getInt("max-amount", 64));
    }

    public void changeAmount(long change) {
        long boundedChange = Math.max(1L - nowingAmount, Math.min((long) getMaxAmount() - nowingAmount, change));
        setAmount(nowingAmount + boundedChange);
    }

    private void setAmount(long amount) {
        nowingAmount = (int) Math.max(1L, Math.min(getMaxAmount(), amount));
    }

    @Override
    public ItemStack getMenuItem(Player player, int slot) {
        AbstractButton button = menuButtons.get(slot);
        if (button == null) {
            button = menu.getUiMenu(MenuSender.of(player, "inventory")).get(slot);
        }
        if (button == null) {
            return super.getMenuItem(player, slot);
        }
        int amount = button.type == ButtonType.BUY_MORE_DISPLAY || button.type == ButtonType.BUY_MORE_CONFIRM
            ? nowingAmount : 1;
        return button.getDisplayItem(player, amount).getItemStack();
    }

    @Override
    public boolean clickEventHandle(Inventory inventory, ClickType type, int slot) {
        AbstractButton button = menuButtons.get(slot);
        if (button == null) {
            return true;
        }
        switch (button.type) {
            case BUY_MORE_SELECT_AMOUNT:
                int maxSelected = menu.getMaximumSelectedAmount();
                boolean hideInvalid = menu.isHideInvalidAmountButtons();
                long addAmount = button.config.getLong("add-amount", 0L);
                if (addAmount != 0L) {
                    long target = BuyMoreQuantity.applyDelta(nowingAmount, addAmount);
                    if (hideInvalid) {
                        if (!BuyMoreQuantity.isSelectionChangeAllowed(nowingAmount, target, maxSelected)) {
                            return true;
                        }
                        nowingAmount = (int) target;
                    } else {
                        nowingAmount = BuyMoreQuantity.legacyClampSelection(target, maxSelected);
                    }
                } else if (button.config.getLong("set-amount", -1L) != -1L) {
                    long target = button.config.getLong("set-amount", nowingAmount);
                    if (hideInvalid) {
                        if (!BuyMoreQuantity.isSelectionChangeAllowed(nowingAmount, target, maxSelected)) {
                            return true;
                        }
                        nowingAmount = (int) target;
                    } else {
                        nowingAmount = BuyMoreQuantity.legacyClampSelection(target, maxSelected);
                    }
                } else {
                    ErrorManager.errorManager.sendErrorMessage("§cError: Can not find add-amount section " +
                                    "in select amount button, or you are setting add-amount to 0?");
                    return true;
                }
                break;
            case BUY_MORE_DISPLAY:
            break;
            case BUY_MORE_CONFIRM:
                OptionalInt trade = resolveConfirmationTradeAmount(menu, player, nowingAmount);
                if (trade.isEmpty()) {
                    openStackOrFallback(player, item, menu);
                    return true;
                }
                boolean b = ConfigManager.configManager.getBoolean("placeholder.click.enabled");
                String clickType = ConfigManager.configManager.getClickAction(type, button);
                if (((ObjectMoreBuyButton)button).getClickType() != null) {
                    clickType = ((ObjectMoreBuyButton)button).getClickType().toLowerCase();
                }
                // Trade multiplier applied once here; the click-event action
                // below runs its own configured amounts, never scaled.
                int tradeAmount = trade.getAsInt();
                switch (clickType) {
                    case "buy" :
                        if (!item.getBuyPrice().empty) {
                            BuyProductMethod.startBuy(item,
                                    player,
                                    !b,
                                    false,
                                    tradeAmount);
                        }
                        break;
                    case "sell" :
                        if (!item.getSellPrice().empty) {
                            SellProductMethod.startSell(item,
                                    player,
                                    !b,
                                    false,
                                    tradeAmount);
                        }
                        break;
                    case "buy-or-sell" :
                        if (item.getBuyPrice().empty && !item.getSellPrice().empty) {
                            SellProductMethod.startSell(item, player, !b,
                                    false,
                                    tradeAmount);
                        } else {
                            BuyProductMethod.startBuy(item, player, !b,
                                    false,
                                    tradeAmount);
                        }
                        break;
                    case "sell-all" :
                        if (!item.getSellPrice().empty && item.isEnableSellAll()) {
                            SellProductMethod.startSell(item,
                                    player,
                                    !b,
                                    false,
                                    true,
                                    tradeAmount);
                        }
                        break;
                }
                if (!UltimateShop.freeVersion) {
                    ObjectAction action = new ObjectAction(
                            ConfigManager.configManager.getSection("menu.click-event-actions." + clickType),
                            item);
                    action.runAllActions(new ObjectThingRun(player, type));
                    if (action.getLastTradeStatus() != null && action.getLastTradeStatus().getStatus() != ProductTradeStatus.Status.DONE) {
                        item.getFailAction().runAllActions(new ObjectThingRun(player, type));
                    }
                }
                break;
            default:
            button.clickEvent(type, player);
            break;
        }
        constructGUI();
        return true;
    }

    public Map<Integer, ItemStack> getMenuItems(Player player) {
        Map<Integer, AbstractButton> tempVal1 = menuButtons;
        Map<Integer, ItemStack> resultItems = new HashMap<>();
        OptionalInt trade = resolveConfirmationTradeAmount(menu, player, nowingAmount);
        boolean stackPreview = menu != null && menu.isStackConfigured() && trade.isPresent();
        boolean hideInvalid = menu != null && menu.isHideInvalidAmountButtons();
        for (int i : tempVal1.keySet()) {
            AbstractButton tempVal2 = tempVal1.get(i);
            if (tempVal2.type == ButtonType.BUY_MORE_DISPLAY) {
                ObjectMoreDisplayButton tempVal3;
                tempVal3 = (ObjectMoreDisplayButton) tempVal2;
                if (stackPreview) {
                    resultItems.put(i, tempVal3.getDisplayItem(player, nowingAmount, true, menu.getStackSize()).getItemStack());
                } else {
                    resultItems.put(i, tempVal3.getDisplayItem(player, nowingAmount).getItemStack());
                }
            } else if (tempVal2.type == ButtonType.BUY_MORE_CONFIRM) {
                ObjectMoreBuyButton tempVal4;
                tempVal4 = (ObjectMoreBuyButton) tempVal2;
                if (trade.isEmpty()) {
                    resultItems.put(i, ObjectDisplayItemStack.getAir().getItemStack());
                } else {
                    resultItems.put(i, tempVal4.getDisplayItem(player, trade.getAsInt()).getItemStack());
                }
            } else if (tempVal2.type == ButtonType.BUY_MORE_SELECT_AMOUNT && hideInvalid && isAmountButtonHidden(tempVal2)) {
                resultItems.put(i, ObjectDisplayItemStack.getAir().getItemStack());
            } else {
                resultItems.put(i, tempVal2.getDisplayItem(player, 1).getItemStack());
            }
        }
        return resultItems;
    }

    // Render and confirm share this single evaluation, so the previewed price
    // is the traded one and stack failures surface as empty, not units.
    static OptionalInt resolveConfirmationTradeAmount(ObjectMoreMenu menu, Player player, int selected) {
        if (menu == null) {
            return OptionalInt.of(BuyMoreQuantity.legacyClampSelection(selected,
                    BuyMoreQuantity.DEFAULT_MAX_AMOUNT));
        }
        if (!menu.isStackConfigured()) {
            return OptionalInt.of(BuyMoreQuantity.legacyClampSelection(selected,
                    menu.getMaximumSelectedAmount()));
        }
        if (menu.isStackTradeEligible(player)) {
            return OptionalInt.of(menu.getTradeAmount(selected));
        }
        return OptionalInt.empty();
    }

    // Any stack intent skips dialog/form inputs, eligible or not.
    public static boolean shouldRedirectStackEntry(ObjectMoreMenu menu) {
        return menu != null && menu.isStackConfigured();
    }

    // A quantity button renders as air when its exact result would leave
    // 1..max or not change the selection. Misconfigured buttons hide too;
    // clicking one still reports the config error.
    private boolean isAmountButtonHidden(AbstractButton button) {
        if (menu == null || button == null || button.config == null) {
            return true;
        }
        int maxSelected = menu.getMaximumSelectedAmount();
        if (button.config.getLong("add-amount", 0L) != 0L) {
            return !BuyMoreQuantity.isSelectionChangeAllowed(nowingAmount,
                    BuyMoreQuantity.applyDelta(nowingAmount, button.config.getLong("add-amount", 0L)),
                    maxSelected);
        }
        if (button.config.getLong("set-amount", -1L) != -1L) {
            return !BuyMoreQuantity.isSelectionChangeAllowed(nowingAmount,
                    button.config.getLong("set-amount", nowingAmount),
                    maxSelected);
        }
        return true;
    }

    public static void openGUI(Player player, ObjectItem item) {
        if (item == null) {
            return;
        }
        openGUI(player, item, item.getBuyMoreMenu());
    }

    public static void openGUI(Player player, ObjectItem item, ObjectMoreMenu menu) {
        if (item == null || menu == null || menu.getConfig() == null) {
            return;
        }
        if (ConfigManager.configManager.getBoolean("menu.buy-more-menu.not-open-when-invalid") && menu.isInvalid()) {
            return;
        }
        if (menu.isStackConfigured()) {
            openStackOrFallback(player, item, menu);
            return;
        }
        if (menu.isUseDialog(player)) {
            new DialogBuyMoreGUI(player, item, menu).openGUI(true);
            return;
        }
        BuyMoreGUI gui = new BuyMoreGUI(player, item, menu);
        gui.openGUI(true);
    }

    // Eligible stacks open the stack inventory; anything else resolves the
    // ordinary menu as inventory too (dialog routing would loop back through
    // the stack-intent item menu). Fails closed when no ordinary menu exists.
    public static void openStackOrFallback(Player player, ObjectItem item, ObjectMoreMenu menu) {
        if (player == null || item == null) {
            return;
        }
        if (menu != null && menu.isStackMode() && menu.isStackTradeEligible(player)) {
            openInventoryGUI(player, item, menu);
            return;
        }
        ObjectMoreMenu fallback = resolveNormalMenu(item);
        if (fallback == null) {
            return;
        }
        openInventoryGUI(player, item, fallback);
    }

    private static ObjectMoreMenu resolveNormalMenu(ObjectItem item) {
        ConfigurationSection fallbackSection;
        if (item.getBuyPrice().empty) {
            if (item.getSellPrice().empty) {
                return null;
            }
            fallbackSection = ConfigManager.configManager.getSectionOrDefault(
                    "menu.buy-more", "menu.buy-more-menu.only-sell");
        } else if (item.getSellPrice().empty) {
            fallbackSection = ConfigManager.configManager.getSectionOrDefault(
                    "menu.buy-more", "menu.buy-more-menu.only-buy");
        } else {
            fallbackSection = ConfigManager.configManager.getSectionOrDefault(
                    "menu.buy-more", "menu.buy-more-menu.default");
        }
        if (fallbackSection == null) {
            return null;
        }
        ObjectMoreMenu fallback = new ObjectMoreMenu(fallbackSection, item);
        if (fallback.getConfig() == null) {
            return null;
        }
        if (fallback.isStackConfigured() || fallback.isStackMode()) {
            return null;
        }
        return fallback;
    }

    // Forces the chest quantity menu even when dialogs are enabled; keeps the invalid-menu gate.
    public static void openInventoryGUI(Player player, ObjectItem item, ObjectMoreMenu menu) {
        if (item == null || menu == null || menu.getConfig() == null) {
            return;
        }
        if (menu.isStackConfigured() && !menu.isStackTradeEligible(player)) {
            menu = resolveNormalMenu(item);
            if (menu == null) {
                return;
            }
        }
        if (ConfigManager.configManager.getBoolean("menu.buy-more-menu.not-open-when-invalid") && menu.isInvalid()) {
            return;
        }
        BuyMoreGUI gui = new BuyMoreGUI(player, item, menu);
        gui.openGUI(true);
    }
}
