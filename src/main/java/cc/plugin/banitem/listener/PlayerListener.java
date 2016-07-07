package cc.plugin.banitem.listener;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.inventory.ItemStack;

import cc.plugin.banitem.BanItem;
import cc.plugin.banitem.core.BanItemEnume.CheckedType;
import cc.plugin.banitem.core.BanItemEnume.ListType;
import cc.util.banitem.config.CommentedYamlConfig;

public class PlayerListener extends APreventListener{

    private boolean mCheckInvWhenJoin=true;
    private boolean mCheckWhenSwitchSlot=true;
    private int mCheckInvDelay=50;
    
    /**
     * 实例化一个玩家监听器,会自己注册到监听列表
     */
    public PlayerListener(BanItem pPlugin){
        super(pPlugin);
    }
    
    @Override
    public void setConfig(){
        super.setConfig();
        CommentedYamlConfig tConfig=this.mPlugin.getConfigManager().getConfig();
        this.mCheckInvWhenJoin=tConfig.getBoolean("BanItem.CheckInvWhenPlayerJoin",true);
        this.mCheckWhenSwitchSlot=tConfig.getBoolean("BanItem.CheckWhenPlayerSwitchItem",true);
        this.mCheckInvDelay=tConfig.getInt("BanItem.CheckInvDelayTicks",50);
        if(this.mCheckInvDelay<0){
            this.mCheckInvDelay=0;
            tConfig.set("BanItem.CheckInvDelayTicks",0);
            this.mPlugin.getConfigManager().saveConfig();
        }
        this.mPlugin.info("监听器["+this.getClass().getSimpleName()+"]>玩家登陆时检查背包: "+this.mCheckInvWhenJoin);
        this.mPlugin.info("监听器["+this.getClass().getSimpleName()+"]>玩家切换物品时检查黑名单: "+this.mCheckWhenSwitchSlot);
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onInteractEvent(PlayerInteractEvent e){
        Player pPlayer=e.getPlayer();
        if(pPlayer.hasPermission("BanItem.bypass")) return;
        // 检查事件物品,是否在黑名单
        if((tCheckResult=this.mItemChecker.checkExist(e.getItem(),ListType.BAN)).mFind){
            if(this.mPermissionMan.hasPermission(pPlayer,e.getItem(),ListType.BAN)) return;
            e.setCancelled(true);
            if(tCheckResult.mCheckedType==CheckedType.NBT&&this.mItemChecker.isRemoveItemFromNBT(ListType.BAN)){
                pPlayer.setItemInHand(tCheckResult.mHandledItem);
            }else if(this.mSetNull){
                pPlayer.setItemInHand(new ItemStack(Material.AIR,1));
            }else{
                this.switchSlot(pPlayer);
            }
            this.mPlugin.send(pPlayer,tCheckResult.mReason);
            return;
        }
        // 检查事件物品,是否在禁用
        if((tCheckResult=this.mItemChecker.checkExist(e.getItem(),ListType.USE)).mFind){
            if(this.mPermissionMan.hasPermission(pPlayer,e.getItem(),ListType.USE)) return;
            e.setCancelled(true);
            if(tCheckResult.mCheckedType==CheckedType.NBT&&this.mItemChecker.isRemoveItemFromNBT(ListType.USE))
                pPlayer.setItemInHand(tCheckResult.mHandledItem);
            else this.switchSlot(pPlayer);
            this.mPlugin.send(pPlayer,tCheckResult.mReason);
            return;
        }
        // 检查事件方块
        if((tCheckResult=this.mItemChecker.checkExist(e.getClickedBlock(),ListType.BAN)).mFind){
            if(this.mPermissionMan.hasPermission(pPlayer,e.getClickedBlock())) return;
            e.setCancelled(true);
            if(tCheckResult.mCheckedType==CheckedType.NBT)
                this.mPlugin.send(pPlayer,"该容器包含黑名单物品,你不能和该容器交互");
            else this.mPlugin.send(pPlayer,tCheckResult.mReason);
            return;
        }

    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent e){
        Player player=(Player)e.getWhoClicked();
        if(player.hasPermission("BanItem.bypass")) return;
        if((tCheckResult=this.mItemChecker.checkExist(e.getCurrentItem(),ListType.BAN)).mFind){
            if(this.mPermissionMan.hasPermission(player,e.getCurrentItem(),ListType.BAN)) return;
            e.setCancelled(true);
            if(tCheckResult.mCheckedType==CheckedType.NBT&&this.mItemChecker.isRemoveItemFromNBT(ListType.BAN)){
                e.setCurrentItem(tCheckResult.mHandledItem);
            }else if(this.mSetNull){
                e.setCurrentItem(new ItemStack(Material.AIR,1));
            }
            this.mPlugin.send(player,tCheckResult.mReason);
            return;
        }
        if((tCheckResult=this.mItemChecker.checkExist(e.getCursor(),ListType.BAN)).mFind){
            if(this.mPermissionMan.hasPermission(player,e.getCursor(),ListType.BAN)) return;
            e.setCancelled(true);
            if(tCheckResult.mCheckedType==CheckedType.NBT&&this.mItemChecker.isRemoveItemFromNBT(ListType.BAN)){
                e.setCursor(tCheckResult.mHandledItem);
            }else if(this.mSetNull){
                e.setCursor(new ItemStack(Material.AIR,1));
            }
            this.mPlugin.send(player,tCheckResult.mReason);
            return;
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPickup(PlayerPickupItemEvent e){
        Player player=e.getPlayer();
        if(player.hasPermission("BanItem.bypass")) return;
        if((tCheckResult=this.mItemChecker.checkExist(e.getItem().getItemStack(),ListType.BAN)).mFind){
            if(this.mPermissionMan.hasPermission(player,e.getItem().getItemStack(),ListType.BAN)) return;
            e.setCancelled(true);
            if(this.mSetNull) e.getItem().remove();
            this.mPlugin.send(player,tCheckResult.mReason);
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPlayerSwitchSlot(PlayerItemHeldEvent pEvent){
        if(!this.mCheckWhenSwitchSlot) return;
        ItemStack tItem=pEvent.getPlayer().getInventory().getItem(pEvent.getNewSlot());
        Player tPlayer=pEvent.getPlayer();
        if(tItem==null||tItem.getType()==Material.AIR) return;
        if(tPlayer.hasPermission("BanItem.bypass")) return;
        if((tCheckResult=this.mItemChecker.checkExist(tItem,ListType.BAN)).mFind){
            if(this.mPermissionMan.hasPermission(tPlayer,tItem,ListType.BAN)) return;
            pEvent.setCancelled(true);
            if(tCheckResult.mCheckedType==CheckedType.NBT&&this.mItemChecker.isRemoveItemFromNBT(ListType.BAN)){
                tPlayer.getInventory().setItem(pEvent.getNewSlot(),tCheckResult.mHandledItem);
            }else if(this.mSetNull){
                tPlayer.getInventory().setItem(pEvent.getNewSlot(),null);
            }
            this.mPlugin.send(tPlayer,tCheckResult.mReason);
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerJoinEvent pEvent){
        if(!this.mCheckInvWhenJoin) return;
        final Player tPlayer=pEvent.getPlayer();
        if(tPlayer==null) return;
        //使用任务延迟执行,防止崩掉客户端
        Bukkit.getScheduler().scheduleSyncDelayedTask(this.mPlugin,new Runnable(){
            @Override
            public void run(){
                PlayerListener.this.checkPlayerInv(tPlayer);
            }
        },this.mCheckInvDelay);
    }
    
    private void checkPlayerInv(Player pPlayer){
        this.mItemChecker.checkPlayerInv(pPlayer,null);
    }

}
