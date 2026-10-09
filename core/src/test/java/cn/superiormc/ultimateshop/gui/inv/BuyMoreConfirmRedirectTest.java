package cn.superiormc.ultimateshop.gui.inv;

import cn.superiormc.ultimateshop.objects.menus.ObjectMoreMenu;
import org.bukkit.entity.Player;
import org.junit.Test;

import java.util.OptionalInt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class BuyMoreConfirmRedirectTest {

    @Test
    public void eligibleStackEvaluatesOnceAndPricesSelection() {
        ObjectMoreMenu menu = mock(ObjectMoreMenu.class);
        when(menu.isStackConfigured()).thenReturn(true);
        when(menu.isStackTradeEligible((Player) null)).thenReturn(true);
        when(menu.getTradeAmount(3)).thenReturn(192);

        OptionalInt result = BuyMoreGUI.resolveConfirmationTradeAmount(menu, null, 3);

        assertTrue(result.isPresent());
        assertEquals(192, result.getAsInt());
        verify(menu, times(1)).isStackTradeEligible((Player) null);
        verify(menu, times(1)).getTradeAmount(3);
    }

    @Test
    public void ineligibleStackFailsEmptyWithoutPricing() {
        ObjectMoreMenu menu = mock(ObjectMoreMenu.class);
        when(menu.isStackConfigured()).thenReturn(true);
        when(menu.isStackTradeEligible((Player) null)).thenReturn(false);

        OptionalInt result = BuyMoreGUI.resolveConfirmationTradeAmount(menu, null, 3);

        assertTrue(result.isEmpty());
        verify(menu, times(1)).isStackTradeEligible((Player) null);
        verify(menu, never()).getTradeAmount(3);
    }

    @Test
    public void normalMenuSkipsEligibilityAndClamps() {
        ObjectMoreMenu menu = mock(ObjectMoreMenu.class);
        when(menu.isStackConfigured()).thenReturn(false);
        when(menu.getMaximumSelectedAmount()).thenReturn(64);

        OptionalInt result = BuyMoreGUI.resolveConfirmationTradeAmount(menu, null, 3);

        assertTrue(result.isPresent());
        assertEquals(3, result.getAsInt());
        verify(menu, never()).isStackTradeEligible((Player) null);
        verify(menu, never()).getTradeAmount(3);
    }

    @Test
    public void entryRedirectCoversAnyStackIntent() {
        ObjectMoreMenu stackMenu = mock(ObjectMoreMenu.class);
        when(stackMenu.isStackConfigured()).thenReturn(true);
        assertTrue(BuyMoreGUI.shouldRedirectStackEntry(stackMenu));

        ObjectMoreMenu normalMenu = mock(ObjectMoreMenu.class);
        when(normalMenu.isStackConfigured()).thenReturn(false);
        assertFalse(BuyMoreGUI.shouldRedirectStackEntry(normalMenu));
        assertFalse(BuyMoreGUI.shouldRedirectStackEntry(null));
    }
}
