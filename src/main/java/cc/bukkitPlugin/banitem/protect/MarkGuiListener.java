package cc.bukkitPlugin.banitem.protect;

import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import cc.bukkitPlugin.banitem.BanItem;

/** 所有保护标记界面的最低优先级拦截器；现有 PlayerListener 在 HIGHEST 且 ignoreCancelled=true，会自动避开。 */
public final class MarkGuiListener implements Listener {
    private final BanItem mPlugin;

    public MarkGuiListener(BanItem pPlugin) {
        this.mPlugin = pPlugin;
        pPlugin.getServer().getPluginManager().registerEvents(this, pPlugin);
    }

    private static InventoryHolder holder(Inventory pInventory) {
        return pInventory == null ? null : pInventory.getHolder();
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent pEvent) {
        InventoryHolder tHolder = holder(pEvent.getView().getTopInventory());
        if (tHolder instanceof MarkMenu) {
            ((MarkMenu) tHolder).handleClick(pEvent);
        } else if (tHolder instanceof ProtectListMenu) {
            ((ProtectListMenu) tHolder).handleClick(pEvent);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent pEvent) {
        InventoryHolder tHolder = holder(pEvent.getView().getTopInventory());
        if (tHolder instanceof MarkMenu) {
            ((MarkMenu) tHolder).handleDrag(pEvent);
        } else if (tHolder instanceof ProtectListMenu) {
            pEvent.setCancelled(true);
            pEvent.setResult(Event.Result.DENY);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInventoryCreative(InventoryCreativeEvent pEvent) {
        InventoryHolder tHolder = holder(pEvent.getView().getTopInventory());
        if (!(tHolder instanceof MarkMenu) && !(tHolder instanceof ProtectListMenu)) return;
        pEvent.setCancelled(true);
        pEvent.setResult(Event.Result.DENY);
        try { pEvent.setCursor(null); } catch (Throwable ignore) {}
        if (tHolder instanceof MarkMenu) ((MarkMenu) tHolder).scheduleRefresh();
        else if (pEvent.getWhoClicked() instanceof Player) ((Player) pEvent.getWhoClicked()).updateInventory();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInventoryClose(InventoryCloseEvent pEvent) {
        InventoryHolder tHolder = holder(pEvent.getInventory());
        if (tHolder instanceof MarkMenu) {
            ((MarkMenu) tHolder).handleClose();
        } else if (tHolder instanceof ProtectListMenu) {
            ProtectListMenu tMenu = (ProtectListMenu) tHolder;
            ProtectMarkManager tManager = this.mPlugin.getProtectMarkManager();
            if (tManager != null) tManager.unregisterListMenu(tMenu);
        }
    }
}
