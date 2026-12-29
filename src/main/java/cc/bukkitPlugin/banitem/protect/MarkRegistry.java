package cc.bukkitPlugin.banitem.protect;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 纯内存的标记注册表：全局递增 ID、按坐标索引方块标记、按批次/创建者撤销。
 * 所有写方法只修改当前实例；持久化由管理器在副本上成功写盘后再整体替换。
 */
public final class MarkRegistry {
    private final LinkedHashMap<String, BlockMark> mBlocks = new LinkedHashMap<String, BlockMark>();
    private final LinkedHashMap<String, ItemMark> mItems = new LinkedHashMap<String, ItemMark>();
    private final Map<String, String> mBlockIndex = new HashMap<String, String>();
    private int mNextId;

    public MarkRegistry() {
        this(1);
    }

    public MarkRegistry(int pNextId) {
        this.mNextId = Math.max(1, pNextId);
    }

    public int getNextId() { return this.mNextId; }

    public MarkRegistry copy() {
        MarkRegistry tCopy = new MarkRegistry(this.mNextId);
        tCopy.mBlocks.putAll(this.mBlocks);
        tCopy.mItems.putAll(this.mItems);
        tCopy.mBlockIndex.putAll(this.mBlockIndex);
        return tCopy;
    }

    public static String normalizeWorld(String pWorld) {
        return pWorld == null ? "" : pWorld.toLowerCase(Locale.ROOT);
    }

    public static String blockKey(String pWorld, int pX, int pY, int pZ) {
        return normalizeWorld(pWorld) + "|" + pX + "|" + pY + "|" + pZ;
    }

    private static String blockKey(BlockMark pMark) {
        return blockKey(pMark.getWorld(), pMark.getX(), pMark.getY(), pMark.getZ());
    }

    /** 将外部输入规范为可比较的大写 ID。 */
    public static String canonicalId(String pId) {
        if (pId == null) return null;
        String tUp = pId.trim().toUpperCase(Locale.ROOT);
        if (tUp.length() >= 2 && tUp.charAt(1) == '-' && (tUp.charAt(0) == 'B' || tUp.charAt(0) == 'I')) {
            try {
                int tSeq = Integer.parseInt(tUp.substring(2));
                if (tSeq > 0) return tUp.charAt(0) + "-" + String.format(Locale.ROOT, "%04d", Integer.valueOf(tSeq));
            } catch (NumberFormatException ignore) {}
        }
        return tUp;
    }

    private static int parseSequence(String pId) {
        if (pId == null) return -1;
        int tDash = pId.indexOf('-');
        if (tDash < 0 || tDash + 1 >= pId.length()) return -1;
        try {
            int tSeq = Integer.parseInt(pId.substring(tDash + 1));
            return tSeq > 0 ? tSeq : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static boolean isValidId(String pId, String pPrefix) {
        String tId = canonicalId(pId);
        return tId != null && tId.startsWith(pPrefix) && parseSequence(tId) > 0;
    }

    private String nextId(String pPrefix) {
        int tSeq = this.mNextId++;
        return pPrefix + String.format(Locale.ROOT, "%04d", Integer.valueOf(tSeq));
    }

    public BlockMark allocateBlock(String pWorld, int pX, int pY, int pZ, String pMaterial, int pData,
            UUID pOwner, String pOwnerName, long pActionId, long pCreatedAt) {
        if (pWorld == null || pMaterial == null || pOwner == null) {
            throw new IllegalArgumentException("world/material/owner must not be null");
        }
        String tKey = blockKey(pWorld, pX, pY, pZ);
        if (this.mBlockIndex.containsKey(tKey)) {
            throw new IllegalStateException("block at " + tKey + " is already marked");
        }
        String tId = this.nextId("B-");
        BlockMark tMark = new BlockMark(tId, pWorld, pX, pY, pZ, pMaterial, pData, pOwner, pOwnerName, pActionId, pCreatedAt);
        this.mBlocks.put(tId, tMark);
        this.mBlockIndex.put(tKey, tId);
        return tMark;
    }

    public ItemMark allocateItem(String pMaterial, int pDamage, String pDisplayName, int pAmount,
            UUID pOwner, String pOwnerName, long pActionId, long pCreatedAt) {
        if (pMaterial == null || pOwner == null) {
            throw new IllegalArgumentException("material/owner must not be null");
        }
        String tId = this.nextId("I-");
        ItemMark tMark = new ItemMark(tId, pMaterial, pDamage, pDisplayName == null ? pMaterial : pDisplayName,
                Math.max(1, pAmount), pOwner, pOwnerName, pActionId, pCreatedAt);
        this.mItems.put(tId, tMark);
        return tMark;
    }

    /** 增加一条从磁盘读入的方块记录；ID 规范为大写并保证后续分配不复用。 */
    public void loadBlock(BlockMark pMark) {
        String tId = canonicalId(pMark.getId());
        if (!isValidId(tId, "B-")) throw new IllegalArgumentException("invalid block mark id: " + pMark.getId());
        BlockMark tMark = pMark.getId().equals(tId) ? pMark : pMark.withId(tId);
        this.mBlocks.put(tId, tMark);
        this.mBlockIndex.put(blockKey(tMark), tId);
        this.advanceNextId(tMark.sequence());
    }

    public void loadItem(ItemMark pMark) {
        String tId = canonicalId(pMark.getId());
        if (!isValidId(tId, "I-")) throw new IllegalArgumentException("invalid item mark id: " + pMark.getId());
        ItemMark tMark = pMark.getId().equals(tId) ? pMark : pMark.withId(tId);
        this.mItems.put(tId, tMark);
        this.advanceNextId(tMark.sequence());
    }

    private void advanceNextId(int pUsedSequence) {
        if (pUsedSequence >= this.mNextId) this.mNextId = pUsedSequence + 1;
    }

    /** 返回坐标索引命中的记录；可能已因方块变化而失效，用管理器判断有效性。 */
    public BlockMark findBlock(String pWorld, int pX, int pY, int pZ) {
        String tId = this.mBlockIndex.get(blockKey(pWorld, pX, pY, pZ));
        return tId == null ? null : this.mBlocks.get(tId);
    }

    public BlockMark findBlock(String pId) {
        return this.mBlocks.get(canonicalId(pId));
    }

    public ItemMark findItem(String pId) {
        return this.mItems.get(canonicalId(pId));
    }

    public boolean isLiveItem(String pId) {
        return this.findItem(pId) != null;
    }

    public Collection<BlockMark> getBlocks() {
        return Collections.unmodifiableCollection(this.mBlocks.values());
    }

    public Collection<ItemMark> getItems() {
        return Collections.unmodifiableCollection(this.mItems.values());
    }

    public List<ProtectMark> snapshot() {
        List<ProtectMark> tAll = new ArrayList<ProtectMark>(this.mBlocks.size() + this.mItems.size());
        tAll.addAll(this.mBlocks.values());
        tAll.addAll(this.mItems.values());
        Collections.sort(tAll, new Comparator<ProtectMark>() {
            @Override
            public int compare(ProtectMark pA, ProtectMark pB) {
                int tBySeq = Integer.compare(pA.sequence(), pB.sequence());
                return tBySeq != 0 ? tBySeq : pA.getId().compareTo(pB.getId());
            }
        });
        return tAll;
    }

    /** 按 ID 删除一条，返回被删记录；不存在返回 null。 */
    public ProtectMark remove(String pId) {
        String tId = canonicalId(pId);
        BlockMark tBlock = this.mBlocks.remove(tId);
        if (tBlock != null) {
            this.rebuildBlockIndex();
            return tBlock;
        }
        return this.mItems.remove(tId);
    }

    /** 撤销某创建者同一操作批次的全部记录，返回被删记录（按 ID）。 */
    public List<ProtectMark> removeAction(UUID pOwner, long pActionId) {
        List<ProtectMark> tRemoved = new ArrayList<ProtectMark>();
        Iterator<Map.Entry<String, BlockMark>> tBlockIt = this.mBlocks.entrySet().iterator();
        boolean tBlockChanged = false;
        while (tBlockIt.hasNext()) {
            BlockMark tMark = tBlockIt.next().getValue();
            if (pOwner.equals(tMark.getOwner()) && tMark.getActionId() == pActionId) {
                tRemoved.add(tMark);
                tBlockIt.remove();
                tBlockChanged = true;
            }
        }
        if (tBlockChanged) this.rebuildBlockIndex();
        Iterator<Map.Entry<String, ItemMark>> tItemIt = this.mItems.entrySet().iterator();
        while (tItemIt.hasNext()) {
            ItemMark tMark = tItemIt.next().getValue();
            if (pOwner.equals(tMark.getOwner()) && tMark.getActionId() == pActionId) {
                tRemoved.add(tMark);
                tItemIt.remove();
            }
        }
        sortById(tRemoved);
        return tRemoved;
    }

    public List<ProtectMark> removeOwned(UUID pOwner) {
        List<ProtectMark> tRemoved = new ArrayList<ProtectMark>();
        if (pOwner == null) return tRemoved;
        Iterator<Map.Entry<String, BlockMark>> tBlockIt = this.mBlocks.entrySet().iterator();
        boolean tBlockChanged = false;
        while (tBlockIt.hasNext()) {
            BlockMark tMark = tBlockIt.next().getValue();
            if (pOwner.equals(tMark.getOwner())) {
                tRemoved.add(tMark);
                tBlockIt.remove();
                tBlockChanged = true;
            }
        }
        if (tBlockChanged) this.rebuildBlockIndex();
        Iterator<Map.Entry<String, ItemMark>> tItemIt = this.mItems.entrySet().iterator();
        while (tItemIt.hasNext()) {
            ItemMark tMark = tItemIt.next().getValue();
            if (pOwner.equals(tMark.getOwner())) {
                tRemoved.add(tMark);
                tItemIt.remove();
            }
        }
        sortById(tRemoved);
        return tRemoved;
    }

    /** 清空注册表并返回所有被删除记录；nextId 不回退，之后分配的 ID 不复用。 */
    public List<ProtectMark> clear() {
        List<ProtectMark> tRemoved = this.snapshot();
        this.mBlocks.clear();
        this.mItems.clear();
        this.mBlockIndex.clear();
        return tRemoved;
    }

    /** 该创建者当前仍存在记录中 createdAt/actionId 最新的一次操作批次。 */
    public List<ProtectMark> latestAction(UUID pOwner) {
        List<ProtectMark> tResult = new ArrayList<ProtectMark>();
        if (pOwner == null) return tResult;
        ProtectMark tNewest = null;
        for (ProtectMark tMark : this.snapshot()) {
            if (!pOwner.equals(tMark.getOwner())) continue;
            if (tNewest == null || tMark.getCreatedAt() > tNewest.getCreatedAt()
                    || (tMark.getCreatedAt() == tNewest.getCreatedAt() && tMark.getActionId() > tNewest.getActionId())) {
                tNewest = tMark;
            }
        }
        if (tNewest == null) return tResult;
        final UUID tOwner = pOwner;
        final long tAction = tNewest.getActionId();
        for (ProtectMark tMark : this.snapshot()) {
            if (tOwner.equals(tMark.getOwner()) && tMark.getActionId() == tAction) tResult.add(tMark);
        }
        return tResult;
    }

    private void rebuildBlockIndex() {
        this.mBlockIndex.clear();
        for (BlockMark tMark : this.mBlocks.values()) {
            this.mBlockIndex.put(blockKey(tMark), tMark.getId());
        }
    }

    private static void sortById(List<ProtectMark> pMarks) {
        Collections.sort(pMarks, new Comparator<ProtectMark>() {
            @Override
            public int compare(ProtectMark pA, ProtectMark pB) {
                int tBySeq = Integer.compare(pA.sequence(), pB.sequence());
                return tBySeq != 0 ? tBySeq : pA.getId().compareTo(pB.getId());
            }
        });
    }
}