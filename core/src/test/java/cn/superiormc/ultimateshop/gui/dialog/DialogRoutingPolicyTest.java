package cn.superiormc.ultimateshop.gui.dialog;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DialogRoutingPolicyTest {

    @Test
    public void normalizeSearchKeywordTrimsAndHandlesNull() {
        assertEquals("", DialogRoutingPolicy.normalizeSearchKeyword(null, "cancel"));
        assertEquals("", DialogRoutingPolicy.normalizeSearchKeyword("   ", "cancel"));
        assertEquals("diamond sword", DialogRoutingPolicy.normalizeSearchKeyword("  diamond sword  ", "cancel"));
    }

    @Test
    public void normalizeSearchKeywordTreatsClearWordsAsEmpty() {
        assertEquals("", DialogRoutingPolicy.normalizeSearchKeyword("clear", "cancel"));
        assertEquals("", DialogRoutingPolicy.normalizeSearchKeyword("CLEAR", "cancel"));
        assertEquals("", DialogRoutingPolicy.normalizeSearchKeyword("cancel", "cancel"));
        assertEquals("", DialogRoutingPolicy.normalizeSearchKeyword("Cancel", "cancel"));
        assertEquals("clearance", DialogRoutingPolicy.normalizeSearchKeyword("clearance", "cancel"));
    }

    @Test
    public void normalizeSearchKeywordIgnoresBlankClearKeyword() {
        assertEquals("", DialogRoutingPolicy.normalizeSearchKeyword("clear", null));
        assertEquals("", DialogRoutingPolicy.normalizeSearchKeyword("  clear  ", "   "));
        assertEquals("iron", DialogRoutingPolicy.normalizeSearchKeyword("iron", null));
        assertEquals("iron", DialogRoutingPolicy.normalizeSearchKeyword("iron", "   "));
    }

    @Test
    public void inventoryResultsViewIsOptInOnly() {
        assertTrue(DialogRoutingPolicy.useInventoryResultsView("inventory"));
        assertTrue(DialogRoutingPolicy.useInventoryResultsView(" Inventory "));
        assertFalse(DialogRoutingPolicy.useInventoryResultsView(null));
        assertFalse(DialogRoutingPolicy.useInventoryResultsView(""));
        assertFalse(DialogRoutingPolicy.useInventoryResultsView("dialog"));
        assertFalse(DialogRoutingPolicy.useInventoryResultsView("chest"));
    }

    @Test
    public void purchaseProductActionIsOptInOnly() {
        assertTrue(DialogRoutingPolicy.usePurchaseProductAction("purchase"));
        assertTrue(DialogRoutingPolicy.usePurchaseProductAction(" Purchase "));
        assertFalse(DialogRoutingPolicy.usePurchaseProductAction(null));
        assertFalse(DialogRoutingPolicy.usePurchaseProductAction(""));
        assertFalse(DialogRoutingPolicy.usePurchaseProductAction("info"));
        assertFalse(DialogRoutingPolicy.usePurchaseProductAction("buy"));
    }
}
