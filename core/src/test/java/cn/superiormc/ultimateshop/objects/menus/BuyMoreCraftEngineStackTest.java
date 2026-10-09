package cn.superiormc.ultimateshop.objects.menus;

import cn.superiormc.ultimateshop.managers.HookManager;
import org.bukkit.Material;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class BuyMoreCraftEngineStackTest {

    private static MemoryConfiguration craftEngineProduct(String hookItem) {
        MemoryConfiguration section = new MemoryConfiguration();
        section.set("hook-plugin", "CraftEngine");
        section.set("hook-item", hookItem);
        return section;
    }

    @Test
    public void sameIdAndProviderIsEligible() {
        MemoryConfiguration product = craftEngineProduct("crafteddelight;;onion");
        assertTrue(HookStackIdentity.isCraftEngineHookProductSection(product));
        assertTrue(HookStackIdentity.isCraftEngineHookDisplaySection(null, "CraftEngine", "crafteddelight;;onion"));
    }

    @Test
    public void differentIdOrProviderIsRejected() {
        MemoryConfiguration product = craftEngineProduct("crafteddelight;;onion");
        assertFalse(HookStackIdentity.isCraftEngineHookDisplaySection(
                displayFor("CraftEngine", "crafteddelight;;tomato"), "CraftEngine", "crafteddelight;;onion"));
        assertFalse(HookStackIdentity.isCraftEngineHookDisplaySection(
                displayFor("MMOItems", "crafteddelight;;onion"), "CraftEngine", "crafteddelight;;onion"));
        MemoryConfiguration foreignProvider = craftEngineProduct("crafteddelight;;onion");
        foreignProvider.set("hook-plugin", "MMOItems");
        assertFalse(HookStackIdentity.isCraftEngineHookProductSection(foreignProvider));
        assertFalse(HookStackIdentity.isValidCraftEngineHookId("crafteddelight;;onion "));
        assertFalse(HookStackIdentity.isValidCraftEngineHookId(" crafteddelight;;onion"));
    }

    @Test
    public void malformedIdsAreRejected() {
        for (String malformed : new String[]{null, "", "onion", "crafteddelight::onion",
                "crafteddelight;;", ";;onion", "a;;b;;c",
                "CraftedDelight;;Onion", "crafted delight;;onion", "crafteddelight;;on ion"}) {
            if (malformed == null) {
                assertFalse(HookStackIdentity.isValidCraftEngineHookId(null));
                continue;
            }
            assertFalse("should reject: " + malformed,
                    HookStackIdentity.isValidCraftEngineHookId(malformed));
            MemoryConfiguration product = craftEngineProduct(malformed);
            assertFalse(HookStackIdentity.isCraftEngineHookProductSection(product));
        }
        assertTrue(HookStackIdentity.isValidCraftEngineHookId("crafteddelight;;cabbage_seeds"));
        assertTrue(HookStackIdentity.isValidCraftEngineHookId("farm;;b-f"));
    }

    @Test
    public void productAmountMustBeAbsentOrStrictOne() {
        MemoryConfiguration absent = craftEngineProduct("crafteddelight;;rice");
        assertTrue(HookStackIdentity.isCraftEngineHookProductSection(absent));

        MemoryConfiguration one = craftEngineProduct("crafteddelight;;rice");
        one.set("amount", 1);
        assertTrue(HookStackIdentity.isCraftEngineHookProductSection(one));

        MemoryConfiguration oneString = craftEngineProduct("crafteddelight;;rice");
        oneString.set("amount", "1");
        assertTrue(HookStackIdentity.isCraftEngineHookProductSection(oneString));

        for (Object amount : new Object[]{2, 64, "1.0", 1.5, "{math_1}", "%player_level%"}) {
            MemoryConfiguration dynamic = craftEngineProduct("crafteddelight;;rice");
            dynamic.set("amount", amount);
            assertFalse("should reject amount: " + amount,
                    HookStackIdentity.isCraftEngineHookProductSection(dynamic));
        }
    }

    @Test
    public void productBoundsAndOverrideFlagsAreRejected() {
        for (String key : new String[]{"material", "item", "hook-item-type",
                "match-item", "match-placeholder", "economy-plugin", "economy-type",
                "custom-type", "min-amount", "max-amount", "max-stack",
                "component", "nbt", "change-item", "plugin-enchants"}) {
            MemoryConfiguration product = craftEngineProduct("crafteddelight;;cabbage");
            if (key.equals("material")) {
                product.set(key, "DIRT");
            } else if (key.equals("component") || key.equals("nbt") || key.equals("change-item")) {
                product.createSection(key);
            } else {
                product.set(key, "x");
            }
            assertFalse("should reject key: " + key,
                    HookStackIdentity.isCraftEngineHookProductSection(product));
        }
        MemoryConfiguration noGive = craftEngineProduct("crafteddelight;;cabbage");
        noGive.set("give-item", false);
        assertFalse(HookStackIdentity.isCraftEngineHookProductSection(noGive));
        MemoryConfiguration noTake = craftEngineProduct("crafteddelight;;cabbage");
        noTake.set("take", false);
        assertFalse(HookStackIdentity.isCraftEngineHookProductSection(noTake));
    }

    @Test
    public void nativeMetadataKeysRejectedEvenWithMatchingId() {
        String[] metadataKeys = {"food", "tool", "enchants", "stored-enchants",
                "attributes", "custom-model-data", "cmd", "max-stack", "item-model",
                "unbreakable", "glow", "rarity", "flags", "damage", "repair-cost",
                "skull", "color", "trim", "patterns", "effects", "song",
                "fire-resistant", "hide-tool-tip", "tooltip-style", "use-cooldown",
                "equippable", "damage-resistant", "display", "item-name"};
        for (String key : metadataKeys) {
            MemoryConfiguration product = craftEngineProduct("crafteddelight;;onion");
            product.set(key, "x");
            assertFalse("product should reject metadata key: " + key,
                    HookStackIdentity.isCraftEngineHookProductSection(product));
            MemoryConfiguration display = displayFor("CraftEngine", "crafteddelight;;onion");
            display.set(key, "x");
            assertFalse("display should reject metadata key: " + key,
                    HookStackIdentity.isCraftEngineHookDisplaySection(
                            display, "CraftEngine", "crafteddelight;;onion"));
        }
    }

    @Test
    public void absentDisplayOrSameHookCosmeticNameIsAllowed() {
        assertTrue(HookStackIdentity.isCraftEngineHookDisplaySection(
                null, "CraftEngine", "crafteddelight;;onion"));
        MemoryConfiguration same = displayFor("CraftEngine", "crafteddelight;;onion");
        same.set("name", "&fOnion");
        same.set("lore", java.util.List.of("&7Fresh"));
        assertTrue(HookStackIdentity.isCraftEngineHookDisplaySection(
                same, "CraftEngine", "crafteddelight;;onion"));
        MemoryConfiguration sameCountOne = displayFor("CraftEngine", "crafteddelight;;onion");
        sameCountOne.set("amount", 1);
        assertTrue(HookStackIdentity.isCraftEngineHookDisplaySection(
                sameCountOne, "CraftEngine", "crafteddelight;;onion"));
    }

    @Test
    public void foreignMissingOrDifferentDisplayIsRejected() {
        MemoryConfiguration missingHook = new MemoryConfiguration();
        missingHook.set("name", "&fOnion");
        assertFalse(HookStackIdentity.isCraftEngineHookDisplaySection(
                missingHook, "CraftEngine", "crafteddelight;;onion"));

        MemoryConfiguration materialDisplay = displayFor("CraftEngine", "crafteddelight;;onion");
        materialDisplay.set("material", "DIRT");
        assertFalse(HookStackIdentity.isCraftEngineHookDisplaySection(
                materialDisplay, "CraftEngine", "crafteddelight;;onion"));

        MemoryConfiguration savedDisplay = displayFor("CraftEngine", "crafteddelight;;onion");
        savedDisplay.set("item", "some-key");
        assertFalse(HookStackIdentity.isCraftEngineHookDisplaySection(
                savedDisplay, "CraftEngine", "crafteddelight;;onion"));

        for (String key : new String[]{"component", "nbt", "change-item"}) {
            MemoryConfiguration conflicting = displayFor("CraftEngine", "crafteddelight;;onion");
            conflicting.createSection(key);
            assertFalse("should reject display key: " + key,
                    HookStackIdentity.isCraftEngineHookDisplaySection(
                            conflicting, "CraftEngine", "crafteddelight;;onion"));
        }

        MemoryConfiguration countTwo = displayFor("CraftEngine", "crafteddelight;;onion");
        countTwo.set("amount", 2);
        assertFalse(HookStackIdentity.isCraftEngineHookDisplaySection(
                countTwo, "CraftEngine", "crafteddelight;;onion"));
    }

    @Test
    public void hookIdentityMatchesOnlyStableConfiguredId() {
        assertTrue(HookStackIdentity.isIdentityMatch(
                "crafteddelight;;onion", "crafteddelight;;onion"));
        assertFalse(HookStackIdentity.isIdentityMatch(
                "crafteddelight;;onion", "crafteddelight;;tomato"));
        assertFalse(HookStackIdentity.isIdentityMatch(
                "crafteddelight;;onion", null));
        assertFalse(HookStackIdentity.isIdentityMatch(null, "crafteddelight;;onion"));
    }

    @Test
    public void rawStackEligibilityChecksIdentityMaxStackAndAmount() {
        ItemStack matching = stack(Material.STONE, 1, 64);
        assertTrue(HookStackIdentity.isHookDisplayStackEligible(
                "crafteddelight;;onion", matching, s -> "crafteddelight;;onion", true));
        assertFalse(HookStackIdentity.isHookDisplayStackEligible(
                "crafteddelight;;onion", matching, s -> "crafteddelight;;tomato", true));
        assertFalse(HookStackIdentity.isHookDisplayStackEligible(
                "crafteddelight;;onion", matching, s -> null, true));
        assertFalse(HookStackIdentity.isHookDisplayStackEligible(
                "crafteddelight;;onion", stack(Material.STONE, 2, 64), s -> "crafteddelight;;onion", true));
        assertTrue(HookStackIdentity.isHookDisplayStackEligible(
                "crafteddelight;;onion", stack(Material.STONE, 2, 64), s -> "crafteddelight;;onion", false));
        assertFalse(HookStackIdentity.isHookDisplayStackEligible(
                "crafteddelight;;onion", stack(Material.STONE, 1, 1), s -> "crafteddelight;;onion", true));
        assertFalse(HookStackIdentity.isHookDisplayStackEligible(
                "crafteddelight;;onion", stack(Material.AIR, 1, 64), s -> "crafteddelight;;onion", true));
    }

    @Test
    public void hookManagerSeamResolvesStableIdAndRestores() {
        HookManager previous = HookManager.hookManager;
        HookManager mockManager = mock(HookManager.class);
        ItemStack raw = stack(Material.STONE, 1, 64);
        when(mockManager.getHookItemID(eq("CraftEngine"), any(ItemStack.class)))
                .thenReturn("crafteddelight;;onion");
        HookManager.hookManager = mockManager;
        try {
            assertTrue(HookStackIdentity.isIdentityMatch("crafteddelight;;onion",
                    HookStackIdentity.resolveHookItemId("CraftEngine", raw)));
            assertFalse(HookStackIdentity.isIdentityMatch("crafteddelight;;tomato",
                    HookStackIdentity.resolveHookItemId("CraftEngine", raw)));
        } finally {
            HookManager.hookManager = previous;
        }
    }

    @Test
    public void hookManagerSeamFailsClosedWhenAbsent() {
        HookManager previous = HookManager.hookManager;
        HookManager.hookManager = null;
        try {
            assertFalse(HookStackIdentity.isIdentityMatch("crafteddelight;;onion",
                    HookStackIdentity.resolveHookItemId("CraftEngine", stack(Material.STONE, 1, 64))));
        } finally {
            HookManager.hookManager = previous;
        }
    }

    private static MemoryConfiguration displayFor(String plugin, String id) {
        MemoryConfiguration section = new MemoryConfiguration();
        section.set("hook-plugin", plugin);
        section.set("hook-item", id);
        return section;
    }

    private static ItemStack stack(Material type, int amount, int maxStack) {
        ItemStack stack = mock(ItemStack.class);
        when(stack.getType()).thenReturn(type);
        when(stack.getAmount()).thenReturn(amount);
        when(stack.getMaxStackSize()).thenReturn(maxStack);
        return stack;
    }
}
