package cn.superiormc.ultimateshop.managers;

import cn.superiormc.ultimateshop.gui.AbstractGUI;
import cn.superiormc.ultimateshop.gui.dialog.DialogBuyMoreGUI;
import cn.superiormc.ultimateshop.gui.dialog.DialogInfoGUI;
import cn.superiormc.ultimateshop.gui.dialog.DialogSearchGUI;
import cn.superiormc.ultimateshop.gui.inv.CommonGUI;
import cn.superiormc.ultimateshop.gui.inv.SearchGUI;
import cn.superiormc.ultimateshop.gui.inv.ShopGUI;
import cn.superiormc.ultimateshop.objects.menus.ObjectMenu;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Deque;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class MenuStatusQuantityHistoryTest {

    private static Object newHistory() throws Exception {
        Class<?> historyClass = Class.forName("cn.superiormc.ultimateshop.managers.MenuStatusManager$GUIHistory");
        java.lang.reflect.Constructor<?> constructor = historyClass.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    private static void record(Object history, AbstractGUI current, AbstractGUI next) throws Exception {
        Method record = history.getClass().getDeclaredMethod("record", AbstractGUI.class, AbstractGUI.class);
        record.setAccessible(true);
        record.invoke(history, current, next);
    }

    private static AbstractGUI pollPrevious(Object history, AbstractGUI current) throws Exception {
        Method poll = history.getClass().getDeclaredMethod("pollPrevious", AbstractGUI.class);
        poll.setAccessible(true);
        return (AbstractGUI) poll.invoke(history, current);
    }

    private static int size(Object history) throws Exception {
        Field entriesField = history.getClass().getDeclaredField("entries");
        entriesField.setAccessible(true);
        return ((Deque<?>) entriesField.get(history)).size();
    }

    @SuppressWarnings("unchecked")
    private static void seedEntry(Object history, AbstractGUI gui) throws Exception {
        Field entriesField = history.getClass().getDeclaredField("entries");
        entriesField.setAccessible(true);
        ((Deque<AbstractGUI>) entriesField.get(history)).addLast(gui);
    }

    private static ObjectMenu menuNamed(String name) {
        ObjectMenu menu = mock(ObjectMenu.class);
        when(menu.getName()).thenReturn(name);
        return menu;
    }

    private static AbstractGUI gui(Class<? extends AbstractGUI> type, ObjectMenu menu) {
        AbstractGUI gui = mock(type);
        when(gui.getMenu()).thenReturn(menu);
        return gui;
    }

    @Test
    public void quantityRoundTripBackReturnsOriginalCaller() throws Exception {
        Object history = newHistory();
        AbstractGUI shopCaller = gui(ShopGUI.class, menuNamed("shop-menu"));
        AbstractGUI info = gui(DialogInfoGUI.class, menuNamed("buy-more"));
        AbstractGUI quantityBar = gui(DialogBuyMoreGUI.class, menuNamed("buy-more"));
        AbstractGUI updatedInfo = gui(DialogInfoGUI.class, menuNamed("buy-more"));

        record(history, shopCaller, info);
        assertEquals(1, size(history));
        record(history, info, quantityBar);
        assertEquals(1, size(history));
        record(history, quantityBar, updatedInfo);
        assertEquals(1, size(history));

        assertSame(shopCaller, pollPrevious(history, updatedInfo));
    }

    @Test
    public void searchCallerRoundTripBackReturnsSearch() throws Exception {
        Object history = newHistory();
        AbstractGUI searchCaller = gui(SearchGUI.class, menuNamed("search-menu"));
        AbstractGUI info = gui(DialogInfoGUI.class, menuNamed("buy-more"));
        AbstractGUI quantityBar = gui(DialogBuyMoreGUI.class, menuNamed("buy-more"));
        AbstractGUI updatedInfo = gui(DialogInfoGUI.class, menuNamed("buy-more"));

        record(history, searchCaller, info);
        record(history, info, quantityBar);
        record(history, quantityBar, updatedInfo);
        assertEquals(1, size(history));

        assertSame(searchCaller, pollPrevious(history, updatedInfo));
    }

    @Test
    public void cancelReopenKeepsHistoryUnchanged() throws Exception {
        Object history = newHistory();
        AbstractGUI shopCaller = gui(ShopGUI.class, menuNamed("shop-menu"));
        AbstractGUI info = gui(DialogInfoGUI.class, menuNamed("buy-more"));
        AbstractGUI quantityBar = gui(DialogBuyMoreGUI.class, menuNamed("buy-more"));

        record(history, shopCaller, info);
        record(history, info, quantityBar);
        assertEquals(1, size(history));

        // Cancel reopens the preserved parent info; transient bar never records.
        record(history, quantityBar, info);
        assertEquals(1, size(history));
        assertSame(shopCaller, pollPrevious(history, info));
    }

    @Test
    public void repeatedQuantitySelectionDoesNotGrowHistory() throws Exception {
        Object history = newHistory();
        AbstractGUI shopCaller = gui(ShopGUI.class, menuNamed("shop-menu"));
        AbstractGUI info = gui(DialogInfoGUI.class, menuNamed("buy-more"));
        AbstractGUI quantityBar = gui(DialogBuyMoreGUI.class, menuNamed("buy-more"));

        record(history, shopCaller, info);
        for (int i = 0; i < 5; i++) {
            record(history, info, quantityBar);
            record(history, quantityBar, info);
        }
        assertEquals(1, size(history));
    }

    @Test
    public void staleQuantityEntriesAreSkipped() throws Exception {
        Object history = newHistory();
        AbstractGUI shopCaller = gui(ShopGUI.class, menuNamed("shop-menu"));
        AbstractGUI staleBar = gui(DialogBuyMoreGUI.class, menuNamed("buy-more"));
        AbstractGUI updatedInfo = gui(DialogInfoGUI.class, menuNamed("buy-more"));

        seedEntry(history, shopCaller);
        seedEntry(history, staleBar);

        assertSame(shopCaller, pollPrevious(history, updatedInfo));
    }

    @Test
    public void directShopToBarBackReturnsShopCallerWithMainRetained() throws Exception {
        Object history = newHistory();
        AbstractGUI main = gui(CommonGUI.class, menuNamed("main-menu"));
        AbstractGUI shopCaller = gui(ShopGUI.class, menuNamed("shop-menu"));
        AbstractGUI quantityBar = gui(DialogBuyMoreGUI.class, menuNamed("buy-more"));

        record(history, main, shopCaller);
        record(history, shopCaller, quantityBar);
        assertEquals(2, size(history));

        assertSame(shopCaller, pollPrevious(history, quantityBar));
        assertEquals(1, size(history));
    }

    @Test
    public void directSearchToBarBackReturnsSearchCallerWithMainRetained() throws Exception {
        Object history = newHistory();
        AbstractGUI main = gui(CommonGUI.class, menuNamed("main-menu"));
        AbstractGUI searchCaller = gui(SearchGUI.class, menuNamed("search-menu"));
        AbstractGUI quantityBar = gui(DialogBuyMoreGUI.class, menuNamed("buy-more"));

        record(history, main, searchCaller);
        record(history, searchCaller, quantityBar);
        assertEquals(2, size(history));

        assertSame(searchCaller, pollPrevious(history, quantityBar));
        assertEquals(1, size(history));
    }

    @Test
    public void directShopToBarToConfirmedInfoBackReturnsShopCallerWithMainRetained() throws Exception {
        Object history = newHistory();
        AbstractGUI main = gui(CommonGUI.class, menuNamed("main-menu"));
        AbstractGUI shopCaller = gui(ShopGUI.class, menuNamed("shop-menu"));
        AbstractGUI quantityBar = gui(DialogBuyMoreGUI.class, menuNamed("buy-more"));
        AbstractGUI confirmedInfo = gui(DialogInfoGUI.class, menuNamed("buy-more"));

        record(history, main, shopCaller);
        record(history, shopCaller, quantityBar);
        record(history, quantityBar, confirmedInfo);
        assertEquals(2, size(history));

        assertSame(shopCaller, pollPrevious(history, confirmedInfo));
        assertEquals(1, size(history));
    }

    @Test
    public void directSearchToBarToConfirmedInfoBackReturnsSearchCallerWithMainRetained() throws Exception {
        Object history = newHistory();
        AbstractGUI main = gui(CommonGUI.class, menuNamed("main-menu"));
        AbstractGUI searchCaller = gui(SearchGUI.class, menuNamed("search-menu"));
        AbstractGUI quantityBar = gui(DialogBuyMoreGUI.class, menuNamed("buy-more"));
        AbstractGUI confirmedInfo = gui(DialogInfoGUI.class, menuNamed("buy-more"));

        record(history, main, searchCaller);
        record(history, searchCaller, quantityBar);
        record(history, quantityBar, confirmedInfo);
        assertEquals(2, size(history));

        assertSame(searchCaller, pollPrevious(history, confirmedInfo));
        assertEquals(1, size(history));
    }

    @Test
    public void onlyStaleBarHistoryReturnsNull() throws Exception {
        Object history = newHistory();
        AbstractGUI staleBar = gui(DialogBuyMoreGUI.class, menuNamed("buy-more"));
        AbstractGUI confirmedInfo = gui(DialogInfoGUI.class, menuNamed("buy-more"));

        seedEntry(history, staleBar);

        assertNull(pollPrevious(history, confirmedInfo));
    }

    @Test
    public void searchSameClassDedupesWhileDifferentClassesRecord() throws Exception {
        Object history = newHistory();
        ObjectMenu searchMenu = menuNamed("search-menu");
        AbstractGUI firstSearch = gui(DialogSearchGUI.class, searchMenu);
        AbstractGUI secondSearch = gui(DialogSearchGUI.class, searchMenu);

        record(history, firstSearch, secondSearch);
        assertEquals(0, size(history));

        AbstractGUI shopCaller = gui(ShopGUI.class, menuNamed("shop-menu"));
        AbstractGUI info = gui(DialogInfoGUI.class, menuNamed("buy-more"));
        record(history, shopCaller, info);
        assertEquals(1, size(history));
    }
}
