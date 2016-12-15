package cc.bukkitPlugin.banitem.api.invGettor.model;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.invGettor.CCInventory;
import cc.bukkitPlugin.banitem.api.invGettor.IInvGettor;
import cc.bukkitPlugin.util.CCBukkit;
import cc.bukkitPlugin.util.ClassUtil;
import cc.bukkitPlugin.util.Log;
import cc.bukkitPlugin.util.NMSUtil;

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
            Class<?> tClazz=Class.forName("travellersgear.api.TravellersGearAPI");
            this.method_TravellersGearAPI_getExtendedInventory=ClassUtil.getMethodIgnoreArg(tClazz,"getExtendedInventory").get(0);
            this.method_TravellersGearAPI_setExtendedInventory=ClassUtil.getMethodIgnoreArg(tClazz,"setExtendedInventory").get(0);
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
            Object enityPlayer=ClassUtil.invokeMethod(pPlayer,NMSUtil.method_CraftPlayer_getHandle);
            if(enityPlayer==null)
                return null;

            tInvs.add(new NMSContentInventory(this,pPlayer,(Object[])ClassUtil.invokeStaticMethod(this.method_TravellersGearAPI_getExtendedInventory,enityPlayer)));
        }catch(Throwable exp){
            Log.severe("获取玩家的旅行者装备背包时发生了错误",exp);
        }
        return tInvs;
    }

    /**
     * 设置玩家的旅行者装备的背包内容
     * @param pPlayer   玩家
     * @param pNMSItems NMS物品数组
     */
    public void setInventoryContent(Player pPlayer,Object[] pNMSItems){
        if(pPlayer==null)
            return;

        try{
            Object enityPlayer=ClassUtil.invokeMethod(pPlayer,NMSUtil.method_CraftPlayer_getHandle);
            if(enityPlayer==null)
                return;

            ClassUtil.invokeStaticMethod(this.method_TravellersGearAPI_setExtendedInventory,new Object[]{enityPlayer,pNMSItems});

        }catch(Throwable exp){
            Log.severe("设置玩家的旅行者装备背包的内容时发生了错误",exp);
        }
    }

    class NMSContentInventory implements CCInventory,Inventory{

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
            if(CCBukkit.isValidItem(pItem)){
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

        @Override
        public int getMaxStackSize(){
            throw new UnsupportedOperationException();
        }

        @Override
        public void setMaxStackSize(int paramInt){
            throw new UnsupportedOperationException();
        }

        @Override
        public String getName(){
            throw new UnsupportedOperationException();
        }

        @Override
        public HashMap<Integer,ItemStack> addItem(ItemStack...pItems) throws IllegalArgumentException{
            throw new UnsupportedOperationException();
        }

        @Override
        public HashMap<Integer,ItemStack> removeItem(ItemStack...paramArrayOfItemStack) throws IllegalArgumentException{
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean contains(int paramInt){
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean contains(Material paramMaterial) throws IllegalArgumentException{
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean contains(ItemStack paramItemStack){
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean contains(int paramInt1,int paramInt2){
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean contains(Material paramMaterial,int paramInt) throws IllegalArgumentException{
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean contains(ItemStack paramItemStack,int paramInt){
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean containsAtLeast(ItemStack paramItemStack,int paramInt){
            throw new UnsupportedOperationException();
        }

        @Override
        public HashMap<Integer,? extends ItemStack> all(int paramInt){
            throw new UnsupportedOperationException();
        }

        @Override
        public HashMap<Integer,? extends ItemStack> all(Material paramMaterial) throws IllegalArgumentException{
            throw new UnsupportedOperationException();
        }

        @Override
        public HashMap<Integer,? extends ItemStack> all(ItemStack paramItemStack){
            throw new UnsupportedOperationException();
        }

        @Override
        public int first(int paramInt){
            throw new UnsupportedOperationException();
        }

        @Override
        public int first(Material paramMaterial) throws IllegalArgumentException{
            throw new UnsupportedOperationException();
        }

        @Override
        public int first(ItemStack paramItemStack){
            throw new UnsupportedOperationException();
        }

        @Override
        public int firstEmpty(){
            throw new UnsupportedOperationException();
        }

        @Override
        public void remove(int paramInt){
            throw new UnsupportedOperationException();
        }

        @Override
        public void remove(Material paramMaterial) throws IllegalArgumentException{
            throw new UnsupportedOperationException();
        }

        @Override
        public void remove(ItemStack paramItemStack){
            throw new UnsupportedOperationException();
        }

        @Override
        public void clear(int paramInt){
            throw new UnsupportedOperationException();
        }

        @Override
        public void clear(){
            throw new UnsupportedOperationException();
        }

        @Override
        public List<HumanEntity> getViewers(){
            throw new UnsupportedOperationException();
        }

        @Override
        public String getTitle(){
            throw new UnsupportedOperationException();
        }

        @Override
        public InventoryType getType(){
            throw new UnsupportedOperationException();
        }

        @Override
        public InventoryHolder getHolder(){
            throw new UnsupportedOperationException();
        }

        @Override
        public ListIterator<ItemStack> iterator(){
            throw new UnsupportedOperationException();
        }

        @Override
        public ListIterator<ItemStack> iterator(int paramInt){
            throw new UnsupportedOperationException();
        }

        @Override
        public ItemStack[] getStorageContents(){
            throw new UnsupportedOperationException();
        }

        @Override
        public void setStorageContents(ItemStack[] items) throws IllegalArgumentException{
            throw new UnsupportedOperationException();
        }

        @Override
        public Location getLocation(){
            throw new UnsupportedOperationException();
        }

    }

}
