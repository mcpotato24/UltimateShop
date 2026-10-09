package cn.superiormc.ultimateshop.objects.menus;

import org.bukkit.configuration.ConfigurationSection;
import org.junit.Test;
import org.mockito.InOrder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Contract test for the stack trade amount pipeline: the inline
 * {@code buy-more-menu} override resolves first, menu yaml is the fallback,
 * and the validated trade multiplier is {@code selected * stackSize} applied
 * exactly once (3 stacks at 64 means a 192-unit trade).
 */
public class BuyMoreStackContractTest {

    @Test
    public void inlineOverrideWinsOverMenuYaml() {
        ConfigurationSection inlineSection = mock(ConfigurationSection.class);
        ConfigurationSection menuSection = mock(ConfigurationSection.class);
        when(inlineSection.contains("quantity-mode")).thenReturn(true);
        when(inlineSection.getString("quantity-mode")).thenReturn("stacks");
        when(inlineSection.contains("stack-size")).thenReturn(true);
        when(inlineSection.get("stack-size")).thenReturn(64);
        when(inlineSection.contains("max-amount")).thenReturn(true);
        when(inlineSection.get("max-amount")).thenReturn(32);

        assertEquals("stacks", BuyMoreQuantity.resolveQuantityMode(inlineSection, menuSection));
        assertEquals(64, BuyMoreQuantity.resolveRawStackSize(inlineSection, menuSection));
        assertEquals(32, BuyMoreQuantity.resolveRawMaxAmount(inlineSection, menuSection));

        verify(inlineSection).contains("quantity-mode");
        verify(inlineSection).getString("quantity-mode");
        verify(inlineSection).contains("stack-size");
        verify(inlineSection).get("stack-size");
        verify(inlineSection).contains("max-amount");
        verify(inlineSection).get("max-amount");
    }

    @Test
    public void menuYamlIsFallbackWhenInlineAbsent() {
        ConfigurationSection inlineSection = mock(ConfigurationSection.class);
        ConfigurationSection menuSection = mock(ConfigurationSection.class);
        when(inlineSection.contains("quantity-mode")).thenReturn(false);
        when(inlineSection.contains("stack-size")).thenReturn(false);
        when(inlineSection.contains("max-amount")).thenReturn(false);
        when(menuSection.contains("quantity-mode")).thenReturn(true);
        when(menuSection.getString("quantity-mode")).thenReturn("stacks");
        when(menuSection.contains("stack-size")).thenReturn(true);
        when(menuSection.get("stack-size")).thenReturn(64);
        when(menuSection.contains("max-amount")).thenReturn(true);
        when(menuSection.get("max-amount")).thenReturn(64);

        InOrder order = inOrder(inlineSection, menuSection);
        assertEquals("stacks", BuyMoreQuantity.resolveQuantityMode(inlineSection, menuSection));
        order.verify(inlineSection).contains("quantity-mode");
        order.verify(menuSection).contains("quantity-mode");

        assertEquals(64, BuyMoreQuantity.resolveRawStackSize(inlineSection, menuSection));
        assertEquals(64, BuyMoreQuantity.resolveRawMaxAmount(inlineSection, menuSection));
        verify(menuSection).getString("quantity-mode");
        verify(menuSection).get("stack-size");
        verify(menuSection).get("max-amount");
    }

    @Test
    public void tradeAmountContractIsSelectedTimesStackSizeOnce() {
        ConfigurationSection inlineSection = mock(ConfigurationSection.class);
        when(inlineSection.contains("quantity-mode")).thenReturn(true);
        when(inlineSection.getString("quantity-mode")).thenReturn("stacks");
        when(inlineSection.contains("stack-size")).thenReturn(true);
        when(inlineSection.get("stack-size")).thenReturn(64);
        when(inlineSection.contains("max-amount")).thenReturn(true);
        when(inlineSection.get("max-amount")).thenReturn(64);

        String mode = BuyMoreQuantity.resolveQuantityMode(inlineSection, null);
        int stackSize = BuyMoreQuantity.validStackSize(
                BuyMoreQuantity.resolveRawStackSize(inlineSection, null));
        int max = BuyMoreQuantity.validMaxAmount(
                BuyMoreQuantity.resolveRawMaxAmount(inlineSection, null));

        assertTrue(BuyMoreQuantity.isStackMode(mode,
                BuyMoreQuantity.resolveRawStackSize(inlineSection, null),
                BuyMoreQuantity.resolveRawMaxAmount(inlineSection, null)));
        assertEquals(192, BuyMoreQuantity.tradeAmount(3, stackSize, max, true));
        assertEquals(4096, BuyMoreQuantity.tradeAmount(64, stackSize, max, true));
    }

    @Test
    public void hideFlagResolvesInlineFirst() {
        ConfigurationSection inlineSection = mock(ConfigurationSection.class);
        ConfigurationSection menuSection = mock(ConfigurationSection.class);
        when(inlineSection.contains("hide-invalid-amount-buttons")).thenReturn(true);
        when(inlineSection.getBoolean("hide-invalid-amount-buttons", false)).thenReturn(true);

        assertTrue(BuyMoreQuantity.resolveHideInvalidAmountButtons(inlineSection, menuSection, false));

        InOrder order = inOrder(inlineSection, menuSection);
        order.verify(inlineSection).contains("hide-invalid-amount-buttons");
        verify(inlineSection).getBoolean("hide-invalid-amount-buttons", false);
    }

    @Test
    public void invalidStackConfigFallsBackToNormalUnits() {        ConfigurationSection inlineSection = mock(ConfigurationSection.class);
        when(inlineSection.contains("quantity-mode")).thenReturn(true);
        when(inlineSection.getString("quantity-mode")).thenReturn("stacks");
        when(inlineSection.contains("stack-size")).thenReturn(true);
        when(inlineSection.get("stack-size")).thenReturn(0);
        when(inlineSection.contains("max-amount")).thenReturn(true);
        when(inlineSection.get("max-amount")).thenReturn(64);

        assertFalse(BuyMoreQuantity.isStackMode(
                BuyMoreQuantity.resolveQuantityMode(inlineSection, null),
                BuyMoreQuantity.resolveRawStackSize(inlineSection, null),
                BuyMoreQuantity.resolveRawMaxAmount(inlineSection, null)));
        assertEquals(3, BuyMoreQuantity.tradeAmount(3,
                BuyMoreQuantity.validStackSize(BuyMoreQuantity.resolveRawStackSize(inlineSection, null)),
                BuyMoreQuantity.validMaxAmount(BuyMoreQuantity.resolveRawMaxAmount(inlineSection, null)),
                false));
    }
}
