package cc.bukkitPlugin.banitem.check.itemlist;

import java.io.File;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.commons.Log;
import cc.commons.commentedyaml.CommentedSection;

public class WorldItemList extends ItemHandler{

    /** 禁用文件名 */
    public static final String mBanFile="BanItems.yml";
    /** 继承设置的节点名 */
    public static final String NODE_INHERT="Inhert";
    /** 偏好设置的节点名 */
    public static final String NODE_PREFER="Prefer";

    /** 世界名字 */
    public final String mNamedWorld;
    /** 世界名字 */
    public final NoCaseKey mWorld;

    /** 自定义加载的物品列表 */
    public HashSet<NoCaseKey> mPreferItemList=new HashSet<>();
    /** 不继承的自定义加载物品列表 */
    public HashSet<NoCaseKey> mDePreferItemList=new HashSet<>();
    /** 等价的自定义加载的物品列表 */
    public HashSet<NoCaseKey> mBuildPreferItemList=new HashSet<>();
    /** 配置文件中的世界物品继承 */
    public HashSet<WorldItemList> mInhert=new HashSet<>();
    /** 配置文件中的不继承的世界物品配置 */
    public HashSet<WorldItemList> mDeInhert=new HashSet<>();
    /** 子节点,用于在物品列表更新时使用 */
    public HashSet<WorldItemList> mChildren=new HashSet<>();
    /** 等价的世界物品继承 */
    public HashSet<WorldItemList> mBuildInhert=new HashSet<>();
    /** 等级的世界物品禁用列表,包括继承的和自定的物品列表 */
    public HashMap<Material,ItemData> mBuildItems=new HashMap<>();

    public WorldItemList(ItemManager pItemMan,NoCaseKey pWorld){
        super(pItemMan,pWorld,WorldItemList.getFile(pWorld),ItemManager.mBanItemFileVersion);

        this.mWorld=pWorld;
        this.mNamedWorld=pWorld.equals(ItemHandler.mDefaultWorld)?"全局":pWorld.toString();

        this.mSimpleItem=false;
    }

    @Override
    protected boolean checkUpdate(){
        return this.mItemMan.checkUpdate(this);
    }

    public void setConfig(CommandSender pSender,CommentedSection pSection){
        this.mInhert.clear();
        this.mDeInhert.clear();
        this.mBuildInhert.clear();
        this.mPreferItemList.clear();
        this.mDePreferItemList.clear();
        this.mBuildPreferItemList.clear();
        this.mChildren.clear();

        if(pSection==null){ // 如果继承节点为空,加入默认的世界继承
            if(!this.mWorld.equals(ItemHandler.mDefaultWorld))
                this.mInhert.add(this.mItemMan.mDefaultItemList);
            return;
        }else{
            List<String> tList=pSection.getStringList(WorldItemList.NODE_INHERT);
            if(!tList.isEmpty()){
                for(String sInhertStr : tList){
                    boolean tDeInhert=sInhertStr.startsWith("-");
                    if(tDeInhert) sInhertStr=sInhertStr.substring(1);
                    WorldItemList tItemList=this.mItemMan.mWorldsItems.get(NoCaseKey.create(sInhertStr));
                    if(tItemList==null){
                        Log.warn(pSender,this.getCategoryDesc()+" 继承了未知世界 "+sInhertStr+" 的配置");
                        continue;
                    }

                    if(tDeInhert){
                        this.mDeInhert.add(tItemList);
                    }else{
                        this.mInhert.add(tItemList);
                    }
                }
            }else if(!this.mWorld.equals(ItemHandler.mDefaultWorld)&&!pSection.contains(WorldItemList.NODE_INHERT)){
                this.mInhert.add(this.mItemMan.mDefaultItemList);
            }
            this.mInhert.removeAll(this.mDeInhert);

            // 读入自定义物品列表配置
            for(String sKey : pSection.getStringList(WorldItemList.NODE_PREFER)){
                boolean tDeInhert=sKey.startsWith("-");
                if(tDeInhert){
                    sKey=sKey.substring(1);
                    this.mDePreferItemList.add(NoCaseKey.create(sKey));
                }else{
                    this.mPreferItemList.add(NoCaseKey.create(sKey));
                }
            }
            this.mPreferItemList.removeAll(this.mDePreferItemList);
        }

    }

    @Override
    public boolean reloadConfig(CommandSender pSender){
        if(!super.reloadConfig(pSender)){
            Log.severe(pSender,"世界 "+this.mNamedWorld+" 的禁用物品配置加载失败");
            return false;
        }
        Log.info(pSender,"世界 "+this.mNamedWorld+" 共载入 "+this.mItems.size()+" 个禁用物品配置");
        return true;
    }

    @Override
    public ItemData getItemData(Material pMate){
        return this.mBuildItems.get(pMate);
    }

    @Override
    public void onItemListChange(CommandSender pSender){
        super.onItemListChange(pSender);
        // 重建等价物品缓存
        this.buildEqualItemList(pSender,true);
    }

    /**
     * 根据当前的继承设置,建立等价的继承设置
     * <p>
     * 例如,B继承于A,C继承于B,那么C的等价继承就是A和B
     * </p>
     */
    public void buildEqualInhert(){
        this.mBuildInhert.clear();
        this.buildEqualInhert(this);
        this.mBuildInhert.removeAll(this.mDeInhert);
        
        this.mBuildPreferItemList.clear();
        this.mBuildPreferItemList.addAll(this.mPreferItemList);
        for(WorldItemList sList : this.mBuildInhert){
            this.mBuildPreferItemList.addAll(sList.mPreferItemList);
        }
        this.mBuildPreferItemList.removeAll(this.mDePreferItemList);
    }

    private void buildEqualInhert(WorldItemList pSource){
        for(WorldItemList sItem : this.mInhert){
            if(sItem!=pSource&&pSource.mBuildInhert.add(sItem)){
                sItem.mChildren.add(pSource);
                sItem.buildEqualInhert(pSource);
            }
        }
    }

    /**
     * 构建等价禁用物品列表
     * 
     * @param pSender
     *            请求发起者
     * @param pbuildChild
     *            是否同时重新构建子节点
     */
    public void buildEqualItemList(CommandSender pSender,boolean pbuildChild){
        this.buildEqualItemList(pSender,pbuildChild,new HashSet<ItemHandler>());
    }

    public void buildEqualItemList(CommandSender pSender,boolean pbuildChild,Collection<ItemHandler> pAlreadyBuild){
        if(!pAlreadyBuild.add(this))
            return;

        this.mBuildItems.clear();
        ItemManager.mixItemList(this.mBuildItems,this.mItems);
        for(ItemHandler sInhert : this.mBuildInhert){ // 混合继承的物品列表
            ItemManager.mixItemList(this.mBuildItems,sInhert.mItems);
        }
        HashMap<Material,ItemData> tItemList=null;
        for(NoCaseKey sKey : this.mBuildPreferItemList){
            if((tItemList=this.mItemMan.getPreferListItem(sKey))!=null){
                ItemManager.mixItemList(this.mBuildItems,tItemList);
            }
        }
        if(pbuildChild){
            for(WorldItemList sWorldItem : this.mChildren){
                sWorldItem.buildEqualItemList(pSender,pbuildChild,pAlreadyBuild);
            }
        }
    }

    private static String getFile(NoCaseKey pWorld){
        if(pWorld.equals(ItemHandler.mDefaultWorld)){
            return WorldItemList.mBanFile;
        }else{
            return ItemManager.WORLD_ITEM_DIR+pWorld+File.separator+WorldItemList.mBanFile;
        }
    }

    public NoCaseKey getWorld(){
        return this.mWorld;
    }

    @Override
    public String getCategoryDesc(){
        return "世界禁用列表 "+this.mNamedWorld;
    }

}
