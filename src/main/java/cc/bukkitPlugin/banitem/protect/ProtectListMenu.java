package cc.bukkitPlugin.banitem.protect;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.check.itemlist.ItemHandler;
import cc.bukkitPlugin.banitem.check.itemlist.ModelItemList;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.manager.ItemManager;

/** 只读列表 + 单击解除的管理界面：已禁用物品（按物品配置条目）与保护标记（按 ID）。 */
public final class ProtectListMenu implements InventoryHolder {
    public enum Mode { BANNED_ITEMS, PROTECT_MARKS }

    public static final int SIZE = 54;
    private static final int PAGE_SIZE = 45;
    private final ProtectMarkManager mManager;
    private final Player mViewer;
    private final Mode mMode;
    private final Inventory mInventory;
    private int mPage = 1;
    private final List<BanEntry> mBanEntries = new ArrayList<BanEntry>();
    private final List<ProtectMark> mMarkEntries = new ArrayList<ProtectMark>();
    private final Map<Integer, Integer> mSlotToIndex = new LinkedHashMap<Integer, Integer>();

    private static final class BanEntry {
        final ItemHandler handler; final Material material; final String source; final ItemData data;
        BanEntry(ItemHandler pH, Material pM, String pS, ItemData pD) { this.handler = pH; this.material = pM; this.source = pS; this.data = pD; }
    }

    public ProtectListMenu(ProtectMarkManager pManager, Player pViewer, Mode pMode) {
        this.mManager = pManager; this.mViewer = pViewer; this.mMode = pMode;
        this.mInventory = Bukkit.createInventory(this, SIZE, pMode == Mode.BANNED_ITEMS ? "§8设施保护 · 已禁用物品管理" : "§8设施保护 · 保护标记列表");
        this.reloadEntries();
        this.refresh();
    }

    @Override public Inventory getInventory() { return this.mInventory; }
    public Player getViewer() { return this.mViewer; }

    public boolean isViewing() {
        if (!this.mViewer.isOnline()) return false;
        // 运行时顶栏是 Bukkit 包装视图，按 Holder 身份识别当前列表，不比较 Inventory 引用。
        return this.mViewer.getOpenInventory() != null && this.mViewer.getOpenInventory().getTopInventory().getHolder() == this;
    }

    public void open() {
        this.mViewer.openInventory(this.mInventory);
        this.mManager.registerListMenu(this);
    }

    private static ItemStack pane(int pData) {
        ItemStack t = new ItemStack(Material.STAINED_GLASS_PANE, 1, (short) pData);
        ItemMeta tm = t.getItemMeta(); if (tm != null) { tm.setDisplayName(" "); t.setItemMeta(tm); }
        return t;
    }

    private static ItemStack named(Material pMat, int pData, String pName, String... pLore) {
        ItemStack tItem = new ItemStack(pMat, 1, (short) pData);
        ItemMeta tMeta = tItem.getItemMeta();
        if (tMeta != null) {
            tMeta.setDisplayName(pName);
            if (pLore != null && pLore.length > 0) tMeta.setLore(Arrays.asList(pLore));
            tItem.setItemMeta(tMeta);
        }
        return tItem;
    }

    private void reloadEntries() {
        this.mBanEntries.clear();
        this.mMarkEntries.clear();
        if (this.mMode == Mode.BANNED_ITEMS) {
            ItemManager tItemMan = this.mManager.getPlugin().getManager(ItemManager.class);
            if (tItemMan == null) return;
            LinkedHashSet<ItemHandler> tHandlers = new LinkedHashSet<ItemHandler>();
            tHandlers.add(tItemMan.mDefaultItemList);
            List<ItemHandler> tWorldLists = new ArrayList<ItemHandler>(tItemMan.mWorldsItems.values());
            Collections.sort(tWorldLists, new Comparator<ItemHandler>() {
                @Override public int compare(ItemHandler a, ItemHandler b) { return a.getCategoryDesc().compareTo(b.getCategoryDesc()); }
            });
            tHandlers.addAll(tWorldLists);
            List<ItemHandler> tPreferLists = new ArrayList<ItemHandler>(tItemMan.mPreferItemList.values());
            Collections.sort(tPreferLists, new Comparator<ItemHandler>() {
                @Override public int compare(ItemHandler a, ItemHandler b) { return a.getCategoryDesc().compareTo(b.getCategoryDesc()); }
            });
            tHandlers.addAll(tPreferLists);
            for (ItemHandler sHandler : tHandlers) {
                String sSource = sHandler == tItemMan.mDefaultItemList ? "默认禁用列表 (BanItems.yml)" : sHandler.getCategoryDesc();
                List<Material> sMaterials = new ArrayList<Material>(sHandler.mItems.keySet());
                Collections.sort(sMaterials, new Comparator<Material>() {
                    @Override public int compare(Material a, Material b) { return a.name().compareTo(b.name()); }
                });
                for (Material sMaterial : sMaterials) {
                    if (sMaterial == null || sMaterial == Material.AIR) continue;
                    ItemData sData = sHandler.mItems.get(sMaterial);
                    if (sData != null) this.mBanEntries.add(new BanEntry(sHandler, sMaterial, sSource, sData));
                }
            }
        } else {
            this.mMarkEntries.addAll(this.mManager.getRegistry().snapshot());
        }
    }

    private int pageCount() {
        int tTotal = this.mMode == Mode.BANNED_ITEMS ? this.mBanEntries.size() : this.mMarkEntries.size();
        return Math.max(1, (tTotal + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private void refresh() {
        int tPages = this.pageCount();
        if (this.mPage > tPages) this.mPage = tPages;
        if (this.mPage < 1) this.mPage = 1;
        this.mSlotToIndex.clear();
        ItemStack tPane = pane(7);
        for (int i = 0; i < SIZE; i++) this.mInventory.setItem(i, tPane);
        int tTotal = this.mMode == Mode.BANNED_ITEMS ? this.mBanEntries.size() : this.mMarkEntries.size();
        int tStart = (this.mPage - 1) * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && tStart + i < tTotal; i++) {
            int tIndex = tStart + i;
            ItemStack tIcon = this.mMode == Mode.BANNED_ITEMS ? this.buildBanIcon(this.mBanEntries.get(tIndex)) : this.buildMarkIcon(this.mMarkEntries.get(tIndex));
            this.mInventory.setItem(i, tIcon);
            this.mSlotToIndex.put(Integer.valueOf(i), Integer.valueOf(tIndex));
        }
        String tAccent = this.mMode == Mode.BANNED_ITEMS ? "§6" : "§b";
        String tWhat = this.mMode == Mode.BANNED_ITEMS ? "禁用条目" : "保护标记";
        if (tTotal == 0) {
            this.mInventory.setItem(22, named(Material.PAPER, 0, "§7暂无" + tWhat,
                    this.mMode == Mode.BANNED_ITEMS ? "§7当前各禁用物品列表均为空。" : "§7当前没有任何方块或物品保护标记。", "§7点击下方“返回批量标记界面”可回到主界面。"));
        }
        this.mInventory.setItem(45, named(Material.ARROW, 0, "§e上一页", "§7点击翻到前一页"));
        this.mInventory.setItem(46, named(Material.BOOK, 0, "§a返回批量标记界面", "§7返回顶部三行可放置物品的主界面"));
        this.mInventory.setItem(49, named(Material.PAPER, 0, tAccent + "第 " + this.mPage + " / " + tPages + " 页",
                "§7当前列表共 §f" + tTotal + " §7条" + tWhat + "，每页 §f" + PAGE_SIZE + " §7条。", "§8左键点击条目会立即解除，无二次确认。"));
        this.mInventory.setItem(53, named(Material.ARROW, 0, "§e下一页", "§7点击翻到后一页"));
        if (this.mViewer.isOnline()) this.mViewer.updateInventory();
    }

    private ItemStack buildBanIcon(BanEntry pEntry) {
        ItemStack tIcon = new ItemStack(pEntry.material, 1);
        ItemMeta tMeta = tIcon.getItemMeta();
        if (tMeta != null) {
            String tName = MarkText.materialName(pEntry.material.name());
            tMeta.setDisplayName("§6" + tName + " §8[" + pEntry.material.name() + "]");
            List<String> tLore = new ArrayList<String>();
            tLore.add("§7来源列表：§f" + pEntry.source);
            tLore.add("§7默认没收：" + (pEntry.data.isConfiscate() ? "§a是" : "§c否"));
            tLore.add("§7禁用原因：§f" + (pEntry.data.getReason() == null ? "未设置" : pEntry.data.getReason()));
            tLore.add("§a左键点击：从该来源列表解除此物品的全部禁用规则");
            tLore.add("§8仅移除该列表中的这一个 Material 条目，其他列表不受影响；立即重建缓存并保存。");
            tMeta.setLore(tLore);
            tIcon.setItemMeta(tMeta);
        }
        return tIcon;
    }

    private ItemStack buildMarkIcon(ProtectMark pMark) {
        Material tMaterial = Material.getMaterial(pMark instanceof BlockMark ? ((BlockMark) pMark).getMaterial() : ((ItemMark) pMark).getMaterial());
        int tData = pMark instanceof BlockMark ? ((BlockMark) pMark).getData() : ((ItemMark) pMark).getDamage();
        ItemStack tIcon;
        if (tMaterial == null || tMaterial == Material.AIR) {
            tIcon = new ItemStack(Material.WOOL, 1, (short) 14);
        } else {
            tIcon = new ItemStack(tMaterial, 1, (short) (tData & 0xFFFF));
        }
        ItemMeta tMeta = tIcon.getItemMeta();
        if (tMeta != null) {
            boolean tValid = true;
            if (pMark instanceof BlockMark) tValid = this.mManager.isBlockMarkValid((BlockMark) pMark);
            String tState = tValid ? "§a有效 · 保护中" : "§c已失效（方块已改变或世界未加载）";
            tMeta.setDisplayName((tValid ? "§f" : "§c") + "[" + pMark.getId() + "] §f" + MarkText.describeMark(pMark));
            List<String> tLore = new ArrayList<String>();
            tLore.add("§7标记 ID：§e" + pMark.getId() + "  §7类型：§f" + pMark.getKindName());
            tLore.add("§7状态：" + tState);
            tLore.add("§7创建者：§f" + pMark.getOwnerName() + " §8(" + pMark.getOwner().toString() + ")");
            tLore.add("§7创建时间：§f" + MarkText.formatTime(pMark.getCreatedAt()));
            if (pMark instanceof ItemMark) tLore.add("§7物品登记时数量：§f" + ((ItemMark) pMark).getAmount());
            tLore.add("§a左键点击：立即撤销此条保护标记");
            tLore.add("§8撤销立即生效；物品 NBT 中的旧 ID 不再命中，重新标记会写入新 ID。");
            tMeta.setLore(tLore);
            tIcon.setItemMeta(tMeta);
        }
        return tIcon;
    }

    public void handleClick(InventoryClickEvent pEvent) {
        pEvent.setCancelled(true);
        pEvent.setResult(Event.Result.DENY);
        if (pEvent.getWhoClicked() != this.mViewer) return;
        if (pEvent.getClick() != ClickType.LEFT && pEvent.getClick() != ClickType.RIGHT) return;
        int tRaw = pEvent.getRawSlot();
        if (tRaw == 45) { if (this.mPage > 1) { this.mPage--; this.refresh(); } return; }
        if (tRaw == 53) { if (this.mPage < this.pageCount()) { this.mPage++; this.refresh(); } return; }
        if (tRaw == 46) { this.mManager.openMarkMenu(this.mViewer); return; }
        Integer tIndex = this.mSlotToIndex.get(Integer.valueOf(tRaw));
        if (tIndex == null) return;
        if (this.mMode == Mode.BANNED_ITEMS) this.removeBan(tIndex.intValue()); else this.removeMark(tIndex.intValue());
    }

    private void removeBan(int pIndex) {
        if (pIndex < 0 || pIndex >= this.mBanEntries.size()) return;
        BanEntry tEntry = this.mBanEntries.get(pIndex);
        String tName = MarkText.materialName(tEntry.material.name());
        boolean tOk = this.mManager.unbanFromList(tEntry.handler, tEntry.material, this.mViewer);
        if (tOk) this.mViewer.sendMessage(ProtectMarkManager.PREFIX + "§a已解除禁用：§f" + tName + " §7（来源：" + tEntry.source + "）");
        else this.mViewer.sendMessage(ProtectMarkManager.PREFIX + "§c解除失败：该条目已不存在或保存失败。");
        this.reloadEntries();
        this.refresh();
    }

    private void removeMark(int pIndex) {
        if (pIndex < 0 || pIndex >= this.mMarkEntries.size()) return;
        ProtectMark tMark = this.mMarkEntries.get(pIndex);
        ProtectMark tRemoved = this.mManager.removeMark(tMark.getId());
        if (tRemoved != null) this.mViewer.sendMessage(ProtectMarkManager.PREFIX + "§a已撤销保护标记 §f" + tRemoved.getId() + " §7（" + MarkText.describeMark(tRemoved) + "§7）");
        else this.mViewer.sendMessage(ProtectMarkManager.PREFIX + "§c撤销失败：标记不存在或保护数据保存失败。");
        this.reloadEntries();
        this.refresh();
    }
}
