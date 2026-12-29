package cc.bukkitPlugin.banitem.protect;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.banitem.check.CheckResult;
import cc.bukkitPlugin.banitem.check.datanode.BanData;
import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.check.itemlist.ItemHandler;
import cc.bukkitPlugin.banitem.manager.PermissionMan;
import cc.bukkitPlugin.banitem.manager.SeizureMan;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.plugin.INeedClose;
import cc.bukkitPlugin.commons.plugin.INeedReload;
import cc.bukkitPlugin.commons.plugin.manager.AManager;
import cc.bukkitPlugin.commons.util.BukkitUtil;
import cc.commons.commentedyaml.CommentedYamlConfig;

/** 设施保护标记管理器：注册表事务写盘、权限无关的判定素材、点击模式与打开中的批量界面。 */
public class ProtectMarkManager extends AManager<BanItem> implements INeedReload, INeedClose {
    public static final String FILE_NAME = "ProtectMarks.yml";
    public static final String PERM_BYPASS = "BanItem.bypass";
    public static final String PERM_ROOT = "BanItem.cmd.mark";
    public static final String PERM_USE = PERM_ROOT + ".use";
    public static final String PERM_GUI = PERM_ROOT + ".gui";
    public static final String PERM_LIST = PERM_ROOT + ".list";
    public static final String PERM_UNDO = PERM_ROOT + ".undo";
    public static final String PERM_REMOVE = PERM_ROOT + ".remove";
    public static final String PERM_CLEAR = PERM_ROOT + ".clear";
    public static final String PERM_CLEARALL = PERM_ROOT + ".clearall";
    public static final String ITEM_REASON = "受保护的公共物品";
    public static final String PREFIX = "§8[§b保护标记§8] ";

    private final File mFile;
    private final File mTempFile;
    private MarkRegistry mRegistry = new MarkRegistry();
    private boolean mEnabled = true;
    private boolean mLoadFailed = false;
    private long mActionSeq = System.currentTimeMillis() * 1000L;
    private final Map<UUID, ClickMode> mClickModes = new HashMap<UUID, ClickMode>();
    private final Map<String, Long> mLastBlockNotices = new HashMap<String, Long>();
    private final Set<MarkMenu> mOpenMenus = new LinkedHashSet<MarkMenu>();
    private final Set<ProtectListMenu> mOpenListMenus = new LinkedHashSet<ProtectListMenu>();

    public enum ClickMode { SINGLE, CONTINUOUS }

    public static final class MarkOutcome {
        public enum Kind { OK, ALREADY, EMPTY, FAILED }
        public final Kind kind;
        public final List<ProtectMark> marks;
        public final ProtectMark existing;
        MarkOutcome(Kind pKind, List<ProtectMark> pMarks, ProtectMark pExisting) {
            this.kind = pKind; this.marks = pMarks; this.existing = pExisting;
        }
        public boolean isOk() { return this.kind == Kind.OK; }
    }

    public static final class BulkOutcome {
        public final List<ItemMark> created = new ArrayList<ItemMark>();
        public int skipped = 0;
        public int failed = 0;
        public boolean saved = false;
    }

    public ProtectMarkManager(BanItem pPlugin) {
        super(pPlugin);
        this.mFile = new File(pPlugin.getDataFolder(), FILE_NAME);
        this.mTempFile = new File(pPlugin.getDataFolder(), FILE_NAME + ".tmp");
        pPlugin.registerReloadModel(this);
        pPlugin.registerCloseModel(this);
    }

    public MarkRegistry getRegistry() { return this.mRegistry; }
    public boolean isEnabled() { return this.mEnabled; }
    public boolean isLoadFailed() { return this.mLoadFailed; }
    public File getFile() { return this.mFile; }

    @Override
    public boolean reloadConfig(CommandSender pSender) {
        this.closeAllMenus();
        this.mClickModes.clear();
        this.mLastBlockNotices.clear();
        this.mEnabled = this.mPlugin.getConfigManager().getConfig().getBoolean("ProtectMark.Enable", true);
        this.mLoadFailed = false;
        if (!this.mFile.isFile()) {
            MarkRegistry tFresh = new MarkRegistry();
            try {
                this.writeRegistryFile(tFresh);
                this.mRegistry = tFresh;
                Log.info(pSender, "保护标记数据文件不存在，已创建 " + FILE_NAME);
            } catch (Throwable t) {
                this.mRegistry = tFresh;
                this.mLoadFailed = true;
                Log.severe(pSender, "创建 " + FILE_NAME + " 失败，标记管理暂不可修改: " + t.getMessage());
                return false;
            }
            return true;
        }
        CommentedYamlConfig tCfg = new CommentedYamlConfig();
        try {
            if (!tCfg.loadFromFile(this.mFile)) throw new IOException("loadFromFile returned false");
        } catch (Throwable t) {
            this.mLoadFailed = true;
            Log.severe(pSender, "载入 " + FILE_NAME + " 失败，保留内存中的旧数据并拒绝修改: " + t.getMessage());
            return false;
        }
        MarkYamlCodec.LoadResult tResult = MarkYamlCodec.decode(tCfg);
        for (String sWarning : tResult.warnings) Log.warn(sWarning);
        this.mRegistry = tResult.registry;
        for (ProtectMark sMark : this.mRegistry.snapshot()) {
            if (sMark.getActionId() > this.mActionSeq) this.mActionSeq = sMark.getActionId();
        }
        Log.info(pSender, "已载入保护标记: 方块 " + this.mRegistry.getBlocks().size() + " 条, 物品 " + this.mRegistry.getItems().size() + " 条");
        return true;
    }

    @Override
    public void disable() {
        this.closeAllMenus();
        this.mClickModes.clear();
        this.mLastBlockNotices.clear();
    }

    private boolean writeRegistryFile(MarkRegistry pRegistry) throws IOException {
        File tParent = this.mFile.getParentFile();
        if (tParent != null && !tParent.isDirectory() && !tParent.mkdirs()) throw new IOException("cannot create directory " + tParent);
        CommentedYamlConfig tCfg = MarkYamlCodec.encode(pRegistry);
        if (!tCfg.saveToFile(this.mTempFile)) throw new IOException("saveToFile returned false");
        try {
            try {
                Files.move(this.mTempFile.toPath(), this.mFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(this.mTempFile.toPath(), this.mFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            if (this.mTempFile.exists()) this.mTempFile.delete();
        }
        return true;
    }

    /** 写盘成功才把候选注册表替换为当前值；失败时原注册表与旧文件均保持不变。 */
    private boolean commit(MarkRegistry pCandidate) {
        if (this.mLoadFailed) {
            Log.warn("ProtectMarks.yml 处于载入失败状态，拒绝修改保护标记；请修复文件后执行 /banitem reload");
            return false;
        }
        try {
            this.writeRegistryFile(pCandidate);
            this.mRegistry = pCandidate;
            return true;
        } catch (Throwable t) {
            Log.warn("保存 ProtectMarks.yml 失败，内存注册表未改变: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            if (this.mTempFile.exists()) this.mTempFile.delete();
            return false;
        }
    }

    public synchronized long newActionId() {
        long tNow = System.currentTimeMillis() * 1000L;
        this.mActionSeq = tNow > this.mActionSeq ? tNow : this.mActionSeq + 1L;
        return this.mActionSeq;
    }

    // ---------- 查询与有效性 ----------

    public boolean isBlockMarkValid(BlockMark pMark) {
        if (pMark == null || pMark.getMaterial() == null) return false;
        World tWorld = Bukkit.getWorld(pMark.getWorld());
        if (tWorld == null) return false;
        return pMark.getMaterial().equals(tWorld.getBlockAt(pMark.getX(), pMark.getY(), pMark.getZ()).getType().name());
    }

    private boolean isBlockMarkValidAt(Block pBlock, BlockMark pMark) {
        return pBlock != null && pMark != null && pBlock.getType() != null
                && pMark.getMaterial().equals(pBlock.getType().name());
    }

    /** 有效方块标记：索引命中且当前位置方块类型（不看 meta/data）与记录一致。 */
    public BlockMark getValidBlockMark(Block pBlock) {
        if (pBlock == null || pBlock.getWorld() == null) return null;
        BlockMark tMark = this.mRegistry.findBlock(pBlock.getWorld().getName(), pBlock.getX(), pBlock.getY(), pBlock.getZ());
        return this.isBlockMarkValidAt(pBlock, tMark) ? tMark : null;
    }

    public boolean isBlockProtected(Block pBlock) { return this.getValidBlockMark(pBlock) != null; }

    public boolean isMarkedItem(ItemStack pItem) {
        if (!BukkitUtil.isValidItem(pItem)) return false;
        String tId = MarkRegistry.canonicalId(MarkNbt.readId(pItem));
        return tId != null && this.mRegistry.isLiveItem(tId);
    }

    /** 返回物品上的原始 NBT 标记 ID（即使已失效）；没有则返回 null。 */
    public String getItemTagId(ItemStack pItem) {
        return MarkNbt.readId(pItem);
    }

    /** 物品检查统一入口的虚拟禁用结果；无效 ID 或非物品记录返回 null。 */
    public CheckResult checkMarkedItem(Player pPlayer, ItemStack pItem, Flag... pFlags) {
        if (!this.mEnabled || pPlayer == null || this.mLoadFailed) return null;
        PermissionMan tPerm = this.mPlugin.getManager(PermissionMan.class);
        if (tPerm != null && tPerm.hasHighPermission(pPlayer, pFlags)) return null;
        if (tPerm == null && pPlayer.hasPermission(PERM_BYPASS)) return null;
        String tId = MarkRegistry.canonicalId(MarkNbt.readId(pItem));
        if (tId == null || !this.mRegistry.isLiveItem(tId)) return null;
        BanData tData = new BanData();
        tData.setConfiscate(Boolean.TRUE);
        tData.setReason(ITEM_REASON);
        tData.setFlags(java.util.EnumSet.allOf(Flag.class));
        return CheckResult.find(tData);
    }

    // ---------- 标记动作 ----------

    public MarkOutcome markHeldItem(Player pPlayer) {
        if (this.mLoadFailed) return new MarkOutcome(MarkOutcome.Kind.FAILED, null, null);
        ItemStack tItem = pPlayer.getItemInHand();
        if (!BukkitUtil.isValidItem(tItem)) return new MarkOutcome(MarkOutcome.Kind.EMPTY, null, null);
        String tRawOld = MarkNbt.readId(tItem);
        String tOld = MarkRegistry.canonicalId(tRawOld);
        if (tOld != null) {
            ItemMark tExisting = this.mRegistry.findItem(tOld);
            if (tExisting != null) return new MarkOutcome(MarkOutcome.Kind.ALREADY, null, tExisting);
        }
        MarkRegistry tCandidate = this.mRegistry.copy();
        UUID tOwner = pPlayer.getUniqueId();
        long tNow = System.currentTimeMillis();
        long tAction = this.newActionId();
        ItemMark tMark = tCandidate.allocateItem(tItem.getType().name(), tItem.getDurability(), safeItemName(tItem),
                tItem.getAmount(), tOwner, pPlayer.getName(), tAction, tNow);
        ItemStack tWritten = MarkNbt.writeId(tItem, tMark.getId());
        if (tWritten == null || !tMark.getId().equals(MarkRegistry.canonicalId(MarkNbt.readId(tWritten)))) {
            Log.warn("标记手持物品失败：写入 NBT 后校验不到标记 ID");
            ItemStack tRestoreFailed = MarkNbt.writeId(tWritten == null ? tItem : tWritten, tRawOld);
            pPlayer.setItemInHand(tRestoreFailed == null ? tItem : tRestoreFailed);
            pPlayer.updateInventory();
            return new MarkOutcome(MarkOutcome.Kind.FAILED, null, null);
        }
        if (!this.commit(tCandidate)) {
            ItemStack tRestored = MarkNbt.writeId(tWritten, tRawOld);
            pPlayer.setItemInHand(tRestored == null ? tItem : tRestored);
            pPlayer.updateInventory();
            return new MarkOutcome(MarkOutcome.Kind.FAILED, null, null);
        }
        pPlayer.setItemInHand(tWritten);
        pPlayer.updateInventory();
        List<ProtectMark> tMarks = new ArrayList<ProtectMark>();
        tMarks.add(tMark);
        return new MarkOutcome(MarkOutcome.Kind.OK, tMarks, null);
    }

    /** 标记一个方块；原版双格方块自动连同同世界相连的另一半一起登记，共用 actionId。 */
    public MarkOutcome markBlock(Player pPlayer, Block pClicked) {
        if (this.mLoadFailed) return new MarkOutcome(MarkOutcome.Kind.FAILED, null, null);
        if (pClicked == null || !BukkitUtil.isValidBlock(pClicked)) return new MarkOutcome(MarkOutcome.Kind.EMPTY, null, null);
        BlockMark tExistingAtClicked = this.mRegistry.findBlock(pClicked.getWorld().getName(), pClicked.getX(), pClicked.getY(), pClicked.getZ());
        if (this.isBlockMarkValidAt(pClicked, tExistingAtClicked)) {
            this.suppressAttemptNotice(pPlayer, pClicked);
            return new MarkOutcome(MarkOutcome.Kind.ALREADY, null, tExistingAtClicked);
        }
        LinkedHashMap<String, Block> tTargets = new LinkedHashMap<String, Block>();
        tTargets.put(MarkRegistry.blockKey(pClicked.getWorld().getName(), pClicked.getX(), pClicked.getY(), pClicked.getZ()), pClicked);
        for (Block sCompanion : findCompanions(pClicked)) {
            if (sCompanion == null || !BukkitUtil.isValidBlock(sCompanion)) continue;
            String sKey = MarkRegistry.blockKey(sCompanion.getWorld().getName(), sCompanion.getX(), sCompanion.getY(), sCompanion.getZ());
            if (!tTargets.containsKey(sKey)) tTargets.put(sKey, sCompanion);
        }
        MarkRegistry tCandidate = this.mRegistry.copy();
        List<ProtectMark> tNewMarks = new ArrayList<ProtectMark>();
        UUID tOwner = pPlayer.getUniqueId();
        long tNow = System.currentTimeMillis();
        long tAction = this.newActionId();
        for (Block sBlock : tTargets.values()) {
            BlockMark sOld = this.mRegistry.findBlock(sBlock.getWorld().getName(), sBlock.getX(), sBlock.getY(), sBlock.getZ());
            if (sOld != null) {
                if (this.isBlockMarkValidAt(sBlock, sOld)) continue; // 相连的另一半已有有效标记，保留原记录
                tCandidate.remove(sOld.getId()); // 同一坐标残留的失效记录，由本次重新标记替换
            }
            try {
                tNewMarks.add(tCandidate.allocateBlock(sBlock.getWorld().getName(), sBlock.getX(), sBlock.getY(), sBlock.getZ(),
                        sBlock.getType().name(), sBlock.getData() & 0xF, tOwner, pPlayer.getName(), tAction, tNow));
            } catch (IllegalStateException e) {
                Log.warn("标记方块时发现坐标索引重复: " + e.getMessage());
            }
        }
        if (tNewMarks.isEmpty()) return new MarkOutcome(MarkOutcome.Kind.ALREADY, null, tExistingAtClicked);
        if (!this.commit(tCandidate)) return new MarkOutcome(MarkOutcome.Kind.FAILED, null, null);
        this.suppressAttemptNotice(pPlayer, pClicked);
        return new MarkOutcome(MarkOutcome.Kind.OK, tNewMarks, null);
    }

    /** 批量标记内容区前 count 格；每个槽位独立校验 NBT 写入，全部成功记录在一次写盘中提交。 */
    public BulkOutcome markInventorySlots(Inventory pInventory, int pCount, Player pViewer) {
        BulkOutcome tOut = new BulkOutcome();
        if (this.mLoadFailed) { tOut.failed = 1; return tOut; }
        MarkRegistry tCandidate = this.mRegistry.copy();
        long tNow = System.currentTimeMillis();
        long tAction = this.newActionId();
        List<SlotChange> tChanges = new ArrayList<SlotChange>();
        for (int i = 0; i < pCount; i++) {
            ItemStack tItem = pInventory.getItem(i);
            if (!BukkitUtil.isValidItem(tItem)) continue;
            String tRawOld = MarkNbt.readId(tItem);
            String tOld = MarkRegistry.canonicalId(tRawOld);
            if (tOld != null && tCandidate.isLiveItem(tOld)) { tOut.skipped++; continue; }
            ItemMark tMark = tCandidate.allocateItem(tItem.getType().name(), tItem.getDurability(), safeItemName(tItem),
                    tItem.getAmount(), pViewer.getUniqueId(), pViewer.getName(), tAction, tNow);
            ItemStack tWritten = MarkNbt.writeId(tItem, tMark.getId());
            if (tWritten == null || !tMark.getId().equals(MarkRegistry.canonicalId(MarkNbt.readId(tWritten)))) {
                tCandidate.remove(tMark.getId());
                ItemStack tRestored = MarkNbt.writeId(tWritten == null ? tItem : tWritten, tRawOld);
                pInventory.setItem(i, tRestored == null ? tItem : tRestored);
                tOut.failed++;
                Log.warn("批量标记第 " + i + " 格失败：写入 NBT 后校验不到标记 ID");
                continue;
            }
            tOut.created.add(tMark);
            tChanges.add(new SlotChange(i, tItem, tWritten, tRawOld));
        }
        if (tOut.created.isEmpty()) { tOut.saved = tOut.failed == 0; return tOut; }
        if (!this.commit(tCandidate)) {
            for (SlotChange sChange : tChanges) {
                ItemStack tRestored = MarkNbt.writeId(sChange.written, sChange.oldRaw);
                pInventory.setItem(sChange.slot, tRestored == null ? sChange.original : tRestored);
            }
            tOut.created.clear();
            tOut.failed += tChanges.size();
            tOut.saved = false;
            return tOut;
        }
        for (SlotChange sChange : tChanges) pInventory.setItem(sChange.slot, sChange.written);
        tOut.saved = true;
        return tOut;
    }

    private static final class SlotChange {
        final int slot; final ItemStack original; final ItemStack written; final String oldRaw;
        SlotChange(int pSlot, ItemStack pOriginal, ItemStack pWritten, String pOldRaw) {
            this.slot = pSlot; this.original = pOriginal; this.written = pWritten; this.oldRaw = pOldRaw;
        }
    }

    /** 撤销调用者最近一次仍存在记录的操作批次。 */
    public List<ProtectMark> undoLatest(UUID pOwner) {
        if (this.mLoadFailed) return null;
        List<ProtectMark> tLatest = this.mRegistry.latestAction(pOwner);
        if (tLatest.isEmpty()) return tLatest;
        MarkRegistry tCandidate = this.mRegistry.copy();
        List<ProtectMark> tRemoved = tCandidate.removeAction(pOwner, tLatest.get(0).getActionId());
        if (tRemoved.isEmpty() || !this.commit(tCandidate)) return null;
        return tRemoved;
    }

    public ProtectMark removeMark(String pId) {
        if (this.mLoadFailed) return null;
        String tId = MarkRegistry.canonicalId(pId);
        if (tId == null || this.mRegistry.findBlock(tId) == null && this.mRegistry.findItem(tId) == null) return null;
        MarkRegistry tCandidate = this.mRegistry.copy();
        ProtectMark tRemoved = tCandidate.remove(tId);
        if (tRemoved == null || !this.commit(tCandidate)) return null;
        return tRemoved;
    }

    public List<ProtectMark> clearMine(UUID pOwner) {
        if (this.mLoadFailed) return null;
        MarkRegistry tCandidate = this.mRegistry.copy();
        List<ProtectMark> tRemoved = tCandidate.removeOwned(pOwner);
        if (tRemoved.isEmpty()) return tRemoved;
        if (!this.commit(tCandidate)) return null;
        return tRemoved;
    }

    /** 清空全部标记，并退出所有在线玩家的点击模式。 */
    public List<ProtectMark> clearAll() {
        if (this.mLoadFailed) return null;
        MarkRegistry tCandidate = this.mRegistry.copy();
        List<ProtectMark> tRemoved = tCandidate.clear();
        if (tRemoved.isEmpty()) return tRemoved;
        if (!this.commit(tCandidate)) return null;
        this.mClickModes.clear();
        return tRemoved;
    }

    // ---------- 原版双格方块 ----------

    /** 只扩展原版门、床、高花/高草与双箱；模组多方块结构不扩展。 */
    public static List<Block> findCompanions(Block pBlock) {
        List<Block> tResult = new ArrayList<Block>();
        if (pBlock == null || pBlock.getType() == null) return tResult;
        Material tType = pBlock.getType();
        String tName = tType.name();
        if ("WOODEN_DOOR".equals(tName) || "IRON_DOOR_BLOCK".equals(tName)) {
            addIfSame(tResult, pBlock.getRelative(BlockFace.UP), tType);
            addIfSame(tResult, pBlock.getRelative(BlockFace.DOWN), tType);
        } else if ("BED_BLOCK".equals(tName)) {
            boolean tHead = (pBlock.getData() & 0x8) != 0;
            for (BlockFace sFace : horizontalFaces()) {
                Block sNeighbour = pBlock.getRelative(sFace);
                if (sNeighbour.getType() == tType && (((sNeighbour.getData() & 0x8) != 0) != tHead)) tResult.add(sNeighbour);
            }
        } else if ("DOUBLE_PLANT".equals(tName)) {
            boolean tHead = (pBlock.getData() & 0x8) != 0;
            for (BlockFace sFace : new BlockFace[] { BlockFace.UP, BlockFace.DOWN }) {
                Block sNeighbour = pBlock.getRelative(sFace);
                if (sNeighbour.getType() == tType && (((sNeighbour.getData() & 0x8) != 0) != tHead)) tResult.add(sNeighbour);
            }
        } else if ("CHEST".equals(tName) || "TRAPPED_CHEST".equals(tName)) {
            for (BlockFace sFace : horizontalFaces()) addIfSame(tResult, pBlock.getRelative(sFace), tType);
        }
        return tResult;
    }

    private static BlockFace[] horizontalFaces() {
        return new BlockFace[] { BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST };
    }

    private static void addIfSame(List<Block> pResult, Block pCandidate, Material pType) {
        if (pCandidate != null && pCandidate.getType() == pType) pResult.add(pCandidate);
    }

    // ---------- 点击模式 ----------

    public ClickMode getClickMode(UUID pPlayer) { return this.mClickModes.get(pPlayer); }
    public void setClickMode(Player pPlayer, ClickMode pMode) { this.mClickModes.put(pPlayer.getUniqueId(), pMode); }
    public boolean clearClickMode(UUID pPlayer) { return this.mClickModes.remove(pPlayer) != null; }

    // ---------- 保护提示与广播 ----------

    public String blockDisplayName(Block pBlock) {
        if (pBlock == null || pBlock.getType() == null) return "未知方块";
        try {
            return SeizureMan.getItemName(new ItemStack(pBlock.getType(), 1, pBlock.getData()));
        } catch (Throwable ignore) {
            return pBlock.getType().name();
        }
    }

    /** 非管理员开始挖掘或尝试破坏有效保护方块：节流后提示本人、全服播报并写日志。 */
    public void notifyProtectedBlockAttempt(Player pPlayer, Block pBlock) {
        if (!this.mEnabled || pPlayer == null || pBlock == null || pPlayer.hasPermission(PERM_BYPASS)) return;
        BlockMark tMark = this.getValidBlockMark(pBlock);
        if (tMark == null) return;
        String tKey = pPlayer.getUniqueId() + "|" + MarkRegistry.blockKey(pBlock.getWorld().getName(), pBlock.getX(), pBlock.getY(), pBlock.getZ());
        if (!this.shouldNotice(tKey, 3000L)) return;
        pPlayer.sendMessage("§c该方块受公共设施保护，无法破坏。");
        SeizureMan tSeizure = this.mPlugin.getSeizureMan();
        if (tSeizure != null) tSeizure.notifyProtectBlockAttempt(pPlayer, pBlock, this.blockDisplayName(pBlock), tMark.getId());
        this.mPlugin.getLogger().info("[保护标记] " + pPlayer.getName() + " 试图破坏受保护方块 " + pBlock.getType().name()
                + " (" + pBlock.getWorld().getName() + " " + pBlock.getX() + "," + pBlock.getY() + "," + pBlock.getZ() + ") ID=" + tMark.getId());
    }

    /** 非管理员右键使用有效保护方块；只提示本人，不产生破坏播报。 */
    public void notifyProtectedBlockUse(Player pPlayer, Block pBlock) {
        if (!this.mEnabled || pPlayer == null || pBlock == null || pPlayer.hasPermission(PERM_BYPASS)) return;
        if (this.getValidBlockMark(pBlock) == null) return;
        String tKey = "use|" + pPlayer.getUniqueId() + "|" + MarkRegistry.blockKey(pBlock.getWorld().getName(), pBlock.getX(), pBlock.getY(), pBlock.getZ());
        if (!this.shouldNotice(tKey, 800L)) return;
        pPlayer.sendMessage("§c该方块受公共设施保护，无法使用。");
    }

    /** 管理员点击标记时若不持有 bypass，其同一位置的即时 BlockDamage 不应被当作破坏尝试播报。 */
    private void suppressAttemptNotice(Player pPlayer, Block pBlock) {
        String tKey = pPlayer.getUniqueId() + "|" + MarkRegistry.blockKey(pBlock.getWorld().getName(), pBlock.getX(), pBlock.getY(), pBlock.getZ());
        this.mLastBlockNotices.put(tKey, Long.valueOf(System.currentTimeMillis() + 1200L));
    }

    private boolean shouldNotice(String pKey, long pCooldownMillis) {
        long tNow = System.currentTimeMillis();
        Long tLast = this.mLastBlockNotices.get(pKey);
        if (tLast != null && tNow - tLast.longValue() < pCooldownMillis) return false;
        if (this.mLastBlockNotices.size() > 1024) this.mLastBlockNotices.clear();
        this.mLastBlockNotices.put(pKey, Long.valueOf(tNow));
        return true;
    }

    // ---------- 补充扫描：拖拽后残留与关闭容器 ----------

    /** 扫描玩家主背包、快捷栏、护甲槽（沿用 checkPlayerInv 的 size+4 口径），没收有效标记物品并按名称汇总播报。 */
    public int scanAndConfiscateMarkedItems(Player pPlayer) {
        return this.scanPlayerInventoryMarked(pPlayer, true);
    }

    private int scanPlayerInventoryMarked(Player pPlayer, boolean pNotify) {
        if (!this.mEnabled || this.mLoadFailed || pPlayer == null || pPlayer.hasPermission(PERM_BYPASS)) return 0;
        if (this.mRegistry.getItems().isEmpty()) return 0;
        PlayerInventory tInv = pPlayer.getInventory();
        int tSize = tInv.getSize() + 4;
        LinkedHashMap<String, Integer> tCounts = new LinkedHashMap<String, Integer>();
        Map<String, String> tReasons = new LinkedHashMap<String, String>();
        int tRemovedStacks = 0;
        for (int i = 0; i < tSize; i++) {
            ItemStack tItem = tInv.getItem(i);
            if (!this.isMarkedItem(tItem)) continue;
            String tName = safeItemName(tItem);
            Integer tPrev = tCounts.get(tName);
            tCounts.put(tName, Integer.valueOf((tPrev == null ? 0 : tPrev.intValue()) + tItem.getAmount()));
            tReasons.put(tName, ITEM_REASON);
            tInv.setItem(i, null);
            tRemovedStacks++;
        }
        if (!tCounts.isEmpty()) {
            if (pNotify) {
                SeizureMan tSeizure = this.mPlugin.getSeizureMan();
                if (tSeizure != null) tSeizure.notifyInventory(pPlayer, tCounts, tReasons);
            }
            pPlayer.updateInventory();
        }
        return tRemovedStacks;
    }

    /** 下一次背包点击后兜底清理：光标、打开中的非本插件容器及玩家自身背包中任何有效标记物品。 */
    public int sweepOpenInventories(Player pPlayer) {
        if (!this.mEnabled || this.mLoadFailed || pPlayer == null || pPlayer.hasPermission(PERM_BYPASS)) return 0;
        if (this.mRegistry.getItems().isEmpty()) return 0;
        LinkedHashMap<String, Integer> tCounts = new LinkedHashMap<String, Integer>();
        Map<String, String> tReasons = new LinkedHashMap<String, String>();
        int tRemovedStacks = 0;
        ItemStack tCursor = pPlayer.getItemOnCursor();
        if (this.isMarkedItem(tCursor)) {
            tCounts.put(safeItemName(tCursor), Integer.valueOf(tCursor.getAmount()));
            tReasons.put(safeItemName(tCursor), ITEM_REASON);
            pPlayer.setItemOnCursor(null);
            tRemovedStacks++;
        }
        try {
            Inventory tTop = pPlayer.getOpenInventory() == null ? null : pPlayer.getOpenInventory().getTopInventory();
            if (tTop != null && !(tTop.getHolder() instanceof MarkMenu) && !(tTop.getHolder() instanceof ProtectListMenu)) {
                for (int i = 0; i < tTop.getSize(); i++) {
                    ItemStack tItem = tTop.getItem(i);
                    if (!this.isMarkedItem(tItem)) continue;
                    String tName = safeItemName(tItem);
                    Integer tPrev = tCounts.get(tName);
                    tCounts.put(tName, Integer.valueOf((tPrev == null ? 0 : tPrev.intValue()) + tItem.getAmount()));
                    tReasons.put(tName, ITEM_REASON);
                    tTop.setItem(i, null);
                    tRemovedStacks++;
                }
            }
        } catch (Throwable t) {
            Log.warn("扫描当前打开容器中的保护物品失败: " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
        tRemovedStacks += this.scanPlayerInventoryMarked(pPlayer, false);
        if (!tCounts.isEmpty()) {
            SeizureMan tSeizure = this.mPlugin.getSeizureMan();
            if (tSeizure != null) tSeizure.notifyInventory(pPlayer, tCounts, tReasons);
            pPlayer.updateInventory();
        }
        return tRemovedStacks;
    }

    public boolean needsSweep(Player pPlayer) {
        return this.mEnabled && !this.mLoadFailed && !this.mRegistry.getItems().isEmpty() && pPlayer != null && !pPlayer.hasPermission(PERM_BYPASS);
    }
    // ---------- 已禁用物品管理 ----------

    /** 从指定物品列表的原始配置移除一个 Material 的全部规则，并立即重建等价缓存、保存文件。 */
    public boolean unbanFromList(ItemHandler pHandler, Material pMaterial, CommandSender pSender) {
        if (pHandler == null || pMaterial == null) return false;
        ItemData tRemoved = pHandler.removeItemEntry(pMaterial);
        if (tRemoved == null) return false;
        try {
            if (!pHandler.saveConfig(pSender, false)) {
                pHandler.reloadConfig(pSender);
                return false;
            }
            pHandler.onItemListChange(pSender);
            return true;
        } catch (Throwable t) {
            Log.warn("写回禁用物品列表失败: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            try { pHandler.reloadConfig(pSender); } catch (Throwable ignore) {}
            return false;
        }
    }

    // ---------- GUI 生命周期 ----------

    public void registerMenu(MarkMenu pMenu) { this.mOpenMenus.add(pMenu); }
    public void unregisterMenu(MarkMenu pMenu) { this.mOpenMenus.remove(pMenu); }
    public void registerListMenu(ProtectListMenu pMenu) { this.mOpenListMenus.add(pMenu); }
    public void unregisterListMenu(ProtectListMenu pMenu) { this.mOpenListMenus.remove(pMenu); }

    public MarkMenu findOpenMenu(Player pPlayer) {
        for (MarkMenu sMenu : this.mOpenMenus) if (sMenu.getViewer() == pPlayer) return sMenu;
        return null;
    }

    public void closeAllMenus() {
        for (MarkMenu sMenu : new ArrayList<MarkMenu>(this.mOpenMenus)) {
            try {
                sMenu.forceRefund();
                if (sMenu.isViewing()) sMenu.getViewer().closeInventory();
            } catch (Throwable t) {
                Log.warn("关闭保护标记界面时发生异常: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        }
        this.mOpenMenus.clear();
        for (ProtectListMenu sMenu : new ArrayList<ProtectListMenu>(this.mOpenListMenus)) {
            try {
                if (sMenu.getViewer().isOnline() && sMenu.isViewing()) sMenu.getViewer().closeInventory();
            } catch (Throwable t) {
                Log.warn("关闭保护管理列表界面时发生异常: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        }
        this.mOpenListMenus.clear();
    }

    public boolean hasGuiPermission(Player pPlayer) { return pPlayer != null && pPlayer.hasPermission(PERM_GUI); }

    public void openMarkMenu(Player pPlayer) {
        if (!this.hasGuiPermission(pPlayer)) { pPlayer.sendMessage("§c你没有使用该界面的权限。"); return; }
        this.clearClickMode(pPlayer.getUniqueId());
        MarkMenu tOpen = this.findOpenMenu(pPlayer);
        if (tOpen != null) { pPlayer.sendMessage(PREFIX + "批量标记界面已经打开。"); return; }
        new MarkMenu(this, pPlayer).open();
    }

    public void openBanManageMenu(Player pPlayer) {
        if (!this.hasGuiPermission(pPlayer)) { pPlayer.sendMessage("§c你没有使用该界面的权限。"); return; }
        new ProtectListMenu(this, pPlayer, ProtectListMenu.Mode.BANNED_ITEMS).open();
    }

    public void openMarkListMenu(Player pPlayer) {
        if (!this.hasGuiPermission(pPlayer)) { pPlayer.sendMessage("§c你没有使用该界面的权限。"); return; }
        new ProtectListMenu(this, pPlayer, ProtectListMenu.Mode.PROTECT_MARKS).open();
    }

    public void handlePlayerQuit(Player pPlayer) {
        this.mClickModes.remove(pPlayer.getUniqueId());
        MarkMenu tMenu = this.findOpenMenu(pPlayer);
        if (tMenu != null) { tMenu.forceRefund(); this.unregisterMenu(tMenu); }
    }

    public static String safeItemName(ItemStack pItem) {
        if (!BukkitUtil.isValidItem(pItem)) return "空气";
        try {
            String tName = SeizureMan.getItemName(pItem);
            if (tName != null && !tName.trim().isEmpty()) return tName;
        } catch (Throwable ignore) {}
        return pItem.getType().name();
    }
}
