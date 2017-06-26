package cc.bukkitPlugin.banitem.check.itemlist;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.commons.Log;

public class NBTItemList extends ItemHandler{

    public static final String mNBTFile="NBTCheckList.yml";

    public NBTItemList(ItemManager pItemMan){
        super(pItemMan,ItemHandler.mDefaultWorld,NBTItemList.mNBTFile,"1.0");

        this.mSimpleItem=true;
    }

    @Override
    public boolean reloadConfig(CommandSender pSender){
        if(!super.reloadConfig(pSender)){
            Log.severe(pSender,"NBT检查的物品的配置加载失败");
            return false;
        }
        Log.info(pSender,"共载入"+this.mItems.size()+"个需要检查NBT的物品");
        return true;
    }

    @Override
    public String getCategoryDesc(){
        return "NBT检索列表";
    }

}
