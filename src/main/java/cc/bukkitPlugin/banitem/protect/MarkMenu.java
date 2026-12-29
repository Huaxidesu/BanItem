package cc.bukkitPlugin.banitem.protect;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;

import cc.bukkitPlugin.commons.util.BukkitUtil;

/** 顶部三行是批量标记内容区，底部三行为固定控制区；物品永远只在 0..26 格被标记。 */
public final class MarkMenu implements InventoryHolder {
    public static final int SIZE = 54;
    public static final int CONTENT_SIZE = 27;
    public static final int SLOT_BOOK = 36;
    public static final int SLOT_STATS = 37;
    public static final int SLOT_MARK = 38;
    public static final int SLOT_BANS = 39;
    public static final int SLOT_RETURN = 40;
    public static final int SLOT_MARKS = 41;
    public static final int SLOT_CLOSE = 49;

    private final ProtectMarkManager mManager;
    private final Player mViewer;
    private final Inventory mInventory;
    private boolean mSettled = false;
    private List<String> mLastRun = new ArrayList<String>();

    public MarkMenu(ProtectMarkManager pManager, Player pViewer) {
        this.mManager = pManager;
        this.mViewer = pViewer;
        this.mInventory = Bukkit.createInventory(this, SIZE, "§8设施保护 · 批量标记");
        this.drawStaticControls();
        this.refreshControls();
    }

    @Override public Inventory getInventory() { return this.mInventory; }
    public Player getViewer() { return this.mViewer; }
    public boolean isSettled() { return this.mSettled; }

    public boolean isViewing() {
        if (!this.mViewer.isOnline()) return false;
        // 打开后的顶部背包是新的包装视图，应比较 Holder 身份而不是 Inventory 对象引用。
        return this.mViewer.getOpenInventory() != null && this.mViewer.getOpenInventory().getTopInventory().getHolder() == this;
    }

    public void open() {
        this.mViewer.openInventory(this.mInventory);
        this.mManager.registerMenu(this);
    }

    private static ItemStack named(Material pMaterial, int pData, String pName, String... pLore) {
        ItemStack tItem = new ItemStack(pMaterial, 1, (short) pData);
        ItemMeta tMeta = tItem.getItemMeta();
        if (tMeta != null) {
            tMeta.setDisplayName(pName);
            if (pLore != null && pLore.length > 0) tMeta.setLore(Arrays.asList(pLore));
            tItem.setItemMeta(tMeta);
        }
        return tItem;
    }

    private static ItemStack pane(int pData) {
        return named(Material.STAINED_GLASS_PANE, pData, " ");
    }

    private void drawStaticControls() {
        ItemStack tPane = pane(7);
        for (int i = CONTENT_SIZE; i < SIZE; i++) this.mInventory.setItem(i, tPane);
        ItemStack tBook = new ItemStack(Material.WRITTEN_BOOK, 1);
        ItemMeta tRawMeta = tBook.getItemMeta();
        if (tRawMeta instanceof BookMeta) {
            BookMeta tBookMeta = (BookMeta) tRawMeta;
            tBookMeta.setTitle("设施保护标记 · 使用说明");
            tBookMeta.setAuthor("BanItem");
            tBookMeta.setPages(MarkText.bookPages());
            tBookMeta.setDisplayName("§e使用说明 §7（全部指令与界面用法）");
            tBookMeta.setLore(Arrays.asList("§7书内写有全部保护标记指令与界面操作方法。", "§7左键单击：把完整说明发送到聊天栏。"));
            tBook.setItemMeta(tBookMeta);
        }
        this.mInventory.setItem(SLOT_BOOK, tBook);
        this.mInventory.setItem(SLOT_MARK, named(Material.EMERALD_BLOCK, 0, "§a一键标记",
                "§7给内容区里尚未标记的每一组物品写入保护标记。", "§7已标记的自动跳过，物品留在原格。", "§8左键或右键点击执行"));
        this.mInventory.setItem(SLOT_BANS, named(Material.CHEST, 0, "§6已禁用物品管理",
                "§7查看现有禁用物品列表中的全部条目。", "§7左键点击条目：立即从对应列表解除该物品。", "§8点击进入列表"));
        this.mInventory.setItem(SLOT_RETURN, named(Material.REDSTONE_BLOCK, 0, "§c取回全部并关闭",
                "§7把内容区与光标上的物品全部退回你的背包。", "§7装不下的部分掉落在你脚下。"));
        this.mInventory.setItem(SLOT_MARKS, named(Material.NAME_TAG, 0, "§b保护标记列表",
                "§7查看全部方块/物品保护标记及是否仍有效。", "§7左键点击条目：立即撤销该条保护。", "§8点击进入列表"));
        this.mInventory.setItem(SLOT_CLOSE, named(Material.WOOL, 14, "§c关闭界面",
                "§7先强制退还内容区与光标物品，再关闭。", "§8直接按 ESC 也会自动退还。"));
    }

    private void refreshControls() {
        int tPlaced = 0, tMarked = 0;
        for (int i = 0; i < CONTENT_SIZE; i++) {
            ItemStack tItem = this.mInventory.getItem(i);
            if (!BukkitUtil.isValidItem(tItem)) continue;
            tPlaced++;
            if (this.mManager.isMarkedItem(tItem)) tMarked++;
        }
        List<String> tLore = new ArrayList<String>();
        tLore.add("§7内容区已放置：§f" + tPlaced + " §7组，空位 §f" + (CONTENT_SIZE - tPlaced));
        tLore.add("§7已受保护：§a" + tMarked + " §7组，待标记：§e" + (tPlaced - tMarked) + " §7组");
        if (this.mLastRun.isEmpty()) tLore.add("§8尚未执行一键标记"); else tLore.addAll(this.mLastRun);
        tLore.add("§8左键或右键点击可再次查看统计");
        this.mInventory.setItem(SLOT_STATS, named(Material.PAPER, 0, "§f§l当前内容区统计", tLore.toArray(new String[tLore.size()])));
    }

    /** 下一 tick 刷新统计并让客户端重绘，供 GUI 监听器在取消特殊操作后调用。 */
    public void scheduleRefresh() {
        this.refreshLater();
    }

    private void refreshLater() {
        this.mManager.getPlugin().getServer().getScheduler().runTask(this.mManager.getPlugin(), new Runnable() {
            @Override public void run() {
                if (!mViewer.isOnline()) return;
                refreshControls();
                mViewer.updateInventory();
            }
        });
    }

    private void deny(InventoryClickEvent pEvent) {
        pEvent.setCancelled(true);
        pEvent.setResult(Event.Result.DENY);
    }

    /** 由 GUI 监听器在 LOWEST 优先级调用；本方法只处理属于批量界面的点击。 */
    public void handleClick(InventoryClickEvent pEvent) {
        if (this.mSettled) { this.deny(pEvent); return; }
        int tRaw = pEvent.getRawSlot();
        InventoryAction tAction = pEvent.getAction();

        if (tAction == InventoryAction.COLLECT_TO_CURSOR || tAction == InventoryAction.CLONE_STACK) {
            this.deny(pEvent); this.refreshLater(); return;
        }
        if (tRaw < 0 || tRaw >= 90) { this.deny(pEvent); this.refreshLater(); return; }
        if (tRaw >= SIZE) {
            if (pEvent.isShiftClick()) { this.deny(pEvent); this.moveShiftedToContent(pEvent); this.refreshLater(); }
            else this.refreshLater();
            return;
        }
        // 0..SIZE-1 即顶部自定义背包。运行时 getClickedInventory()/getTopInventory() 返回的是包装视图，
        // 与创建 Inventory 时得到的 CraftInventoryCustom 不是同一实例，不能用引用相等判定来源。
        if (tRaw < CONTENT_SIZE) {
            if (tAction == InventoryAction.UNKNOWN) { this.deny(pEvent); this.refreshLater(); return; }
            // 内容区保持原版取放、拆分、合并；下方背包也使用原版行为，只额外拦截将底部物品移入控制区或界外的操作。
            this.refreshLater();
            return;
        }
        this.deny(pEvent);
        if (pEvent.getClick() == ClickType.LEFT || pEvent.getClick() == ClickType.RIGHT) {
            this.runControl(tRaw);
            this.refreshLater();
        }
    }

    private void runControl(int pSlot) {
        if (pSlot == SLOT_BOOK) {
            this.mLastRun = new ArrayList<String>();
            for (String sLine : MarkText.helpLines()) this.mViewer.sendMessage(sLine);
        } else if (pSlot == SLOT_STATS) {
            this.mViewer.sendMessage(ProtectMarkManager.PREFIX + "§7内容区统计见纸张图标；关闭或取回会退还全部物品。");
        } else if (pSlot == SLOT_MARK) {
            this.runMark();
        } else if (pSlot == SLOT_BANS) {
            this.openLater(1);
        } else if (pSlot == SLOT_MARKS) {
            this.openLater(2);
        } else if (pSlot == SLOT_RETURN || pSlot == SLOT_CLOSE) {
            this.refundAndClose();
        }
    }

    private void openLater(final int pKind) {
        this.refreshLater();
        this.mManager.getPlugin().getServer().getScheduler().runTask(this.mManager.getPlugin(), new Runnable() {
            @Override public void run() {
                if (mSettled || !mViewer.isOnline() || !isViewing()) return;
                if (pKind == 1) mManager.openBanManageMenu(mViewer); else mManager.openMarkListMenu(mViewer);
            }
        });
    }

    private void runMark() {
        if (BukkitUtil.isValidItem(this.mViewer.getItemOnCursor())) {
            this.mViewer.sendMessage(ProtectMarkManager.PREFIX + "§c请先把光标上的物品放回内容区或背包，再点“一键标记”。");
            return;
        }
        ProtectMarkManager.BulkOutcome tOut = this.mManager.markInventorySlots(this.mInventory, CONTENT_SIZE, this.mViewer);
        this.mLastRun = new ArrayList<String>();
        if (tOut.saved && !tOut.created.isEmpty()) {
            StringBuilder tIds = new StringBuilder();
            for (int i = 0; i < tOut.created.size() && i < 3; i++) { if (i > 0) tIds.append("§7, "); tIds.append("§a").append(tOut.created.get(i).getId()); }
            if (tOut.created.size() > 3) tIds.append("§7 等");
            this.mViewer.sendMessage(ProtectMarkManager.PREFIX + "§a本次批量标记 " + tOut.created.size() + " 组物品： " + tIds.toString());
            this.mLastRun.add("§a上次成功标记：§f" + tOut.created.size() + " §a组");
            if (tOut.skipped > 0) this.mLastRun.add("§7自动跳过已标记：§f" + tOut.skipped + " §7组");
            if (tOut.failed > 0) this.mLastRun.add("§c写入失败：§f" + tOut.failed + " §c组（未登记）");
        } else if (tOut.saved && tOut.skipped > 0 && tOut.failed == 0) {
            this.mViewer.sendMessage(ProtectMarkManager.PREFIX + "§e内容区的物品都已经有有效标记，本次没有新增。");
            this.mLastRun.add("§e本次没有新增：全部已有有效标记");
        } else if (tOut.failed > 0) {
            this.mViewer.sendMessage(ProtectMarkManager.PREFIX + "§c标记失败或保存失败，注册表未改变；已写入的临时标签已回滚，物品未受影响。");
            this.mLastRun.add("§c上次标记失败，注册表未改变");
        } else {
            this.mViewer.sendMessage(ProtectMarkManager.PREFIX + "§7内容区没有可标记的物品。");
            this.mLastRun.add("§7本次没有可标记物品");
        }
        this.refreshControls();
        this.refreshLater();
    }

    private void moveShiftedToContent(InventoryClickEvent pEvent) {
        Inventory tClicked = pEvent.getClickedInventory();
        if (tClicked == null) return;
        int tSlot = pEvent.getSlot();
        ItemStack tMoving = tClicked.getItem(tSlot);
        if (!BukkitUtil.isValidItem(tMoving)) return;
        ItemStack tRest = tMoving.clone();
        int tMax = Math.min(64, tRest.getMaxStackSize());
        // 第一步合并到内容区中相同物品的已有堆叠。
        for (int pass = 0; pass < 2 && tRest.getAmount() > 0; pass++) {
            for (int i = 0; i < CONTENT_SIZE && tRest.getAmount() > 0; i++) {
                ItemStack tExisting = this.mInventory.getItem(i);
                if (!BukkitUtil.isValidItem(tExisting)) {
                    if (pass == 1) { this.mInventory.setItem(i, tRest.clone()); tRest.setAmount(0); }
                    continue;
                }
                if (pass != 0 || !tExisting.isSimilar(tRest)) continue;
                int tSpace = Math.min(tMax, tExisting.getMaxStackSize()) - tExisting.getAmount();
                if (tSpace <= 0) continue;
                int tMove = Math.min(tSpace, tRest.getAmount());
                tExisting.setAmount(tExisting.getAmount() + tMove);
                tRest.setAmount(tRest.getAmount() - tMove);
            }
        }
        if (tRest.getAmount() <= 0) tClicked.setItem(tSlot, null);
        else if (tRest.getAmount() != tMoving.getAmount()) tClicked.setItem(tSlot, tRest);
    }

    /** 本界面内的拖拽：控制区(27..53)或越界一律取消；只落在内容区/下方背包时放行并稍后刷新。 */
    public void handleDrag(InventoryDragEvent pEvent) {
        for (Integer sRaw : pEvent.getRawSlots()) {
            int tRaw = sRaw.intValue();
            if (tRaw < 0 || (tRaw >= CONTENT_SIZE && tRaw < SIZE)) {
                pEvent.setCancelled(true);
                pEvent.setResult(Event.Result.DENY);
                this.refreshLater();
                return;
            }
        }
        this.refreshLater();
    }

    public void handleClose() {
        if (!this.mSettled) this.forceRefund();
        this.mManager.unregisterMenu(this);
    }

    /** 幂等：先标记已结算，再清空全部槽位并退还光标与内容区，最后从管理器注销。 */
    public void forceRefund() {
        if (this.mSettled) return;
        this.mSettled = true;
        Player tViewer = this.mViewer;
        List<ItemStack> tRefund = new ArrayList<ItemStack>();
        try {
            ItemStack tCursor = tViewer.getItemOnCursor();
            if (BukkitUtil.isValidItem(tCursor)) { tRefund.add(tCursor.clone()); tViewer.setItemOnCursor(null); }
            for (int i = 0; i < SIZE; i++) {
                ItemStack tItem = this.mInventory.getItem(i);
                if (tItem == null) continue;
                this.mInventory.setItem(i, null);
                if (i < CONTENT_SIZE && BukkitUtil.isValidItem(tItem)) tRefund.add(tItem.clone());
            }
        } catch (Throwable t) {
            this.mManager.getPlugin().getLogger().warning("[保护标记] 清理批量界面槽位时发生异常: " + t);
        }
        int tOverflowStacks = 0;
        int tOverflowItems = 0;
        for (ItemStack sItem : tRefund) {
            if (!BukkitUtil.isValidItem(sItem)) continue;
            try {
                Map<Integer, ItemStack> tLeft = tViewer.getInventory().addItem(sItem);
                if (tLeft != null) {
                    for (ItemStack sLeftover : tLeft.values()) {
                        if (!BukkitUtil.isValidItem(sLeftover)) continue;
                        tViewer.getWorld().dropItemNaturally(tViewer.getLocation(), sLeftover);
                        tOverflowStacks++; tOverflowItems += sLeftover.getAmount();
                    }
                }
            } catch (Throwable t) {
                // 背包接口异常时仍须避免物品留在已结算的界面里，直接掉落到玩家脚下。
                tViewer.getWorld().dropItemNaturally(tViewer.getLocation(), sItem);
                tOverflowStacks++; tOverflowItems += sItem.getAmount();
            }
        }
        try { tViewer.updateInventory(); } catch (Throwable ignore) {}
        if (tViewer.isOnline() && tOverflowStacks > 0) {
            tViewer.sendMessage(ProtectMarkManager.PREFIX + "§e背包已满，" + tOverflowItems + " 件物品已掉落在你脚下，请及时拾取。");
        }
        this.mManager.unregisterMenu(this);
    }

    public void refundAndClose() {
        this.forceRefund();
        if (this.mViewer.isOnline() && this.isViewing()) this.mViewer.closeInventory();
    }
}