package cc.plugin.banitem.listener;

import java.util.HashMap;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;

import cc.plugin.banitem.BanItem;
import cc.plugin.banitem.check.CheckResult;
import cc.plugin.banitem.check.ItemCheck;
import cc.plugin.banitem.manager.ConfigMan;
import cc.plugin.banitem.manager.PermissionMan;
import cc.util.banitem.pluginmodel.INeedConfig;


public abstract class APreventListener implements Listener,INeedConfig{

    protected static final HashMap<Class<?>,APreventListener> mInstances=new HashMap<>();
    protected BanItem mPlugin;
    protected ItemCheck mItemChecker;
    protected CheckResult tCheckResult;
    protected PermissionMan mPermissionMan;
    protected boolean mSetNull=true;
    protected boolean init=false;
    
    /**
     * 实例化一个监听器,会自己注册到监听列表
     */
    public APreventListener(BanItem pPlugin){
        this.mPlugin=pPlugin;
        APreventListener instance=APreventListener.mInstances.get(this.getClass());
        if(instance!=null) HandlerList.unregisterAll(instance);
        APreventListener.mInstances.put(this.getClass(),this);
        this.mPlugin.getServer().getPluginManager().registerEvents(this,this.mPlugin);
        this.mPlugin.registerConfigModel(this);
    }
    
    @Override
    public void setConfig(){
        if(this.mItemChecker==null) this.mItemChecker=this.mPlugin.getItemChecker();
        if(this.mPermissionMan==null) this.mPermissionMan=this.mPlugin.getPermissionManager();
        ConfigMan tConfigm=this.mPlugin.getConfigManager();
        this.mSetNull=tConfigm.isSetNull();
        this.mPlugin.info("监听器["+this.getClass().getSimpleName()+"]>没收黑名单物品: "+this.mSetNull);
        this.init=true;
    }
    

    protected void switchSlot(Player pPlayer){
        int itemslot=pPlayer.getInventory().getHeldItemSlot();
        pPlayer.getInventory().setHeldItemSlot((itemslot+1)%8);
    }
    
}
