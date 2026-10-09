package cn.superiormc.ultimateshop.gui.dialog;

import cn.superiormc.ultimateshop.UltimateShop;
import cn.superiormc.ultimateshop.methods.ModifyDisplayItem;
import cn.superiormc.ultimateshop.objects.buttons.ObjectItem;
import cn.superiormc.ultimateshop.objects.buttons.subobjects.ObjectDisplayItemStack;
import cn.superiormc.ultimateshop.objects.items.pricemodifiers.LorePriceModifier;
import cn.superiormc.ultimateshop.objects.menus.ObjectMenu;
import cn.superiormc.ultimateshop.utils.SpecialMethodUtil;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

public class DialogProductTooltipTest {

    private SpecialMethodUtil originalMethodUtil;

    @Before
    public void saveMethodUtil() {
        originalMethodUtil = UltimateShop.methodUtil;
    }

    @After
    public void restoreMethodUtil() {
        UltimateShop.methodUtil = originalMethodUtil;
    }

    @Test
    public void normalizeEmptyStaysEmpty() {
        assertTrue(DialogProductTooltip.normalizeTooltipLines(null).isEmpty());
        assertTrue(DialogProductTooltip.normalizeTooltipLines(Collections.emptyList()).isEmpty());
        assertNull(DialogProductTooltip.toTooltipText(null));
        assertNull(DialogProductTooltip.toTooltipText(Collections.emptyList()));
    }

    @Test
    public void normalizeSingleBlankLineBecomesEmpty() {
        List<String> input = new ArrayList<>(Collections.singletonList(""));
        List<String> normalized = DialogProductTooltip.normalizeTooltipLines(input);
        assertTrue(normalized.isEmpty());
        assertNull(DialogProductTooltip.toTooltipText(input));
        assertEquals(1, input.size());
    }

    @Test
    public void normalizeWhitespaceOnlyEdgesAreTrimmed() {
        List<String> input = Arrays.asList("   ", "\t", "<gray>Buy: 10", "  ", "");
        List<String> normalized = DialogProductTooltip.normalizeTooltipLines(input);
        assertEquals(Collections.singletonList("<gray>Buy: 10"), normalized);
        assertEquals("<gray>Buy: 10", DialogProductTooltip.toTooltipText(input));
    }

    @Test
    public void normalizeKeepsInteriorSeparatorsAndColors() {
        List<String> input = Arrays.asList("", "<gray>Buy: 10", "", "<gray>Sell: 5", "");
        List<String> normalized = DialogProductTooltip.normalizeTooltipLines(input);
        assertEquals(Arrays.asList("<gray>Buy: 10", "", "<gray>Sell: 5"), normalized);
        assertEquals("<gray>Buy: 10\n\n<gray>Sell: 5", DialogProductTooltip.toTooltipText(input));
    }

    @Test
    public void normalizeDoesNotMutateInput() {
        List<String> input = new ArrayList<>(Arrays.asList("", "a", "", "b", ""));
        List<String> snapshot = new ArrayList<>(input);
        DialogProductTooltip.normalizeTooltipLines(input);
        DialogProductTooltip.toTooltipText(input);
        assertEquals(snapshot, input);
    }

    @Test
    public void templateCopyIsIsolatedFromConfig() {
        MemoryConfiguration config = new MemoryConfiguration();
        config.set("dialog.product-lore", new ArrayList<>(Collections.singletonList("a")));
        ObjectMenu menu = mock(ObjectMenu.class);
        when(menu.getConfig()).thenReturn(config);

        List<String> resolved = DialogProductTooltip.getProductLoreTemplate(menu);
        resolved.add("mutated");
        assertEquals(1, DialogProductTooltip.getProductLoreTemplate(menu).size());
    }

    @Test
    public void absentTemplateLeavesDisplayUntouched() {
        ObjectMenu menu = mock(ObjectMenu.class);
        when(menu.getConfig()).thenReturn(new MemoryConfiguration());
        ObjectItem item = mock(ObjectItem.class);
        ObjectDisplayItemStack display = mock(ObjectDisplayItemStack.class);
        when(display.getItem()).thenReturn(item);

        try (MockedStatic<ModifyDisplayItem> loreMock = mockStatic(ModifyDisplayItem.class)) {
            DialogProductTooltip.applyProductLore(null, menu, display);

            loreMock.verifyNoInteractions();
        }
        verify(display, never()).setItemMeta(any());
    }

    @Test
    public void emptyRenderedTemplateClearsLoreWithCleanPricingSnapshot() {
        MemoryConfiguration config = new MemoryConfiguration();
        config.set("dialog.product-lore", new ArrayList<>(Collections.singletonList("")));
        ObjectMenu menu = mock(ObjectMenu.class);
        when(menu.getConfig()).thenReturn(config);
        ObjectItem item = mock(ObjectItem.class);
        ItemStack rawStack = mock(ItemStack.class);
        ItemStack rawClone = mock(ItemStack.class);
        when(item.getDisplayItem(null)).thenReturn(rawStack);
        when(rawStack.clone()).thenReturn(rawClone);
        ItemMeta meta = mock(ItemMeta.class);
        ObjectDisplayItemStack display = mock(ObjectDisplayItemStack.class);
        when(display.getItem()).thenReturn(item);
        when(display.getMeta()).thenReturn(meta);

        ArgumentCaptor<ItemStack> snapshotCaptor = ArgumentCaptor.forClass(ItemStack.class);
        try (MockedStatic<ModifyDisplayItem> loreMock = mockStatic(ModifyDisplayItem.class)) {
            loreMock.when(() -> ModifyDisplayItem.getDialogProductLore(
                    isNull(), eq(item), anyList(), any(ItemStack.class)))
                    .thenReturn(Collections.emptyList());

            DialogProductTooltip.applyProductLore(null, menu, display);

            loreMock.verify(() -> ModifyDisplayItem.getDialogProductLore(
                    isNull(), eq(item), anyList(), snapshotCaptor.capture()));
        }
        assertTrue(snapshotCaptor.getValue() == rawClone);
        verify(display, never()).getItemStack();
        verify(meta).setLore(null);
        verify(display).setItemMeta(meta);
    }

    @Test
    @SuppressWarnings("unchecked")
    public void conditionalTemplateLinesReachRendererAndApplyNormalized() {
        List<String> template = Arrays.asList(
                "@a<gray>Buy: {buy-price}",
                "@b<gray>Sell: {sell-price}");
        MemoryConfiguration config = new MemoryConfiguration();
        config.set("dialog.product-lore", template);
        ObjectMenu menu = mock(ObjectMenu.class);
        when(menu.getConfig()).thenReturn(config);
        ObjectItem item = mock(ObjectItem.class);
        ItemStack rawStack = mock(ItemStack.class);
        ItemStack rawClone = mock(ItemStack.class);
        when(item.getDisplayItem(null)).thenReturn(rawStack);
        when(rawStack.clone()).thenReturn(rawClone);
        ItemMeta meta = mock(ItemMeta.class);
        ObjectDisplayItemStack display = mock(ObjectDisplayItemStack.class);
        when(display.getItem()).thenReturn(item);
        when(display.getMeta()).thenReturn(meta);
        SpecialMethodUtil methodUtil = mock(SpecialMethodUtil.class);
        UltimateShop.methodUtil = methodUtil;

        ArgumentCaptor<List<String>> templateCaptor = ArgumentCaptor.forClass(List.class);
        try (MockedStatic<ModifyDisplayItem> loreMock = mockStatic(ModifyDisplayItem.class)) {
            loreMock.when(() -> ModifyDisplayItem.getDialogProductLore(
                    isNull(), eq(item), anyList(), any(ItemStack.class)))
                    .thenReturn(new ArrayList<>(Arrays.asList(
                            "<gray>Buy: 10", "", "<gray>Sell: 5", "")));

            DialogProductTooltip.applyProductLore(null, menu, display);

            loreMock.verify(() -> ModifyDisplayItem.getDialogProductLore(
                    isNull(), eq(item), templateCaptor.capture(), eq(rawClone)));
        }
        assertEquals(template, templateCaptor.getValue());
        verify(methodUtil).setItemLore(eq(meta),
                eq(Arrays.asList("<gray>Buy: 10", "", "<gray>Sell: 5")), isNull());
        verify(meta, never()).setLore(any());
        verify(display).setItemMeta(meta);
    }

    @Test
    public void dialogTooltipLoreCannotFabricatePriceMultiplier() {
        SpecialMethodUtil methodUtil = mock(SpecialMethodUtil.class);
        UltimateShop.methodUtil = methodUtil;
        LorePriceModifier modifier = new LorePriceModifier(new MemoryConfiguration());
        ItemStack stack = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        when(stack.hasItemMeta()).thenReturn(true);
        when(stack.getItemMeta()).thenReturn(meta);

        when(methodUtil.getItemLore(meta))
                .thenReturn(Collections.singletonList("<gray>Buy: 100 coins"));
        assertEquals(0, BigDecimal.ONE.compareTo(
                modifier.getMultiplier(null, stack, BigDecimal.ONE, 1)));

        when(methodUtil.getItemLore(meta))
                .thenReturn(Collections.singletonList("Item Value: 2.5"));
        assertEquals(0, new BigDecimal("2.5").compareTo(
                modifier.getMultiplier(null, stack, BigDecimal.ONE, 1)));
    }
}
