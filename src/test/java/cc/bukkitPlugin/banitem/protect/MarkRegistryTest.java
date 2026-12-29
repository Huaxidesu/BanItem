package cc.bukkitPlugin.banitem.protect;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.Test;

public class MarkRegistryTest {
    private static final UUID ADMIN = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private static BlockMark block(MarkRegistry r, String world, int x, int y, int z, String material, UUID owner, long action, long at) {
        return r.allocateBlock(world, x, y, z, material, 0, owner, owner == ADMIN ? "AdminA" : "AdminB", action, at);
    }

    private static ItemMark item(MarkRegistry r, String material, UUID owner, long action, long at) {
        return r.allocateItem(material, 0, "1k ME存储元件", 1, owner, owner == ADMIN ? "AdminA" : "AdminB", action, at);
    }

    @Test
    public void allocatesGloballyIncreasingNeverReusedIds() {
        MarkRegistry r = new MarkRegistry();
        BlockMark b1 = block(r, "world", 1, 2, 3, "STONE", ADMIN, 1, 100);
        ItemMark i2 = item(r, "STORAGE_COMPONENT", ADMIN, 1, 101);
        assertEquals("B-0001", b1.getId());
        assertEquals("I-0002", i2.getId());
        assertNotNull(r.remove("B-0001"));
        BlockMark b3 = block(r, "world", 9, 9, 9, "STONE", ADMIN, 2, 102);
        assertEquals("B-0003", b3.getId());
        assertEquals(4, r.getNextId());
        assertNull(r.findBlock("world", 1, 2, 3));
        assertNotNull(r.findBlock("world", 9, 9, 9));
    }

    @Test
    public void blockLookupIgnoresWorldNameCaseAndIsExactForCoordinates() {
        MarkRegistry r = new MarkRegistry();
        BlockMark b = block(r, "World", 10, -64, 20, "CHEST", ADMIN, 1, 100);
        assertSame(b, r.findBlock("world", 10, -64, 20));
        assertSame(b, r.findBlock("WORLD", 10, -64, 20));
        assertNull(r.findBlock("world", 10, -64, 21));
        assertNull(r.findBlock("world_nether", 10, -64, 20));
        assertSame(b, r.findBlock("B-0001"));
    }

    @Test(expected = IllegalStateException.class)
    public void refusesSecondBlockMarkAtSameCoordinates() {
        MarkRegistry r = new MarkRegistry();
        block(r, "world", 1, 2, 3, "STONE", ADMIN, 1, 100);
        block(r, "WORLD", 1, 2, 3, "STONE", ADMIN, 2, 101);
    }

    @Test
    public void copyIsIndependentInBothDirections() {
        MarkRegistry base = new MarkRegistry();
        BlockMark b1 = block(base, "world", 1, 2, 3, "STONE", ADMIN, 1, 100);
        MarkRegistry candidate = base.copy();
        ItemMark added = item(candidate, "DIAMOND", ADMIN, 2, 101);
        assertNotNull(candidate.findItem(added.getId()));
        assertTrue(base.getItems().isEmpty());
        assertEquals(2, base.getNextId());
        candidate.remove(b1.getId());
        assertNotNull(base.findBlock("world", 1, 2, 3));
        assertNull(candidate.findBlock("world", 1, 2, 3));
    }

    @Test
    public void liveItemMarkRequiresAnExistingItemRecordWithThatId() {
        MarkRegistry r = new MarkRegistry();
        BlockMark b = block(r, "world", 1, 2, 3, "STONE", ADMIN, 1, 100);
        ItemMark i = item(r, "DIAMOND", ADMIN, 1, 101);
        assertTrue(r.isLiveItem(i.getId()));
        assertFalse(r.isLiveItem(b.getId()));
        assertFalse(r.isLiveItem("I-9999"));
        assertFalse(r.isLiveItem(null));
        r.remove(i.getId());
        assertFalse(r.isLiveItem(i.getId()));
    }

    @Test
    public void latestActionReturnsWholeNewestBatchOfOnlyThatOwner() {
        MarkRegistry r = new MarkRegistry();
        block(r, "world", 1, 1, 1, "STONE", ADMIN, 10, 100);
        ItemMark oldOther = item(r, "DIAMOND", OTHER, 99, 999);
        ItemMark a1 = item(r, "GOLD_INGOT", ADMIN, 20, 200);
        ItemMark a2 = item(r, "IRON_INGOT", ADMIN, 20, 200);
        block(r, "world", 2, 2, 2, "STONE", ADMIN, 21, 300);
        List<ProtectMark> latest = r.latestAction(ADMIN);
        assertEquals(1, latest.size());
        assertEquals("B-0005", latest.get(0).getId());
        r.remove("B-0005");
        latest = r.latestAction(ADMIN);
        assertEquals(2, latest.size());
        assertEquals("I-0003", latest.get(0).getId());
        assertEquals("I-0004", latest.get(1).getId());
        assertNotNull(oldOther);
        assertTrue(r.latestAction(UUID.randomUUID()).isEmpty());
    }

    @Test
    public void removalsAreScopedToOwnerOrActionAndClearRemovesEverything() {
        MarkRegistry r = new MarkRegistry();
        block(r, "world", 1, 1, 1, "STONE", ADMIN, 10, 100);
        ItemMark a2 = item(r, "DIAMOND", ADMIN, 10, 101);
        ItemMark b1 = item(r, "GOLD_INGOT", OTHER, 10, 102);
        ItemMark b2 = item(r, "IRON_INGOT", OTHER, 11, 103);
        List<ProtectMark> removed = r.removeAction(ADMIN, 10);
        assertEquals(2, removed.size());
        assertNull(r.findBlock("world", 1, 1, 1));
        assertFalse(r.isLiveItem(a2.getId()));
        assertTrue(r.isLiveItem(b1.getId()));
        assertEquals(2, r.removeOwned(OTHER).size());
        assertFalse(r.isLiveItem(b2.getId()));
        assertTrue(r.clear().isEmpty());
        assertTrue(r.getBlocks().isEmpty());
        assertTrue(r.getItems().isEmpty());
        assertTrue(r.clear().isEmpty());
    }

    @Test
    public void snapshotIsOrderedByNumericIdAcrossBothKinds() {
        MarkRegistry r = new MarkRegistry();
        ItemMark i1 = item(r, "DIAMOND", ADMIN, 1, 100);
        BlockMark b2 = block(r, "world", 1, 2, 3, "STONE", ADMIN, 1, 101);
        r.remove(i1.getId());
        ItemMark i3 = item(r, "GOLD_INGOT", ADMIN, 2, 102);
        List<String> ids = new ArrayList<>();
        for (ProtectMark m : r.snapshot()) ids.add(m.getId());
        assertEquals(java.util.Arrays.asList(b2.getId(), i3.getId()), ids);
    }

    @Test
    public void loadedRecordsAdvanceNextIdPastHighestSequence() {
        MarkRegistry r = new MarkRegistry(3);
        r.loadBlock(new BlockMark("B-0042", "world", 1, 2, 3, "STONE", 0, ADMIN, "AdminA", 5, 100));
        r.loadItem(new ItemMark("I-0008", "DIAMOND", 0, "钻石", 1, ADMIN, "AdminA", 5, 100));
        assertEquals(43, r.getNextId());
        assertEquals("B-0043", block(r, "world", 4, 5, 6, "STONE", ADMIN, 6, 101).getId());
        r.loadBlock(new BlockMark("b-0099", "world", 7, 8, 9, "STONE", 0, ADMIN, "AdminA", 7, 102));
        assertEquals(100, r.getNextId());
    }
}
