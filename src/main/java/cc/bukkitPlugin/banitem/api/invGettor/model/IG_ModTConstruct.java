package cc.bukkitPlugin.banitem.api.invGettor.model;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashSet;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.invGettor.IInvGettor;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.nmsutil.NMSUtil;
import cc.commons.util.reflect.ClassUtil;
import cc.commons.util.reflect.MethodUtil;

public class IG_ModTConstruct implements IInvGettor{

    protected Method method_TConstructAPI_getInventoryWrapper=null;
    protected Method method_IPlayerExtendedInventoryWrapper_getKnapsackInventory=null;
    protected Method method_IPlayerExtendedInventoryWrapper_getAccessoryInventory=null;

    private BanItem mPlugin;

    public IG_ModTConstruct(BanItem pPlugin){
        this.mPlugin=pPlugin;
    }

    @Override
    public boolean init(){
        Class<?> tInvAPI=null;
        try{
            Class.forName("tconstruct.TConstruct");
            tInvAPI=Class.forName("tconstruct.api.TConstructAPI");
            this.method_TConstructAPI_getInventoryWrapper=tInvAPI.getMethod("getInventoryWrapper",NMSUtil.clazz_EntityPlayer);
            Class<?> wrapper=method_TConstructAPI_getInventoryWrapper.getReturnType();
            this.method_IPlayerExtendedInventoryWrapper_getKnapsackInventory=wrapper.getMethod("getKnapsackInventory",NMSUtil.clazz_EntityPlayer);
            this.method_IPlayerExtendedInventoryWrapper_getAccessoryInventory=wrapper.getMethod("getAccessoryInventory",NMSUtil.clazz_EntityPlayer);
        }catch(Exception ex){
            if(!(ex instanceof ClassNotFoundException))
                Log.severe("初始化匠魂背包获取模块时发生了异常",ex);
            return false;
        }
        return true;
    }

    @Override
    public String getName(){
        return "ModTConstruct";
    }

    @Override
    public String getDescription(){
        return "用于获取匠魂Mod的玩家背包";
    }

    @Override
    public Plugin getPlugin(){
        return this.mPlugin;
    }

    @Override
    public Collection<Inventory> getInventory(Player pPlayer){
        if(pPlayer==null)
            return null;

        try{
            Object enityPlayer=NMSUtil.getNMSPlayer(pPlayer);
            if(enityPlayer==null)
                return null;

            Object invWrapper=MethodUtil.invokeMethod(method_TConstructAPI_getInventoryWrapper,null,enityPlayer);
            HashSet<Object> NMSInvs=new HashSet<>();
            NMSInvs.add(MethodUtil.invokeMethod(method_IPlayerExtendedInventoryWrapper_getKnapsackInventory,invWrapper,enityPlayer));
            NMSInvs.add(MethodUtil.invokeMethod(method_IPlayerExtendedInventoryWrapper_getAccessoryInventory,invWrapper,enityPlayer));
            HashSet<Inventory> tInvs=new HashSet<>();
            for(Object sNMSInv : NMSInvs){
                if(sNMSInv==null)
                    continue;
                Inventory tInv=(Inventory)ClassUtil.newInstance(NMSUtil.clazz_CraftInventory,NMSUtil.clazz_IInventory,sNMSInv);
                if(tInv!=null)
                    tInvs.add(tInv);
            }
            return tInvs;
        }catch(Throwable exp){
            Log.severe("获取玩家的匠魂背包时发生了错误",exp);
        }
        return null;
    }

}
