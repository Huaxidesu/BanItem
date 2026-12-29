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
import cc.bukkitPlugin.banitem.check.nbtvalue.WrapNBTValue;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseResult;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.banitem.util.ResultObj;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.AFileManager;
import cc.commons.commentedyaml.CommentedSection;

public abstract class ItemHandler extends AFileManager<BanItem>{

    public static final NoCaseKey mDefaultWorld=NoCaseKey.create("/default/");

    /** 配置文件中的世界物品禁用列表 */
    public final HashMap<Material,ItemData> mItems=new HashMap<>();
    /** 物品管理器 */
    protected ItemManager mItemMan;
    /** 是不是简单物品 */
    protected boolean mSimpleItem=false;
    
    public ItemHandler(ItemManager pItemMan,NoCaseKey pWorld,String pFileName,String pVersion){
        super(pItemMan.getPlugin(),pFileName,pVersion);

        this.mItemMan=pItemMan;
    }

    /** 获取此物品列表的名字 */
    public abstract String getCategoryDesc();

    @Override
    public boolean reloadConfig(CommandSender pSender){
        if(!super.reloadConfig(pSender))
            return false;

        this.checkUpdate();
        this.mItems.clear();
        this.mItems.putAll(this.mItemMan.loadItemFromConfig(this.mConfig,this.mSimpleItem));
        this.saveConfig(pSender,false);
        return true;
    }

    public ItemData getItemData(Material pMate){
        return this.mItems.get(pMate);
    }

    /**
     * 检查对应配置的物品是否在相应的列表中,函数中不会发送消息
     * 
     * @param pCmdParam
     *            相应的物品配置
     * @return 检查的结果,非null
     */
    public ConfigResult check(CommandSender pSender,AnalyseResult pCmdParam){
        ConfigResult tCfgResult=new ConfigResult(this.mSimpleItem);

        // Item
        ItemData tItemData=this.mItems.get(pCmdParam.mItem);
        tCfgResult.mModifiedData=new ItemData(pCmdParam.mItem,this.mSimpleItem);
        if(tItemData==null)
            return tCfgResult.noItemFound(pCmdParam.mItem);

        // Damage
        if(pCmdParam.mDamage==null) //移除整个物品
            return tCfgResult.setFind(true);
        DamageData tDamageData=tItemData.mDamages.get(pCmdParam.mDamage);
        DamageData tFoundDData=new DamageData(pCmdParam.mDamage);
        tCfgResult.mModifiedData.mDamages.put(tFoundDData.mValue,tFoundDData);
        if(tDamageData==null) // 找不到对应的damage
            return tCfgResult.noDamageFound(pCmdParam.mDamage);
        if(this.mSimpleItem)
            return tCfgResult.setFind(true);

        // NBT-Label
        if(pCmdParam.mNBTLabel==null) // 不检查NBT约束
            return tCfgResult.setFind(true);
        NBTData tFoundNData=new NBTData(DamageData.mNBTSectionPrefix+"???");
        tFoundNData.setRawNBTLabel(pCmdParam.mNBTLabel);
        tFoundDData.mTypeNBT.put(tFoundNData,tFoundNData.mSectionName);
        ArrayList<NBTData> nbtValues=tDamageData.find(pCmdParam.mNBTLabel);
        if(nbtValues.isEmpty()) // 找不到对应的NBT标签
            return tCfgResult.noNBTLabelFound(pCmdParam.mNBTLabel);
        // NBT-Value
        if(pCmdParam.mNBTValue==null){ //不检查NBT值约束
            tFoundNData.mSectionName=nbtValues.get(0).mSectionName;
            return tCfgResult.setFind(true);
        }
        tFoundNData.mNBTValue=new WrapNBTValue(pCmdParam.mNBTValue);
        for(NBTData sData : nbtValues){
            if(sData.mNBTValue.getRawValue().equalsIgnoreCase((pCmdParam.mNBTValue))){ // 找到对应的NBT值
                tFoundNData.mSectionName=sData.mSectionName;
                return tCfgResult.setFind(true);
            }
        }
        return tCfgResult.noNBTValueFound(pCmdParam.mNBTLabel,pCmdParam.mNBTValue);

    }

    /**
     * 添加对应的物品到列表,如果已经存在,函数内会报错
     * 
     * @param pSender
     *            谁
     * @param pCmdParam
     *            物品配置
     * @return null或添加的物品配置
     */
    public ConfigResult add(CommandSender pSender,AnalyseResult pCmdParam){
        ConfigResult tCfgResult=this.check(pSender,pCmdParam);
        if(tCfgResult.mFind){
            Log.send(pSender,"§c以下配置项已经存在于 "+this.getCategoryDesc()+" 的配置中");
            tCfgResult.sendInfo(pSender,"§c  "+ResultObj.LINE);
            return null;
        }
        tCfgResult=new ConfigResult(this.mSimpleItem);
        boolean creatItemSec=false,createDamageSec=false,hasError=false;
        String tErrorMsg=null;

        // 物品
        ItemData tItemData=this.mItems.get(pCmdParam.mItem);
        tCfgResult.mModifiedData=new ItemData(pCmdParam.mItem,this.mSimpleItem);
        if(tItemData==null){
            tItemData=new ItemData(pCmdParam.mItem,this.mSimpleItem);
            creatItemSec=true;
        }else{
            tItemData.writeBaseInfo(tCfgResult.mModifiedData);
        }
        CommentedSection tSection=this.mConfig.getOrCreateSection(tItemData.mMaterial.name());
        // 子id
        if(pCmdParam.mDamage==null){
            if(!mSimpleItem){
                if(creatItemSec)
                    tItemData.readBaseInfo(pCmdParam);
                tItemData.applyDefault();
                tItemData.writeBaseInfo(tCfgResult.mModifiedData);
            }
        }else{
            if(!mSimpleItem)
                tItemData.writeBaseInfo(tCfgResult.mModifiedData);
            DamageData tDamageData=tItemData.mDamages.get(pCmdParam.mDamage);
            DamageData tEditDData=new DamageData(pCmdParam.mDamage);
            tCfgResult.mModifiedData.mDamages.put(tEditDData.mValue,tEditDData);
            if(tDamageData==null){ // 查找damage插入位置
                tDamageData=new DamageData(pCmdParam.mDamage);
                createDamageSec=true;
                if(creatItemSec)
                    tItemData.save(null,tSection);

                if(mSimpleItem){
                    tSection.set(ItemData.mDamageSectionPrefix+pCmdParam.mDamage,pCmdParam.mItemName);
                }else{
                    tSection.getOrCreateSection(ItemData.mDamageSectionPrefix+pCmdParam.mDamage);
                    // tDamageSec.set(ItemData.SEC_NAME,StringUtil.fixToPrintable(pCmdParam.mItemName));
                }
            }

            if(!mSimpleItem){
                // NBT
                if(pCmdParam.mNBTLabel==null){
                    if(createDamageSec)
                        tDamageData.readBaseInfo(pCmdParam);
                    tDamageData.writeBaseInfo(tEditDData);
                }else{ // 查找NBT标签插入位置 
                    String tNewKey=DamageData.mNBTSectionPrefix+pCmdParam.mItemName;
                    int add=1;
                    while(tDamageData.mTypeNBT.values().contains(tNewKey)){
                        tNewKey=DamageData.mNBTSectionPrefix+pCmdParam.mItemName+"_"+add++;
                    }
                    NBTData tData=new NBTData(tNewKey);
                    tData.readBaseInfo(pCmdParam);
                    tData.setRawNBTLabel(pCmdParam.mNBTLabel);
                    if(pCmdParam.mNBTValue!=null){
                        tData.mNBTValue=pCmdParam.mNBTObjValue;
                        tData.mDefNBTValue=pCmdParam.mDefNBTValue;
                        if(tData.mNBTValue==null){
                            hasError=true;
                            tErrorMsg="NBT值编译不通过";
                        }
                    }
                    if(!hasError){
                        tDamageData.add(tData);
                        tEditDData.add(tData.clone());
                    }
                }
            }
            if(!hasError&&createDamageSec)
                tItemData.add(tDamageData);
        }

        if(!hasError){
            if(creatItemSec)
                this.mItems.put(tItemData.mMaterial,tItemData);

            // 保存配置
            tItemData.save(pSender,tSection);
            this.saveConfig(pSender,false);
            this.onItemListChange(pSender);
            Log.send(pSender,"以下物品配置已经添加到 "+this.getCategoryDesc()+" 的配置中");
        }else{
            Log.send(pSender,"以下物品配置由于 \""+tErrorMsg+"\" 添加失败");
        }
        tCfgResult.sendInfo(pSender);
        return tCfgResult;
    }

    /**
     * 添加对应的物品到列表,如果已经存在,函数内会报错
     * 
     * @param pSender
     *            谁
     * @param pCmdParam
     *            物品配置
     * @return null或者被移除的配置
     */
    public ConfigResult remove(CommandSender pSender,AnalyseResult pCmdParam){
        ConfigResult tCfgResult=this.check(pSender,pCmdParam);
        if(!tCfgResult.mFind){
            Log.send(pSender,"§c未在 "+this.getCategoryDesc()+" 中找到以下配置项");
            tCfgResult.sendInfo(pSender,"§c  "+ResultObj.LINE);
            Log.send(pSender,tCfgResult.mUnFitReason);
            return null;
        }
        tCfgResult=new ConfigResult(this.mSimpleItem);
        tCfgResult.mModifiedData=null;

        boolean hasChange=false;
        if(pCmdParam.mDamage==null){ //移除整个Item节点
            tCfgResult.mModifiedData=this.mItems.remove(pCmdParam.mItem);
            if(tCfgResult.mModifiedData!=null){
                this.mConfig.remove(pCmdParam.mItem.name());
                hasChange=true;
            }
        }else{
            ItemData tItemData=this.mItems.get(pCmdParam.mItem);
            tCfgResult.mModifiedData=new ItemData(tItemData.mMaterial,this.mSimpleItem);
            tItemData.writeBaseInfo(tCfgResult.mModifiedData);

            CommentedSection tItemSection=this.mConfig.getOrCreateSection(pCmdParam.mItem.name());
            if(tItemData.isSimpleNode()||pCmdParam.mNBTLabel==null){ //damage是一个simple Node或 忽视NBTLabel的检查
                DamageData tData=tItemData.mDamages.remove(pCmdParam.mDamage);
                if(tData!=null){
                    hasChange=true;
                    tItemSection.remove(ItemData.mDamageSectionPrefix+pCmdParam.mDamage);
                    tCfgResult.mModifiedData.mDamages.put(tData.mValue,tData);
                }
            }else{
                DamageData tDamageData=tItemData.mDamages.get(pCmdParam.mDamage);
                DamageData tEditDamage=new DamageData(tDamageData.mValue);
                tDamageData.writeBaseInfo(tEditDamage);
                tCfgResult.mModifiedData.mDamages.put(tEditDamage.mValue,tEditDamage);

                CommentedSection tDamageSection=tItemSection.getOrCreateSection(ItemData.mDamageSectionPrefix+pCmdParam.mDamage);
                if(pCmdParam.mNBTValue==null){ // 移除所有带此NBT标签的节点
                    Collection<NBTData> tRemovedDatas=tDamageData.remove(pCmdParam.mNBTLabel);
                    if(!tRemovedDatas.isEmpty()){
                        hasChange=true;
                        for(NBTData sData : tRemovedDatas){
                            tDamageSection.remove(sData.mSectionName);
                            tEditDamage.mTypeNBT.put(sData,sData.mSectionName);
                        }
                    }
                }else{
                    NBTData tData=tDamageData.removeRaw(pCmdParam.mNBTLabel,pCmdParam.mNBTValue);
                    if(tData!=null){
                        hasChange=true;
                        tDamageSection.remove(tData.mSectionName);
                        tEditDamage.mTypeNBT.put(tData,tData.mSectionName);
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
            Log.send(pSender,"已经从 "+this.getCategoryDesc()+" 中移除以下配置");
        }else{
            Log.send(pSender,this.getCategoryDesc()+"的配置未发生任何变化,以下配置移除失败");
        }
        tCfgResult.sendInfo(pSender);
        return tCfgResult;
    }

    /**
     * 保存配置,不重写物品配置到配置管理器
     * 
     * @param pSender
     *            请求发起者
     * @return 文件保存是否成功
     */
    @Override
    public boolean saveConfig(CommandSender pSender){
        return saveConfig(pSender,false);
    }

    /**
     * 保存配置
     * 
     * @param pSender
     *            请求发起者
     * @param pRewriteConfig
     *            是否将物品配置重新写入配置管理器中
     * @return 文件保存是否成功
     */
    public boolean saveConfig(CommandSender pSender,boolean pRewriteConfig){
        if(pRewriteConfig){
            this.mItemMan.saveItemToConfig(this.mConfig,this.mItems);
        }
        return super.saveConfig(pSender);
    }

    /**
     * 从内存缓存及原始配置树中移除一个物品材料的全部禁用规则。
     * <p>
     * 只修改内存，不写入磁盘；调用方应在成功后保存配置，保存失败时重新载入配置以回滚。
     * </p>
     *
     * @param pMaterial 要解除禁用的材料
     * @return 原先的规则；材料不在本列表中时为 null
     */
    public ItemData removeItemEntry(Material pMaterial){
        if(pMaterial==null)
            return null;
        ItemData tRemoved=this.mItems.remove(pMaterial);
        if(tRemoved!=null)
            this.mConfig.remove(pMaterial.name());
        return tRemoved;
    }

    public void onItemListChange(CommandSender pSender){}

}
