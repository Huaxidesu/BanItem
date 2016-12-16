package cc.bukkitPlugin.banitem.listener;

import java.util.ArrayList;

import org.bukkit.World;
import org.bukkit.block.Block;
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
import cc.bukkitPlugin.util.CCBukkit;
import cc.bukkitPlugin.util.Log;

public class BlockListener extends APreventListener{

    //private boolean mCheckBlockAroundWhenPlace=false;
    private static ArrayList<Vector> mAroundLoc=new ArrayList<>();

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
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onBlockBreak(BlockBreakEvent pEvent){
        Block tBlock=pEvent.getBlock();
        if(!CCBukkit.isValidBlock(tBlock))
            return;

        Player tPlayer=pEvent.getPlayer();
        ItemCheck tItemCheck=this.getItemChecker();
        WorldItemList tWorldItems=tItemCheck.getItemManager().getWorldTypeItem(NoCaseKey.create(tPlayer.getWorld().getName()));

        if((tCheckResult=this.getItemChecker().checkExist(tPlayer,tBlock,tWorldItems,Flag.BREAK,Flag.INTERACT)).mFind){
            pEvent.setCancelled(true);
            if(tCheckResult.mCheckedData.isConfiscate()){
                setBlockToAir(tBlock);
            }
            Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
            return;
        }
        if((tCheckResult=this.getItemChecker().checkExistInNBT(tPlayer,tBlock,tWorldItems,Flag.BREAK,Flag.INTERACT)).mFind){
            pEvent.setCancelled(true);
            if(!tItemCheck.isRemoveItemFromNBT()&&tCheckResult.mCheckedData.isConfiscate()){
                setBlockToAir(tBlock);
            }
            Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
            return;
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    private void onPlayerPlaceBlock(BlockPlaceEvent pEvent){
        Block tBlock=pEvent.getBlock();
        if(!CCBukkit.isValidBlock(tBlock))
            return;

        Player tPlayer=pEvent.getPlayer();
        ItemCheck tItemCheck=this.getItemChecker();
        World tWorld=tBlock.getWorld();
        WorldItemList tWorldItems=tItemCheck.getItemManager().getWorldTypeItem(NoCaseKey.create(tWorld.getName()));

        // 检查放置的方块是否在黑名单
        if((tCheckResult=tItemCheck.checkExist(tPlayer,tBlock,tWorldItems,Flag.PLACE)).mFind){
            pEvent.setCancelled(true);
            Log.send(tPlayer,tCheckResult.mCheckedData.getReason());
            return;
        }
        if(this.mPlugin.getConfigManager().isCheckBlockAroundWhenPlace()){ //检查方块周围
            for(Vector sDirect : BlockListener.mAroundLoc){
                Block tAroundBlock=tWorld.getBlockAt(tBlock.getLocation().add(sDirect));
                if(!CCBukkit.isValidBlock(tAroundBlock))
                    continue;

                if((tCheckResult=tItemCheck.checkExist(tPlayer,tAroundBlock,tWorldItems,Flag.INV)).mFind){
                    pEvent.setCancelled(true);
                    if(tCheckResult.mCheckedData.isConfiscate()){
                        setBlockToAir(tAroundBlock);
                    }
                    Log.send(tPlayer,tCheckResult.mCheckedData.mReason);
                    return;
                }
                if((tCheckResult=tItemCheck.checkExistInNBT(tPlayer,tAroundBlock,tWorldItems,Flag.INV)).mFind){
                    pEvent.setCancelled(true);
                    if(!tItemCheck.isRemoveItemFromNBT()&&tCheckResult.mCheckedData.isConfiscate()){
                        setBlockToAir(tAroundBlock);
                    }
                    Log.send(tPlayer,"你不能放置这个方块,因为周围的方块包含禁用物品");
                    return;
                }
            }
        }
    }

}
