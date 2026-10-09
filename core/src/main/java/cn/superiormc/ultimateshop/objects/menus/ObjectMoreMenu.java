package cn.superiormc.ultimateshop.objects.menus;

import cn.superiormc.ultimateshop.managers.ConfigManager;
import cn.superiormc.ultimateshop.objects.buttons.*;
import cn.superiormc.ultimateshop.objects.buttons.subobjects.ObjectDisplayItem;
import cn.superiormc.ultimateshop.objects.items.ThingType;
import cn.superiormc.ultimateshop.objects.items.products.ObjectProducts;
import cn.superiormc.ultimateshop.objects.items.products.ObjectSingleProduct;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ObjectMoreMenu extends ObjectMenu {

    private final ObjectItem item;

    private final List<Integer> displayItemSlots = new ArrayList<>();

    private final ConfigurationSection section;

    private boolean invalid;

    public ObjectMoreMenu(ConfigurationSection section, ObjectItem item) {
        super(section.getString("menu", "buy-more"), item);
        this.item = item;
        this.type = MenuType.More;
        this.section = section;
        this.invalid = true;
        initDisplayItem();
        initConfirmItem();
        initSelectAmountItem();
    }

    private void initDisplayItem() {
        if (menuConfigs == null) {
            return;
        }
        ConfigurationSection paddingItemSection = menuConfigs.getConfigurationSection("display-items-padding-item");
        List<String> displayItems = getConfiguredDisplayItems();
        if (!displayItems.isEmpty()) {
            parseLayout(menuConfigs.getStringList("layout"), (slot, id) -> {
                int index = displayItems.indexOf(id);
                if (index < 0) {
                    return;
                }
                displayItemSlots.add(slot);
                getButtons().put(slot, new ObjectMoreDisplayButton(
                        null,
                        paddingItemSection,
                        item,
                        index
                ));
            });
            return;
        }

        String displayItem = menuConfigs.getString("display-item");
        if (displayItem == null) {
            return;
        }

        parseLayout(menuConfigs.getStringList("layout"), (slot, id) -> {
            if (displayItem.equals(id)) {
                displayItemSlots.add(slot);
                getButtons().put(slot, new ObjectMoreDisplayButton(
                        null,
                        paddingItemSection,
                        item,
                        displayItemSlots.size() - 1
                ));
            }
        });
    }

    private List<String> getConfiguredDisplayItems() {
        Object rawItems = menuConfigs.get("display-items");
        if (!(rawItems instanceof List<?> itemList)) {
            return List.of();
        }

        Set<String> result = new LinkedHashSet<>();
        for (Object rawItem : itemList) {
            String parsedItem = parseDisplayItem(rawItem);
            if (parsedItem != null && !parsedItem.isEmpty()) {
                result.add(parsedItem);
            }
        }
        return new ArrayList<>(result);
    }

    private String parseDisplayItem(Object rawItem) {
        if (rawItem == null) {
            return null;
        }
        return String.valueOf(rawItem).trim();
    }

    private void initConfirmItem() {
        if (menuConfigs == null) {
            return;
        }
        ConfigurationSection tempVal1 = menuConfigs.getConfigurationSection("confirm-items");
        if (tempVal1 == null) {
            return;
        }

        for (String button : tempVal1.getKeys(false)) {
            ObjectMoreBuyButton buyButton = new ObjectMoreBuyButton(tempVal1.getConfigurationSection(button), item);
            buttonItems.put(button, buyButton);
            if (!buyButton.isInvalid()) {
                invalid = false;
            }
        }

        parseLayout(menuConfigs.getStringList("layout"), (slot, id) -> {
            AbstractButton btn = buttonItems.get(id);
            if (btn != null) {
                getButtons().put(slot, btn);
            }
        });
    }

    private void initSelectAmountItem() {
        if (menuConfigs == null) {
            return;
        }
        ConfigurationSection tempVal1 = menuConfigs.getConfigurationSection("amount-items");
        if (tempVal1 == null) {
            return;
        }
        for (String button : tempVal1.getKeys(false)) {
            buttonItems.put(button, new ObjectMoreButton(tempVal1.getConfigurationSection(button)));
        }

        parseLayout(menuConfigs.getStringList("layout"), (slot, id) -> {
            AbstractButton btn = buttonItems.get(id);
            if (btn != null) {
                getButtons().put(slot, btn);
            }
        });
    }

    public int getDisplayItemSlot() {
        if (displayItemSlots.isEmpty()) {
            return -1;
        }
        return displayItemSlots.get(0);
    }
    public ConfigurationSection getSection() {
        return section;
    }

    public boolean isInvalid() {
        return invalid;
    }

    /** Inline override wins, menu yaml is the fallback. */
    public String getQuantityMode() {
        return BuyMoreQuantity.resolveQuantityMode(section, menuConfigs);
    }

    /** Stack intent, whether or not the config is valid. */
    public boolean isStackConfigured() {
        return BuyMoreQuantity.isStackConfigured(getQuantityMode());
    }

    /** Config-level switch; invalid config fails safe to normal mode. */
    public boolean isStackMode() {
        return BuyMoreQuantity.isStackMode(
                BuyMoreQuantity.resolveQuantityMode(section, menuConfigs),
                BuyMoreQuantity.resolveRawStackSize(section, menuConfigs),
                BuyMoreQuantity.resolveRawMaxAmount(section, menuConfigs));
    }

    /** Explicit 64 holds even for naturally smaller stacks (e.g. 16). */
    public int getStackSize() {
        return BuyMoreQuantity.validStackSize(
                BuyMoreQuantity.resolveRawStackSize(section, menuConfigs));
    }

    /** Counts selected entries: units normally, stacks in stack mode. */
    public int getMaximumSelectedAmount() {
        if (isStackMode()) {
            return BuyMoreQuantity.validMaxAmount(
                    BuyMoreQuantity.resolveRawMaxAmount(section, menuConfigs));
        }
        return BuyMoreQuantity.resolveNormalMaxAmount(section);
    }

    /** Absent means stacks-only: hide for stacks, legacy clamp otherwise. */
    public boolean isHideInvalidAmountButtons() {
        return BuyMoreQuantity.resolveHideInvalidAmountButtons(section, menuConfigs, isStackMode());
    }

    /** Pipeline multiplier, applied once; gate stack calls on eligibility. */
    public int getTradeAmount(int selected) {
        return BuyMoreQuantity.tradeAmount(
                selected, getStackSize(), getMaximumSelectedAmount(), isStackMode());
    }

    // Vanilla-only gate: the multiplier must never exponentiate bundle contents.
    public boolean isStackProductEligible() {
        if (item == null) {
            return false;
        }
        ObjectProducts products = item.getReward();
        if (products == null || products.singleProducts == null
                || products.singleProducts.size() != 1) {
            return false;
        }
        ObjectSingleProduct single = new ArrayList<>(products.singleProducts).get(0);
        if (single == null || single.type != ThingType.VANILLA_ITEM
                || !single.isStatic() || single.singleSection == null) {
            return false;
        }
        if (!BuyMoreQuantity.isPlainVanillaProductSection(single.singleSection)) {
            return false;
        }
        ConfigurationSection displaySection = resolveDisplaySection();
        if (!BuyMoreQuantity.isPlainVanillaDisplaySection(displaySection)) {
            return false;
        }
        if (displaySection != null && hasConditionalDisplay()) {
            return false;
        }
        return true;
    }

    private ConfigurationSection resolveDisplaySection() {
        if (item.getItemConfig() == null) {
            return null;
        }
        ConfigurationSection display = item.getItemConfig().getConfigurationSection("display-item");
        if (display != null) {
            return display;
        }
        return getShopGeneralConfigs() == null
                ? null
                : getShopGeneralConfigs().getConfigurationSection("display-item");
    }

    private boolean hasConditionalDisplay() {
        String displayConditionKey = ConfigManager.configManager.getString("conditions.display-item-key");
        if (displayConditionKey == null || displayConditionKey.isEmpty()) {
            return true;
        }
        if (item.getItemConfig() != null && item.getItemConfig().isConfigurationSection(displayConditionKey)) {
            return true;
        }
        ConfigurationSection general = getShopGeneralConfigs();
        return general != null && general.isConfigurationSection(displayConditionKey);
    }

    private ConfigurationSection getShopGeneralConfigs() {
        if (item.getShopObject() == null || item.getShopObject().getShopConfig() == null) {
            return null;
        }
        return item.getShopObject().getShopConfig().getConfigurationSection("general-configs");
    }

    // Runtime gate reusing the displayed item only: no product resolution, so
    // no trade side effects. Material equality is visual-only; metadata is
    // never compared.
    public boolean isStackTradeEligible(Player player) {
        if (!isStackMode() || !isStackProductEligible() || player == null) {
            return false;
        }
        try {
            ObjectDisplayItem displayObject = item.getDisplayItemObject();
            if (displayObject == null) {
                return false;
            }
            if (displayObject.getAmountPlaceholder(player) != 1) {
                return false;
            }
            Material productMaterial = BuyMoreQuantity.resolveVanillaMaterial(
                    new ArrayList<>(item.getReward().singleProducts).get(0).singleSection);
            if (productMaterial == null || productMaterial.getMaxStackSize() <= 1) {
                return false;
            }
            ItemStack displayRaw = item.getDisplayItem(player);
            if (displayRaw == null || displayRaw.getType().isAir()) {
                return false;
            }
            return displayRaw.getType() == productMaterial;
        } catch (RuntimeException ignored) {
            return false;
        }
    }
}
