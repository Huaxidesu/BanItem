package cc.bukkitPlugin.banitem.api.invGettor;

import java.util.Collection;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

import cc.bukkitPlugin.commons.plugin.manager.apiManager.IModel;

public interface IInvGettor extends IModel{

    /**
     * 初始化一个模块
     * @return  是否初始化成功
     */
    boolean init();

    /**获取模块的名字*/
    String getName();

    /**获取模块所属插件*/
    Plugin getPlugin();
    
    /**获取模块的背包*/
    Collection<Inventory> getInventory(Player pPlayer);

}
