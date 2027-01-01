package cc.bukkitPlugin.banitem.listener;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.banitem.check.ItemCheck;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.manager.PermissionMan;
import cc.bukkitPlugin.banitem.manager.SeizureMan;
import cc.bukkitPlugin.banitem.protect.ProtectMarkManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.IConfigModel;
import cc.bukkitPlugin.commons.util.BukkitUtil;
import cc.commons.commentedyaml.CommentedYamlConfig;
import cc.commons.util.reflect.ClassUtil;
import cc.commons.util.reflect.MethodUtil;

public class PlayerListener extends APreventListener implements IConfigModel{

    private final static boolean mHasBothHand;

    private boolean mCheckInvWhenJoin=true;
    private boolean mCheckInvWhenChangeWorld=true;
    private boolean mCheckWhenSwitchSlot=true;
    private int mCheckInvDelay=50;

    static{
        boolean tResult=MethodUtil.isMethodExist(PlayerInventory.class,"getItemInMainHand",true);
        tResult&=MethodUtil.isMethodExist(PlayerInteractEvent.class,"getHand",true);
        tResult&=ClassUtil.isClassLoaded("org.bukkit.inventory.EquipmentSlot");
        mHasBothHand=tResult;
    }

    /**
     * 实例化一个玩家监听器,会自己注册到监听列表
     */
    public PlayerListener(BanItem pPlugin){
        super(pPlugin);

        this.mPlugin.getConfigManager().registerConfigModel(this);
    }

    @Override
    public void addDefaults(CommentedYamlConfig pConfig){
        pConfig.addDefault("BanItem.CheckInvWhenPlayerJoin",this.mCheckInvWhenJoin,"当玩家登录的时候,检查登录的玩家背包里是否有禁用的物品(检查inv权限)");
        pConfig.addDefault("BanItem.CheckInvWhenChangeWorld",this.mCheckInvWhenChangeWorld,"当玩家切换世界的时候,检查登录的玩家背包里是否有禁用的物品(检查inv权限)");
        pConfig.addDefault("BanItem.CheckWhenPlayerSwitchItem",this.mCheckWhenSwitchSlot,"是否在玩家切换手中物品的时候检禁用物品(检查hold,inv权限)");
        pConfig.addDefault("BanItem.CheckInvDelayTicks",this.mCheckInvDelay,"玩家登陆多少Ticks后检查背包","太小可能会在没收东西时造成客户端崩溃");
    }

    @Override
    public void setConfig(CommandSender pSender,CommentedYamlConfig pConfig){
        this.mCheckInvWhenJoin=pConfig.getBoolean("BanItem.CheckInvWhenPlayerJoin",true);
        this.mCheckInvWhenChangeWorld=pConfig.getBoolean("BanItem.CheckInvWhenChangeWorld",true);
        this.mCheckWhenSwitchSlot=pConfig.getBoolean("BanItem.CheckWhenPlayerSwitchItem",true);
        this.mCheckInvDelay=pConfig.getInt("BanItem.CheckInvDelayTicks",50);
        if(this.mCheckInvDelay<0){
            this.mCheckInvDelay=0;
        }
        Log.info(pSender,">玩家登陆时检查背包: "+this.mCheckInvWhenJoin);
        Log.info(pSender,">玩家切换世界时检查背包: "+this.mCheckInvWhenChangeWorld);
        Log.info(pSender,">玩家切换物品时检查黑名单: "+this.mCheckWhenSwitchSlot);
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onPlayerInteract(PlayerInteractEvent pEvent){
        Player tPlayer=pEvent.getPlayer();
        if(tPlayer.hasPermission(this.mPlugin.getName()+".bypass"))
            return;

        ItemCheck tItemCheck=this.getItemChecker();
        WorldItemList tWorldItems=tItemCheck.getItemManager().getWorldTypeItem(NoCaseKey.create(tPlayer.getWorld().getName()));

        ItemStack tItem=pEvent.getItem();
        if(BukkitUtil.isValidItem(tItem)){ // 检查事件物品
            // 检查物品本身
            if((tCheckResult=tItemCheck.checkExist(tPlayer,tItem,tWorldItems,Flag.USE,Flag.INV)).mFind){
                pEvent.setUseItemInHand(Event.Result.DENY);

                if(tCheckResult.mCheckedData.isConfiscate()){
                    this.setCurrentItem(tPlayer,null,pEvent);
                    this.notifySeizure(tPlayer,tItem,tCheckResult.mCheckedData.getReason());
                }else{
                    this.switchSlot(tPlayer);
                }

                Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
                return;
            }
            // 检查物品NBT
            if((tCheckResult=tItemCheck.checkExistInNBT(tPlayer,tItem,tWorldItems,Flag.USEINNBT,Flag.INV,Flag.USE)).mFind){
                pEvent.setUseItemInHand(Event.Result.DENY);
                if(tCheckResult.mCheckedData.isConfiscate()){
                    if(tItemCheck.isRemoveItemFromNBT()){
                        this.setCurrentItem(tPlayer,tCheckResult.mHandledItem,pEvent);
                    }else{
                        this.setCurrentItem(tPlayer,null,pEvent);
                        this.notifySeizure(tPlayer,tItem,tCheckResult.mCheckedData.getReason());
                    }
                }else{
                    this.switchSlot(tPlayer);
                }

                Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
                return;
            }

            if(!this.checkHoldAndHandle(tPlayer,tPlayer.getInventory().getHeldItemSlot(),true)){
                pEvent.setUseItemInHand(Event.Result.DENY);
            }
        }

        Block tBlock=pEvent.getClickedBlock();
        // 受保护方块由 MarkListener 处理；不能在保护事件生效前因同时命中禁用规则而没收。
        if(BukkitUtil.isValidBlock(tBlock)&&!this.isProtectedBlock(tPlayer,tBlock)){
            // 检查事件方块
            if((tCheckResult=tItemCheck.checkExist(tPlayer,tBlock,tWorldItems,Flag.INTERACT)).mFind){
                pEvent.setUseInteractedBlock(Event.Result.DENY);
                if(tCheckResult.mCheckedData.isConfiscate()){
                    this.confiscateBlock(tPlayer,tBlock,tCheckResult.mCheckedData.getReason());
                }
                Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
                return;
            }
            if((tCheckResult=tItemCheck.checkExistInNBT(tPlayer,tBlock,tWorldItems,Flag.INV)).mFind){
                pEvent.setUseInteractedBlock(Event.Result.DENY);
                if(!tItemCheck.isRemoveItemFromNBT()&&tCheckResult.mCheckedData.isConfiscate()){
                    this.trySetBlockToAir(tBlock);
                }
                Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
                return;
            }
        }
    }

    /** 非豁免玩家面对的已启用保护标记方块，优先级高于禁用规则。 */
    private boolean isProtectedBlock(Player pPlayer,Block pBlock){
        ProtectMarkManager tProtect=this.mPlugin.getProtectMarkManager();
        return tProtect!=null&&tProtect.isEnabled()
                &&!pPlayer.hasPermission(ProtectMarkManager.PERM_BYPASS)
                &&tProtect.isBlockProtected(pBlock);
    }

    /**
     * 设置当前手上的物品(支持副手)
     * 
     * @param pPlayer
     *            玩家
     * @param pItem
     *            要设置成的物品
     * @param pEvent
     *            事件
     */
    protected void setCurrentItem(Player pPlayer,ItemStack pItem,PlayerInteractEvent pEvent){
        if(pItem!=null&&(pItem.getType()==Material.AIR||pItem.getAmount()<=0)){
            pItem=null;
        }

        if(PlayerListener.mHasBothHand){
            try{
                if(pEvent.getHand()==EquipmentSlot.HAND){
                    pPlayer.getInventory().setItemInMainHand(pItem);
                }else{
                    pPlayer.getInventory().setItemInOffHand(pItem);
                }
                return;
            }catch(Throwable exp){
                Log.severe("没收物品时发生了错误",exp);
                return;
            }
        }else{
            pPlayer.setItemInHand(pItem);
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPlayerDropItem(PlayerDropItemEvent pEvent){
        ItemStack tItem=pEvent.getItemDrop().getItemStack();
        if(!BukkitUtil.isValidItem(tItem))
            return;

        Player tPlayer=pEvent.getPlayer();
        if(this.getPermissionMan().hasHighPermission(tPlayer,Flag.INV,Flag.DROP))
            return;

        ItemCheck tItemCheck=this.getItemChecker();
        WorldItemList tWorldItems=tItemCheck.getItemManager().getWorldTypeItem(NoCaseKey.create(tPlayer.getWorld().getName()));

        if((tCheckResult=tItemCheck.checkExist(tPlayer,tItem,tWorldItems,Flag.INV,Flag.DROP)).mFind){
            pEvent.setCancelled(true);
            if(tCheckResult.mCheckedData.isConfiscate()){
                pEvent.getItemDrop().setItemStack(null);
                this.notifySeizure(tPlayer,tItem,tCheckResult.mCheckedData.getReason());
            }
            Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
            return;
        }
        if((tCheckResult=tItemCheck.checkExistInNBT(tPlayer,tItem,tWorldItems,Flag.INV,Flag.DROP)).mFind){
            pEvent.setCancelled(true);
            if(tCheckResult.mCheckedData.isConfiscate()){
                if(tItemCheck.isRemoveItemFromNBT()){
                    pEvent.getItemDrop().setItemStack(tCheckResult.mHandledItem);
                }else{
                    pEvent.getItemDrop().setItemStack(null);
                    this.notifySeizure(tPlayer,tItem,tCheckResult.mCheckedData.getReason());
                }
            }
            Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
            return;
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onPlayerClickInv(InventoryClickEvent pEvent){
        ItemStack tInvItem=pEvent.getCurrentItem(),tCourseItem=pEvent.getCursor();
        if(!BukkitUtil.isValidItem(tInvItem)&&!BukkitUtil.isValidItem(tCourseItem))
            return;

        Player tPlayer=(Player)pEvent.getWhoClicked();
        PermissionMan tPermissionMan=this.getPermissionMan();
        if(tPermissionMan.hasHighPermission(tPlayer,Flag.INV,Flag.CRAFT))
            return;

        ItemCheck tItemCheck=this.getItemChecker();
        WorldItemList tWorldItems=tItemCheck.getItemManager().getWorldTypeItem(NoCaseKey.create(tPlayer.getWorld().getName()));

        if(BukkitUtil.isValidItem(tInvItem)){
            Flag[] tCheckFlag;
            if(pEvent.getSlotType()==SlotType.RESULT){
                tCheckFlag=new Flag[]{Flag.INV,Flag.CRAFT};
            }else{
                tCheckFlag=new Flag[]{Flag.INV};
            }
            if((tCheckResult=tItemCheck.checkExist(tPlayer,tInvItem,tWorldItems,tCheckFlag)).mFind){
                pEvent.setCancelled(true);
                if(tCheckResult.mCheckedData.isConfiscate()){
                    pEvent.setCurrentItem(null);
                    this.notifySeizure(tPlayer,tInvItem,tCheckResult.mCheckedData.getReason());
                }
                Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
                return;
            }
            if((tCheckResult=tItemCheck.checkExistInNBT(tPlayer,tInvItem,tWorldItems,Flag.INV)).mFind){
                pEvent.setCancelled(true);
                if(tCheckResult.mCheckedData.isConfiscate()){
                    if(tItemCheck.isRemoveItemFromNBT()){
                        pEvent.setCurrentItem(tCheckResult.mHandledItem);
                    }else{
                        pEvent.setCurrentItem(null);
                        this.notifySeizure(tPlayer,tInvItem,tCheckResult.mCheckedData.getReason());
                    }
                }
                Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
                return;
            }

        }
        if(BukkitUtil.isValidItem(tCourseItem)){
            if((tCheckResult=tItemCheck.checkExist(tPlayer,tCourseItem,tWorldItems,Flag.INV)).mFind){
                pEvent.setCancelled(true);
                if(tCheckResult.mCheckedData.isConfiscate()){
                    pEvent.setCursor(null);
                    this.notifySeizure(tPlayer,tCourseItem,tCheckResult.mCheckedData.getReason());
                }
                Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
                return;
            }
            if((tCheckResult=tItemCheck.checkExistInNBT(tPlayer,tCourseItem,tWorldItems,Flag.INV)).mFind){
                pEvent.setCancelled(true);
                if(tCheckResult.mCheckedData.isConfiscate()){
                    if(tItemCheck.isRemoveItemFromNBT()){
                        pEvent.setCursor(tCheckResult.mHandledItem);
                    }else{
                        pEvent.setCursor(null);
                        this.notifySeizure(tPlayer,tCourseItem,tCheckResult.mCheckedData.getReason());
                    }
                }
                Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
                return;
            }
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPlayerPickupItem(PlayerPickupItemEvent pEvent){
        ItemStack tItem=pEvent.getItem().getItemStack();
        if(!BukkitUtil.isValidItem(tItem))
            return;

        Player tPlayer=pEvent.getPlayer();
        if(this.getPermissionMan().hasHighPermission(tPlayer,Flag.INV,Flag.PICKUP))
            return;

        ItemCheck tItemCheck=this.getItemChecker();
        WorldItemList tWorldItems=tItemCheck.getItemManager().getWorldTypeItem(NoCaseKey.create(tPlayer.getWorld().getName()));

        if((tCheckResult=tItemCheck.checkExist(tPlayer,tItem,tWorldItems,Flag.INV,Flag.PICKUP)).mFind){
            pEvent.setCancelled(true);
            pEvent.getItem().setPickupDelay(20);
            if(tCheckResult.mCheckedData.isConfiscate()){
                pEvent.getItem().remove();
                this.notifySeizure(tPlayer,tItem,tCheckResult.mCheckedData.getReason());
            }
            Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
            return;
        }
        if((tCheckResult=tItemCheck.checkExistInNBT(tPlayer,tItem,tWorldItems,Flag.INV,Flag.PICKUP)).mFind){
            pEvent.setCancelled(true);
            pEvent.getItem().setPickupDelay(20);
            if(tCheckResult.mCheckedData.isConfiscate()){
                if(tItemCheck.isRemoveItemFromNBT()){
                    pEvent.getItem().setItemStack(tCheckResult.mHandledItem);
                }else{
                    pEvent.getItem().remove();
                    this.notifySeizure(tPlayer,tItem,tCheckResult.mCheckedData.getReason());
                }
            }
            Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
            return;
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPlayerSwitchSlot(PlayerItemHeldEvent pEvent){
        if(!this.mCheckWhenSwitchSlot)
            return;

        if(!this.checkHoldAndHandle(pEvent.getPlayer(),pEvent.getNewSlot(),false)){
            pEvent.setCancelled(true);
        }
    }

    /**
     * 把一次逐件没收交给播报管理器
     *
     * @param pPlayer
     *            被没收的玩家
     * @param pItem
     *            被没收的物品
     * @param pReason
     *            禁用理由
     */
    private void notifySeizure(Player pPlayer,ItemStack pItem,String pReason){
        SeizureMan tSeizureMan=this.mPlugin.getSeizureMan();
        if(tSeizureMan==null)
            return;
        tSeizureMan.notifySeizure(pPlayer,pItem,pReason);
    }

    /**
     * 检查玩家指定Slot的物品的Hold权限并处理
     * 
     * @param pPlayer
     *            玩家
     * @param pSlot
     *            快捷栏
     * @param pMoveItem
     *            是否在无权限是移动物品
     * @return 是否拥有权限
     */
    public boolean checkHoldAndHandle(Player pPlayer,int pSlot,boolean pMoveItem){
        ItemStack tItem=pPlayer.getInventory().getItem(pSlot);
        if(!BukkitUtil.isValidItem(tItem))
            return true;

        PermissionMan tPermissionMan=this.getPermissionMan();
        if(tPermissionMan.hasHighPermission(pPlayer,Flag.HOLD,Flag.INV))
            return true;

        ItemCheck tItemCheck=this.getItemChecker();
        WorldItemList tWorldItems=tItemCheck.getItemManager().getWorldTypeItem(NoCaseKey.create(pPlayer.getWorld().getName()));

        if((tCheckResult=tItemCheck.checkExist(pPlayer,tItem,tWorldItems,Flag.HOLD,Flag.INV)).mFind){
            Log.send(pPlayer,tCheckResult.mCheckedData.getReason());
            if(tCheckResult.mCheckedData.isConfiscate()){
                pPlayer.getInventory().setItem(pSlot,null);
                this.notifySeizure(pPlayer,tItem,tCheckResult.mCheckedData.getReason());
                return false;
            }
        }else if((tCheckResult=tItemCheck.checkExistInNBT(pPlayer,tItem,tWorldItems,Flag.HOLD,Flag.INV)).mFind){
            Log.send(pPlayer,tCheckResult.mCheckedData.getReason());
            if(tCheckResult.mCheckedData.isConfiscate()){
                if(tItemCheck.isRemoveItemFromNBT()){
                    pPlayer.getInventory().setItem(pSlot,tCheckResult.mHandledItem);
                }else{
                    pPlayer.getInventory().setItem(pSlot,null);
                    this.notifySeizure(pPlayer,tItem,tCheckResult.mCheckedData.getReason());
                }
                return false;
            }
        }else return true;

        if(pMoveItem){
            int tSlot=pPlayer.getInventory().firstEmpty();
            pPlayer.getInventory().setItem(pSlot,null);
            if(tSlot!=-1){
                pPlayer.getInventory().setItem(tSlot,tItem);
            }else{
                BukkitUtil.dropItem(pPlayer.getLocation(),tItem);
            }
        }

        return false;
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerJoinEvent pEvent){
        if(!this.mCheckInvWhenJoin)
            return;
        final Player tPlayer=pEvent.getPlayer();
        if(tPlayer==null)
            return;
        //使用任务延迟执行,防止崩掉客户端
        Bukkit.getScheduler().scheduleSyncDelayedTask(this.mPlugin,new Runnable(){

            @Override
            public void run(){
                PlayerListener.this.getItemChecker().checkPlayerInv(tPlayer,null,true);
            }
        },this.mCheckInvDelay);
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPlayerChangeWorld(PlayerChangedWorldEvent pEvent){
        if(!this.mCheckInvWhenChangeWorld)
            return;
        this.getItemChecker().checkPlayerInv(pEvent.getPlayer(),null,false);
    }

}