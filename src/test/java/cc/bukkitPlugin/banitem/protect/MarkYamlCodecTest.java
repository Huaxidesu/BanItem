package cc.bukkitPlugin.banitem.protect;

import static org.junit.Assert.*;

import java.util.UUID;

import org.junit.Test;

import cc.commons.commentedyaml.CommentedYamlConfig;

public class MarkYamlCodecTest {
    private static final UUID ADMIN = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private static MarkRegistry sample() {
        MarkRegistry r = new MarkRegistry();
        r.allocateBlock("world", 100, 64, -20, "gregtech.blockmachine", 7, ADMIN, "AdminA", 5, 1767000000000L);
        r.allocateItem("appliedenergistics2.ItemMultiMaterial", 4, "1k ME存储元件", 3, ADMIN, "AdminA", 5, 1767000001000L);
        return r;
    }

    @Test
    public void roundTripPreservesEveryFieldAndIdCounter() {
        MarkRegistry before = sample();
        CommentedYamlConfig out = MarkYamlCodec.encode(before);
        String text = out.saveToString();
        assertTrue(text.contains("B-0001"));
        assertTrue(text.contains("I-0002"));
        CommentedYamlConfig in = new CommentedYamlConfig();
        try { in.loadFromString(text); } catch (Exception e) { throw new AssertionError(e); }
        MarkYamlCodec.LoadResult result = MarkYamlCodec.decode(in);
        assertTrue(result.warnings.toString(), result.warnings.isEmpty());
        MarkRegistry after = result.registry;
        assertEquals(3, after.getNextId());
        BlockMark b = after.findBlock("world", 100, 64, -20);
        assertNotNull(b);
        assertEquals("B-0001", b.getId());
        assertEquals(7, b.getData());
        assertEquals("gregtech.blockmachine", b.getMaterial());
        assertEquals(ADMIN, b.getOwner());
        assertEquals("AdminA", b.getOwnerName());
        assertEquals(5, b.getActionId());
        assertEquals(1767000000000L, b.getCreatedAt());
        ItemMark i = after.findItem("I-0002");
        assertNotNull(i);
        assertEquals("appliedenergistics2.ItemMultiMaterial", i.getMaterial());
        assertEquals(4, i.getDamage());
        assertEquals("1k ME存储元件", i.getDisplayName());
        assertEquals(3, i.getAmount());
        assertEquals(1767000001000L, i.getCreatedAt());
    }

    @Test
    public void emptyRegistryRoundTrips() {
        MarkRegistry empty = new MarkRegistry();
        CommentedYamlConfig in = new CommentedYamlConfig();
        try { in.loadFromString(MarkYamlCodec.encode(empty).saveToString()); } catch (Exception e) { throw new AssertionError(e); }
        MarkYamlCodec.LoadResult result = MarkYamlCodec.decode(in);
        assertEquals(1, result.registry.getNextId());
        assertTrue(result.registry.snapshot().isEmpty());
        assertTrue(result.warnings.isEmpty());
    }

    @Test
    public void invalidEntriesAreSkippedWithWarningsWhileValidNeighboursSurvive() {
        String yaml = "version: 1\nnextId: 9\nblocks:\n"
            + "  B-0001:\n    world: world\n    x: 1\n    y: 2\n    z: 3\n    material: STONE\n    owner: 00000000-0000-0000-0000-000000000001\n    ownerName: AdminA\n    actionId: 5\n    createdAt: 100\n"
            + "  Z-0002:\n    world: world\n    x: 1\n    y: 2\n    z: 3\n    material: STONE\n"
            + "  B-0003:\n    world: world\n    x: 1\n    material: STONE\n"
            + "  B-0004: garbage\n"
            + "  B-0005:\n    world: world\n    x: 5\n    y: 6\n    z: 7\n    material: DIRT\n    owner: not-a-uuid\n    ownerName: X\n    actionId: 6\n    createdAt: 101\n"
            + "items:\n"
            + "  I-0006:\n    material: DIAMOND\n    damage: 0\n    displayName: 钻石\n    amount: 2\n    owner: 00000000-0000-0000-0000-000000000001\n    ownerName: AdminA\n    actionId: 7\n    createdAt: 102\n"
            + "  B-0007:\n    material: GOLD_INGOT\n";
        CommentedYamlConfig in = new CommentedYamlConfig();
        try { in.loadFromString(yaml); } catch (Exception e) { throw new AssertionError(e); }
        MarkYamlCodec.LoadResult result = MarkYamlCodec.decode(in);
        MarkRegistry r = result.registry;
        assertNotNull(r.findBlock("world", 1, 2, 3));
        assertNull(r.findBlock("world", 5, 6, 7));
        assertNotNull(r.findItem("I-0006"));
        assertNull(r.findItem("B-0007"));
        assertEquals("nextId should be max(file value, maxLoadedId + 1)", 9, r.getNextId());
        assertEquals(5, result.warnings.size());
    }
}
