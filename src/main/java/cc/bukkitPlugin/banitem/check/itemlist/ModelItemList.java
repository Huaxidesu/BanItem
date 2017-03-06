package cc.bukkitPlugin.banitem.check.itemlist;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.commons.Log;

public class ModelItemList extends ItemHandler{

    public final String mModleName;

    public ModelItemList(ItemManager pItemMan,String pModelName){
        super(pItemMan,ItemHandler.mDefaultWorld,ItemManager.PREFER_ITEM_DIR+pModelName+".yml",ItemManager.mBanItemFileVersion);
        this.mModleName=pModelName;
    }

    @Override
    protected boolean checkUpdate(){
        return this.mItemMan.checkUpdate(this);
    }

    @Override
    public boolean reloadConfig(CommandSender pSender){
        if(!super.reloadConfig(pSender)){
            Log.severe(pSender,"自定义列表 "+this.mModleName+" 的禁用物品配置加载失败");
            return false;
        }
        Log.info(pSender,"自定义列表 "+this.mModleName+" 共载入 "+this.mItems.size()+" 个禁用物品配置");
        return true;
    }
}
