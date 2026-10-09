package cn.superiormc.ultimateshop.gui.dialog;

import cn.superiormc.ultimateshop.UltimateShop;
import cn.superiormc.ultimateshop.methods.ModifyDisplayItem;
import cn.superiormc.ultimateshop.objects.buttons.ObjectItem;
import cn.superiormc.ultimateshop.objects.buttons.subobjects.ObjectDisplayItemStack;
import cn.superiormc.ultimateshop.objects.menus.ObjectMenu;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class DialogProductTooltip {

    private DialogProductTooltip() {
    }

    public static boolean isBlankLine(@Nullable String line) {
        return line == null || line.trim().isEmpty();
    }

    public static List<String> normalizeTooltipLines(@Nullable List<String> lore) {
        if (lore == null || lore.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> copy = new ArrayList<>(lore);
        int start = 0;
        while (start < copy.size() && isBlankLine(copy.get(start))) {
            start++;
        }
        int end = copy.size() - 1;
        while (end >= start && isBlankLine(copy.get(end))) {
            end--;
        }
        if (start > end) {
            return new ArrayList<>();
        }
        List<String> result = new ArrayList<>();
        for (int i = start; i <= end; i++) {
            String line = copy.get(i);
            result.add(line == null ? "" : line);
        }
        return result;
    }

    @Nullable
    public static String toTooltipText(@Nullable List<String> lore) {
        List<String> normalized = normalizeTooltipLines(lore);
        if (normalized.isEmpty()) {
            return null;
        }
        return String.join("\n", normalized);
    }

    @Nullable
    public static List<String> getProductLoreTemplate(@Nullable ObjectMenu menu) {
        if (menu == null) {
            return null;
        }
        ConfigurationSection config = menu.getConfig();
        if (config == null || !config.contains("dialog.product-lore")) {
            return null;
        }
        return new ArrayList<>(config.getStringList("dialog.product-lore"));
    }

    @SuppressWarnings("deprecation")
    public static void applyProductLore(Player player,
                                        ObjectMenu menu,
                                        ObjectDisplayItemStack display) {
        if (menu == null || display == null || display.getItem() == null) {
            return;
        }
        ObjectItem item = display.getItem();
        List<String> template = getProductLoreTemplate(menu);
        if (template == null) {
            return;
        }
        ItemStack pricingSnapshot = item.getDisplayItem(player).clone();
        List<String> rendered = ModifyDisplayItem.getDialogProductLore(player, item, template, pricingSnapshot);
        List<String> normalized = normalizeTooltipLines(rendered);
        ItemMeta meta = display.getMeta();
        if (meta == null) {
            return;
        }
        if (normalized.isEmpty()) {
            meta.setLore(null);
        } else {
            UltimateShop.methodUtil.setItemLore(meta, normalized, player);
        }
        display.setItemMeta(meta);
    }
}
