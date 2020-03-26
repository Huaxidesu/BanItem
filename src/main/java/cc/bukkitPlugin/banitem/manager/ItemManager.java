package cc.bukkitPlugin.banitem.manager;

import java.io.File;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.banitem.check.datanode.BanData;
import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.check.itemlist.ItemHandler;
import cc.bukkitPlugin.banitem.check.itemlist.ModelItemList;
import cc.bukkitPlugin.banitem.check.itemlist.NBTItemList;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.plugin.INeedReload;
import cc.bukkitPlugin.commons.plugin.Status;
import cc.bukkitPlugin.commons.plugin.manager.AManager;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.TConfigManager;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.AFileManager;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.IConfigModel;
import cc.commons.commentedyaml.CommentedSection;
import cc.commons.commentedyaml.CommentedValue;
import cc.commons.commentedyaml.CommentedYamlConfig;
import cc.commons.util.CollUtil;

public class ItemManager extends AManager<BanItem> implements IConfigModel,INeedReload{

    /** 各个世界物品文件位置,末尾带{@link File#separator} */
    public static final String WORLD_ITEM_DIR="WorldItem"+File.separator;
    /** 偏好物品文件位置,末尾带{@link File#separator} */
    public static final String PREFER_ITEM_DIR="PreferItemList"+File.separator;;
    public static final String NODE_INHERT_SETTING="InhertItemList";
    /** 禁用物品配置版本 */
    public static final String mBanItemFileVersion="1.1";

    /** 默认的世界配置 */
    public final WorldItemList mDefaultItemList;
    /** NBT物品配置 */
    public final NBTItemList mNBTItemList;
    /** 自定义的Mod物品列表,key为去掉后缀的文件名,value为该文件的配置 */
    public final HashMap<NoCaseKey,ModelItemList> mPreferItemList=new HashMap<>();
    /** 对应世界的禁用物品 */
    public final HashMap<NoCaseKey,WorldItemList> mWorldsItems=new HashMap<>();

    public ItemManager(BanItem pPlugin){
        super(pPlugin);

        this.mPlugin.registerReloadModel(this);
        this.mPlugin.getConfigManager().registerConfigModel(this);

        this.mDefaultItemList=new WorldItemList(this,ItemHandler.mDefaultWorld);
        this.mWorldsItems.put(this.mDefaultItemList.getWorld(),this.mDefaultItemList);
        this.mNBTItemList=new NBTItemList(this);
    }

    /** 获取要在NBT中检索物品的物品列表 */
    public NBTItemList getNBTItemList(){
        return this.mNBTItemList;
    }

    /** 是否要在该物品的NBT中检索物品 */
    public boolean shouldCheckNBT(Material pMate,int pDamage){
        ItemData tItemData=this.getNBTItemList().getItemData(pMate);
        return tItemData!=null&&tItemData.shouldCheck(pDamage);
    }

    @Override
    public void addDefaults(CommentedYamlConfig pConfig){
        CommentedValue tValue=pConfig.getCommentedValue(ItemManager.NODE_INHERT_SETTING);
        if(tValue==null||!tValue.hasComments()){
            StringBuilder tComment=new StringBuilder("BanItem世界物品继承列表,格式和例子: ").append('\n');
            tComment.append("InhertItemList:\n");
            tComment.append("  world:\n");
            tComment.append("    "+WorldItemList.NODE_INHERT+":\n");
            tComment.append("    # 继承自全局世界配置\n");
            tComment.append("    - "+ItemHandler.mDefaultWorld.getRawKey()).append('\n');
            tComment.append("    # 此处设置自定义物品列表,物品配置读取自BanItem"+File.separator+ItemManager.PREFER_ITEM_DIR+"***.yml下\n");
            tComment.append("    # 什么是自定义物品列表? 例如你把ic2 mod里ban掉的物品整理出来放到了ic2.yml中,那么换周目的时候,只要把ic2.yml放到"+ItemManager.PREFER_ITEM_DIR+",这样新周目ic2的物品就不需要重新去ban了\n");
            tComment.append("    "+WorldItemList.NODE_PREFER+":\n");
            tComment.append("    - ic2\n");
            tComment.append("  # 你也可以为全局世界配置继承设置和自定义物品列表设置\n");
            tComment.append("  "+ItemHandler.mDefaultWorld.getRawKey()+":\n");
            tComment.append("    # 例如全局世界设置自定义列表thaumcraft的配置,那么继承了默认世界或者未配置继承设置的世界都会继承自定义列表thaumcraft的配置\n");
            tComment.append("    "+WorldItemList.NODE_PREFER+":\n");
            tComment.append("    - thaumcraft\n");
            tComment.append("  main:\n");
            tComment.append("    "+WorldItemList.NODE_INHERT+":\n");
            tComment.append("    - world\n");
            tComment.append("只有在此配置中配置过的世界,命令中的w,world参数才能生效\n");
            tComment.append("每个世界自己的列表在 BanItem"+File.separator+ItemManager.WORLD_ITEM_DIR+"世界名 下\n");
            pConfig.setComments(ItemManager.NODE_INHERT_SETTING,tComment.toString().split("\n"));
        }
    }

    @Override
    public void setConfig(CommandSender pSender,CommentedYamlConfig pConfig){
        CommentedSection tInhertSection=pConfig.getOrCreateSection(NODE_INHERT_SETTING);
        HashMap<NoCaseKey,CommentedSection> tWorldSection=new HashMap<>();
        HashMap<NoCaseKey,WorldItemList> tWorldsItems=new HashMap<>();

        //  第一步,先创建所有的世界物品实例
        tWorldsItems.put(ItemHandler.mDefaultWorld,this.mDefaultItemList);
        for(String sWorldKey : tInhertSection.getKeys(false)){
            NoCaseKey tWorld=NoCaseKey.create(sWorldKey);
            WorldItemList tItemList=this.mWorldsItems.get(tWorld);
            if(tItemList==null){ // 重复利用WorldTypeItem实例,并减少配置的读入次数
                tItemList=new WorldItemList(this,tWorld);
            }
            tWorldsItems.put(tWorld,tItemList);
            tWorldSection.put(tWorld,tInhertSection.getSection(sWorldKey));
        }
        this.mWorldsItems.clear();
        this.mWorldsItems.putAll(tWorldsItems);

        // 第二步,载入继承设置
        for(Map.Entry<NoCaseKey,WorldItemList> sEntry : tWorldsItems.entrySet()){
            sEntry.getValue().setConfig(pSender,tWorldSection.get(sEntry.getKey()));
        }

        // 第三步,建立等价继承
        for(Map.Entry<NoCaseKey,WorldItemList> sEntry : tWorldsItems.entrySet()){
            sEntry.getValue().buildEqualInhert();
        }

        // 读入自定义物品列表
        HashMap<NoCaseKey,ModelItemList> tPreferList=new HashMap<>();
        File tLoadDir=new File(this.mPlugin.getDataFolder(),ItemManager.PREFER_ITEM_DIR+File.separator);
        if(tLoadDir.isDirectory()){
            File[] tFileList=tLoadDir.listFiles();
            if(!CollUtil.isEmpty(tFileList)){
                for(File sFile : tFileList){
                    if(!sFile.getName().toLowerCase().endsWith(".yml"))
                        continue;
                    String tListName=sFile.getName().substring(0,sFile.getName().length()-4);
                    NoCaseKey tKey=NoCaseKey.create(tListName);
                    ModelItemList tExistValue=this.mPreferItemList.remove(tKey);
                    if(tExistValue==null){
                        tExistValue=new ModelItemList(this,tListName);
                    }
                    tPreferList.put(tKey,tExistValue);
                }
            }
        }else tLoadDir.mkdirs();
        this.mPreferItemList.clear();
        this.mPreferItemList.putAll(tPreferList);

        // 检查自定义物品列表是否存在
        for(WorldItemList sWorldList : this.mWorldsItems.values()){
            for(NoCaseKey sKey : sWorldList.mPreferItemList){
                if(!this.mPreferItemList.keySet().contains(sKey))
                    Log.warn(pSender,sWorldList.getCategoryDesc()+" 配置的自定义物品列表 "+sKey+" 不存在");
            }
        }
        if(!BanItem.mStatusStack.contains(Status.Reload_Plugin)){
            this.buildEqualItemList(pSender);
        }
    }

    public boolean checkUpdate(ItemHandler pItemHander){
        String tVersion=pItemHander.getVersion();
        boolean tUpdate=ItemManager.mBanItemFileVersion.compareTo(tVersion)!=0;
        if(!tUpdate)
            return false;

        if(tVersion.compareTo("1.0")==0){ //1.0-->1.1
            tVersion="1.1";
            CommentedYamlConfig tConfig=pItemHander.getConfig();
            String tMulFlagsStr;
            int oldFlagValue=Flag.getFlagValue(Flag.BREAK,Flag.CRAFT,Flag.HOLD,Flag.INTERACT,Flag.INV,Flag.PLACE,Flag.USE,Flag.USEINNBT);
            for(String sKey : tConfig.getKeys(false)){
                if(sKey.equals(AFileManager.SEC_CFG_VERSION))
                    continue;
                CommentedSection tItemSec=tConfig.getSection(sKey);
                if(tItemSec!=null&&(tMulFlagsStr=tItemSec.getString(BanData.SEC_Flag))!=null){
                    HashSet<Flag> tFlags=Flag.getMulFlags(tMulFlagsStr);
                    int tFlagValue=Flag.getFlagValue(tFlags);
                    if((tFlagValue&oldFlagValue)==tFlagValue){
                        tItemSec.remove(BanData.SEC_Flag);
                    }
                }
            }
        }
        pItemHander.updateVersion(tVersion);
        return true;
    }

    /**
     * 重载世界物品列表
     * 
     * @param pSender
     *            命令发起者
     */
    public boolean reloadConfig(CommandSender pSender){
        File tWorldItemDir=new File(this.mPlugin.getDataFolder(),ItemManager.WORLD_ITEM_DIR);
        if(!tWorldItemDir.isDirectory()){
            tWorldItemDir.mkdirs();
        }
        // 载入NBT物品
        this.mNBTItemList.reloadConfig(pSender);
        // 载入世界配置
        for(WorldItemList sWorldItem : this.mWorldsItems.values()){
            sWorldItem.reloadConfig(pSender);
        }

        // 读入自定义物品列表
        for(ModelItemList sModelItem : this.mPreferItemList.values()){
            sModelItem.reloadConfig(pSender);
        }

        this.buildEqualItemList(pSender);
        return true;
    }

    /**
     * 根据等价继承配置,自定义物品列表配置,合并禁用物品列表到BuildItems中
     */
    protected void buildEqualItemList(CommandSender pSender){
        for(Map.Entry<NoCaseKey,WorldItemList> sEntry : this.mWorldsItems.entrySet()){
            sEntry.getValue().buildEqualItemList(pSender,false);
            Log.info(pSender,sEntry.getValue().getCategoryDesc()+" 最终禁用物品配置数量为 "+sEntry.getValue().mBuildItems.size()+" 个");
        }
    }

    /** 获取自定义列表 */
    public ModelItemList getPreferList(NoCaseKey pListName){
        return this.mPreferItemList.get(pListName);
    }

    /** 获取自定义列表的物品 */
    public HashMap<Material,ItemData> getPreferListItem(NoCaseKey pListName){
        ModelItemList tModelItem=this.mPreferItemList.get(pListName);
        return tModelItem==null?null:tModelItem.mItems;
    }

    /**
     * 混合两个物品列表
     * 
     * @param pMixTo
     *            混合来源
     * @param pMixFrom
     *            要混合到的目标
     */
    public static void mixItemList(HashMap<Material,ItemData> pMixTo,HashMap<Material,ItemData> pMixFrom){
        for(Map.Entry<Material,ItemData> sItemEntry : pMixFrom.entrySet()){
            ItemData tToDamages=pMixTo.get(sItemEntry.getKey());
            if(tToDamages==null){
                pMixTo.put(sItemEntry.getKey(),sItemEntry.getValue().clone());
            }else{
                tToDamages.mix(sItemEntry.getValue());
            }
        }
    }

    /**
     * 返回指定世界指定类型的列表
     * <p>
     * 如果指定的世界或指定的列表不存在,返回默认列表
     * </p>
     * 
     * @param pWorld
     *            指定的世界名,如果null则为默认
     * @param pListType
     *            列表类型
     * @return 世界类型列表,非null
     */
    public WorldItemList getWorldTypeItem(NoCaseKey pWorld){
        WorldItemList tItems=this.mWorldsItems.get(pWorld);
        if(tItems==null)
            return this.mDefaultItemList;
        else return tItems;
    }

    /**
     * 从指定的短文件名载入物品
     * 
     * @param pConfig
     *            要保存到的配置管理器
     * @param pSimpleNode
     *            是否为简单节点
     * @return 载入的物品列表,如果载入失败,将返回null
     */
    public HashMap<Material,ItemData> loadItemFromConfig(CommentedYamlConfig pConfig,boolean pSimpleNode){
        HashMap<Material,ItemData> tItems=new HashMap<>();
        for(String sItemkey : pConfig.getKeys(false)){
            if(sItemkey.equals(AFileManager.SEC_CFG_VERSION))
                continue;

            CommentedSection tItemSec=pConfig.getSection(sItemkey);
            if(tItemSec==null)
                continue;
            Material tMate=ItemManager.getMaterial(sItemkey);
            if(tMate==null){
                Log.warn("配置项物品 "+sItemkey+" 不存在");
                continue;
            }

            ItemData tItemData=new ItemData(tMate,pSimpleNode);
            if(tItemData.load(null,tItemSec)){
                ItemData tOld=tItems.put(tMate,tItemData);
                if(tOld!=null){
                    // 调用clone()方法来取消继承的影响
                    // 不使用mix()的原因为,mix()会检查两个是否可以混合
                    tItemData.addAll(tOld.clone().mDamages.values());
                }
            }
        }
        return tItems;
    }

    /**
     * 将items中的数据保存到文件中
     * 
     * @param pConfig
     *            要保存到的配置管理器
     * @param pItems
     *            要存入的数据
     * @return 是否保存成功
     */
    public void saveItemToConfig(CommentedYamlConfig pConfig,HashMap<Material,ItemData> pItems){
        HashSet<String> tOldKeys=new HashSet<>(pConfig.values().keySet());
        tOldKeys.remove(TConfigManager.SEC_CFG_VERSION);
        for(Map.Entry<Material,ItemData> sEntry : pItems.entrySet()){
            String tSecName=sEntry.getKey().name();
            tOldKeys.remove(tSecName);

            if(!sEntry.getValue().save(null,pConfig.getOrCreateSection(tSecName))){
                pConfig.remove(tSecName);
            }
        }
        for(String sOldKey : tOldKeys){
            pConfig.remove(sOldKey);
        }
    }

    public WorldItemList addNewWorld(NoCaseKey pWorld) {
        WorldItemList tItems = this.getWorldTypeItem(pWorld);
        if (tItems.mWorld.equals(pWorld)) return tItems;

        tItems = new WorldItemList(this, pWorld);
        tItems.setConfig((CommandSender)null, (CommentedSection)null);
        tItems.buildEqualInhert();
        tItems.buildEqualItemList((CommandSender)null, false);

        this.mWorldsItems.put(pWorld, tItems);

        this.mPlugin.getConfigManager().getConfig().set(NODE_INHERT_SETTING + "." + pWorld.getRawKey(), Collections.EMPTY_MAP);
        this.mPlugin.getConfigManager().saveConfig(null);

        return tItems;
    }

    /**
     * 依照输入的字符串获得Material
     * <p>
     * 默认先以文本的形式转换字符串为Material,如果Material为null或者为{@link Material#Air},则<br>
     * 尝试将文本转换为数字并使用{@link Material#getMaterial(int)}}的方法获取Material,如果都为<br>
     * null或者{@link Material#Air},那么返回null
     * </p>
     * 
     * @param value
     *            要转换的字符串
     * @return 转换后的 Material
     */
    public static Material getMaterial(String value){
        Material material=Material.getMaterial(value.toUpperCase());
        if(material!=null&&material!=Material.AIR)
            return material;
        try{
            int key=Integer.parseInt(value);
            material=Material.getMaterial(key);
        }catch(NumberFormatException nbfexp){
            return null;
        }
        if(material==null||material==Material.AIR){
            return null;
        }else return material;
    }

    public static String getPreferListFile(String pFileName){
        return ItemManager.PREFER_ITEM_DIR+pFileName+".yml";
    }
}
