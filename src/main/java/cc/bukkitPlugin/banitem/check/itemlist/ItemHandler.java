package cc.bukkitPlugin.banitem.check.itemlist;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.check.ConfigResult;
import cc.bukkitPlugin.banitem.check.datanode.DamageData;
import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.check.datanode.NBTData;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseResult;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.banitem.util.ResultObj;
import cc.bukkitPlugin.util.Log;
import cc.bukkitPlugin.util.config.CommentedSection;
import cc.bukkitPlugin.util.plugin.manager.fileManager.AFileManager;

public class ItemHandler extends AFileManager<BanItem>{

    public static final NoCaseKey mDefaultWorld=NoCaseKey.create("/default/");

    /**配置文件中的世界物品禁用列表*/
    public final HashMap<Material,ItemData> mItems=new HashMap<>();
    /**物品管理器*/
    protected ItemManager mItemMan;
    /**世界名字*/
    protected final String mNamedWorld;
    /**世界名字*/
    protected final NoCaseKey mWorld;
    /**是不是简单物品*/
    protected boolean mSimpleItem=false;
    /**物品类型名*/
    protected String mItemType="";

    public ItemHandler(ItemManager pItemMan,NoCaseKey pWorld,String pFileName,String pVersion){
        super(pItemMan.getPlugin(),pFileName,pVersion);

        this.mItemMan=pItemMan;
        this.mWorld=pWorld;
        this.mNamedWorld=pWorld.equals(ItemHandler.mDefaultWorld)?"全局":pWorld.toString();
    }

    /**
     * 获取世界名,如果为默认世界,将返回"全局"
     */
    public String getNamedWorld(){
        return this.mNamedWorld;
    }

    /**
     * 获取世界"
     */
    public NoCaseKey getWorld(){
        return this.mWorld;
    }

    @Override
    public boolean reloadConfig(CommandSender pSender){
        if(!super.reloadConfig(pSender))
            return false;

        this.mItems.clear();
        this.mItems.putAll(this.mItemMan.loadItemFromConfig(this.mConfig,this.mSimpleItem));
        return true;
    }

    public ItemData getItemData(Material pMate){
        return this.mItems.get(pMate);
    }

    /**
     * 检查对应配置的物品是否在相应的列表中,函数中不会发送消息
     * @param pCmdParam         相应的物品配置
     * @return                  检查的结果,非null
     */
    public ConfigResult check(CommandSender pSender,AnalyseResult pCmdParam){
        ConfigResult tCmdParam=new ConfigResult();
        tCmdParam.mWorld=this.mWorld;

        ItemData tDamageList=this.mItems.get(pCmdParam.mItem);
        if(tDamageList==null)
            return tCmdParam.noItemFound(pCmdParam.mItem);
        tCmdParam.mItem=pCmdParam.mItem;
        if(pCmdParam.mDamage==null) //移除整个物品
            return tCmdParam.setFind(true);
        DamageData tDamageData=tDamageList.mDamages.get(pCmdParam.mDamage);
        if(tDamageData==null) // 找不到对应的damage
            return tCmdParam.noDamageFound(pCmdParam.mDamage);
        tCmdParam.mDamage=pCmdParam.mDamage;
        if(tDamageList.isSimpleNode())
            return tCmdParam.setFind(true);
        tCmdParam.mReason=tDamageData.getReason(); //不进行原因比较
        if(pCmdParam.mNBTLabel==null) // 不检查NBT约束
            return tCmdParam.setFind(true);
        // NBT
        ArrayList<NBTData> nbtValues=tDamageData.find(pCmdParam.mNBTLabel);
        if(nbtValues.isEmpty()) // 找不到对应的NBT标签
            return tCmdParam.noNBTLabelFound(pCmdParam.mNBTLabel);
        tCmdParam.mNBTLabel=pCmdParam.mNBTLabel;
        if(pCmdParam.mNBTValue==null) //不检查NBT值约束
            return tCmdParam.setFind(true);
        for(NBTData sData : nbtValues){
            if(sData.mNBTValue.getRawValue().equalsIgnoreCase((pCmdParam.mNBTValue))) // 找到对应的NBT值
                return tCmdParam.setFind(true);
        }
        return tCmdParam.noNBTValueFound(pCmdParam.mNBTLabel,pCmdParam.mNBTValue);

    }

    /**
     * 添加对应的物品到列表,如果已经存在,函数内会报错
     * @param pSender           谁
     * @param pCmdParam         物品配置
     * @return                  null或添加的物品配置
     */
    public ConfigResult add(CommandSender pSender,AnalyseResult pCmdParam){
        ConfigResult tCmdParam=this.check(pSender,pCmdParam);
        if(tCmdParam.mFind){
            Log.send(pSender,"&c以下配置项已经存在于 "+this.mNamedWorld+"世界 的"+this.mItemType+"配置中");
            tCmdParam.sendInfo(pSender,"&c  "+ResultObj.LINE);
            return null;
        }
        tCmdParam=new ConfigResult();
        tCmdParam.mWorld=this.mWorld;
        tCmdParam.mItem=pCmdParam.mItem;
        tCmdParam.mDamage=pCmdParam.mDamage;

        boolean creatItemSec=false,createDamageSec=false,hasError=false;
        // 物品
        ItemData tItemData=this.mItems.get(pCmdParam.mItem);
        if(tItemData==null){
            tItemData=new ItemData(pCmdParam.mItem,this.mSimpleItem);
            creatItemSec=true;
        }
        // 子id
        if(pCmdParam.mDamage==null){
            tItemData.readBaseInfo(pCmdParam);
            tItemData.writeBaseInfo(tCmdParam);
        }else{
            DamageData tDamageData=tItemData.mDamages.get(pCmdParam.mDamage);
            if(tDamageData==null){ // 查找damage插入位置
                tDamageData=new DamageData(pCmdParam.mDamage);
                createDamageSec=true;
            }
            if(!tItemData.isSimpleNode()){
                // NBT
                if(pCmdParam.mNBTLabel==null){
                    tDamageData.readBaseInfo(pCmdParam);
                    tDamageData.writeBaseInfo(tCmdParam);
                }else{ // 查找NBT标签插入位置 
                    String tNewKey=DamageData.mNBTSectionPrefix+pCmdParam.mItemName;
                    int add=1;
                    while(tDamageData.mTypeNBT.values().contains(tNewKey)){
                        tNewKey=DamageData.mNBTSectionPrefix+pCmdParam.mItemName+"_"+add++;
                    }
                    NBTData tData=new NBTData(tNewKey);
                    tData.readBaseInfo(pCmdParam);
                    tData.writeBaseInfo(tCmdParam);
                    tData.mNBTLabel=pCmdParam.mNBTLabel;
                    tCmdParam.mNBTLabel=pCmdParam.mNBTLabel;
                    if(pCmdParam.mNBTValue!=null){
                        tData.mNBTValue=pCmdParam.mNBTObjValue;
                        if(tData.mNBTValue==null)
                            hasError=true;
                        tCmdParam.mNBTValue=pCmdParam.mNBTValue;
                    }
                    if(!hasError){
                        tDamageData.add(tData);
                    }
                }
            }
            if(!hasError&&createDamageSec)
                tItemData.add(tDamageData);
        }

        if(!hasError){
            if(creatItemSec){
                this.mItems.put(tItemData.mMaterial,tItemData);
            }
            // 保存配置
            tItemData.save(pSender,this.mConfig.getOrCreateSection(pCmdParam.mItem.name()));
            this.saveConfig(pSender,false);
            this.onItemListChange(pSender);
            Log.send(pSender,"以下物品配置已经添加到 "+this.mNamedWorld+"世界 的"+this.mItemType+"中");
        }else{
            Log.send(pSender,"未知原因,以下物品配置添加失败");
        }
        tCmdParam.sendInfo(pSender);
        return tCmdParam;
    }

    /**
     * 添加对应的物品到列表,如果已经存在,函数内会报错
     * @param pSender           谁
     * @param pCmdParam         物品配置
     * @return                  null或者被移除的配置
     */
    public ConfigResult remove(CommandSender pSender,AnalyseResult pCmdParam){
        ConfigResult tCmdParam=this.check(pSender,pCmdParam);
        if(!tCmdParam.mFind){
            Log.warn(pSender,"&c未在 "+this.mNamedWorld+"世界中找到以下"+this.mItemType+"物品配置项");
            tCmdParam.sendInfo(pSender,"&c  "+ResultObj.LINE);
            return null;
        }
        tCmdParam=new ConfigResult();
        tCmdParam.mWorld=this.mWorld;
        tCmdParam.mItem=pCmdParam.mItem;

        boolean hasChange=false;
        if(pCmdParam.mDamage==null){ //移除整个Item节点
            ItemData tData=this.mItems.remove(pCmdParam.mItem);
            if(tData!=null){
                this.mConfig.remove(pCmdParam.mItem.name());
                hasChange=true;
                tData.writeBaseInfo(tCmdParam);
            }
        }else{
            tCmdParam.mDamage=pCmdParam.mDamage;
            ItemData tItemData=this.mItems.get(pCmdParam.mItem);
            CommentedSection tItemSection=this.mConfig.getOrCreateSection(pCmdParam.mItem.name());
            if(tItemData.isSimpleNode()||pCmdParam.mNBTLabel==null){ //damage是一个simple Node或 忽视NBTLabel的检查
                DamageData tData=tItemData.mDamages.remove(pCmdParam.mDamage);
                if(tData!=null){
                    hasChange=true;
                    tItemSection.remove(ItemData.mDamageSectionPrefix+pCmdParam.mDamage);
                    tData.writeBaseInfo(tCmdParam);
                }
            }else{
                DamageData tDamageData=tItemData.mDamages.get(pCmdParam.mDamage);
                tCmdParam.mNBTLabel=pCmdParam.mNBTLabel;
                tCmdParam.mReason=tDamageData.getReason();

                CommentedSection tDamageSection=tItemSection.getOrCreateSection(ItemData.mDamageSectionPrefix+pCmdParam.mDamage);
                if(pCmdParam.mNBTValue==null){ // 移除所有带此NBT标签的节点
                    Collection<NBTData> tRemovedDatas=tDamageData.remove(pCmdParam.mNBTLabel);
                    if(!tRemovedDatas.isEmpty()){
                        hasChange=true;
                        for(NBTData sData : tRemovedDatas){
                            tDamageSection.remove(sData.mSectionName);
                        }
                    }
                }else{
                    tCmdParam.mNBTValue=pCmdParam.mNBTValue;
                    NBTData tData=tDamageData.removeRaw(pCmdParam.mNBTLabel,pCmdParam.mNBTValue);
                    if(tData!=null){
                        hasChange=true;
                        tDamageSection.remove(tData.mSectionName);
                        tData.writeBaseInfo(tCmdParam);
                    }
                }
                if(hasChange&&tDamageData.mTypeNBT.isEmpty()){
                    tItemData.mDamages.remove(pCmdParam.mDamage);
                    tItemSection.remove(ItemData.mDamageSectionPrefix+pCmdParam.mDamage);
                }
            }
            if(hasChange&&tItemData.mDamages.isEmpty()){
                this.mItems.remove(pCmdParam.mItem);
                this.mConfig.remove(pCmdParam.mItem.name());
            }
        }

        if(hasChange){
            this.saveConfig(pSender,false);
            this.onItemListChange(pSender);
            Log.send(pSender,"已经从"+this.mNamedWorld+"世界中移除以下"+this.mItemType+"配置");
        }else{
            Log.send(pSender,"未知原因,世界 "+this.mNamedWorld+" 中以下"+this.mItemType+"配置移除失败");
        }
        tCmdParam.sendInfo(pSender);
        return tCmdParam;
    }

    /**
     * 保存配置,不重写物品配置到配置管理器
     * @param pSender           请求发起者
     * @return                  文件保存是否成功
     */
    @Override
    public boolean saveConfig(CommandSender pSender){
        return saveConfig(pSender,false);
    }

    /**
     * 保存配置
     * @param pSender           请求发起者
     * @param pRewriteConfig    是否将物品配置重新写入配置管理器中
     * @return                  文件保存是否成功
     */
    public boolean saveConfig(CommandSender pSender,boolean pRewriteConfig){
        if(pRewriteConfig){
            this.mItemMan.saveItemToConfig(this.mConfig,this.mItems);
        }
        return super.saveConfig(pSender);
    }

    public void onItemListChange(CommandSender pSender){}

}
