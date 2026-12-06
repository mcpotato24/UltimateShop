package cn.superiormc.ultimateshop.listeners;

import org.bukkit.ExplosionResult;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class SellChestExplosionTest {

    private static class RecordingListener extends SellChestListener {
        private Block destroyed;
        private int drops;

        @Override
        protected void handleSellChestDestroy(Block block, boolean dropItem) {
            destroyed = block;
            if (dropItem) {
                drops++;
            }
        }
    }

    @Test
    public void entityExplosionOnlyDestroysForDestructiveResults() {
        Block chest = mock(Block.class);
        RecordingListener listener = new RecordingListener();
        EntityExplodeEvent event = mock(EntityExplodeEvent.class);
        when(event.blockList()).thenReturn(List.of(chest));

        for (ExplosionResult result : List.of(ExplosionResult.TRIGGER_BLOCK, ExplosionResult.KEEP)) {
            when(event.getExplosionResult()).thenReturn(result);
            listener.onEntityExplode(event);
            listener.onEntityExplode(event);
        }
        assertEquals(0, listener.drops);

        for (ExplosionResult result : List.of(ExplosionResult.DESTROY, ExplosionResult.DESTROY_WITH_DECAY)) {
            when(event.getExplosionResult()).thenReturn(result);
            listener.onEntityExplode(event);
        }
        assertEquals(2, listener.drops);
        assertSame(chest, listener.destroyed);
    }

    @Test
    public void blockExplosionOnlyDestroysForDestructiveResults() {
        Block chest = mock(Block.class);
        RecordingListener listener = new RecordingListener();
        BlockExplodeEvent event = mock(BlockExplodeEvent.class);
        when(event.blockList()).thenReturn(List.of(chest));

        for (ExplosionResult result : List.of(ExplosionResult.TRIGGER_BLOCK, ExplosionResult.KEEP)) {
            when(event.getExplosionResult()).thenReturn(result);
            listener.onBlockExplode(event);
        }
        assertEquals(0, listener.drops);

        for (ExplosionResult result : List.of(ExplosionResult.DESTROY, ExplosionResult.DESTROY_WITH_DECAY)) {
            when(event.getExplosionResult()).thenReturn(result);
            listener.onBlockExplode(event);
        }
        assertEquals(2, listener.drops);
        assertSame(chest, listener.destroyed);
    }
}
