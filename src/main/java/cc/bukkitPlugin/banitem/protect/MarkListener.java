package cc.bukkitPlugin.banitem.protect;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.EntityBlockFormEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.manager.SeizureMan;

/** 标记点击模式、方块保护事件、拖拽残留与关闭容器扫描的统一监听器。 */
public final class MarkListener implements Listener {
    private static final String PROTECT_ACTIVE_MESSAGE = "该方块受公共设施保护，无法使用。";
    private final BanItem mPlugin;

    public MarkListener(BanItem pPlugin) {
        this.mPlugin = pPlugin;
        pPlugin.getServer().getPluginManager().registerEvents(this, pPlugin);
        new MarkGuiListener(pPlugin);
    }

    private ProtectMarkManager manager() { return this.mPlugin.getProtectMarkManager(); }

    private static boolean isBypass(Player pPlayer) { return pPlayer.hasPermission(ProtectMarkManager.PERM_BYPASS); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerInteract(PlayerInteractEvent pEvent) {
        org.bukkit.event.block.Action tAction = pEvent.getAction();
        if (tAction != org.bukkit.event.block.Action.LEFT_CLICK_BLOCK && tAction != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK
                && tAction != org.bukkit.event.block.Action.PHYSICAL) return;
        Block tClicked = pEvent.getClickedBlock();
        if (tClicked == null) return;
        ProtectMarkManager tMan = this.manager();
        if (tMan == null) return;
        Player tPlayer = pEvent.getPlayer();
        if (tAction == org.bukkit.event.block.Action.PHYSICAL) {
            if (tMan.isEnabled() && !isBypass(tPlayer) && tMan.isBlockProtected(tClicked)) {
                pEvent.setCancelled(true); pEvent.setUseInteractedBlock(Event.Result.DENY); tMan.notifyProtectedBlockUse(tPlayer, tClicked);
            }
            return;
        }
        ProtectMarkManager.ClickMode tMode = tMan.getClickMode(tPlayer.getUniqueId());
        if (tMode != null) {
            if (!tPlayer.hasPermission(ProtectMarkManager.PERM_USE)) {
                tMan.clearClickMode(tPlayer.getUniqueId());
                tPlayer.sendMessage(ProtectMarkManager.PREFIX + "§c你已失去标记权限，等待点击模式已退出。");
                tMode = null;
            } else {
                pEvent.setCancelled(true);
                pEvent.setUseInteractedBlock(Event.Result.DENY);
                pEvent.setUseItemInHand(Event.Result.DENY);
                this.handleMarkClick(tPlayer, tClicked, tMode);
                return;
            }
        }
        if (tAction == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK && tMan.isEnabled()
                && !isBypass(tPlayer) && tMan.isBlockProtected(tClicked)) {
            pEvent.setCancelled(true);
            pEvent.setUseInteractedBlock(Event.Result.DENY);
            pEvent.setUseItemInHand(Event.Result.DENY);
            tMan.notifyProtectedBlockUse(tPlayer, tClicked);
        }
    }

    private void handleMarkClick(Player pPlayer, Block pBlock, ProtectMarkManager.ClickMode pMode) {
        ProtectMarkManager tMan = this.manager();
        if (tMan == null) return;
        ProtectMarkManager.MarkOutcome tOutcome = tMan.markBlock(pPlayer, pBlock);
        if (tOutcome.kind == ProtectMarkManager.MarkOutcome.Kind.OK) {
            BlockMark tPrimary = (BlockMark) tOutcome.marks.get(0);
            String tName = tMan.blockDisplayName(pBlock);
            if (tOutcome.marks.size() > 1) {
                StringBuilder tMore = new StringBuilder();
                for (int i = 1; i < tOutcome.marks.size(); i++) {
                    if (i > 1) tMore.append("§7、");
                    tMore.append("§b").append(tOutcome.marks.get(i).getId());
                }
                pPlayer.sendMessage(ProtectMarkManager.PREFIX + "§a已保护方块 §f" + tName + " §7与相连方块，本批 " + tOutcome.marks.size() + " 条：§b" + tPrimary.getId() + "§7、" + tMore.toString());
            } else {
                pPlayer.sendMessage(ProtectMarkManager.PREFIX + "§a已保护方块 §f" + tName + "§a，标记 ID：§b" + tPrimary.getId() + "§7（" + tPrimary.getWorld() + " " + tPrimary.getX() + "," + tPrimary.getY() + "," + tPrimary.getZ() + "）");
            }
            if (pMode == ProtectMarkManager.ClickMode.CONTINUOUS) pPlayer.sendMessage(ProtectMarkManager.PREFIX + "§7连续模式仍在进行：继续左键或右键点击方块；输入 §f/banitem mark stop §7退出。");
        } else if (tOutcome.kind == ProtectMarkManager.MarkOutcome.Kind.ALREADY) {
            pPlayer.sendMessage(ProtectMarkManager.PREFIX + "§e该方块已经被 §f" + tOutcome.existing.getOwnerName() + " §e标记（§b" + tOutcome.existing.getId() + "§e），无需重复标记。");
        } else if (tOutcome.kind == ProtectMarkManager.MarkOutcome.Kind.FAILED) {
            pPlayer.sendMessage(ProtectMarkManager.PREFIX + "§c标记失败：保护数据无法保存，方块未受本次操作影响。");
        } else {
            pPlayer.sendMessage(ProtectMarkManager.PREFIX + "§c这里没有可标记的方块。");
        }
        if (pMode == ProtectMarkManager.ClickMode.SINGLE && tOutcome.kind != ProtectMarkManager.MarkOutcome.Kind.FAILED) {
            tMan.clearClickMode(pPlayer.getUniqueId());
            if (tOutcome.kind == ProtectMarkManager.MarkOutcome.Kind.OK) pPlayer.sendMessage(ProtectMarkManager.PREFIX + "§7单次标记已完成，已退出等待点击模式。");
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockDamage(BlockDamageEvent pEvent) {
        ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.isEnabled() || isBypass(pEvent.getPlayer()) || !tMan.isBlockProtected(pEvent.getBlock())) return;
        pEvent.setCancelled(true);
        pEvent.setInstaBreak(false);
        tMan.notifyProtectedBlockAttempt(pEvent.getPlayer(), pEvent.getBlock());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent pEvent) {
        ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.isEnabled() || isBypass(pEvent.getPlayer()) || !tMan.isBlockProtected(pEvent.getBlock())) return;
        pEvent.setCancelled(true);
        tMan.notifyProtectedBlockAttempt(pEvent.getPlayer(), pEvent.getBlock());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent pEvent) {
        ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.isEnabled() || tMan.getRegistry().getBlocks().isEmpty()) return;
        java.util.Iterator<Block> tIt = pEvent.blockList().iterator();
        while (tIt.hasNext()) {
            Block tBlock = tIt.next();
            if (!tMan.isBlockProtected(tBlock)) continue;
            tIt.remove();
            this.logMechanism(tMan, tBlock, "爆炸");
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent pEvent) {
        ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.isEnabled() || tMan.getRegistry().getBlocks().isEmpty()) return;
        if (this.pistonMovesProtected(tMan, pEvent.getBlocks(), pEvent.getDirection())) {
            pEvent.setCancelled(true);
            this.logMechanism(tMan, pEvent.getBlock(), "活塞推动");
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent pEvent) {
        ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.isEnabled() || tMan.getRegistry().getBlocks().isEmpty()) return;
        BlockFace tDir = pEvent.getDirection();
        List<Block> tBlocks = null;
        try {
            // 1.7.10 的 BlockPistonRetractEvent 没有 getBlocks()，新版 API 才有；运行时按实际方法能力降级。
            Method tGetBlocks = pEvent.getClass().getMethod("getBlocks");
            Object tRaw = tGetBlocks.invoke(pEvent);
            if (tRaw instanceof List) {
                tBlocks = new ArrayList<Block>();
                for (Object sObj : (List<?>) tRaw) if (sObj instanceof Block) tBlocks.add((Block) sObj);
            }
        } catch (Throwable ignore) { tBlocks = null; }
        boolean tProtected = false;
        if (tBlocks != null) {
            tProtected = this.pistonMovesProtected(tMan, tBlocks, tDir);
        } else {
            try {
                Location tRetract = pEvent.getRetractLocation();
                if (tRetract != null && tRetract.getWorld() != null && tMan.isBlockProtected(tRetract.getBlock())) tProtected = true;
            } catch (Throwable ignore) {}
        }
        if (tProtected) {
            pEvent.setCancelled(true);
            this.logMechanism(tMan, pEvent.getBlock(), "活塞拉动");
        }
    }

    private boolean pistonMovesProtected(ProtectMarkManager pMan, List<Block> pMoved, BlockFace pDirection) {
        if (pMoved == null) return false;
        for (Block sBlock : pMoved) {
            if (sBlock == null) continue;
            if (pMan.isBlockProtected(sBlock)) return true;
            if (pDirection != null && pMan.isBlockProtected(sBlock.getRelative(pDirection))) return true;
        }
        return false;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockBurn(BlockBurnEvent pEvent) {
        ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.isEnabled() || !tMan.isBlockProtected(pEvent.getBlock())) return;
        pEvent.setCancelled(true);
        this.logMechanism(tMan, pEvent.getBlock(), "火焰燃烧");
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockIgnite(BlockIgniteEvent pEvent) {
        ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.isEnabled() || pEvent.getBlock() == null || !tMan.isBlockProtected(pEvent.getBlock())) return;
        pEvent.setCancelled(true);
        this.logMechanism(tMan, pEvent.getBlock(), "点燃");
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockFromTo(BlockFromToEvent pEvent) {
        ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.isEnabled() || pEvent.getToBlock() == null || !tMan.isBlockProtected(pEvent.getToBlock())) return;
        pEvent.setCancelled(true);
        this.logMechanism(tMan, pEvent.getToBlock(), "液体/方块流入");
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent pEvent) {
        ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.isEnabled() || pEvent.getBlock() == null || !tMan.isBlockProtected(pEvent.getBlock())) return;
        pEvent.setCancelled(true);
        this.logMechanism(tMan, pEvent.getBlock(), pEvent.getEntity() == null ? "实体改变方块" : pEvent.getEntity().getType().name());
    }

    private void logMechanism(ProtectMarkManager pMan, Block pBlock, String pCause) {
        if (pBlock == null) return;
        pMan.getPlugin().getLogger().info("[保护标记] 已阻止" + pCause + "破坏受保护方块 " + pBlock.getType().name()
                + " (" + pBlock.getWorld().getName() + " " + pBlock.getX() + "," + pBlock.getY() + "," + pBlock.getZ() + ")");
    }

    /** 原版点放、数字键交换、双击收集等动作结束后下一 tick 兜底扫描，避免靠拖拽/双击把标记物品短暂留在光标或容器里。 */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClickMonitor(InventoryClickEvent pEvent) {
        if (!(pEvent.getWhoClicked() instanceof Player)) return;
        InventoryHolder tHolder = pEvent.getView().getTopInventory() == null ? null : pEvent.getView().getTopInventory().getHolder();
        if (tHolder instanceof MarkMenu || tHolder instanceof ProtectListMenu) return;
        final ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.needsSweep((Player) pEvent.getWhoClicked())) return;
        final Player tPlayer = (Player) pEvent.getWhoClicked();
        this.mPlugin.getServer().getScheduler().runTask(this.mPlugin, new Runnable() {
            @Override public void run() {
                if (tPlayer.isOnline()) tMan.sweepOpenInventories(tPlayer);
            }
        });
    }

    // ---------- 物品补充路径 ----------

    /** 拖拽兜底：取消整个拖拽，移除光标或受影响的原始槽位中已带有效标记的堆叠并走现有没收播报。 */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent pEvent) {
        if (!(pEvent.getWhoClicked() instanceof Player)) return;
        InventoryView tView = pEvent.getView();
        InventoryHolder tHolder = tView.getTopInventory() == null ? null : tView.getTopInventory().getHolder();
        if (tHolder instanceof MarkMenu || tHolder instanceof ProtectListMenu) return; // 界面自身监听器处理
        ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.isEnabled() || isBypass((Player) pEvent.getWhoClicked()) || tMan.getRegistry().getItems().isEmpty()) return;
        Player tPlayer = (Player) pEvent.getWhoClicked();
        List<ItemStack> tSeized = new ArrayList<ItemStack>();
        List<ItemStack> tFromCursor = new ArrayList<ItemStack>();
        List<SlotItem> tFromSlots = new ArrayList<SlotItem>();
        ItemStack tCursor = pEvent.getCursor();
        if (tMan.isMarkedItem(tCursor)) { tFromCursor.add(tCursor.clone()); }
        Inventory tTop = tView.getTopInventory();
        int tTopSize = tTop.getSize();
        for (Integer sRawObject : pEvent.getRawSlots()) {
            int tRaw = sRawObject.intValue();
            if (tRaw < 0) continue;
            Inventory sInv = tRaw < tTopSize ? tTop : tView.getBottomInventory();
            int sSlot = tRaw < tTopSize ? tRaw : tRaw - tTopSize;
            ItemStack sItem = sInv.getItem(sSlot);
            if (tMan.isMarkedItem(sItem)) tFromSlots.add(new SlotItem(sInv, sSlot, sItem));
        }
        if (tFromCursor.isEmpty() && tFromSlots.isEmpty()) return;
        pEvent.setCancelled(true);
        pEvent.setResult(Event.Result.DENY);
        if (!tFromCursor.isEmpty()) {
            tPlayer.setItemOnCursor(null);
            tSeized.addAll(tFromCursor);
        }
        for (SlotItem sSlot : tFromSlots) {
            tSeized.add(sSlot.item);
            sSlot.inventory.setItem(sSlot.slot, null);
        }
        tPlayer.updateInventory();
        SeizureMan tSeizure = this.mPlugin.getSeizureMan();
        if (tSeizure != null) for (ItemStack sItem : tSeized) tSeizure.notifySeizure(tPlayer, sItem, ProtectMarkManager.ITEM_REASON);
    }

    private static final class SlotItem {
        final Inventory inventory; final int slot; final ItemStack item;
        SlotItem(Inventory pInventory, int pSlot, ItemStack pItem) { this.inventory = pInventory; this.slot = pSlot; this.item = pItem; }
    }

    /** 关闭任意非本插件 GUI 的容器后，检查玩家主背包/快捷栏/护甲槽是否有拖拽等方式残留的保护物品。 */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClose(InventoryCloseEvent pEvent) {
        if (!(pEvent.getPlayer() instanceof Player)) return;
        InventoryHolder tHolder = pEvent.getInventory() == null ? null : pEvent.getInventory().getHolder();
        if (tHolder instanceof MarkMenu || tHolder instanceof ProtectListMenu) return;
        ProtectMarkManager tMan = this.manager();
        if (tMan == null || !tMan.isEnabled()) return;
        tMan.scanAndConfiscateMarkedItems((Player) pEvent.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent pEvent) {
        ProtectMarkManager tMan = this.manager();
        if (tMan != null) tMan.handlePlayerQuit(pEvent.getPlayer());
    }
}