package cc.bukkitPlugin.banitem.check;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.banitem.api.invGettor.CCInventory;
import cc.bukkitPlugin.banitem.api.invGettor.InvGettorManager;
import cc.bukkitPlugin.banitem.check.datanode.DamageData;
import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.check.datanode.NBTData;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.check.nbtget.ANBTGettor;
import cc.bukkitPlugin.banitem.check.nbtget.NBTGettorBlock;
import cc.bukkitPlugin.banitem.check.nbtget.NBTGettorDirect;
import cc.bukkitPlugin.banitem.check.nbtget.NBTGettorItem;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.manager.PermissionMan;
import cc.bukkitPlugin.banitem.util.BINMSUtil;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.util.CCBukkit;
import cc.bukkitPlugin.util.ClassUtil;
import cc.bukkitPlugin.util.Function;
import cc.bukkitPlugin.util.Log;
import cc.bukkitPlugin.util.StringUtil;
import cc.bukkitPlugin.util.config.CommentedYamlConfig;
import cc.bukkitPlugin.util.nbt.NBTUtil;
import cc.bukkitPlugin.util.plugin.manager.AManager;
import cc.bukkitPlugin.util.plugin.manager.fileManager.IConfigModel;

public class ItemCheck extends AManager<BanItem> implements IConfigModel{

    private static final HashSet<String> mIdKeys=new HashSet<>(Function.asList(new String[]{"id","type"}));
    private static final HashSet<String> mDamageKeys=new HashSet<>(Function.asList(new String[]{"damage","meta"}));

    private boolean mCheckBanItemInBlockNBT=true;
    private boolean mRemoveItemFromNBT=true;
    @Deprecated
    private ItemManager mItemManager;
    @Deprecated
    private PermissionMan mPermissionMan;

    /**
     * 根据字符串获取材料类型
     * 
     * @param value
     *            字符串
     * @return 肯定不为null
     */
    private static Material getMaterial(String value){
        value=value.toUpperCase();
        if(value.startsWith("MINECRAFT:")){
            value=value.substring(10);
        }else{
            value=value.replace(':','_');
        }
        Material material=Material.getMaterial(value);
        if(material==null)
            return Material.AIR;
        return material;
    }

    public ItemCheck(BanItem pPlugin){
        super(pPlugin);
        this.mPlugin.getConfigManager().registerConfigModel(this);
    }

    @Override
    public void addDefaults(CommentedYamlConfig pConfig){
        pConfig.addDefault("BanItem.RemoveItemFromNBT",false,"是否从NBT中移除设置了没收的物品");
        pConfig.addDefault("BanItem.CheckBanItemInBlockNBT",true,"是否在方块的NBT中搜索禁用物品(检查inv权限)");
    }

    @Override
    public void setConfig(CommandSender pSender,CommentedYamlConfig pConfig){
        this.mRemoveItemFromNBT=pConfig.getBoolean("BanItem.RemoveItemFromNBT",this.mRemoveItemFromNBT);
        this.mCheckBanItemInBlockNBT=pConfig.getBoolean("BanItem.CheckBanItemInBlockNBT",true);

        Log.info(pSender,">从NBT中移除要没收的物品: "+this.mRemoveItemFromNBT);
        Log.info(pSender,">在方块NBT中检查禁用物品: "+this.mCheckBanItemInBlockNBT);
    }

    private PermissionMan getPermissionMan(){
        if(this.mPermissionMan==null){
            this.mPermissionMan=this.mPlugin.getManager(PermissionMan.class);
        }
        return this.mPermissionMan;
    }

    public ItemManager getItemManager(){
        if(this.mItemManager==null){
            this.mItemManager=this.mPlugin.getManager(ItemManager.class);
        }
        return this.mItemManager;
    }

    private CheckResult checkItem(Player pPlayer,ItemData tItemData,Collection<Integer> pDamages,Flag[] pFlags,ANBTGettor pNBTGettor){
        if(tItemData==null||Function.isEmpty(pDamages))
            return CheckResult.notFind();

        if(tItemData.mDamages.isEmpty()){
            if(tItemData.hasMatchedFlagsPermission(pPlayer,tItemData.mMaterial,null,pFlags)){
                return CheckResult.notFind();
            }
            return CheckResult.find(tItemData);
        }
        HashSet<DamageData> tChecked=new HashSet<>();
        DamageData tDamageData;
        for(int sCheckDamage : pDamages){
            tDamageData=tItemData.getByDamage(sCheckDamage);
            if(tDamageData!=null&&tChecked.add(tDamageData)){
                if(tDamageData.mTypeNBT.isEmpty()){
                    if(!tDamageData.hasMatchedFlagsPermission(pPlayer,tItemData.mMaterial,sCheckDamage,pFlags)){
                        return CheckResult.find(tDamageData);
                    }
                }else{
                    Map<String,Object> tNBTContents=NBTUtil.getNBTTagMapFromTag(pNBTGettor.getNBT());
                    if(tNBTContents==null||tNBTContents.isEmpty())
                        continue;

                    for(NBTData sData : tDamageData.mTypeNBT.keySet()){
                        if(sData.existAnyOneFlag(pFlags)){
                            Object nbtValue=tNBTContents.get(sData.mNBTLabel);
                            if(nbtValue==null)
                                continue;
                            if(sData.match(NBTUtil.getNBTBaseValue(nbtValue))&&!sData.hasMatchedFlagsPermission(pPlayer,tItemData.mMaterial,sCheckDamage,pFlags)){
                                return CheckResult.find(sData);
                            }
                        }
                    }
                }
            }
        }
        return CheckResult.notFind();
    }

    /**
     * 检查指定的物品是否与指定的列表中的至少一项配置匹配
     * <p>
     * 如果找到物品,会同时检查玩家是否有忽略的权限<br>
     * 检查结果存放在{@link CheckResult#mFind}中<br>
     * 检查到的禁用配置存放在{@link CheckResult#mCheckedData}中<br>
     * </p>
     * 
     * @param pItem
     *            检查的物品,可以为null
     * @param pWorldItems
     *            禁用的物品列表
     * @param pFlags
     *            检查的权限
     * @return 检查结果
     */
    public CheckResult checkExist(Player pPlayer,Material pMate,int pDamage,ANBTGettor pNBTGettor,WorldItemList pWorldItems,Flag...pFlags){
        return checkItem(pPlayer,pWorldItems.getItemData(pMate),Function.asList(new Integer[]{pDamage}),pFlags,pNBTGettor);
    }

    /**
     * 检查指定的物品是否与指定的列表中的至少一项配置匹配
     * <p>
     * 如果找到物品,会同时检查玩家是否有忽略的权限<br>
     * 检查结果存放在{@link CheckResult#mFind}中<br>
     * 检查到的禁用配置存放在{@link CheckResult#mCheckedData}中<br>
     * </p>
     * 
     * @param pItem
     *            检查的物品,可以为null
     * @param pWorldItems
     *            禁用的物品列表
     * @param pFlags
     *            检查的权限
     * @return 检查结果
     */
    public CheckResult checkExist(Player pPlayer,ItemStack pItem,WorldItemList pWorldItems,Flag...pFlags){
        if(!CCBukkit.isValidItem(pItem))
            return CheckResult.notFind();

        return checkExist(pPlayer,pItem.getType(),pItem.getDurability(),new NBTGettorItem(pItem),pWorldItems,pFlags);
    }

    /**
     * 检查指定物品NBT中的物品是否与指定的列表中的至少一项配置匹配
     * <p>
     * 如果找到物品,会同时检查玩家是否有忽略的权限<br>
     * 检查结果存放在{@link CheckResult#mFind}中<br>
     * 检查到的禁用配置存放在{@link CheckResult#mCheckedData}中<br>
     * </p>
     * 
     * @param pItem
     *            检查的物品,可以为null
     * @param pWorldItems
     *            禁用的物品列表
     * @param pFlags
     *            检查的权限
     * @return 检查结果
     */
    public CheckResult checkExistInNBT(Player pPlayer,ItemStack pItem,WorldItemList pWorldItems,Flag...pFlags){
        if(!CCBukkit.isValidItem(pItem)||Function.isEmpty(pFlags))
            return CheckResult.notFind();

        if(this.getItemManager().shouldCheckNBT(pItem.getType(),pItem.getDurability())){
            Object tNMSItem=BINMSUtil.getNMSItem(pItem);
            Object tNBTTag;
            if(tNMSItem!=null&&(tNBTTag=ClassUtil.getFieldValue(tNMSItem,BINMSUtil.field_NMSItemStack_tag))!=null){
                CheckResult tCheckResult=this.isListItemInNBT(pPlayer,tNBTTag,0,pWorldItems,pFlags);
                if(tCheckResult.mFind){
                    if(tCheckResult.mCheckedData.isConfiscate()&&this.isRemoveItemFromNBT()){
                        ClassUtil.setFieldValue(tNMSItem,BINMSUtil.field_NMSItemStack_tag,tNBTTag);
                        tCheckResult.mHandledItem=(ItemStack)ClassUtil.invokeMethod(BINMSUtil.method_CraftItemStack_asCraftMirror,null,tNMSItem);
                    }
                    return tCheckResult;
                }
            }
        }
        return CheckResult.notFind(); // 不存在对应的damage
    }

    /**
     * 检查指定的方块是否与指定的列表中的至少一项配置匹配
     * <p>
     * 如果找到物品,会同时检查玩家是否有忽略的权限<br>
     * 检查结果存放在{@link CheckResult#mFind}中<br>
     * 检查到的禁用配置存放在{@link CheckResult#mCheckedData}中<br>
     * </p>
     * 
     * @param pBlock
     *            检查的方块,可以为null
     * @param pWorldItems
     *            禁用的物品列表
     * @param pFlags
     *            检查的权限
     * @return 检查结果
     */
    public CheckResult checkExist(Player pPlayer,Block pBlock,WorldItemList pWorldItems,Flag...pFlags){
        if(!CCBukkit.isValidBlock(pBlock)||Function.isEmpty(pFlags))
            return CheckResult.notFind();

        return checkExist(pPlayer,pBlock.getType(),pBlock.getData(),new NBTGettorBlock(pBlock),pWorldItems,pFlags);
    }

    public boolean isFullFlagAndConfiscateBlock(Block pBlock,ItemData pItemData){
        if(pItemData==null)
            return false;
        if(pItemData.mDamages.isEmpty())
            return pItemData.isConfiscate()&&pItemData.getFlagValue()==Flag.getFullFlagValue();

        Object tNBTTag=null;
        boolean tGetNBT=false;
        for(int sCheckDamage : new int[]{-1,pBlock.getData()}){
            DamageData tDamageData=pItemData.mDamages.get(sCheckDamage);
            if(tDamageData!=null){
                if(tDamageData.mTypeNBT.isEmpty()){
                    if(tDamageData.isConfiscate()&&tDamageData.getFlagValue()==Flag.getFullFlagValue()){
                        return true;
                    }
                }else{
                    if(!tGetNBT){
                        tGetNBT=true;
                        tNBTTag=BINMSUtil.getNBTTagCompound(pBlock);
                    }

                    Map<String,Object> tNBTContents=NBTUtil.getNBTTagMapFromTag(tNBTTag);
                    if(tNBTContents==null||tNBTContents.isEmpty())
                        continue;

                    for(NBTData sData : tDamageData.mTypeNBT.keySet()){
                        if(sData.isConfiscate()&&sData.getFlagValue()==Flag.getFullFlagValue()){
                            Object nbtValue=tNBTContents.get(sData.mNBTLabel);
                            if(nbtValue==null)
                                continue;
                            if(sData.match(NBTUtil.getNBTBaseValue(nbtValue))){
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    /**
     * 检查指定的方块NBT中的物品是否与指定的列表中的至少一项配置匹配
     * <p>
     * 如果找到物品,会同时检查玩家是否有忽略的权限<br>
     * 检查结果存放在{@link CheckResult#mFind}中<br>
     * 检查到的禁用配置存放在{@link CheckResult#mCheckedData}中<br>
     * </p>
     * 
     * @param pBlock
     *            检查的方块,可以为null
     * @param pWorldItems
     *            禁用的物品列表
     * @param pFlags
     *            检查的权限
     * @return 检查结果
     */
    public CheckResult checkExistInNBT(Player pPlayer,Block pBlock,WorldItemList pWorldItems,Flag...pFlags){
        if(!this.mCheckBanItemInBlockNBT||!CCBukkit.isValidBlock(pBlock)||Function.isEmpty(pFlags))
            return CheckResult.notFind();

        if(this.getItemManager().shouldCheckNBT(pBlock.getType(),pBlock.getData())){
            Object tNMSTileEntity=BINMSUtil.getTileEntity(pBlock);
            Object tNBTTag=null;
            if(tNMSTileEntity!=null&&(tNBTTag=BINMSUtil.getTileEntityNBT(tNMSTileEntity,true))!=null){
                CheckResult tCheckResult=isListItemInNBT(pPlayer,tNBTTag,0,pWorldItems,pFlags);
                if(tCheckResult.mFind){
                    if(tCheckResult.mCheckedData.isConfiscate()&&this.isRemoveItemFromNBT()){
                        ClassUtil.invokeMethod(BINMSUtil.method_NMSTileEntity_readFromNBT,tNMSTileEntity,tNBTTag);
                    }
                    return tCheckResult;
                }
            }
        }
        return CheckResult.notFind();
    }

    /**
     * 检查玩家的所有背包物品的{@link Flag#INV}权限
     * <p>
     * 此函数会检查玩家是否有权跳过该检查
     * </p>
     * 
     * @param pPlayer
     *            被检查的玩家
     * @param pSender
     *            发送检查消息给谁,如果为null,发送给控制台
     */
    synchronized public void checkPlayerInv(Player pPlayer,CommandSender pSender){
        if(pPlayer==null||!pPlayer.isOnline())
            return;
        if(this.getPermissionMan().hasHighPermission(pPlayer,Flag.INV)){
            Log.send(pSender,"玩家 "+pPlayer.getName()+" 拥有免检查权限,跳过检查背包");
            return;
        }

        Collection<Inventory> tCheckInvs=InvGettorManager.getAllInv(pPlayer);
        tCheckInvs.add(pPlayer.getInventory()); // 玩家背包
        int checkedCount=0,confiscateCount=0;
        WorldItemList tWorldItems=this.getItemManager().getWorldTypeItem(NoCaseKey.create(pPlayer.getWorld().getName()));
        CheckResult tCheckResult;
        for(Inventory sInv : tCheckInvs){
            int tInvSize=sInv.getSize();
            if(sInv instanceof PlayerInventory)
                tInvSize+=4;
            boolean tInvChanged=false;
            for(int i=0;i<tInvSize;i++){
                ItemStack sItem=sInv.getItem(i);
                if(!CCBukkit.isValidItem(sItem))
                    continue;

                boolean tThisItemChanged=false;
                if((tCheckResult=this.checkExist(pPlayer,sItem,tWorldItems,Flag.INV)).mFind){
                    if(tCheckResult.mCheckedData.isConfiscate()){
                        sInv.setItem(i,null);
                        confiscateCount++;
                        tThisItemChanged=true;
                        tInvChanged=true;
                    }
                }else if((tCheckResult=this.checkExistInNBT(pPlayer,sItem,tWorldItems,Flag.INV)).mFind){
                    if(tCheckResult.mCheckedData.isConfiscate()){
                        if(this.isRemoveItemFromNBT()){
                            sInv.setItem(i,tCheckResult.mHandledItem);
                        }else{
                            sInv.setItem(i,null);
                        }
                        confiscateCount++;
                        tThisItemChanged=true;
                        tInvChanged=true;
                    }
                }else continue;

                checkedCount++;
                if(tThisItemChanged){
                    Log.send(pPlayer,tCheckResult.mCheckedData.getReason());
                }
            }
            if(tInvChanged&&sInv instanceof CCInventory){
                ((CCInventory)sInv).onOpEnd();
            }
        }
        Log.info(pSender,"检查了玩家 "+pPlayer.getName()+" 的 "+tCheckInvs.size()+" 个背包");
        if(checkedCount!=0||confiscateCount!=0){
            Log.send(pSender,"发现禁用物品 "+checkedCount+" 件,没收了 "+confiscateCount+" 件");
        }else{
            Log.send(pSender,"未发现任何禁用物品");
        }
    }

    /** 是不是物品Id的NBT key */
    private boolean isKeyOfId(String pKey){
        if(StringUtil.isEmpty(pKey))
            return false;
        return ItemCheck.mIdKeys.contains(pKey.toLowerCase());
    }

    private boolean isKeyOfDamage(String pKey){
        if(StringUtil.isEmpty(pKey))
            return false;
        return ItemCheck.mDamageKeys.contains(pKey.toLowerCase());
    }

    public boolean isRemoveItemFromNBT(){
        return this.mRemoveItemFromNBT;
    }

    /**
     * 检查指定的NBT中是否存在物品与指定的列表中的至少一项配置匹配
     * <p>
     * 检查结构存放在{@link CheckResult#mFind}中
     * 检查类型存放在{@link CheckResult#mCheckedType}中
     * 禁用原因存放在{@link CheckResult#mReason}中
     * </p>
     * 
     * @param pNBTTag
     *            要检查的NBT,可以为null
     * @param pDeep
     *            当前检查的深度
     * @param pWorldItems
     *            检查的物品列表
     * @param pFlags
     *            检查的权限
     * @return 检查结果
     */
    public CheckResult isListItemInNBT(Player pPlayer,Object pNBTTag,int pDeep,WorldItemList pWorldItems,Flag[] pFlags){
        if(pNBTTag==null)
            return CheckResult.notFind();
        if(BINMSUtil.clazz_NBTTagCompound.isInstance(pNBTTag)){
            Map<String,Object> tNBTContents=NBTUtil.getNBTTagMapFromTag(pNBTTag);
            if(tNBTContents==null||tNBTContents.isEmpty())
                return CheckResult.notFind(); // 不存在NBT值
            /** 存储找到的物品的Damage值 */
            HashSet<Integer> tFindDamages=new HashSet<>();
            /** 存储找到的物品ID列表 */
            HashSet<ItemData> tFindMates=new HashSet<>();
            /** 物品的NBT,用于首层NBT禁用特殊物品时使用 */
            Object tItemNBTTag=null;
            /** 用于广度优先,如果横向搜索到则返回,否则加深 */
            HashMap<String,Object> tContainerTags=new HashMap<>();
            for(Map.Entry<String,Object> sEntry : tNBTContents.entrySet()){
                String tNBTLabel=sEntry.getKey();
                Object tNBTValue=sEntry.getValue();
                if(BINMSUtil.clazz_NBTTagCompound.isInstance(tNBTValue)){
                    tContainerTags.put(tNBTLabel,tNBTValue);
                    if(tNBTLabel.equalsIgnoreCase("tag"))
                        tItemNBTTag=tNBTValue;
                }else if(BINMSUtil.clazz_NBTTagList.isInstance(tNBTValue)){
                    tContainerTags.put(tNBTLabel,tNBTValue);
                }else if(BINMSUtil.clazz_NBTTagString.isInstance(tNBTValue)&&this.isKeyOfId(tNBTLabel)){
                    String typeStr=(String)ClassUtil.getFieldValue(tNBTValue,BINMSUtil.field_NBTTagString_value);
                    Material tMate=ItemCheck.getMaterial(typeStr);
                    if(tMate!=Material.AIR){
                        ItemData tdDamageList=pWorldItems.mBuildItems.get(tMate);
                        if(tdDamageList!=null)
                            tFindMates.add(tdDamageList);
                    }
                }else if(BINMSUtil.clazz_NBTTagShort.isInstance(tNBTValue)||BINMSUtil.clazz_NBTTagInt.isInstance(tNBTValue)){
                    int tdamage;
                    if(BINMSUtil.clazz_NBTTagShort.isInstance(tNBTValue)){
                        tdamage=(short)ClassUtil.getFieldValue(tNBTValue,BINMSUtil.field_NBTTagShort_value);
                    }else{
                        tdamage=(int)ClassUtil.getFieldValue(tNBTValue,BINMSUtil.field_NBTTagInt_value);
                    }

                    if(this.isKeyOfId(tNBTLabel)){
                        Material tid=Material.getMaterial(tdamage);
                        if(tid!=Material.AIR){
                            ItemData tdDamageList=pWorldItems.mBuildItems.get(tid);
                            if(tdDamageList!=null)
                                tFindMates.add(tdDamageList);
                        }
                    }
                    if(this.isKeyOfDamage(tNBTLabel)){
                        if(tdamage>=0)
                            tFindDamages.add(tdamage);
                    }
                }
            }

            if(!tFindMates.isEmpty()&&!tFindDamages.isEmpty()){ // 本层发现物品,检查是否为禁用物品,如果不是,尝试深度搜索
                NBTGettorDirect tNBTGettor=new NBTGettorDirect(tItemNBTTag);
                for(ItemData sItemData : tFindMates){
                    CheckResult tResult=checkItem(pPlayer,sItemData,tFindDamages,pFlags,tNBTGettor);
                    if(tResult.mFind){
                        tResult.mDeep=pDeep;
                        return tResult;
                    }
                }
            }
            for(Entry<String,Object> entry : tContainerTags.entrySet()){ // 深度搜索
                CheckResult tResult=this.isListItemInNBT(pPlayer,entry.getValue(),pDeep+1,pWorldItems,pFlags);
                if(tResult.mFind){
                    if(this.isRemoveItemFromNBT()&&pDeep+1==tResult.mDeep) //如果是直接下层找到,移除物品
                        NBTUtil.removeFromNBTTagCompound(pNBTTag,entry.getKey());
                    return tResult;
                }
            }
            return CheckResult.notFind();
        }else if(BINMSUtil.clazz_NBTTagList.isInstance(pNBTTag)){
            List<Object> tNBTValues=(List<Object>)ClassUtil.getFieldValue(pNBTTag,BINMSUtil.field_NBTTagList_value);
            if(tNBTValues==null||tNBTValues.isEmpty())
                return CheckResult.notFind();
            for(Object sNBTObj : tNBTValues){
                if(BINMSUtil.clazz_NBTTagCompound.isInstance(sNBTObj)||BINMSUtil.clazz_NBTTagList.isInstance(sNBTObj)){
                    CheckResult tResult=isListItemInNBT(pPlayer,sNBTObj,pDeep+1,pWorldItems,pFlags);
                    if(tResult.mFind){
                        if(this.isRemoveItemFromNBT()&&pDeep+1==tResult.mDeep) //如果是直接下层找到,且移除物品
                            tNBTValues.remove(sNBTObj);
                        return tResult;
                    }
                }
            }
            return CheckResult.notFind();
        }
        return CheckResult.notFind();
    }
}
