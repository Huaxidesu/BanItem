package cc.bukkitPlugin.banitem.api.invGettor.model;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashSet;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.invGettor.AInvAdapter;
import cc.bukkitPlugin.banitem.api.invGettor.CCInventory;
import cc.bukkitPlugin.banitem.api.invGettor.IInvGettor;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.nmsutil.NMSUtil;
import cc.bukkitPlugin.commons.util.BukkitUtil;
import cc.commons.util.reflect.MethodUtil;

public class IG_ModTravellersGear implements IInvGettor{

    private BanItem mPlugin;
    private Method method_TravellersGearAPI_getExtendedInventory;
    private Method method_TravellersGearAPI_setExtendedInventory;

    public IG_ModTravellersGear(BanItem pPlugin){
        this.mPlugin=pPlugin;
    }

    @Override
    public boolean init(){
        try{
            Class.forName("travellersgear.TravellersGear");
            Class<?> tClazz=Class.forName("travellersgear.api.TravellersGearAPI");
            this.method_TravellersGearAPI_getExtendedInventory=MethodUtil.getMethodIgnoreParam(tClazz,"getExtendedInventory",true).get(0);
            this.method_TravellersGearAPI_setExtendedInventory=MethodUtil.getMethodIgnoreParam(tClazz,"setExtendedInventory",true).get(0);
        }catch(Throwable exp){
            if(!(exp instanceof ClassNotFoundException)){
                Log.severe("初始化旅行者装备背包获取模块时发生了错误",exp);
            }
            return false;
        }
        return true;
    }

    @Override
    public String getName(){
        return "ModTravellersGear";
    }

    @Override
    public String getDescription(){
        return "用于获取旅行者装备Mod的玩家背包";
    }

    @Override
    public Plugin getPlugin(){
        return this.mPlugin;
    }

    @Override
    public Collection<Inventory> getInventory(Player pPlayer){
        HashSet<Inventory> tInvs=new HashSet<>(1);
        if(pPlayer==null)
            return null;

        try{
            Object enityPlayer=NMSUtil.getNMSPlayer(pPlayer);
            if(enityPlayer==null)
                return null;

            tInvs.add(new NMSContentInventory(this,pPlayer,(Object[])MethodUtil.invokeMethod(this.method_TravellersGearAPI_getExtendedInventory,null,enityPlayer)));
        }catch(Throwable exp){
            Log.severe("获取玩家的旅行者装备背包时发生了错误",exp);
        }
        return tInvs;
    }

    /**
     * 设置玩家的旅行者装备的背包内容
     * 
     * @param pPlayer
     *            玩家
     * @param pNMSItems
     *            NMS物品数组
     */
    public void setInventoryContent(Player pPlayer,Object[] pNMSItems){
        if(pPlayer==null)
            return;

        try{
            Object enityPlayer=NMSUtil.getNMSPlayer(pPlayer);
            if(enityPlayer==null)
                return;

            MethodUtil.invokeStaticMethod(this.method_TravellersGearAPI_setExtendedInventory,new Object[]{enityPlayer,pNMSItems});

        }catch(Throwable exp){
            Log.severe("设置玩家的旅行者装备背包的内容时发生了错误",exp);
        }
    }

    class NMSContentInventory extends AInvAdapter implements CCInventory{

        private final Object[] mNMSInvContent;
        private final ItemStack[] mCBInvContent;
        private final int mInvSize;

        private IG_ModTravellersGear mModle;
        private Player mOwner;
        private boolean mChanged=false;

        public NMSContentInventory(IG_ModTravellersGear pModel,Player pOwner,Object[] pNMSItemContent){
            if(pNMSItemContent==null)
                throw new IllegalArgumentException("不允许背包内容为空");

            this.mModle=pModel;
            this.mOwner=pOwner;
            this.mCBInvContent=new ItemStack[pNMSItemContent.length];
            for(int i=0;i<pNMSItemContent.length;i++){
                Object sObj=pNMSItemContent[i];
                if(sObj!=null&&!NMSUtil.clazz_NMSItemStack.isInstance(sObj)){
                    throw new IllegalArgumentException("不是合法的NMS背包物品");
                }else{
                    this.mCBInvContent[i]=NMSUtil.getCBTItem(sObj);
                }
            }

            this.mNMSInvContent=pNMSItemContent;
            this.mInvSize=pNMSItemContent.length;
        }

        @Override
        public int getSize(){
            return this.mNMSInvContent.length;
        }

        @Override
        public ItemStack getItem(int pPos){
            pPos=pPos%this.mInvSize;
            return this.mCBInvContent[pPos]==null?null:this.mCBInvContent[pPos].clone();
        }

        @Override
        public void setItem(int pPos,ItemStack pItem){
            pPos=pPos%this.mInvSize;
            if(BukkitUtil.isValidItem(pItem)){
                this.mCBInvContent[pPos]=pItem.clone();
                this.mNMSInvContent[pPos]=NMSUtil.getNMSItem(pItem);
            }else{
                this.mCBInvContent[pPos]=null;
                this.mNMSInvContent[pPos]=null;
            }
            this.mChanged=true;
        }

        @Override
        public ItemStack[] getContents(){
            ItemStack[] tCopy=new ItemStack[this.mInvSize];
            for(int i=0;i<this.mInvSize;i++){
                tCopy[i]=this.getItem(i);
            }
            return tCopy;
        }

        @Override
        public void setContents(ItemStack[] pItems) throws IllegalArgumentException{
            if(this.getSize()<pItems.length){
                throw new IllegalArgumentException("Invalid inventory size; expected "+getSize()+" or less");
            }

            for(int i=0;i<getSize();++i){
                if(i>=pItems.length)
                    this.setItem(i,null);
                else this.setItem(i,pItems[i]);
            }
            this.mChanged=true;
        }

        @Override
        public void onOpEnd(){
            if(this.mChanged){
                this.mModle.setInventoryContent(this.mOwner,this.mNMSInvContent);
            }
        }
    }

}
