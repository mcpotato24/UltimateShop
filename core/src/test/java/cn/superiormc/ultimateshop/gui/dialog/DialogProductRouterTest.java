package cn.superiormc.ultimateshop.gui.dialog;

import cn.superiormc.ultimateshop.objects.buttons.ObjectItem;
import cn.superiormc.ultimateshop.objects.menus.ObjectMoreMenu;
import org.bukkit.configuration.MemoryConfiguration;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class DialogProductRouterTest {

    @Test
    public void nullSourceMenuKeepsInfoAction() {
        assertFalse(DialogProductRouter.isPurchaseAction(null));
    }

    @Test
    public void nullPlayerOrItemOpensNothing() {
        DialogProductRouter.openProduct(null, null, null);
    }

    @Test
    public void nullItemNeverOpensPurchase() {
        assertFalse(DialogProductRouter.canOpenPurchaseInventory(null, true));
        assertFalse(DialogProductRouter.canOpenPurchaseInventory(null, false));
    }

    @Test
    public void itemWithoutBuyMoreNeverOpensPurchase() {
        ObjectItem item = mock(ObjectItem.class);
        when(item.getBuyMore()).thenReturn(false);
        assertFalse(DialogProductRouter.canOpenPurchaseInventory(item, false));
    }

    @Test
    public void missingQuantityMenuConfigNeverOpensPurchase() {
        ObjectItem item = mock(ObjectItem.class);
        when(item.getBuyMore()).thenReturn(true);
        ObjectMoreMenu moreMenu = mock(ObjectMoreMenu.class);
        when(moreMenu.getConfig()).thenReturn(null);
        when(item.getBuyMoreMenu()).thenReturn(moreMenu);
        assertFalse(DialogProductRouter.canOpenPurchaseInventory(item, false));
        assertFalse(DialogProductRouter.canOpenPurchaseInventory(item, true));
    }

    @Test
    public void invalidMenuOnlyOpensWhenGateDisabled() {
        ObjectItem item = mock(ObjectItem.class);
        when(item.getBuyMore()).thenReturn(true);
        ObjectMoreMenu moreMenu = mock(ObjectMoreMenu.class);
        when(moreMenu.getConfig()).thenReturn(new MemoryConfiguration());
        when(moreMenu.isInvalid()).thenReturn(true);
        when(item.getBuyMoreMenu()).thenReturn(moreMenu);
        assertFalse(DialogProductRouter.canOpenPurchaseInventory(item, true));
        assertTrue(DialogProductRouter.canOpenPurchaseInventory(item, false));
    }

    @Test
    public void validMenuOpensPurchase() {
        ObjectItem item = mock(ObjectItem.class);
        when(item.getBuyMore()).thenReturn(true);
        ObjectMoreMenu moreMenu = mock(ObjectMoreMenu.class);
        when(moreMenu.getConfig()).thenReturn(new MemoryConfiguration());
        when(moreMenu.isInvalid()).thenReturn(false);
        when(item.getBuyMoreMenu()).thenReturn(moreMenu);
        assertTrue(DialogProductRouter.canOpenPurchaseInventory(item, true));
    }
}
