package cc.bukkitPlugin.banitem.check.itemlist;

import java.util.HashSet;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.commons.Log;

public class ModelItemList extends ItemHandler{

    public final NoCaseKey mModleName;

    public ModelItemList(ItemManager pItemMan,String pModelName){
        super(pItemMan,ItemHandler.mDefaultWorld,ItemManager.PREFER_ITEM_DIR+pModelName+".yml",ItemManager.mBanItemFileVersion);
        this.mModleName=NoCaseKey.create(pModelName);
    }

    @Override
    protected boolean checkUpdate(){
        return this.mItemMan.checkUpdate(this);
    }

    @Override
    public boolean reloadConfig(CommandSender pSender){
        if(!super.reloadConfig(pSender)){
            Log.severe(pSender,this.getCategoryDesc()+" 的物品禁用配置加载失败");
            return false;
        }
        Log.info(pSender,this.getCategoryDesc()+" 共载入 "+this.mItems.size()+" 个物品禁用配置");
        return true;
    }

    @Override
    public String getCategoryDesc(){
        return "自定义禁用列表 "+this.mModleName;
    }

    @Override
    public void onItemListChange(CommandSender pSender){
        HashSet<ItemHandler> tBuildeds=new HashSet<>();
        for(WorldItemList sList : this.mItemMan.mWorldsItems.values()){
            if(sList.mBuildPreferItemList.contains(this.mModleName)){
                sList.buildEqualItemList(pSender,true,tBuildeds);
            }
        }
    }

}
