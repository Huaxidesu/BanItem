package cc.bukkitPlugin.banitem.listener;

import java.util.ArrayList;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.util.Vector;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.banitem.check.ItemCheck;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.IConfigModel;
import cc.bukkitPlugin.commons.util.BukkitUtil;
import cc.commons.commentedyaml.CommentedYamlConfig;
import cc.commons.util.tools.CacheGettor;

public class BlockListener extends APreventListener implements IConfigModel{

    private static ArrayList<Vector> mAroundLoc=new ArrayList<>();

    private boolean mCheckBlockAroundWhenPlace=false;

    static{
        mAroundLoc.add(new Vector(0,0,1));
        mAroundLoc.add(new Vector(0,0,-1));
        mAroundLoc.add(new Vector(0,1,0));
        mAroundLoc.add(new Vector(0,-1,0));
        mAroundLoc.add(new Vector(1,0,0));
        mAroundLoc.add(new Vector(-1,0,0));
    }

    /**
     * 实例化一个监听器,会自己注册到监听列表
     */
    public BlockListener(BanItem pPlugin){
        super(pPlugin);

        this.mPlugin.getConfigManager().registerConfigModel(this);
    }

    @Override
    public void addDefaults(CommentedYamlConfig pConfig){
        pConfig.addDefault("BanItem.CheckBlockAroundWhenPlace",this.mCheckBlockAroundWhenPlace,"是否在玩家放置方块时检查方块周围是否是或者有包含禁用物品的方块(检查inv权限)");
    }

    @Override
    public void setConfig(CommandSender pSender,CommentedYamlConfig pConfig){
        this.mCheckBlockAroundWhenPlace=pConfig.getBoolean("BanItem.CheckBlockAroundWhenPlace",this.mCheckBlockAroundWhenPlace);
        Log.info(pSender,">放置方块时检查周围方块: "+this.mCheckBlockAroundWhenPlace);
    }

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void onBlockBreak(BlockBreakEvent pEvent){
        Block tBlock=pEvent.getBlock();
        if(!BukkitUtil.isValidBlock(tBlock))
            return;

        Player tPlayer=pEvent.getPlayer();
        ItemCheck tItemCheck=this.getItemChecker();
        WorldItemList tWorldItems=tItemCheck.getItemManager().getWorldTypeItem(NoCaseKey.create(tPlayer.getWorld().getName()));

        if((tCheckResult=this.getItemChecker().checkExist(tPlayer,tBlock,tWorldItems,Flag.BREAK,Flag.INTERACT)).mFind){
            pEvent.setCancelled(true);
            if(tCheckResult.mCheckedData.isConfiscate()){
                this.confiscateBlock(tPlayer,tBlock,tCheckResult.mCheckedData.getReason());
            }
            Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
            return;
        }
        if((tCheckResult=this.getItemChecker().checkExistInNBT(tPlayer,tBlock,tWorldItems,Flag.BREAK,Flag.INTERACT)).mFind){
            pEvent.setCancelled(true);
            if(!tItemCheck.isRemoveItemFromNBT()&&tCheckResult.mCheckedData.isConfiscate()){
                this.trySetBlockToAir(tBlock);
            }
            Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
            return;
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPlayerPlaceBlock(BlockPlaceEvent pEvent){
        Block tBlock=pEvent.getBlock();
        Player tPlayer=pEvent.getPlayer();
        ItemCheck tItemCheck=this.getItemChecker();
        World tWorld=tBlock.getWorld();
        WorldItemList tWorldItems=tItemCheck.getItemManager().getWorldTypeItem(NoCaseKey.create(tWorld.getName()));

        // 被替换的方块
        BlockState tState=pEvent.getBlockReplacedState();
        if(tState!=null&&tState.getType()!=Material.AIR){
            if((tCheckResult=tItemCheck.checkExist(tPlayer,tState.getType(),tState.getRawData()
                    ,CacheGettor.warp(null),tWorldItems,Flag.BREAK)).mFind){
                pEvent.setCancelled(true);
                Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
                return;
            }
        }

        if(!BukkitUtil.isValidBlock(tBlock))
            return;
        // 检查放置的方块是否在黑名单
        if((tCheckResult=tItemCheck.checkExist(tPlayer,tBlock,tWorldItems,Flag.PLACE)).mFind){
            pEvent.setCancelled(true);
            Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
            return;
        }
        if(this.mCheckBlockAroundWhenPlace){ //检查方块周围
            for(Vector sDirect : BlockListener.mAroundLoc){
                Block tAroundBlock=tWorld.getBlockAt(tBlock.getLocation().add(sDirect));
                if(!BukkitUtil.isValidBlock(tAroundBlock))
                    continue;

                if((tCheckResult=tItemCheck.checkExist(tPlayer,tAroundBlock,tWorldItems,Flag.INV)).mFind){
                    pEvent.setCancelled(true);
                    if(tCheckResult.mCheckedData.isConfiscate()){
                        this.trySetBlockToAir(tAroundBlock);
                    }
                    Log.send(tPlayer,tCheckResult.mCheckedData.mReason);
                    return;
                }
                if((tCheckResult=tItemCheck.checkExistInNBT(tPlayer,tAroundBlock,tWorldItems,Flag.INV)).mFind){
                    pEvent.setCancelled(true);
                    if(!tItemCheck.isRemoveItemFromNBT()&&tCheckResult.mCheckedData.isConfiscate()){
                        this.trySetBlockToAir(tAroundBlock);
                    }
                    Log.send(tPlayer,"你不能放置这个方块,因为周围的方块包含禁用物品");
                    return;
                }
            }
        }
    }
}