package cc.bukkitPlugin.banitem.check.itemlist;

import java.io.File;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.util.Log;

public class WorldItemList extends ItemHandler{

    public static final String mBanFile="BanItems.yml";

    /**自定义加载的物品列表*/
    public HashSet<NoCaseKey> mPreferItemList=new HashSet<>();
    /**等价的自定义加载的物品列表*/
    public HashSet<NoCaseKey> mBuildPreferItemList=new HashSet<>();
    /**配置文件中的世界物品继承*/
    public HashSet<WorldItemList> mInhert=new HashSet<>();
    /**子节点,用于在物品列表更新时使用*/
    public HashSet<WorldItemList> mChildren=new HashSet<>();
    /**等价的世界物品继承*/
    public HashSet<WorldItemList> mBuildInhert=new HashSet<>();
    /**等级的世界物品禁用列表,包括继承的和自定的物品列表*/
    public HashMap<Material,ItemData> mBuildItems=new HashMap<>();

    public WorldItemList(ItemManager pItemMan,NoCaseKey pWorld){
        super(pItemMan,pWorld,WorldItemList.getFile(pWorld),"1.0");
        
        this.mItemType="禁用物品";
        this.mSimpleItem=false;
    }

    @Override
    public boolean reloadConfig(CommandSender pSender){
        if(!super.reloadConfig(pSender)){
            Log.severe(pSender,"世界 "+this.mNamedWorld+" 的禁用物品配置加载失败");
            return false;
        }
        Log.info(pSender,"世界 "+this.mNamedWorld+" 共载入"+this.mItems.size()+"个禁用物品配置");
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
     * <p>例如,B继承于A,C继承于B,那么C的等价继承就是A和B</p>
     */
    public void buildEqualInhert(){
        this.mBuildInhert.clear();
        this.mBuildPreferItemList.clear();
        this.buildEqualInhert(this);
        this.mBuildPreferItemList.addAll(this.mPreferItemList);
        for(WorldItemList sList : this.mBuildInhert){
            this.mBuildPreferItemList.addAll(sList.mPreferItemList);
        }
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
     * @param pSender       请求发起者
     * @param pbuildChild   是否同时重新构建子节点
     */
    public void buildEqualItemList(CommandSender pSender,boolean pbuildChild){
        this.buildEqualItemList(pSender,pbuildChild,new HashSet<ItemHandler>());
    }

    private void buildEqualItemList(CommandSender pSender,boolean pbuildChild,Collection<ItemHandler> pAlreadyBuild){
        if(!pAlreadyBuild.add(this))
            return;

        this.mBuildItems.clear();
        this.mBuildItems.putAll(this.mItems);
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
                sWorldItem.buildEqualItemList(pSender,false,pAlreadyBuild);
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

}
