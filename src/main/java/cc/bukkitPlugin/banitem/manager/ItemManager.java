package cc.bukkitPlugin.banitem.manager;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.check.itemlist.ItemHandler;
import cc.bukkitPlugin.banitem.check.itemlist.NBTItemList;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.util.Function;
import cc.bukkitPlugin.util.Log;
import cc.bukkitPlugin.util.config.CommentedSection;
import cc.bukkitPlugin.util.config.CommentedYamlConfig;
import cc.bukkitPlugin.util.plugin.INeedConfig;
import cc.bukkitPlugin.util.plugin.INeedReload;
import cc.bukkitPlugin.util.plugin.manager.AManager;
import cc.bukkitPlugin.util.plugin.manager.fileManager.AConfigManager;
import cc.bukkitPlugin.util.plugin.manager.fileManager.AFileManager;

public class ItemManager extends AManager<BanItem> implements INeedConfig,INeedReload{

    public static final String WORLD_ITEM_DIR="WorldItem"+File.separator;;
    public static final String NODE_PREFER_ITEMLIST="PreferItemList";

    private boolean mFirstInit=true;
    /**默认的世界配置*/
    private WorldItemList mDefaultItemList=null;
    /**NBT物品配置*/
    private NBTItemList mNBTItemList=null;
    /**自定义的Mod物品列表,key为去掉后缀的文件名,value为该文件的配置*/
    private final HashMap<NoCaseKey,HashMap<Material,ItemData>> mPreferItemList=new HashMap<>();
    /**对应世界的禁用物品*/
    private final HashMap<NoCaseKey,WorldItemList> mWorldsItems=new HashMap<>();

    public ItemManager(BanItem pPlugin){
        super(pPlugin);
        this.mPlugin.registerConfigModel(this);
        this.mPlugin.registerReloadModel(this);

        this.mDefaultItemList=new WorldItemList(this,ItemHandler.mDefaultWorld);
        this.mNBTItemList=new NBTItemList(this);
    }

    public NBTItemList getNBTItemList(){
        return this.mNBTItemList;
    }

    public boolean shouldCheckNBT(Material pMate,int pDamage){
        ItemData tItemData=this.getNBTItemList().getItemData(pMate);
        return tItemData!=null&&tItemData.shouldCheck(pDamage);
    }

    @Override
    public void setConfig(CommandSender pSender){
        CommentedYamlConfig tConfig=this.mPlugin.getConfigManager().getConfig();
        CommentedSection tInhertSection=tConfig.getOrCreateSection("InhertItemList");
        HashMap<NoCaseKey,WorldItemList> tWorldsItems=new HashMap<>();
        if(this.mDefaultItemList==null){
            this.mDefaultItemList=new WorldItemList(this,ItemHandler.mDefaultWorld);
            if(!this.mFirstInit){
                this.mDefaultItemList.reloadConfig(pSender);
            }
        }
        tWorldsItems.put(ItemHandler.mDefaultWorld,this.mDefaultItemList);
        HashMap<NoCaseKey,CommentedSection> tWorldSection=new HashMap<>();
        //  第一步,先创建所有的世界物品实例
        for(String sWorldKey : tInhertSection.getKeys(false)){
            NoCaseKey tWorld=NoCaseKey.create(sWorldKey);
            WorldItemList tItemList=this.mWorldsItems.get(tWorld);
            if(tItemList==null){ // 重复利用WorldTypeItem实例,并减少配置的读入次数
                tItemList=new WorldItemList(this,tWorld);
                if(!this.mFirstInit){
                    tItemList.reloadConfig(pSender);
                }
            }else{
                tItemList.mInhert.clear();
                tItemList.mBuildInhert.clear();
                tItemList.mPreferItemList.clear();
                tItemList.mBuildItems.clear();
                tItemList.mChildren.clear();
            }
            tWorldsItems.put(tWorld,new WorldItemList(this,tWorld));
            tWorldSection.put(tWorld,tInhertSection.getSection(sWorldKey));
        }

        // 第二步,载入继承设置
        List<String> tList=null;
        for(Map.Entry<NoCaseKey,WorldItemList> sEntry : tWorldsItems.entrySet()){
            NoCaseKey tWorld=sEntry.getKey();
            CommentedSection tSection=tWorldSection.get(tWorld);

            if(tSection==null){
                if(!sEntry.getKey().equals(ItemHandler.mDefaultWorld)){
                    sEntry.getValue().mInhert.add(this.mDefaultItemList);
                }
                continue;
            }

            // 读入世界继承配置
            tList=tSection.getStringList("Inhert");
            if(!tList.isEmpty()){
                for(String sInhertStr : tList){
                    WorldItemList tItemList=tWorldsItems.get(NoCaseKey.create(sInhertStr));
                    if(tItemList==null){
                        Log.warn(pSender,"世界 "+sEntry.getValue().getNamedWorld()+" 继承了未知世界 "+sInhertStr+" 的配置");
                        continue;
                    }
                    sEntry.getValue().mInhert.add(tItemList);
                }
            }else{
                sEntry.getValue().mInhert.add(this.mDefaultItemList);
            }

            // 读入自定义物品列表配置
            for(String sKey : tSection.getStringList(NODE_PREFER_ITEMLIST)){
                sEntry.getValue().mPreferItemList.add(NoCaseKey.create(sKey));
            }

        }

        // 第三步,建立等价继承
        for(Map.Entry<NoCaseKey,WorldItemList> sEntry : tWorldsItems.entrySet()){
            sEntry.getValue().buildEqualInhert();
        }

        this.mWorldsItems.clear();
        this.mWorldsItems.putAll(tWorldsItems);
        if(this.mFirstInit){
            this.mFirstInit=false;
        }else{
            this.buildEqualItemList(pSender);
        }
    }

    /**
     * 重载世界物品列表
     * @param pSender 命令发起者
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

        // 载入自定义列表
        this.mPreferItemList.clear();
        File tLoadDir=new File(this.mPlugin.getDataFolder(),ItemManager.NODE_PREFER_ITEMLIST+File.separator);
        if(tLoadDir.isDirectory()){
            File[] tFileList=tLoadDir.listFiles();
            if(!Function.isEmpty(tFileList)){
                CommentedYamlConfig tConfig=new CommentedYamlConfig();
                for(File sFile : tFileList){
                    if(!sFile.getName().toLowerCase().endsWith(".yml"))
                        continue;
                    String tListName=sFile.getName().substring(0,sFile.getName().length()-4);
                    if(tConfig.loadFromFile(sFile)){
                        this.mPreferItemList.put(NoCaseKey.create(tListName),this.loadItemFromConfig(tConfig,false));
                    }
                }
            }
        }else{
            tLoadDir.mkdirs();
        }
        this.buildEqualItemList(pSender);
        return true;
    }

    /**
     * 根据等价继承配置,自定义物品列表配置,合并禁用物品列表到BuildItems中
     */
    protected void buildEqualItemList(CommandSender pSender){
        // 检查自定义物品列表是否存在
        for(WorldItemList sWorldList : this.mWorldsItems.values()){
            for(NoCaseKey sKey : sWorldList.mPreferItemList){
                if(!this.mPreferItemList.keySet().contains(sKey))
                    Log.warn(pSender,"世界 "+sWorldList.getNamedWorld()+" 配置的自定义物品列表 "+sKey+" 不存在");
            }
        }

        for(Map.Entry<NoCaseKey,WorldItemList> sEntry : this.mWorldsItems.entrySet()){
            sEntry.getValue().buildEqualItemList(pSender,false);
        }
    }

    public HashMap<Material,ItemData> getPreferListItem(NoCaseKey pListName){
        return this.mPreferItemList.get(pListName);
    }

    /**
     * 混合两个物品列表
     * @param pMixTo        混合来源
     * @param pMixFrom      要混合到的目标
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
     * @param pWorld 指定的世界名,如果null则为默认
     * @param pListType 列表类型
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
     * @param pConfig 要保存到的配置管理器
     * @param pSimpleNode 是否为简单节点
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
                Log.warn("配置项物品 "+sItemkey+" 不存在,将会在下次保存时移除");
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
     * @param pConfig 要保存到的配置管理器
     * @param pItems 要存入的数据
     * @return 是否保存成功
     */
    public void saveItemToConfig(CommentedYamlConfig pConfig,HashMap<Material,ItemData> pItems){
        HashSet<String> tOldKeys=new HashSet<>(pConfig.values().keySet());
        tOldKeys.remove(AConfigManager.SEC_CFG_VERSION);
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

    /**
     * 依照输入的字符串获得Material
     * <p>
     * 默认先以文本的形式转换字符串为Material,如果Material为null或者为{@link Material#Air},则<br>
     * 尝试将文本转换为数字并使用{@link Material#getMaterial(int)}}的方法获取Material,如果都为<br>
     * null或者{@link Material#Air},那么返回null
     * </p>
     * @param value         要转换的字符串
     * @return              转换后的 Material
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
        return ItemManager.NODE_PREFER_ITEMLIST+File.separator+pFileName+".yml";
    }

}
