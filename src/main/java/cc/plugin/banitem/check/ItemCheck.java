package cc.plugin.banitem.check;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import cc.plugin.banitem.BanItem;
import cc.plugin.banitem.api.ModAPIMan;
import cc.plugin.banitem.command.analyse.AnalyseResult;
import cc.plugin.banitem.core.BanItemEnume.CheckedType;
import cc.plugin.banitem.core.BanItemEnume.ListType;
import cc.plugin.banitem.manager.ConfigMan;
import cc.plugin.banitem.manager.PermissionMan;
import cc.util.banitem.ClassHelper;
import cc.util.banitem.config.CommentedYamlConfig;
import cc.util.banitem.pluginmodel.INeedConfig;
import cc.plugin.banitem.core.BINMSHelper;

public class ItemCheck implements INeedConfig{

    public static final String file_banlist="BanList.yml";
    public static final String file_noUseList="NoUseList.yml";
    public static final String file_NBTCheckList="NBTCheckList.yml";
    private BanItem mPlugin;
    private ItemImport mItemManager;
    private String mLastMsg="";
    private boolean mRemoveBanedItemFromNBT=false;
    private boolean mRemoveNoUseItemFromNBT=false;
    private boolean mForceConfiscateWhenCheckInv=true;
    private boolean mSetNull=true;
    private boolean mCheckBanItemInBlockNBT=true;
    private PermissionMan mPermissionMan;
    
    public final HashMap<Material,DamageList> mBanList=new HashMap<>();
    public final HashMap<Material,DamageList> mNouseList=new HashMap<>();
    public final HashMap<Material,DamageList> mNBTCheckList=new HashMap<>();

    /**
     * 根据字符串获取材料类型
     * @param value 字符串
     * @return 肯定不为null
     */
    private static Material getMaterial(String value){
        value=value.toUpperCase();
        if(value.startsWith("MINECRAFT:")) value=value.substring(10);
        else value=value.replace(':','_');
        Material material=Material.getMaterial(value);
        if(material==null) return Material.AIR;
        return material;
    }

    public ItemCheck(BanItem pPlugin){
        this.mPlugin=pPlugin;
        this.mItemManager=new ItemImport(pPlugin);
        this.mPlugin.registerConfigModel(this);
    }

    @Override
    public void setConfig(){
        if(this.mPermissionMan==null) this.mPermissionMan=this.mPlugin.getPermissionManager();
        ConfigMan tConfigm=this.mPlugin.getConfigManager();
        this.mRemoveBanedItemFromNBT=tConfigm.isRemoveBanedItemFromNBT();
        this.mRemoveNoUseItemFromNBT=tConfigm.isRemoveNoUseItemFromNBT();
        this.mSetNull=tConfigm.isSetNull();
        CommentedYamlConfig tConfig=this.mPlugin.getConfigManager().getConfig();
        this.mForceConfiscateWhenCheckInv=tConfig.getBoolean("BanItem.ForceConfiscateWhenCheckInv",true);
        this.mCheckBanItemInBlockNBT=tConfig.getBoolean("BanItem.CheckBanItemInBlockNBT",true);
        this.mPlugin.info("物品检查器>从NBT中移除黑名单物品: "+this.mRemoveBanedItemFromNBT);
        this.mPlugin.info("物品检查器>从NBT中移除禁用物品: "+this.mRemoveNoUseItemFromNBT);
        this.mPlugin.info("物品检查器>没收黑名单物品: "+this.mSetNull);
        this.mPlugin.info("物品检查器>检查背包时强制没收黑名单物品: "+this.mForceConfiscateWhenCheckInv);
        this.mPlugin.info("物品检查器>在方块NBT中检查黑名单物品: "+this.mCheckBanItemInBlockNBT);
    }
    
    public boolean reloadConfig(){
        boolean hasError=false;
        this.mPlugin.debug("物品检查器重载[黑名单]列表");
        HashMap<Material,DamageList> tList=this.mItemManager.getItem(file_banlist,ListType.BAN);
        if(tList!=null){
            this.mBanList.clear();
            this.mBanList.putAll(tList);
            this.mPlugin.debug("物品检查器[黑名单]列表载入"+tList.size()+"个物品");
        }else hasError=true;
        this.mPlugin.debug("物品检查器重载[禁用]列表");
        tList=this.mItemManager.getItem(file_noUseList,ListType.USE);
        if(tList!=null){
            this.mNouseList.clear();
            this.mNouseList.putAll(tList);
            this.mPlugin.debug("物品检查器[禁用]列表载入"+tList.size()+"个物品");
        }else hasError=true;
        this.mPlugin.debug("物品检查器重载[NBT检查]列表");
        tList=this.mItemManager.getItem(file_NBTCheckList,ListType.NBT);
        if(tList!=null){
            this.mNBTCheckList.clear();
            this.mNBTCheckList.putAll(tList);
            this.mPlugin.debug("物品检查器[NBT检查]列表载入"+tList.size()+"个物品");
        }else hasError=true;
        this.mPlugin.debug("物品检查器重载所有列表重载完毕");
        return !hasError;
    }

    public void saveConfig(){
        this.mItemManager.putItem(file_banlist,this.mBanList);
        this.mItemManager.putItem(file_noUseList,this.mNouseList);
        this.mItemManager.putItem(file_NBTCheckList,this.mNBTCheckList);
    }

    protected boolean setLastMessage(String pMsg){
        this.mLastMsg=pMsg;
        return false;
    }

    public String getLastMessage(){
        return this.mLastMsg;
    }

    /**
     * 检查对应配置的物品是否在相应的列表中,函数中会发送消息
     * 
     * <p>
     * 当检查项的damage为-1,如果列表中存在对应的Item且damage中存在除-1外的其他项,认为不存在该配置
     * 当检查项的damage不是-1,如果列表中存在对应的Item且damage中存在-1,认为存在该配置
     * </p>
     * @param pCmdParam 相应的物品配置
     * @return 检查的结果,非null
     */
    public AnalyseResult test(AnalyseResult pCmdParam){
        AnalyseResult tCmdParam=new AnalyseResult();
        tCmdParam.mListType=pCmdParam.mListType;
        HashMap<Material,DamageList> opList=this.selcetCheckList(pCmdParam.mListType);
        DamageList tDamageList=opList.get(pCmdParam.mItem);
        if(tDamageList==null) return tCmdParam.noItemFound(pCmdParam.mItem);
        tCmdParam.mItem=pCmdParam.mItem;
        ArrayList<Damage> checkDamages=new ArrayList<>();
        Damage td=tDamageList.get((short)-1);
        if(td!=null) checkDamages.add(td);
        if(pCmdParam.mDamage!=-1&&(td=tDamageList.get(pCmdParam.mDamage))!=null) checkDamages.add(td);
        if(checkDamages.isEmpty()) return tCmdParam.noDamageFound(pCmdParam.mDamage);
        for(Damage sDamage : checkDamages){
            tCmdParam.mDamage=sDamage.mValue;
            if(sDamage.isSimpleNode()) continue;
            tCmdParam.mReason=sDamage.getReason();  // 复制原因
            if(sDamage.isEmpty()) return tCmdParam.setFind(true);
            if(pCmdParam.mNBTLabel==null){ // 不检查NBT约束
                tCmdParam.setUnfitReason("此ID物品当Damage为"+sDamage.mValue+"时存在NBT约束,但是测试物品未设置NBT");
                continue;
            }
            ArrayList<String> nbtValues=sDamage.getNBTValues(pCmdParam.mNBTLabel);
            if(nbtValues==null){ // 找不到对应的NBT标签
                tCmdParam.noNBTLabelFound(pCmdParam.mNBTLabel);
                continue;
            }
            tCmdParam.mNBTLabel=pCmdParam.mNBTLabel;
            if(nbtValues.contains("*")) tCmdParam.mNBTValue="*";
            else tCmdParam.mNBTValue=this.getNoCase(nbtValues,pCmdParam.mNBTValue);
            if(tCmdParam.mNBTValue==null){ // 找不到对应的NBT值
                tCmdParam.noNBTValueFound(pCmdParam.mNBTLabel,pCmdParam.mNBTValue);
                continue;
            }
            return tCmdParam.setFind(true);
        }
        return tCmdParam;
    }
    
    /**
     * 检查对应配置的物品是否在相应的列表中,函数中会发送消息
     * 
     * <p>
     * 当检查项的damage为-1,如果列表中存在对应的Item且damage中存在除-1外的其他项,认为不存在该配置
     * 当检查项的damage不是-1,如果列表中存在对应的Item且damage中存在-1,认为存在该配置
     * </p>
     * @param pCmdParam 相应的物品配置
     * @return 检查的结果,非null
     */
    public AnalyseResult check(AnalyseResult pCmdParam){
        AnalyseResult tCmdParam=new AnalyseResult();
        tCmdParam.mListType=pCmdParam.mListType;
        HashMap<Material,DamageList> opList=this.selcetCheckList(pCmdParam.mListType);
        DamageList tDamageList=opList.get(pCmdParam.mItem);
        if(tDamageList==null) return tCmdParam.noItemFound(pCmdParam.mItem);
        tCmdParam.mItem=pCmdParam.mItem;
        if(pCmdParam.mDamage==null) //移除整个物品
            return tCmdParam.setFind(true);
        Damage nbtLabels=tDamageList.get(pCmdParam.mDamage);
        if(nbtLabels==null) // 找不到对应的damage
            return tCmdParam.noDamageFound(pCmdParam.mDamage);
        tCmdParam.mDamage=pCmdParam.mDamage;
        if(nbtLabels.isSimpleNode()) return tCmdParam.setFind(true);
        tCmdParam.mReason=nbtLabels.getReason();    //不进行原因比较
        if(pCmdParam.mNBTLabel==null)   // 不检查NBT约束
            return tCmdParam.setFind(true);
        ArrayList<String> nbtValues=nbtLabels.getNBTValues(pCmdParam.mNBTLabel);
        if(nbtValues==null) // 找不到对应的NBT标签
            return tCmdParam.noNBTLabelFound(pCmdParam.mNBTLabel);
        tCmdParam.mNBTLabel=pCmdParam.mNBTLabel;
        if(pCmdParam.mNBTValue==null)   //不检查NBT值约束
            return tCmdParam.setFind(true);
        tCmdParam.mNBTValue=this.getNoCase(nbtValues,pCmdParam.mNBTValue);
        if(tCmdParam.mNBTValue==null) // 找不到对应的NBT值
            return tCmdParam.noNBTValueFound(pCmdParam.mNBTLabel,pCmdParam.mNBTValue);
        return tCmdParam.setFind(true);
    }
    
    /**
     * 添加对应的物品到列表,如果已经存在,函数内会报错
     * @param pSender 谁
     * @param pCmdParam 物品配置
     * @return null或添加的物品配置
     */
    public AnalyseResult add(CommandSender pSender,AnalyseResult pCmdParam){
        AnalyseResult tCmdParam=this.check(pCmdParam);
        if(tCmdParam.mFind){
            this.mPlugin.send(pSender,"&c以下配置项已经存在于"+pCmdParam.mListType.getName());
            tCmdParam.sendInfo(pSender,"&c  |");
            return null;
        }
        tCmdParam=new AnalyseResult();
        tCmdParam.mListType=pCmdParam.mListType;
        tCmdParam.mItem=pCmdParam.mItem;
        tCmdParam.mDamage=pCmdParam.mDamage;

        HashMap<Material,DamageList> opList=this.selcetCheckList(pCmdParam.mListType);
        DamageList tDamageList=opList.get(pCmdParam.mItem);
        if(tDamageList==null){
            tDamageList=new DamageList(pCmdParam.mItem);
            opList.put(pCmdParam.mItem,tDamageList);
        }
        Damage tDamage=tDamageList.get(pCmdParam.mDamage);
        if(tDamage==null){ // 查找damage插入位置
            tDamage=new Damage(pCmdParam.mDamage,pCmdParam.mListType);
            tDamageList.add(tDamage);
        }
        if(!tDamage.isSimpleNode()){
            tDamage.setReason(pCmdParam.mReason);
            tCmdParam.mReason=tDamage.getReason();
            if(pCmdParam.mNBTLabel!=null){ // 查找NBT标签插入位置
                tDamage.putNBTValue(pCmdParam.mNBTLabel,pCmdParam.mNBTValue);
                tCmdParam.mNBTLabel=pCmdParam.mNBTLabel;
                tCmdParam.mNBTValue=pCmdParam.mNBTValue;
            }
        }

        this.saveConfig();
        this.mPlugin.send(pSender,"已经添加该物品配置到"+pCmdParam.mListType.getName());
        tCmdParam.sendInfo(pSender);
        return tCmdParam;
    }

    /**
     * 添加对应的物品到列表,如果已经存在,函数内会报错
     * @param pSender 谁
     * @param pCmdParam 物品配置
     * @return null或者被移除的配置
     */
    public AnalyseResult remove(CommandSender pSender,AnalyseResult pCmdParam){
        AnalyseResult tCmdParam=this.check(pCmdParam);
        if(!tCmdParam.mFind){
            this.mPlugin.send(pSender,"&c未在"+pCmdParam.mListType.getName()+"中找到以下配置项");
            tCmdParam.sendInfo(pSender,"&c  |");
            return null;
        }
        tCmdParam=new AnalyseResult();
        tCmdParam.mListType=pCmdParam.mListType;
        tCmdParam.mItem=pCmdParam.mItem;
        
        HashMap<Material,DamageList> opList=this.selcetCheckList(pCmdParam.mListType);
        if(pCmdParam.mDamage==null){    //移除整个Item节点
            opList.remove(pCmdParam.mItem);
        }else{
            tCmdParam.mDamage=pCmdParam.mDamage;
            DamageList tDamageList=opList.get(pCmdParam.mItem);
            Damage tDamage=tDamageList.get(pCmdParam.mDamage);
            if(tDamage.isSimpleNode()||pCmdParam.mNBTLabel==null){  //damage是一个simple Node或 忽视NBTLabel的检查
                tDamageList.remove(pCmdParam.mDamage);
            }else{
                tCmdParam.mNBTLabel=pCmdParam.mNBTLabel;
                tCmdParam.mReason=tDamage.getReason();
                    
                if(pCmdParam.mNBTValue==null){  //移除整个NBT标签节点
                    tDamage.removeNBTLabel(pCmdParam.mNBTLabel);
                }else{
                    tCmdParam.mNBTValue=pCmdParam.mNBTValue;
                    tDamage.removeNBTValue(pCmdParam.mNBTLabel,pCmdParam.mNBTValue);
                }
                if(tDamage.isEmpty()) tDamageList.remove(pCmdParam.mDamage);
            }
            if(tDamageList.isEmpty()) opList.remove(pCmdParam.mItem);
        }

        this.saveConfig();
        this.mPlugin.send(pSender,"已经从"+pCmdParam.mListType.getName()+"移除以下物品配置");
        tCmdParam.sendInfo(pSender);
        return tCmdParam;
    }

    /**
     * 指定列表是否存在忽视大小写的字符串,如果存在则返回该字符串
     */
    public String getNoCase(List<String> pListStr,String pStr){
        if(pListStr==null||pListStr.isEmpty()) return null;
        for(String sStr : pListStr){
            if(sStr.equalsIgnoreCase(pStr)) return sStr;
        }
        return null;
    }

    /**
     * 根据检查类型选择列表
     * @param pCheckType 检查类型,除NBT外
     * @return 对应的列表
     */
    public HashMap<Material,DamageList> selcetCheckList(ListType pCheckType){
        switch(pCheckType){
        case BAN:
            return this.mBanList;
        case USE:
            return this.mNouseList;
        case NBT:
            return this.mNBTCheckList;
        }
        return null;
    }

//    private ArrayList<Damage> getCheckDamages(DamageList pSearchFrom,short pDamage){
//        
//    }
    
    /**
     * 检查指定的物品是否与指定的列表中的至少一项配置匹配
     * <p>
     * 检查结构存放在{@link CheckResult#mFind}中
     * 检查类型存放在{@link CheckResult#mCheckedType}中
     * 禁用原因存放在{@link CheckResult#mReason}中
     * </p>
     * @param pBukkitItem 要检查的物品,可以为null
     * @param pCheckType 检查的列表类型
     * @return 检查结果
     */
    public CheckResult checkExist(ItemStack pBukkitItem,ListType pCheckType){
        if(pBukkitItem==null||pBukkitItem.getType()==Material.AIR) return CheckResult.notFind();
        Material id=pBukkitItem.getType();
        short damage=pBukkitItem.getDurability();
        
        HashMap<Material,DamageList> list=this.selcetCheckList(pCheckType);
        // 检查物品本身是否禁用
        DamageList damages=list.get(id);
        if(damages!=null){
            HashSet<Damage> checkDamages=new HashSet<>();
            Damage td=damages.get((short)-1);
            if(td!=null){
                if(td.isEmpty()) return CheckResult.find(td.getReason());
                else checkDamages.add(td);
            }
            td=damages.get(damage);
            if(td!=null){
                if(td.isEmpty()) return CheckResult.find(td.getReason());
                else checkDamages.add(td);
            }
            Object tag=BINMSHelper.getNBTTagCompound(pBukkitItem);
            if((td=this.simpleCheckNBTExist(tag,checkDamages))!=null)
                return CheckResult.find(td.getReason());
        }
        // 如果在NBT检查列表中,检查物品的NBT
        DamageList checkDamageList=this.mNBTCheckList.get(id);
        if(checkDamageList!=null&&(checkDamageList.containsKey((short)-1)||(checkDamageList.containsKey(damage)))){
            Object tNMSItem=BINMSHelper.getNMSItem(pBukkitItem);
            Object tNBTTagCompound=null;
            if(tNMSItem!=null&&(tNBTTagCompound=ClassHelper.getFieldValue(tNMSItem,BINMSHelper.field_NMSItemStack_tag))!=null){
                CheckResult tCheckResult=isListItemInNBT(tNBTTagCompound,pCheckType,0);
                if(tCheckResult.mFind){// 如果在NBT中查询发现物品,直接返回
                    if(!this.isRemoveItemFromNBT(pCheckType)) return tCheckResult;
                    ClassHelper.setFieldValue(tNMSItem,BINMSHelper.field_NMSItemStack_tag,tNBTTagCompound);
                    tCheckResult.mHandledItem=(ItemStack)ClassHelper.invokeStaticMethod(BINMSHelper.method_CraftItemStack_asCraftMirror,tNMSItem);
                    return tCheckResult;
                }
            }
        }
        return CheckResult.notFind(); // 不存在对应的damage
    }

    /**
     * 检查指定的方块是否与指定的列表中的至少一项配置匹配
     * <p>
     * 检查结构存放在{@link CheckResult#mFind}中
     * 检查类型存放在{@link CheckResult#mCheckedType}中
     * 禁用原因存放在{@link CheckResult#mReason}中
     * </p>
     * @param pBukkitItem 要检查的物品,可以为null
     * @param pCheckType 检查的列表类型
     * @return 检查结果
     */
    public CheckResult checkExist(Block pBukkitBlock,ListType pCheckType){
        if(pBukkitBlock==null||pBukkitBlock.getType()==Material.AIR) return CheckResult.notFind();
        Material id=pBukkitBlock.getType();
        short damage=pBukkitBlock.getData();

        HashMap<Material,DamageList> list=this.selcetCheckList(pCheckType);
        DamageList damages=list.get(id);
        if(damages!=null){      //检查自身
            HashSet<Damage> checkDamages=new HashSet<>();
            Damage td=damages.get((short)-1);
            if(td!=null){
                if(td.isEmpty()) return CheckResult.find(td.getReason());
                else checkDamages.add(td);
            }
            td=damages.get(damage);
            if(td!=null){
                if(td.isEmpty()) return CheckResult.find(td.getReason());
                else checkDamages.add(td);
            }
            if(checkDamages.isEmpty()) return CheckResult.notFind();
            Object tag=BINMSHelper.getNBTTagCompound(pBukkitBlock);
            if((td=this.simpleCheckNBTExist(tag,checkDamages))!=null)
                return CheckResult.find(td.getReason());
        }
        if(this.mCheckBanItemInBlockNBT){
            // 如果在NBT检查列表中,检查物品的NBT
            DamageList checkDamageList=this.mNBTCheckList.get(id);
            if(checkDamageList!=null&&(checkDamageList.containsKey((short)-1)||(checkDamageList.containsKey(damage)))){
                Object tNMSTileEntity=BINMSHelper.getTileEntity(pBukkitBlock);
                Object tNBTTagCompound=null;
                if(tNMSTileEntity!=null&&(tNBTTagCompound=BINMSHelper.getTileEntityNBT(tNMSTileEntity))!=null){
                    CheckResult tCheckResult=isListItemInNBT(tNBTTagCompound,pCheckType,0);
                    if(tCheckResult.mFind){// 如果在NBT中查询发现物品,直接返回
                        if(!this.isRemoveItemFromNBT(pCheckType)) return tCheckResult;
                        ClassHelper.invokeMethod(tNMSTileEntity,BINMSHelper.method_NMSTileEntity_readFromNBT,tNBTTagCompound);
                        return tCheckResult;
                    }
                }
            }
        }
        
        return CheckResult.notFind();
    }

    /**
     * 检查一个玩家的所有背包
     * <p>
     * 此函数会检查玩家是否有权跳过该检查
     * </p>
     * @param pPlayer 被检查的玩家
     * @param pSender 发送检查消息给谁,如果为null,默认发送给控制台
     */
    public void checkPlayerInv(Player pPlayer,CommandSender pSender){
        if(pPlayer==null) return;
        if(pSender==null) pSender=Bukkit.getConsoleSender();
        if(this.mPermissionMan.hasHighPermission(pPlayer,ListType.BAN)){
            this.mPlugin.send(pSender,"玩家["+pPlayer.getName()+"]拥有免检查权限,跳过检查背包");
            return;
        }
        HashSet<Inventory> checkInvs=new HashSet<>();
        checkInvs.add(pPlayer.getInventory()); // 玩家背包
        checkInvs.addAll(ModAPIMan.getModInventory(pPlayer));// 其他mod背包....
        int checkedCount=0,confiscateCount=0,permitIgnoreCount=0;
        CheckResult tCheckResult=null;
        for(Inventory sInv : checkInvs){
            int tInvSize=sInv.getSize();
            if(sInv.getClass().getSimpleName().equals("CraftInventoryPlayer")) tInvSize+=4;
            for(int i=0;i<tInvSize;i++){
                ItemStack sItem=sInv.getItem(i);
                if(sItem==null||sItem.getType()==Material.AIR) continue;
                if(!(tCheckResult=this.checkExist(sItem,ListType.BAN)).mFind) continue;
                checkedCount++;
                if(this.mPermissionMan.hasPermission(pPlayer,sItem,ListType.BAN)){
                    permitIgnoreCount++;
                    continue;
                }
                if(tCheckResult.mCheckedType==CheckedType.NBT&&this.isRemoveItemFromNBT(ListType.BAN)){
                    sInv.setItem(i,tCheckResult.mHandledItem);
                }else if(this.mForceConfiscateWhenCheckInv||this.mSetNull){
                    sInv.setItem(i,null);
                    confiscateCount++;
                }else continue;
                this.mPlugin.send(pPlayer,tCheckResult.mReason);
            }
        }
        this.mPlugin.send(pSender,"检查了玩家"+pPlayer.getName()+"的"+checkInvs.size()+"个背包");
        this.mPlugin.send(pSender,"发现[黑名单]物品"+checkedCount+"件,权限忽略没收"+permitIgnoreCount+"件,没收了"+confiscateCount+"件");
    }
    
    /**
     * 检查指定的nbt项是否包含指定Damage列表中nbts里的值
     * <p>
     * 如果存在某项damage的NBT检查列表为Empty时则存在
     * </p>
     * @param tNBTTagCompound_tag 要检查的NBT,可以为null
     * @param pCheckDamages 存储所有该物品被禁用的damage列表
     * @return 如果存在,返回存在的那个Damage,不存在则为null
     */
    private Damage simpleCheckNBTExist(Object tNBTTagCompound_tag,Set<Damage> pCheckDamages){
        if(pCheckDamages.isEmpty()) return null; // 不存在对应物品的damage列表
        Map<String,Object> tNBTContents=BINMSHelper.getNBTTagMapFromTag(tNBTTagCompound_tag);
        for(Damage sCheckDamage : pCheckDamages){
            if(sCheckDamage.isEmpty()) return sCheckDamage; // damage存在且无NBT约束
            if(tNBTContents==null||tNBTContents.isEmpty()) continue; //如果NBT为null或空
            for(String sNBTLabel : sCheckDamage.getNBTLabelSet()){
                Object nbtValue=tNBTContents.get(sNBTLabel);
                if(nbtValue==null) continue;
                if(sCheckDamage.contains(sNBTLabel,"*")) return sCheckDamage;
                if(sCheckDamage.contains(sNBTLabel,BINMSHelper.getNBTBaseValue(nbtValue))) return sCheckDamage;
            }
        }
        //不存在对应的damage
        return null;
    }

    public boolean isRemoveItemFromNBT(ListType pListType){
        if(pListType==ListType.BAN&&this.mRemoveBanedItemFromNBT) return true;
        if(pListType==ListType.USE&&this.mRemoveNoUseItemFromNBT) return true;
        return false;
    }
    
    /**
     * 检查指定的NBT中是否存在物品与指定的列表中的至少一项配置匹配
     * <p>
     * 检查结构存放在{@link CheckResult#mFind}中
     * 检查类型存放在{@link CheckResult#mCheckedType}中
     * 禁用原因存放在{@link CheckResult#mReason}中
     * </p>
     * @param pNBTBase_target 要检查的NBT,可以为null
     * @param pList 检查的列表
     * @return 检查结果
     */
    public CheckResult isListItemInNBT(Object pNBTBase_target,ListType pListType,int pDeep){
        if(pNBTBase_target==null) return CheckResult.notFind();
        if(BINMSHelper.clazz_NBTTagCompound.isInstance(pNBTBase_target)){
            Map<String,Object> tNBTContents=BINMSHelper.getNBTTagMapFromTag(pNBTBase_target);
            if(tNBTContents==null) return CheckResult.notFind(); // 不存在NBT值
            /**存储找到的物品的Damage值*/
            HashSet<Short> findDamageValues=new HashSet<>();
            /**存储找到的物品ID对应的Damage列表*/
            HashSet<DamageList> damageNodes=new HashSet<>();
            /**用于首层NBT禁用特殊物品时使用*/
            Object tNBTTagCompound_tagValue=null;
            /**用于广度优先,如果横向搜索到则返回,否则加深*/
            HashMap<String,Object> tagNBTTagCompounds=new HashMap<>();
            HashMap<Material,DamageList> pList=this.selcetCheckList(pListType);
            for(String sKey : tNBTContents.keySet()){
                Object tNBTContentNode=tNBTContents.get(sKey);
                if(BINMSHelper.clazz_NBTTagCompound.isInstance(tNBTContentNode)){
                    tagNBTTagCompounds.put(sKey,tNBTContentNode);
                    if(sKey.equalsIgnoreCase("tag")) tNBTTagCompound_tagValue=tNBTContentNode;
                }else if(BINMSHelper.clazz_NBTTagList.isInstance(tNBTContentNode)){
                    tagNBTTagCompounds.put(sKey,tNBTContentNode);
                }else if(BINMSHelper.clazz_NBTTagString.isInstance(tNBTContentNode)&&sKey.equalsIgnoreCase("type")){
                    String typeStr=(String)ClassHelper.getFieldValue(tNBTContentNode,BINMSHelper.field_NBTTagString_value);
                    Material tid=ItemCheck.getMaterial(typeStr);
                    if(tid!=Material.AIR){
                        DamageList tdDamageList=pList.get(tid);
                        if(tdDamageList!=null) damageNodes.add(tdDamageList);
                    }
                }else if(BINMSHelper.clazz_NBTTagShort.isInstance(tNBTContentNode)){
                    if(sKey.equalsIgnoreCase("id")){
                        Material tid=Material.getMaterial((short)ClassHelper.getFieldValue(tNBTContentNode,BINMSHelper.field_NBTTagShort_value));
                        if(tid!=Material.AIR){
                            DamageList tdDamageList=pList.get(tid);
                            if(tdDamageList!=null) damageNodes.add(tdDamageList);
                        }
                    }
                    if(sKey.equalsIgnoreCase("damage")||sKey.equalsIgnoreCase("meta")){
                        short tdamage=(short)ClassHelper.getFieldValue(tNBTContentNode,BINMSHelper.field_NBTTagShort_value);
                        if(tdamage>=0) findDamageValues.add(tdamage);
                    }
                }
            }
            if(findDamageValues.isEmpty()) findDamageValues.add((short)0);   //如果未发现damage,放入一个默认的0
            findDamageValues.add((short)-1);     //添加全局-1
            if(!damageNodes.isEmpty()){ // 本层发现物品,检查是否为禁用物品,如果不是,尝试深度搜索
                for(DamageList damageNode : damageNodes){
                    HashSet<Damage> checkDamages=new HashSet<>();
                    for(short sDamageValue : findDamageValues){
                        Damage td=damageNode.get(sDamageValue);
                        if(td!=null) checkDamages.add(td);
                    }
                    Damage td=this.simpleCheckNBTExist(tNBTTagCompound_tagValue,checkDamages);
                    if(td!=null)
                        return CheckResult.find(pDeep,td.getReason());
                }
            }
            for(Entry<String,Object> entry : tagNBTTagCompounds.entrySet()){ // 深度搜索
                CheckResult tResult=this.isListItemInNBT(entry.getValue(),pListType,pDeep+1);
                if(tResult.mFind){      
                    if(this.isRemoveItemFromNBT(pListType)&&pDeep+1==tResult.mDeep) //如果是直接下层找到,且移除物品
                        BINMSHelper.removeFromNBTTagCompound(pNBTBase_target,entry.getKey());
                    return tResult;
                }
            }
            return CheckResult.notFind();
        }else if(BINMSHelper.clazz_NBTTagList.isInstance(pNBTBase_target)){
            List<Object> tContent=(List<Object>)ClassHelper.getFieldValue(pNBTBase_target,BINMSHelper.field_NBTTagList_value);
            if(tContent==null) return CheckResult.notFind();
            for(Object sNBTBase_content : tContent){
                if(BINMSHelper.clazz_NBTTagCompound.isInstance(sNBTBase_content)||BINMSHelper.clazz_NBTTagList.isInstance(sNBTBase_content)){
                    CheckResult tResult=isListItemInNBT(sNBTBase_content,pListType,pDeep+1);
                    if(tResult.mFind){
                        if(this.isRemoveItemFromNBT(pListType)&&pDeep+1==tResult.mDeep) //如果是直接下层找到,且移除物品
                            tContent.remove(sNBTBase_content);
                        return tResult;
                    }
                }
            }
            return CheckResult.notFind();
        }
        return CheckResult.notFind();
    }

}
