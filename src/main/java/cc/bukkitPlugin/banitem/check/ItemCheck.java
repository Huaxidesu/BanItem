package cc.bukkitPlugin.banitem.check;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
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
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.manager.PermissionMan;
import cc.bukkitPlugin.banitem.manager.SeizureMan;
import cc.bukkitPlugin.banitem.util.BINBTUtil;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.nmsutil.NMSUtil;
import cc.bukkitPlugin.commons.nmsutil.nbt.NBTUtil;
import cc.bukkitPlugin.commons.plugin.manager.AManager;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.IConfigModel;
import cc.bukkitPlugin.commons.util.BukkitUtil;
import cc.commons.commentedyaml.CommentedYamlConfig;
import cc.commons.util.CollUtil;
import cc.commons.util.StringUtil;
import cc.commons.util.reflect.MethodUtil;
import cc.commons.util.tools.CacheGettor;

public class ItemCheck extends AManager<BanItem> implements IConfigModel{

    private static final HashSet<String> mIdKeys=new HashSet<>(CollUtil.asList(new String[]{"id","type"}));
    private static final HashSet<String> mDamageKeys=new HashSet<>(CollUtil.asList(new String[]{"damage","meta"}));

    @Deprecated
    private static IdentityHashMap<Object,Map<String,Object>> mCachedMapValue=new IdentityHashMap<>();

    private boolean mCheckBanItemInBlockNBT=true;
    private boolean mRemoveItemFromNBT=true;

    private CacheGettor<ItemManager> mItemManager=CacheGettor.create(()->this.mPlugin.getManager(ItemManager.class));
    private CacheGettor<PermissionMan> mPermissionMan=CacheGettor.create(()->this.mPlugin.getManager(PermissionMan.class));

    /**
     * 获取NBTTagCompund内部的Map的值
     * <p>
     * 注意,请勿在任何地方都调用此函数,务必在结尾会对此Cache进行清理的地方调用
     * </p>
     * 
     * @param pTagCompound
     *            NBTTagCompund实例
     * @return NBTTagCompund内部的Map值,非null
     */
    public static Map<String,Object> getTagCompoundValue(Object pTagCompound){
        Map<String,Object> tValue=ItemCheck.mCachedMapValue.get(pTagCompound);
        if(tValue==null){
            tValue=BINBTUtil.getNBTTagCompoundValue(pTagCompound);
            ItemCheck.mCachedMapValue.put(pTagCompound,tValue);
        }
        return tValue;
    }

    public static void cleaTagCompoundValueCache(){
        ItemCheck.mCachedMapValue.clear();
    }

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
        return this.mPermissionMan.get();
    }

    public ItemManager getItemManager(){
        return this.mItemManager.get();
    }

    private CheckResult checkItem(Player pPlayer,ItemData tItemData,Collection<Integer> pDamages,Flag[] pFlags,CacheGettor pNBTGettor){
        if(tItemData==null||CollUtil.isEmpty(pDamages))
            return CheckResult.notFind();

        if(tItemData.mDamages.isEmpty()){
            if(tItemData.hasMatchedFlagsPermission(pPlayer,tItemData.mMaterial,null,pFlags)){
                return CheckResult.notFind();
            }
            return CheckResult.find(tItemData);
        }
        HashSet<Integer> tChecked=new HashSet<>();
        DamageData tDamageData;
        for(int sCheckDamage : pDamages){
            tDamageData=tItemData.getByDamage(sCheckDamage);
            if(tDamageData!=null&&tChecked.add(tDamageData.mValue)){
                if(tDamageData.mTypeNBT.isEmpty()){
                    if(!tDamageData.hasMatchedFlagsPermission(pPlayer,tItemData.mMaterial,sCheckDamage,pFlags)){
                        return CheckResult.find(tDamageData);
                    }
                }else{
                    Map<String,Object> tNBTContents=NBTUtil.getNBTTagCompoundValue(pNBTGettor.get());
                    if(tNBTContents==null||tNBTContents.isEmpty())
                        continue;

                    for(NBTData sData : tDamageData.mTypeNBT.keySet()){
                        if(sData.existAnyOneFlag(pFlags)){
                            Object tNBTValue=sData.getNBTValue(tNBTContents);
                            if(tNBTValue==null)
                                continue;

                            String tNBTValueStr;
                            if(sData.match(tNBTValueStr=NBTUtil.getNBTBaseValueWithoTypeSuffix(tNBTValue))&&!sData.hasMatchedFlagsPermission(pPlayer,tItemData.mMaterial,sCheckDamage,pFlags)){
                                CheckResult tResult=CheckResult.find(sData);
                                if(!sData.isConfiscate()&&sData.mNBTValue!=null&&sData.hasDefValue()){
                                    if(BINBTUtil.setTagValue(tNBTValue,sData.getDefConvertValue(tNBTValueStr))){
                                        tResult.mSetDefNBTValue=true;
                                    }
                                }
                                return tResult;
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
    public CheckResult checkExist(Player pPlayer,Material pMate,int pDamage,CacheGettor<Object> pNBTGettor,WorldItemList pWorldItems,Flag...pFlags){
        return checkItem(pPlayer,pWorldItems.getItemData(pMate),CollUtil.asList(new Integer[]{pDamage}),pFlags,pNBTGettor);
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
        if(!BukkitUtil.isValidItem(pItem))
            return CheckResult.notFind();

        // 设施保护标记先于普通禁用规则判定：命中后沿现有没收路径移除物品并按“受保护的公共物品”播报一次。
        cc.bukkitPlugin.banitem.protect.ProtectMarkManager tMarkMan=this.mPlugin.getProtectMarkManager();
        if(tMarkMan!=null){
            CheckResult tMarkResult=tMarkMan.checkMarkedItem(pPlayer,pItem,pFlags);
            if(tMarkResult!=null)
                return tMarkResult;
        }

        return checkExist(pPlayer,pItem.getType(),pItem.getDurability()
                ,CacheGettor.create(()->NBTUtil.getItemNBT(pItem)),pWorldItems,pFlags);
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
        if(!BukkitUtil.isValidItem(pItem)||CollUtil.isEmpty(pFlags))
            return CheckResult.notFind();

        if(this.getItemManager().shouldCheckNBT(pItem.getType(),pItem.getDurability())){
            Object tNMSItem=NMSUtil.getNMSItem(pItem);
            Object tNBTTag;
            if(tNMSItem!=null&&(tNBTTag=BINBTUtil.getItemNBT_NMS(tNMSItem))!=null){
                CheckResult tCheckResult=this.isListItemInNBT(pPlayer,tNBTTag,0,pWorldItems,pFlags);
                ItemCheck.cleaTagCompoundValueCache();
                if(tCheckResult.mFind){
                    if((tCheckResult.mCheckedData.isConfiscate()&&this.isRemoveItemFromNBT())||
                            (!tCheckResult.mCheckedData.isConfiscate()&&tCheckResult.mSetDefNBTValue)){
                        BINBTUtil.setItemNBT_NMS(tNMSItem,tNBTTag);
                        tCheckResult.mHandledItem=NMSUtil.getCBTItem(tNMSItem);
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
        if(!BukkitUtil.isValidBlock(pBlock)||CollUtil.isEmpty(pFlags))
            return CheckResult.notFind();

        return checkExist(pPlayer,pBlock.getType(),pBlock.getData(),
                CacheGettor.create(()->BINBTUtil.getNBTTagCompound(pBlock)),pWorldItems,pFlags);
    }

    /**
     * 检查该方块是否禁用了全部权限且设置为没收
     * 
     * @param pBlock
     *            方块
     * @param pItemData
     *            查询列表
     * @return 是否
     */
    public boolean isFullFlagAndConfiscateBlock(Block pBlock,ItemData pItemData){
        if(pItemData==null)
            return false;
        if(pItemData.mDamages.isEmpty())
            return pItemData.isConfiscate()&&pItemData.getFlagValue()==Flag.getFullFlagValue();

        DamageData tDamageData=pItemData.getByDamage(pBlock.getData());
        if(tDamageData!=null){
            if(tDamageData.mTypeNBT.isEmpty()){
                if(tDamageData.isConfiscate()&&tDamageData.getFlagValue()==Flag.getFullFlagValue()){
                    return true;
                }
            }else{
                try{
                    Map<String,Object> tNBTContents=ItemCheck.getTagCompoundValue(BINBTUtil.getNBTTagCompound(pBlock));
                    if(tNBTContents==null||tNBTContents.isEmpty())
                        return false;

                    for(NBTData sData : tDamageData.mTypeNBT.keySet()){
                        if(sData.isConfiscate()&&sData.getFlagValue()==Flag.getFullFlagValue()){
                            Object nbtValue=sData.getNBTValue(tNBTContents);
                            if(nbtValue==null)
                                continue;
                            if(sData.match(NBTUtil.getNBTBaseValueWithoTypeSuffix(nbtValue))){
                                return true;
                            }
                        }
                    }
                }finally{
                    ItemCheck.cleaTagCompoundValueCache();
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
        if(!this.mCheckBanItemInBlockNBT||!BukkitUtil.isValidBlock(pBlock)||CollUtil.isEmpty(pFlags))
            return CheckResult.notFind();

        if(this.getItemManager().shouldCheckNBT(pBlock.getType(),pBlock.getData())){
            Object tNMSTileEntity=BINBTUtil.getTileEntity(pBlock);
            Object tNBTTag=null;
            if(tNMSTileEntity!=null&&(tNBTTag=BINBTUtil.getTileEntityNBT(tNMSTileEntity,true))!=null){
                CheckResult tCheckResult=isListItemInNBT(pPlayer,tNBTTag,0,pWorldItems,pFlags);
                ItemCheck.cleaTagCompoundValueCache();
                if(tCheckResult.mFind){
                    if((tCheckResult.mCheckedData.isConfiscate()&&this.isRemoveItemFromNBT())||
                            (!tCheckResult.mCheckedData.isConfiscate()&&tCheckResult.mSetDefNBTValue)){
                        MethodUtil.invokeMethod(BINBTUtil.method_NMSTileEntity_readFromNBT,tNMSTileEntity,tNBTTag);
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
     * @param
     */
    public void checkPlayerInv(Player pPlayer,CommandSender pSender,boolean pNotify){
        if(pPlayer==null||!pPlayer.isOnline())
            return;
        if(this.getPermissionMan().hasHighPermission(pPlayer,Flag.INV)){
            if(pNotify){
                Log.send(pSender,"玩家 "+pPlayer.getName()+" 拥有免检查权限,跳过检查背包");
            }
            return;
        }

        Collection<Inventory> tCheckInvs=InvGettorManager.getAllInv(pPlayer);
        tCheckInvs.add(pPlayer.getInventory()); // 玩家背包
        int checkedCount=0,confiscateCount=0;
        Map<String,Integer> tSeizedItems=new LinkedHashMap<>();
        Map<String,String> tSeizedReasons=new LinkedHashMap<>();
        WorldItemList tWorldItems=this.getItemManager().getWorldTypeItem(NoCaseKey.create(pPlayer.getWorld().getName()));
        CheckResult tCheckResult;
        for(Inventory sInv : tCheckInvs){
            int tInvSize=sInv.getSize();
            if(sInv instanceof PlayerInventory)
                tInvSize+=4;
            boolean tInvChanged=false;
            for(int i=0;i<tInvSize;i++){
                ItemStack sItem=sInv.getItem(i);
                if(!BukkitUtil.isValidItem(sItem))
                    continue;

                boolean tThisItemChanged=false;
                if((tCheckResult=this.checkExist(pPlayer,sItem,tWorldItems,Flag.INV)).mFind){
                    if(tCheckResult.mCheckedData.isConfiscate()){
                        ItemCheck.collectSeized(tSeizedItems,tSeizedReasons,sItem,tCheckResult.mCheckedData.getReason());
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
                            ItemCheck.collectSeized(tSeizedItems,tSeizedReasons,sItem,tCheckResult.mCheckedData.getReason());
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

        if(!tSeizedItems.isEmpty()){
            SeizureMan tSeizureMan=this.mPlugin.getSeizureMan();
            if(tSeizureMan!=null){
                tSeizureMan.notifyInventory(pPlayer,tSeizedItems,tSeizedReasons);
            }
        }

        if(pNotify){
            Log.info(pSender,"检查了玩家 "+pPlayer.getName()+" 的 "+tCheckInvs.size()+" 个背包");
            if(checkedCount!=0||confiscateCount!=0){
                Log.send(pSender,"发现禁用物品 "+checkedCount+" 件,没收了 "+confiscateCount+" 件");
            }else{
                Log.send(pSender,"未发现任何禁用物品");
            }
        }
    }

    /**
     * 把一件被没收的物品累加到统计表
     *
     * @param pItems
     *            物品名到件数的映射
     * @param pReasons
     *            物品名到禁用理由的映射
     * @param pItem
     *            被没收的物品
     * @param pReason
     *            本次判定的禁用理由
     */
    private static void collectSeized(Map<String,Integer> pItems,Map<String,String> pReasons,ItemStack pItem,String pReason){
        if(pItem==null)
            return;
        String tName=SeizureMan.getItemName(pItem);
        Integer tOld=pItems.get(tName);
        pItems.put(tName,Integer.valueOf(tOld==null?pItem.getAmount():tOld.intValue()+pItem.getAmount()));
        if(!pReasons.containsKey(tName))
            pReasons.put(tName,pReason==null?"":pReason);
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
        if(BINBTUtil.isNBTTagCompound(pNBTTag)){
            Map<String,Object> tNBTContents=ItemCheck.getTagCompoundValue(pNBTTag);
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
                if(BINBTUtil.isNBTTagCompound(tNBTValue)){
                    tContainerTags.put(tNBTLabel,tNBTValue);
                    if(tNBTLabel.equalsIgnoreCase("tag"))
                        tItemNBTTag=tNBTValue;
                }else if(BINBTUtil.isNBTTagList(tNBTValue)){
                    tContainerTags.put(tNBTLabel,tNBTValue);
                }else if(BINBTUtil.isNBTTagString(tNBTValue)&&this.isKeyOfId(tNBTLabel)){
                    String typeStr=BINBTUtil.getNBTTagStringValue(tNBTValue);
                    Material tMate=ItemCheck.getMaterial(typeStr);
                    if(tMate!=Material.AIR){
                        ItemData tdDamageList=pWorldItems.mBuildItems.get(tMate);
                        if(tdDamageList!=null)
                            tFindMates.add(tdDamageList);
                    }
                }else if(BINBTUtil.isNBTTagShort(tNBTValue)||BINBTUtil.isNBTTagInt(tNBTValue)){
                    int tdamage;
                    if(BINBTUtil.isNBTTagShort(tNBTValue)){
                        tdamage=BINBTUtil.getNBTTagShortValue(tNBTValue);
                    }else{
                        tdamage=BINBTUtil.getNBTTagIntValue(tNBTValue);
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
                for(ItemData sItemData : tFindMates){
                    CheckResult tResult=checkItem(pPlayer,sItemData,tFindDamages,pFlags,CacheGettor.warp(tItemNBTTag));
                    if(tResult.mFind){
                        tResult.mDeep=pDeep;
                        return tResult;
                    }
                }
            }
            for(Entry<String,Object> entry : tContainerTags.entrySet()){ // 深度搜索
                CheckResult tResult=this.isListItemInNBT(pPlayer,entry.getValue(),pDeep+1,pWorldItems,pFlags);
                if(tResult.mFind&&!tResult.mSetDefNBTValue){
                    if(this.isRemoveItemFromNBT()&&pDeep+1==tResult.mDeep) //如果是直接下层找到,移除物品
                        NBTUtil.invokeNBTTagCompound_remove(pNBTTag,entry.getKey());
                    return tResult;
                }
            }
            return CheckResult.notFind();
        }else if(BINBTUtil.isNBTTagList(pNBTTag)){
            List<Object> tNBTValues=NBTUtil.getNBTTagListValue(pNBTTag);
            if(tNBTValues==null||tNBTValues.isEmpty())
                return CheckResult.notFind();
            for(Object sNBTObj : tNBTValues){
                if(BINBTUtil.isNBTTagCompound(sNBTObj)||BINBTUtil.isNBTTagList(sNBTObj)){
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