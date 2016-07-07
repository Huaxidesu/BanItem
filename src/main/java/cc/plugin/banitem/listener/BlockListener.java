package cc.plugin.banitem.listener;

import java.util.ArrayList;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.util.Vector;

import cc.plugin.banitem.BanItem;
import cc.plugin.banitem.core.BanItemEnume.ListType;
import cc.util.banitem.config.CommentedYamlConfig;
public class BlockListener extends APreventListener{
    
    private boolean mCheckBlockAroundWhenPlace=false;
    private static ArrayList<Vector> mAroundLoc=new ArrayList<>();
    
    static{
        
        mAroundLoc.add(new Vector( 0, 0, 1));
        mAroundLoc.add(new Vector( 0, 0,-1));
        mAroundLoc.add(new Vector( 0, 1, 0));
        mAroundLoc.add(new Vector( 0,-1, 0));
        mAroundLoc.add(new Vector( 1, 0, 0));
        mAroundLoc.add(new Vector(-1, 0, 0));
    }
    
    /**
     * 实例化一个监听器,会自己注册到监听列表
     */
    public BlockListener(BanItem pPlugin){
        super(pPlugin);
    }
    
    @Override
    public void setConfig(){
        super.setConfig();
        CommentedYamlConfig tConfig=this.mPlugin.getConfigManager().getConfig();
        this.mCheckBlockAroundWhenPlace=tConfig.getBoolean("BanItem.CheckBlockAroundWhenPlace");
        this.mPlugin.info("监听器["+this.getClass().getSimpleName()+"]>放置方块时检查周围方块: "+this.mCheckBlockAroundWhenPlace);
    }
    
    
    @EventHandler(priority=EventPriority.HIGHEST)
    public void onBlockBreak(BlockBreakEvent e){
        Player player=e.getPlayer();
        if(player.hasPermission("BanItem.bypass")) return;
        Block breakBolck=e.getBlock();
        if((tCheckResult=this.mItemChecker.checkExist(breakBolck,ListType.BAN)).mFind){
            if(this.mPermissionMan.hasPermission(player,breakBolck)) return;
            e.setCancelled(true);
            this.mPlugin.send(player,tCheckResult.mReason);
            return;
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    private void onPlayerPlacement(BlockPlaceEvent e){
        Player pPlayer=e.getPlayer();
        if(pPlayer.hasPermission("BanItem.bypass")) return;
        Block placedBolck=e.getBlockPlaced();
        if(placedBolck==null) return;
        // 检查放置的方块是否在黑名单
        if((tCheckResult=this.mItemChecker.checkExist(placedBolck,ListType.BAN)).mFind){
            if(this.mPermissionMan.hasPermission(pPlayer,placedBolck)) return;
            e.setCancelled(true);
            this.mPlugin.send(pPlayer,tCheckResult.mReason);
            return;
        }
        if(this.mCheckBlockAroundWhenPlace){   //检查方块周围
            World tWorld=placedBolck.getWorld();
            for(Vector checkAdd : BlockListener.mAroundLoc){
                Location checkLoc=placedBolck.getLocation().add(checkAdd);
                Block aroundBlock=tWorld.getBlockAt(checkLoc);
                if(aroundBlock==null||aroundBlock.getType()==Material.AIR)
                    continue;
                if((tCheckResult=this.mItemChecker.checkExist(aroundBlock,ListType.BAN)).mFind){
                    if(this.mPermissionMan.hasPermission(pPlayer,placedBolck)) continue;
                    e.setCancelled(true);
                    this.mPlugin.send(pPlayer,"你不能放置这个方块,因为周围的方块包含黑名单物品");
                    return;
                }
            }
        }
    }

}
