package cc.bukkitPlugin.banitem.api.invGettor;

import java.util.ArrayList;
import java.util.Collection;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.invGettor.model.IG_ModBaubles;
import cc.bukkitPlugin.banitem.api.invGettor.model.IG_ModTConstruct;
import cc.bukkitPlugin.banitem.api.invGettor.model.IG_ModTravellersGear;
import cc.bukkitPlugin.commons.plugin.manager.apiManager.AAPIRegisterManager;

public class InvGettorManager extends AAPIRegisterManager<BanItem,IInvGettor>{

    private static InvGettorManager mInstance;

    protected InvGettorManager(BanItem pPlugin){
        super(pPlugin);
        this.register(new IG_ModBaubles(pPlugin));
        this.register(new IG_ModTConstruct(pPlugin));
        this.register(new IG_ModTravellersGear(pPlugin));
    }

    /**
     * 获取实例
     */
    public static InvGettorManager getInstance(){
        synchronized(InvGettorManager.class){
            if(InvGettorManager.mInstance==null){
                InvGettorManager.mInstance=new InvGettorManager(BanItem.getInstance());
            }
        }
        return InvGettorManager.mInstance;
    }

    @Override
    public String getAPIName(){
        return "背包获取API";
    }
    
    /**
     * 获取该玩家所有的背包
     * @param pPlayer           玩家
     * @return                  玩家所有的背包
     */
    public static Collection<Inventory> getAllInv(Player pPlayer){
        ArrayList<Inventory> tInvs=new ArrayList<>();
        for(IInvGettor sModel : InvGettorManager.getInstance().getAllModels()){
            tInvs.addAll(sModel.getInventory(pPlayer));
        }
        return tInvs;
    }

}
