package cn.superiormc.ultimateshop.objects.menus;

import org.bukkit.configuration.MemoryConfiguration;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class BuyMoreQuantityTest {

    @Test
    public void defaultSelectionIsOneAndDefaultStackSizeIs64() {
        assertEquals(1, BuyMoreQuantity.clampSelected(0, 64));
        assertEquals(64, BuyMoreQuantity.validStackSize(0));
        assertEquals(64, BuyMoreQuantity.validMaxAmount(0));
    }

    @Test
    public void normalModeTradeAmountIsSelection() {
        assertEquals(1, BuyMoreQuantity.tradeAmount(1, 64, 64, false));
        assertEquals(64, BuyMoreQuantity.tradeAmount(64, 64, 64, false));
        assertEquals(64, BuyMoreQuantity.tradeAmount(999, 64, 64, false));
    }

    @Test
    public void stackModeMultipliesOnce() {
        assertEquals(192, BuyMoreQuantity.tradeAmount(3, 64, 64, true));
        assertEquals(64, BuyMoreQuantity.tradeAmount(1, 64, 64, true));
        assertEquals(4096, BuyMoreQuantity.tradeAmount(64, 64, 64, true));
    }

    @Test
    public void explicit64AppliesEvenForNatural16Items() {
        assertEquals(64, BuyMoreQuantity.tradeAmount(1, 64, 64, true));
        assertEquals(1024, BuyMoreQuantity.tradeAmount(16, 64, 64, true));
    }

    @Test
    public void invalidConfigFallsBackSafely() {
        assertFalse(BuyMoreQuantity.isStackMode("stacks", 0, 64));
        assertFalse(BuyMoreQuantity.isStackMode("stacks", -5, 64));
        assertFalse(BuyMoreQuantity.isStackMode("stacks", 64, 0));
        assertFalse(BuyMoreQuantity.isStackMode("items", 64, 64));
        assertFalse(BuyMoreQuantity.isStackMode(null, 64, 64));
        assertTrue(BuyMoreQuantity.isStackMode("stacks", 64, 64));
        assertTrue(BuyMoreQuantity.isStackMode(" Stacks ", 64, 64));
    }

    @Test
    public void overflowingMaxAndStackNeverWraps() {
        assertFalse(BuyMoreQuantity.isStackMode("stacks", 64, Integer.MAX_VALUE));
        assertEquals(Integer.MAX_VALUE,
                BuyMoreQuantity.tradeAmount(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, true));
    }

    @Test
    public void deltaStepsUseLongMath() {
        assertEquals(65L, BuyMoreQuantity.applyDelta(1, 64L));
        assertEquals((long) Integer.MAX_VALUE + 63L,
                BuyMoreQuantity.applyDelta(Integer.MAX_VALUE, 63L));
        assertFalse(BuyMoreQuantity.isValidSelection(
                BuyMoreQuantity.applyDelta(Integer.MAX_VALUE, 63L), 64));
    }

    @Test
    public void hideRuleCoversBothModes() {
        int max = 64;
        assertFalse(BuyMoreQuantity.isSelectionChangeAllowed(1, 0L, max));
        assertFalse(BuyMoreQuantity.isSelectionChangeAllowed(1, 1L, max));
        assertTrue(BuyMoreQuantity.isSelectionChangeAllowed(1, 2L, max));
        assertTrue(BuyMoreQuantity.isSelectionChangeAllowed(1, 64L, max));
        assertFalse(BuyMoreQuantity.isSelectionChangeAllowed(64, 65L, max));
        assertFalse(BuyMoreQuantity.isSelectionChangeAllowed(64, 64L, max));
        assertTrue(BuyMoreQuantity.isSelectionChangeAllowed(64, 32L, max));
        assertFalse(BuyMoreQuantity.isSelectionChangeAllowed(1, 65L, max));
        assertFalse(BuyMoreQuantity.isSelectionChangeAllowed(32, 32L, max));
    }

    @Test
    public void setAmountFollowsSameRule() {
        assertTrue(BuyMoreQuantity.isSelectionChangeAllowed(1, 10L, 64));
        assertFalse(BuyMoreQuantity.isSelectionChangeAllowed(10, 10L, 64));
        assertFalse(BuyMoreQuantity.isSelectionChangeAllowed(1, 0L, 64));
        assertFalse(BuyMoreQuantity.isSelectionChangeAllowed(1, 100L, 64));
    }

    @Test
    public void stackLoreLineIsDynamic() {
        assertEquals("<!italic><gray>x64</gray>", BuyMoreQuantity.stackLoreLine(64));
        assertEquals("<!italic><gray>x16</gray>", BuyMoreQuantity.stackLoreLine(16));
        assertEquals("<!italic><gray>x64</gray>", BuyMoreQuantity.stackLoreLine(0));
    }

    @Test
    public void stackLoreAppendNeverMutatesSource() {
        List<String> source = new ArrayList<>(Arrays.asList("&fDirt", "&7Shop item"));
        List<String> result = BuyMoreQuantity.withStackLoreLine(source, 64);
        assertEquals(3, result.size());
        assertEquals("<!italic><gray>x64</gray>", result.get(2));
        assertEquals(2, source.size());
        assertNotSame(source, result);
    }

    @Test
    public void stackLoreAppendHandlesNullSource() {
        List<String> result = BuyMoreQuantity.withStackLoreLine(null, 64);
        assertEquals(1, result.size());
        assertEquals("<!italic><gray>x64</gray>", result.get(0));
    }

    @Test
    public void strictIntAcceptsIntegralNumbersAndExactStrings() {
        MemoryConfiguration section = new MemoryConfiguration();
        section.set("int", 64);
        section.set("long", 64L);
        section.set("string", "64");
        section.set("padded", "  64  ");
        section.set("negative", "-5");
        assertEquals(Integer.valueOf(64), BuyMoreQuantity.strictIntOrNull(section, "int"));
        assertEquals(Integer.valueOf(64), BuyMoreQuantity.strictIntOrNull(section, "long"));
        assertEquals(Integer.valueOf(64), BuyMoreQuantity.strictIntOrNull(section, "string"));
        assertEquals(Integer.valueOf(64), BuyMoreQuantity.strictIntOrNull(section, "padded"));
        assertEquals(Integer.valueOf(-5), BuyMoreQuantity.strictIntOrNull(section, "negative"));
        assertNull(BuyMoreQuantity.strictIntOrNull(section, "absent"));
    }

    @Test
    public void strictIntRejectsDecimalsCoercionAndOverflow() {
        MemoryConfiguration section = new MemoryConfiguration();
        section.set("double", 2.5);
        section.set("float-string", "2.5");
        section.set("word", "abc");
        section.set("empty", "");
        section.set("huge-long", Long.MAX_VALUE);
        section.set("huge-string", "9999999999");
        section.set("flag", true);
        assertNull(BuyMoreQuantity.strictIntOrNull(section, "double"));
        assertNull(BuyMoreQuantity.strictIntOrNull(section, "float-string"));
        assertNull(BuyMoreQuantity.strictIntOrNull(section, "word"));
        assertNull(BuyMoreQuantity.strictIntOrNull(section, "empty"));
        assertNull(BuyMoreQuantity.strictIntOrNull(section, "huge-long"));
        assertNull(BuyMoreQuantity.strictIntOrNull(section, "huge-string"));
        assertNull(BuyMoreQuantity.strictIntOrNull(section, "flag"));
    }

    @Test
    public void malformedStackSizeDisablesStackMode() {
        MemoryConfiguration inlineSection = new MemoryConfiguration();
        inlineSection.set("stack-size", 2.5);
        assertTrue(BuyMoreQuantity.resolveRawStackSize(inlineSection, null) < 1);
        assertFalse(BuyMoreQuantity.isStackMode("stacks",
                BuyMoreQuantity.resolveRawStackSize(inlineSection, null), 64));
    }

    @Test
    public void malformedYamlStackSizeDisablesStackModeWhenInlineAbsent() {
        MemoryConfiguration menuSection = new MemoryConfiguration();
        menuSection.set("stack-size", "lots");
        assertTrue(BuyMoreQuantity.resolveRawStackSize(null, menuSection) < 1);
        assertFalse(BuyMoreQuantity.isStackMode("stacks",
                BuyMoreQuantity.resolveRawStackSize(null, menuSection), 64));
    }

    @Test
    public void tradeMustFitTransactionCap() {
        assertTrue(BuyMoreQuantity.isStackMode("stacks", 64, 64));
        assertEquals(156, BuyMoreQuantity.coherentSelectedCap(64));
        assertTrue(BuyMoreQuantity.isStackMode("stacks", 64, 96));
        assertTrue(BuyMoreQuantity.isStackMode("stacks", 64, 156));
        assertFalse(BuyMoreQuantity.isStackMode("stacks", 64, 157));
        assertFalse(BuyMoreQuantity.isStackMode("stacks", 64, 200));
    }

    @Test
    public void normalMaxUsesInlineSectionOnly() {
        MemoryConfiguration inlineSection = new MemoryConfiguration();
        MemoryConfiguration menuSection = new MemoryConfiguration();
        menuSection.set("max-amount", 100);
        assertEquals(64, BuyMoreQuantity.resolveNormalMaxAmount(inlineSection));
        assertEquals(64, BuyMoreQuantity.resolveNormalMaxAmount(null));
        inlineSection.set("max-amount", 32);
        assertEquals(32, BuyMoreQuantity.resolveNormalMaxAmount(inlineSection));
    }

    @Test
    public void hideOptionDefaultsToStacksOnly() {
        assertTrue(BuyMoreQuantity.resolveHideInvalidAmountButtons(null, null, true));
        assertFalse(BuyMoreQuantity.resolveHideInvalidAmountButtons(null, null, false));
        MemoryConfiguration inlineSection = new MemoryConfiguration();
        inlineSection.set("hide-invalid-amount-buttons", true);
        assertTrue(BuyMoreQuantity.resolveHideInvalidAmountButtons(inlineSection, null, false));
        MemoryConfiguration menuSection = new MemoryConfiguration();
        menuSection.set("hide-invalid-amount-buttons", false);
        assertFalse(BuyMoreQuantity.resolveHideInvalidAmountButtons(null, menuSection, true));
        assertTrue(BuyMoreQuantity.resolveHideInvalidAmountButtons(inlineSection, menuSection, false));
    }

    @Test
    public void legacyClampPreservesOvershootWithoutOverflow() {
        assertEquals(5, BuyMoreQuantity.legacyClampSelection(5L, 64));
        assertEquals(1, BuyMoreQuantity.legacyClampSelection(0L, 64));
        assertEquals(1, BuyMoreQuantity.legacyClampSelection(-9L, 64));
        assertEquals(64, BuyMoreQuantity.legacyClampSelection(64L, 64));
        assertEquals(64, BuyMoreQuantity.legacyClampSelection(100L, 64));
        assertEquals(64, BuyMoreQuantity.legacyClampSelection(
                BuyMoreQuantity.applyDelta(Integer.MAX_VALUE, 63L), 64));
    }

    @Test
    public void plainVanillaProductSectionGate() {
        MemoryConfiguration absent = new MemoryConfiguration();
        absent.set("material", "DIRT");
        assertTrue(BuyMoreQuantity.isPlainVanillaProductSection(absent));

        MemoryConfiguration one = new MemoryConfiguration();
        one.set("material", "DIRT");
        one.set("amount", 1);
        assertTrue(BuyMoreQuantity.isPlainVanillaProductSection(one));

        MemoryConfiguration oneString = new MemoryConfiguration();
        oneString.set("material", "DIRT");
        oneString.set("amount", "1");
        assertTrue(BuyMoreQuantity.isPlainVanillaProductSection(oneString));

        MemoryConfiguration two = new MemoryConfiguration();
        two.set("material", "DIRT");
        two.set("amount", 2);
        assertFalse(BuyMoreQuantity.isPlainVanillaProductSection(two));

        MemoryConfiguration decimal = new MemoryConfiguration();
        decimal.set("material", "DIRT");
        decimal.set("amount", "1.0");
        assertFalse(BuyMoreQuantity.isPlainVanillaProductSection(decimal));

        MemoryConfiguration dynamic = new MemoryConfiguration();
        dynamic.set("material", "DIRT");
        dynamic.set("amount", "{math_1}");
        assertFalse(BuyMoreQuantity.isPlainVanillaProductSection(dynamic));

        MemoryConfiguration bounded = new MemoryConfiguration();
        bounded.set("material", "DIRT");
        bounded.set("min-amount", "1");
        assertFalse(BuyMoreQuantity.isPlainVanillaProductSection(bounded));

        MemoryConfiguration hooked = new MemoryConfiguration();
        hooked.set("material", "DIRT");
        hooked.set("hook-plugin", "MMOItems");
        assertFalse(BuyMoreQuantity.isPlainVanillaProductSection(hooked));

        MemoryConfiguration customItem = new MemoryConfiguration();
        customItem.set("material", "DIRT");
        customItem.set("item", "some-key");
        assertFalse(BuyMoreQuantity.isPlainVanillaProductSection(customItem));

        MemoryConfiguration component = new MemoryConfiguration();
        component.set("material", "DIRT");
        component.createSection("component");
        assertFalse(BuyMoreQuantity.isPlainVanillaProductSection(component));

        MemoryConfiguration noMaterial = new MemoryConfiguration();
        assertFalse(BuyMoreQuantity.isPlainVanillaProductSection(noMaterial));
        assertFalse(BuyMoreQuantity.isPlainVanillaProductSection(null));
    }

    @Test
    public void vanillaMaterialMatchesItemBuildingExactly() {
        MemoryConfiguration plain = new MemoryConfiguration();
        plain.set("material", "dirt");
        assertEquals(org.bukkit.Material.DIRT, BuyMoreQuantity.resolveVanillaMaterial(plain));

        MemoryConfiguration padded = new MemoryConfiguration();
        padded.set("material", " DIRT ");
        assertNull(BuyMoreQuantity.resolveVanillaMaterial(padded));

        MemoryConfiguration savedKey = new MemoryConfiguration();
        savedKey.set("material", "my-custom-item");
        assertNull(BuyMoreQuantity.resolveVanillaMaterial(savedKey));

        assertNull(BuyMoreQuantity.resolveVanillaMaterial(null));
        assertNull(BuyMoreQuantity.resolveVanillaMaterial(new MemoryConfiguration()));
    }

    @Test
    public void plainVanillaDisplaySectionGate() {
        assertTrue(BuyMoreQuantity.isPlainVanillaDisplaySection(null));
        MemoryConfiguration plain = new MemoryConfiguration();
        plain.set("material", "DIRT");
        assertTrue(BuyMoreQuantity.isPlainVanillaDisplaySection(plain));
        MemoryConfiguration hooked = new MemoryConfiguration();
        hooked.set("hook-plugin", "MMOItems");
        hooked.set("hook-item", "SWORD");
        assertFalse(BuyMoreQuantity.isPlainVanillaDisplaySection(hooked));
        MemoryConfiguration savedDisplay = new MemoryConfiguration();
        savedDisplay.set("material", "my-custom-item");
        assertFalse(BuyMoreQuantity.isPlainVanillaDisplaySection(savedDisplay));
        MemoryConfiguration paddedDisplay = new MemoryConfiguration();
        paddedDisplay.set("material", " DIRT ");
        assertFalse(BuyMoreQuantity.isPlainVanillaDisplaySection(paddedDisplay));
        for (Object amount : new Object[]{"random(1,3)", "%player_level%", 2, 1.5, "1.0"}) {
            plain.set("amount", amount);
            assertFalse(BuyMoreQuantity.isPlainVanillaDisplaySection(plain));
        }
        plain.set("amount", "1");
        assertTrue(BuyMoreQuantity.isPlainVanillaDisplaySection(plain));
    }

    @Test
    public void stackConfiguredIgnoresValidity() {
        assertTrue(BuyMoreQuantity.isStackConfigured("stacks"));
        assertTrue(BuyMoreQuantity.isStackConfigured(" Stacks "));
        assertFalse(BuyMoreQuantity.isStackConfigured("items"));
        assertFalse(BuyMoreQuantity.isStackConfigured(null));
    }
}
