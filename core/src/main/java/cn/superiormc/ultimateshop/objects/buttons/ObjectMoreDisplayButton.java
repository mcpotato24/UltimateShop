package cn.superiormc.ultimateshop.objects.buttons;

import cn.superiormc.ultimateshop.UltimateShop;
import cn.superiormc.ultimateshop.managers.ConfigManager;
import cn.superiormc.ultimateshop.objects.buttons.subobjects.ObjectDisplayItem;
import cn.superiormc.ultimateshop.objects.buttons.subobjects.ObjectDisplayItemStack;
import cn.superiormc.ultimateshop.objects.menus.BuyMoreQuantity;
import cn.superiormc.ultimateshop.utils.CommonUtil;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public class ObjectMoreDisplayButton extends AbstractButton {

    private final ObjectItem item;

    private final ObjectDisplayItem paddingItem;

    private final int slotIndex;

    public ObjectMoreDisplayButton(ConfigurationSection config,
                                   ConfigurationSection paddingItemConfig,
                                   ObjectItem item,
                                   int slotIndex) {
        super(config);
        this.item = item;
        this.slotIndex = slotIndex;
        this.paddingItem = paddingItemConfig == null ? null : new ObjectDisplayItem(paddingItemConfig, null);
        this.type = ButtonType.BUY_MORE_DISPLAY;
    }

    @Override
    public ObjectDisplayItemStack getDisplayItem(Player player, int multi) {
        ItemStack tempVal1 = item.getDisplayItem(player);
        if (tempVal1 == null) {
            return ObjectDisplayItemStack.getAir();
        }
        tempVal1 = tempVal1.clone();
        int maxStack;
        if (ConfigManager.configManager.getBoolean("menu.buy-more-menu.display-item-max-stack") &&
        CommonUtil.getMinorVersion(20, 5)) {
            ItemMeta meta = tempVal1.getItemMeta();
            if (meta != null) {
                meta.setMaxStackSize(99);
            }
            tempVal1.setItemMeta(meta);
            maxStack = 99;
        } else {
            maxStack = tempVal1.getMaxStackSize();
        }
        int displayAmount = multi - (slotIndex * maxStack);
        if (displayAmount <= 0) {
            if (slotIndex > 0 && paddingItem != null) {
                return paddingItem.getDisplayItem(player);
            }
            return ObjectDisplayItemStack.getAir();
        }
        tempVal1.setAmount(Math.min(displayAmount, maxStack));
        return new ObjectDisplayItemStack(tempVal1);
    }

    // Stack preview: icons count selected stacks off a clone, name kept, only
    // the x{size} lore appended.
    public ObjectDisplayItemStack getDisplayItem(Player player, int selected, boolean stackMode, int stackSize) {
        if (!stackMode) {
            return getDisplayItem(player, selected);
        }
        ItemStack rawDisplay = item.getDisplayItem(player);
        if (rawDisplay == null) {
            return ObjectDisplayItemStack.getAir();
        }
        rawDisplay = rawDisplay.clone();
        int validStackSize = BuyMoreQuantity.validStackSize(stackSize);
        int maxStack;
        if (ConfigManager.configManager.getBoolean("menu.buy-more-menu.display-item-max-stack") &&
        CommonUtil.getMinorVersion(20, 5)) {
            ItemMeta meta = rawDisplay.getItemMeta();
            if (meta != null) {
                meta.setMaxStackSize(99);
            }
            rawDisplay.setItemMeta(meta);
            maxStack = 99;
        } else {
            maxStack = rawDisplay.getMaxStackSize();
        }
        if (maxStack < 1) {
            maxStack = 1;
        }
        int displayAmount = Math.max(selected, 1) - (slotIndex * maxStack);
        if (displayAmount <= 0) {
            if (slotIndex > 0 && paddingItem != null) {
                return paddingItem.getDisplayItem(player);
            }
            return ObjectDisplayItemStack.getAir();
        }
        rawDisplay.setAmount(Math.min(displayAmount, maxStack));
        ItemMeta loreMeta = rawDisplay.getItemMeta();
        if (loreMeta != null) {
            List<String> updatedLore = BuyMoreQuantity.withStackLoreLine(
                    UltimateShop.methodUtil.getItemLore(loreMeta),
                    validStackSize);
            UltimateShop.methodUtil.setItemLore(loreMeta, updatedLore, player);
            rawDisplay.setItemMeta(loreMeta);
        }
        return new ObjectDisplayItemStack(rawDisplay);
    }
}
