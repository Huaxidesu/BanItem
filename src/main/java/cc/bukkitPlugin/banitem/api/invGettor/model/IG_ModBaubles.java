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

public class IG_ModBaubles implements IInvGettor{

    private static Method method_BaublesApi_getBaubles=null;

    private BanItem mPlugin;

    public IG_ModBaubles(BanItem pPlugin){
        this.mPlugin=pPlugin;
    }

    @Override
    public boolean init(){
        Class<?> tInvAPI=null;
        try{
            Class.forName("baubles.common.Baubles");
            tInvAPI=Class.forName("baubles.api.BaublesApi");
            method_BaublesApi_getBaubles=tInvAPI.getMethod("getBaubles",NMSUtil.clazz_EntityPlayer);
        }catch(Exception ex){
            if(!(ex instanceof ClassNotFoundException))
                Log.severe("初始化饰品背包获取模块时发生了异常",ex);
            return false;
        }
        return true;
    }

    @Override
    public String getName(){
        return "ModBaubles";
    }


    @Override
    public String getDescription(){
        return "用于获取饰品Mod的玩家背包";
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

            Object tNMSInventory=MethodUtil.invokeMethod(method_BaublesApi_getBaubles,null,enityPlayer);
            if(tNMSInventory==null)
                return null;
            Inventory tInv=(Inventory)ClassUtil.newInstance(NMSUtil.clazz_CraftInventory,NMSUtil.clazz_IInventory,tNMSInventory);
            if(tInv==null)
                return null;
            HashSet<Inventory> tInvs=new HashSet<>();
            tInvs.add(tInv);
            return tInvs;
        }catch(Throwable exp){
            Log.severe("获取玩家的饰品背包时发生了错误",exp);
        }
        return null;
    }

}
