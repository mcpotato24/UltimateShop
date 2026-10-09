package cn.superiormc.ultimateshop.gui.inv;

import cn.superiormc.ultimateshop.objects.buttons.ObjectItem;
import cn.superiormc.ultimateshop.objects.items.ThingType;
import cn.superiormc.ultimateshop.objects.items.products.ObjectProducts;
import cn.superiormc.ultimateshop.objects.items.products.ObjectSingleProduct;
import cn.superiormc.ultimateshop.objects.menus.ObjectMenu;
import cn.superiormc.ultimateshop.objects.menus.ObjectMoreMenu;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.entity.Player;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;

/**
 * Composition coverage for the production eligibility path. Menus are created
 * without constructors (no static managers, no files, no server registry):
 * field injection plus real methods for everything except the stubbed
 * runtime seam. Limitations: {@code isStackTradeEligible} itself is not run
 * here (it builds a real display {@code ItemStack} and calls
 * {@code Material#isAir}, both needing a live server registry); only its
 * seam is stubbed so the shared render/click resolver is exercised for real.
 */
public class ObjectMoreMenuCompositionTest {

    @Test
    public void craftEngineSingleStaticProductIsEligible() {
        ObjectMoreMenu menu = composedMenu(hookSingles("crafteddelight;;onion"), stacksSections());
        assertTrue(menu.isStackProductEligible());
    }

    @Test
    public void multipleProductsRejected() {
        ObjectMoreMenu menu = composedMenu(
                List.of(hookSingle("crafteddelight;;onion"), hookSingle("crafteddelight;;tomato")),
                stacksSections());
        assertFalse(menu.isStackProductEligible());
    }

    @Test
    public void dynamicProductRejected() {
        ObjectSingleProduct single = hookSingle("crafteddelight;;onion");
        doReturn(false).when(single).isStatic();
        ObjectMoreMenu menu = composedMenu(List.of(single), stacksSections());
        assertFalse(menu.isStackProductEligible());
    }

    @Test
    public void foreignHookProductRejected() {
        MemoryConfiguration section = new MemoryConfiguration();
        section.set("hook-plugin", "MMOItems");
        section.set("hook-item", "SWORD;;KNIGHT");
        ObjectMoreMenu menu = composedMenu(List.of(hookSingle(section)), stacksSections());
        assertFalse(menu.isStackProductEligible());
    }

    @Test
    public void vanillaSingleStillEligible() {
        MemoryConfiguration section = new MemoryConfiguration();
        section.set("material", "DIRT");
        ObjectSingleProduct single = mock(ObjectSingleProduct.class);
        single.type = ThingType.VANILLA_ITEM;
        single.singleSection = section;
        doReturn(true).when(single).isStatic();
        ObjectMoreMenu menu = composedMenu(List.of(single), stacksSections());
        assertTrue(menu.isStackProductEligible());
    }

    @Test
    public void resolverUsesComposedTradeAmountWhenSeamEligible() {
        ObjectMoreMenu menu = composedMenu(hookSingles("crafteddelight;;onion"), stacksSections());
        doReturn(true).when(menu).isStackTradeEligible(isNull());
        OptionalInt trade = BuyMoreGUI.resolveConfirmationTradeAmount(menu, null, 3);
        assertTrue(trade.isPresent());
        assertEquals(192, trade.getAsInt());
    }

    @Test
    public void resolverEmptyWhenSeamIneligible() {
        ObjectMoreMenu menu = composedMenu(hookSingles("crafteddelight;;onion"), stacksSections());
        doReturn(false).when(menu).isStackTradeEligible(isNull());
        assertTrue(BuyMoreGUI.resolveConfirmationTradeAmount(menu, null, 3).isEmpty());
    }

    private static List<ObjectSingleProduct> hookSingles(String hookId) {
        return List.of(hookSingle(hookId));
    }

    private static ObjectSingleProduct hookSingle(String hookId) {
        MemoryConfiguration section = new MemoryConfiguration();
        section.set("hook-plugin", "CraftEngine");
        section.set("hook-item", hookId);
        return hookSingle(section);
    }

    private static ObjectSingleProduct hookSingle(MemoryConfiguration section) {
        ObjectSingleProduct single = mock(ObjectSingleProduct.class);
        single.type = ThingType.HOOK_ITEM;
        single.singleSection = section;
        doReturn(true).when(single).isStatic();
        return single;
    }

    private static MemoryConfiguration[] stacksSections() {
        MemoryConfiguration inline = new MemoryConfiguration();
        inline.set("quantity-mode", "stacks");
        inline.set("stack-size", 64);
        inline.set("max-amount", 64);
        return new MemoryConfiguration[]{inline, new MemoryConfiguration()};
    }

    private static ObjectMoreMenu composedMenu(List<ObjectSingleProduct> singles,
                                               MemoryConfiguration[] sections) {
        ObjectProducts products = mock(ObjectProducts.class);
        products.singleProducts = new ArrayList<>(singles);
        ObjectItem item = mock(ObjectItem.class);
        doReturn(products).when(item).getReward();
        ObjectMoreMenu menu = mock(ObjectMoreMenu.class, CALLS_REAL_METHODS);
        setField(ObjectMoreMenu.class, menu, "item", item);
        setField(ObjectMoreMenu.class, menu, "section", sections[0]);
        setField(ObjectMenu.class, menu, "menuConfigs", sections[1]);
        return menu;
    }

    private static void setField(Class<?> owner, Object target, String name, Object value) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Cannot inject " + name, e);
        }
    }
}
