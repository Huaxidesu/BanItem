package cc.bukkitPlugin.banitem.listener;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.check.CheckResult;
import cc.bukkitPlugin.banitem.check.ItemCheck;
import cc.bukkitPlugin.banitem.manager.BlockSeizure;
import cc.bukkitPlugin.banitem.manager.PermissionMan;
import cc.bukkitPlugin.banitem.manager.SeizureMan;
import cc.bukkitPlugin.commons.Log;

public abstract class APreventListener implements Listener{

    protected BanItem mPlugin;
    protected CheckResult tCheckResult;
    private ItemCheck mItemChecker;
    private PermissionMan mPermissionMan;

    /**
     * 实例化一个监听器,会自己注册到监听列表
     */
    public APreventListener(BanItem pPlugin){
        this.mPlugin=pPlugin;
        this.mPlugin.getServer().getPluginManager().registerEvents(this,this.mPlugin);
    }

    protected ItemCheck getItemChecker(){
        if(this.mItemChecker==null){
            this.mItemChecker=this.mPlugin.getManager(ItemCheck.class);
        }
        return this.mItemChecker;
    }

    protected PermissionMan getPermissionMan(){
        if(this.mPermissionMan==null){
            this.mPermissionMan=this.mPlugin.getManager(PermissionMan.class);
        }
        return this.mPermissionMan;
    }

    protected void switchSlot(Player pPlayer){
        int itemslot=pPlayer.getInventory().getHeldItemSlot();
        pPlayer.getInventory().setHeldItemSlot((itemslot+1)%8);
    }
    
    /**
     * 按原规则尝试移除方块，并返回是否确实变为空气。
     * <p>受 BlocksNotSetToAir 保护的方块、空气以及移除失败均返回 false，不能据此宣称已经没收。</p>
     */
    protected boolean trySetBlockToAir(Block pBlock){
        if(pBlock==null||pBlock.getType()==null||pBlock.getType()==Material.AIR||this.mPlugin.getConfigManager().mNoAirBlocks.contains(pBlock.getType()))
            return false;
        try{
            pBlock.setType(Material.AIR);
        }catch(RuntimeException tEx){
            Log.warn("移除禁用方块失败 "+pBlock.getLocation()+": "+tEx.getClass().getSimpleName()+" "+tEx.getMessage());
            return false;
        }
        return pBlock.getType()==Material.AIR;
    }

    /**
     * 没收玩家直接操作的禁用方块：先捕获快照，仅在方块确实移除后播报一次。
     *
     * @return 方块是否实际被移除
     */
    protected boolean confiscateBlock(Player pPlayer,Block pBlock,String pReason){
        if(pPlayer==null||pBlock==null)
            return false;
        BlockSeizure tTarget=BlockSeizure.capture(pPlayer,pBlock,pReason);
        if(tTarget==null||!this.trySetBlockToAir(pBlock))
            return false;
        SeizureMan tSeizureMan=this.mPlugin.getSeizureMan();
        if(tSeizureMan!=null)
            tSeizureMan.notifyBlockSeizure(tTarget);
        return true;
    }

}
