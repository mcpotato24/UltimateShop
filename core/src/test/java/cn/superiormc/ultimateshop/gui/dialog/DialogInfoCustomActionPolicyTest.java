package cn.superiormc.ultimateshop.gui.dialog;

import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.configuration.ConfigurationSection;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DialogInfoCustomActionPolicyTest {

    private static MemoryConfiguration plainBuyMoreMenuAction(String menuFile) {
        MemoryConfiguration section = new MemoryConfiguration();
        section.set("display-name", "Quantity");
        ConfigurationSection single = section.createSection("1");
        single.set("type", "buy_more_menu");
        single.set("shop", "{shop}");
        single.set("item", "{item}");
        ConfigurationSection inline = single.createSection("buy-more-menu");
        inline.set("menu", menuFile);
        inline.set("max-amount", 128);
        return section;
    }

    private static Function<String, ConfigurationSection> menus(Map<String, String> modes) {
        Map<String, ConfigurationSection> configs = new HashMap<>();
        modes.forEach((name, mode) -> {
            MemoryConfiguration menu = new MemoryConfiguration();
            if (mode != null) {
                menu.set("quantity-mode", mode);
            }
            configs.put(name, menu);
        });
        return configs::get;
    }

    @Test
    public void plainCurrentProductDuplicateHiddenOnlyWhenNativeAvailable() {
        MemoryConfiguration section = plainBuyMoreMenuAction("buy-more-buy");
        Function<String, ConfigurationSection> lookup = menus(Map.of("buy-more-buy", "items"));
        assertTrue(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, lookup));
        assertFalse(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, lookup));
        assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, false, lookup));
    }

    @Test
    public void neverDisablesWhileNoneStaysAllowed() {
        assertTrue(DialogInfoCustomActionPolicy.isSelectAmountDisabled("NEVER"));
        assertTrue(DialogInfoCustomActionPolicy.isSelectAmountDisabled(" never "));
        assertTrue(DialogInfoCustomActionPolicy.isSelectAmountDisabled("LEFT;;NEVER"));
        assertFalse(DialogInfoCustomActionPolicy.isSelectAmountDisabled("NONE"));
        assertFalse(DialogInfoCustomActionPolicy.isSelectAmountDisabled("SHIFT_RIGHT"));
        assertFalse(DialogInfoCustomActionPolicy.isSelectAmountDisabled(null));

        assertFalse(DialogInfoCustomActionPolicy.isNativeQuantityControlAvailable(true, true, true, "NEVER"));
        assertTrue(DialogInfoCustomActionPolicy.isNativeQuantityControlAvailable(true, true, true, "NONE"));
        assertTrue(DialogInfoCustomActionPolicy.isNativeQuantityControlAvailable(true, true, true, "SHIFT_RIGHT"));
        assertFalse(DialogInfoCustomActionPolicy.isNativeQuantityControlAvailable(true, true, false, "NONE"));
        assertFalse(DialogInfoCustomActionPolicy.isNativeQuantityControlAvailable(true, false, true, "NONE"));
        assertFalse(DialogInfoCustomActionPolicy.isNativeQuantityControlAvailable(false, true, true, "NONE"));
    }

    @Test
    public void otherProductTargetsRetained() {
        MemoryConfiguration section = plainBuyMoreMenuAction("buy-more-buy");
        Function<String, ConfigurationSection> lookup = menus(Map.of("buy-more-buy", "items"));
        section.getConfigurationSection("1").set("shop", "other-shop");
        assertFalse(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, lookup));
        assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, lookup));

        section.getConfigurationSection("1").set("shop", "{shop}");
        section.getConfigurationSection("1").set("item", "%player_name%");
        assertFalse(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, lookup));
        assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, lookup));

        section.getConfigurationSection("1").set("item", null);
        assertFalse(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, lookup));
    }

    @Test
    public void namedMixedSectionsRetained() {
        MemoryConfiguration section = plainBuyMoreMenuAction("buy-more-buy");
        Function<String, ConfigurationSection> lookup = menus(Map.of("buy-more-buy", "items"));
        section.createSection("conditions");
        assertFalse(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, lookup));
        assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, lookup));
    }

    @Test
    public void gatedSinglesRetained() {
        for (String gate : new String[]{"click-type", "apply", "start-apply", "end-apply",
                "bedrock-only", "java-only", "fail-type", "open-once", "multi-once", "sell-all-once"}) {
            MemoryConfiguration section = plainBuyMoreMenuAction("buy-more-buy");
            Function<String, ConfigurationSection> lookup = menus(Map.of("buy-more-buy", "items"));
            section.getConfigurationSection("1").set(gate, "LEFT");
            assertFalse("gate " + gate + " must retain",
                    DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, lookup));
            assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, lookup));
        }
    }

    @Test
    public void mixedActionTypesRetained() {
        MemoryConfiguration section = plainBuyMoreMenuAction("buy-more-buy");
        ConfigurationSection second = section.createSection("2");
        second.set("type", "buy");
        second.set("shop", "{shop}");
        second.set("item", "{item}");
        Function<String, ConfigurationSection> lookup = menus(Map.of("buy-more-buy", "items"));
        assertFalse(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, lookup));
        assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, lookup));
    }

    @Test
    public void instantTradeActionRetained() {
        MemoryConfiguration section = new MemoryConfiguration();
        section.set("display-name", "Buy One Stack");
        section.set("buy-only", true);
        ConfigurationSection single = section.createSection("1");
        single.set("type", "buy");
        single.set("shop", "{shop}");
        single.set("item", "{item}");
        single.set("amount", 64);
        assertFalse(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, name -> null));
        assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, name -> null));
    }

    @Test
    public void inlineItemsBeatsFileStacks() {
        MemoryConfiguration section = plainBuyMoreMenuAction("buy-more-stacks");
        section.getConfigurationSection("1").getConfigurationSection("buy-more-menu").set("quantity-mode", "items");
        Function<String, ConfigurationSection> lookup = menus(Map.of("buy-more-stacks", "stacks"));
        assertTrue(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, lookup));
        assertFalse(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, lookup));
    }

    @Test
    public void inlineStacksBeatsFileItems() {
        MemoryConfiguration section = plainBuyMoreMenuAction("buy-more-buy");
        section.getConfigurationSection("1").getConfigurationSection("buy-more-menu").set("quantity-mode", "stacks");
        Function<String, ConfigurationSection> lookup = menus(Map.of("buy-more-buy", "items"));
        assertFalse(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, lookup));
        assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, lookup));
    }

    @Test
    public void omittedMenuDefaultsToNormal() {
        MemoryConfiguration section = new MemoryConfiguration();
        section.set("display-name", "Quantity");
        ConfigurationSection single = section.createSection("1");
        single.set("type", "buy_more_menu");
        single.set("shop", "{shop}");
        single.set("item", "{item}");
        assertTrue(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, name -> null));
        assertFalse(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, name -> null));
    }

    @Test
    public void missingFileFailsOpen() {
        MemoryConfiguration section = plainBuyMoreMenuAction("gone-menu");
        Function<String, ConfigurationSection> missing = name -> null;
        assertFalse(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, missing));
        assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, missing));

        Function<String, ConfigurationSection> failing = name -> {
            throw new RuntimeException("disk read failed");
        };
        assertFalse(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, failing));
        assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, failing));
    }

    @Test
    public void fileStacksRetained() {
        MemoryConfiguration section = plainBuyMoreMenuAction("buy-more-stacks");
        Function<String, ConfigurationSection> lookup = menus(Map.of("buy-more-stacks", "stacks"));
        assertFalse(DialogInfoCustomActionPolicy.isDuplicateQuantityAction(section, lookup));
        assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, lookup));
    }

    @Test
    public void hideFlagHidesEvenWithoutNative() {
        MemoryConfiguration section = plainBuyMoreMenuAction("buy-more-buy");
        section.set("show-in-dialog-info", false);
        Function<String, ConfigurationSection> lookup = menus(Map.of("buy-more-buy", "items"));
        assertTrue(DialogInfoCustomActionPolicy.isHiddenFromDialogInfo(section));
        assertFalse(DialogInfoCustomActionPolicy.shouldShowInInfo(section, false, lookup));
        assertFalse(DialogInfoCustomActionPolicy.shouldShowInInfo(section, true, lookup));
    }

    @Test
    public void hideFlagDefaultsToVisible() {
        MemoryConfiguration section = plainBuyMoreMenuAction("buy-more-buy");
        Function<String, ConfigurationSection> lookup = menus(Map.of("buy-more-buy", "items"));
        assertFalse(DialogInfoCustomActionPolicy.isHiddenFromDialogInfo(section));
        assertTrue(DialogInfoCustomActionPolicy.shouldShowInInfo(section, false, lookup));
    }
}
