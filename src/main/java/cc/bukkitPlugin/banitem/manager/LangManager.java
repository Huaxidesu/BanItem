package cc.bukkitPlugin.banitem.manager;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.TLangManager;

public class LangManager extends TLangManager<BanItem>{

    public LangManager(BanItem pPlugin){
        super(pPlugin,"lang.yml","1.0");
    }

    @Override
    public boolean reloadConfig(CommandSender pSender){
        if(!super.reloadConfig(pSender)){
            Log.warn(pSender,C("MsgErrorHappendWhenReloadLang"));
            return false;
        }
        this.checkUpdate();
        this.addDefaults();
        this.reloadModles();
        Log.info(pSender,C("MsgLangReloaded"));
        return this.saveConfig(null);
    }

    @Override
    protected void addDefaults(){
        super.addDefaults();
        this.mConfig.addDefault("MsgThisItemIsBaned","§c该物品已被封禁");
        this.mConfig.addDefault("MsgThisItemIsBanedUseFlag","§c该物品已被限制使用权限");
        this.mConfig.addDefault("MsgThisBlockIsBaned","§c该方块已被封禁,禁止交互");
        this.mConfig.addDefault("MsgYouShouldHoldItemInHand","§c你的手上应该拿着东西");
        this.mConfig.addDefault("MsgAlreadyAddItemToBanList","已经添加物品%item%到封禁列表");
        this.mConfig.addDefault("MsgRemoveNoWorldFound","§c世界 %world% 使用了默认的禁用配置, 无法进行删除操作,如需删除默认配置,请移除w,world参数,");
        this.mConfig.addDefault("MsgAddNoWorldFound","§c世界 %world% 使用了默认的禁用配置, 无法进行添加操作,如需添加默认配置,请移除w,world参数,");
        this.mConfig.addDefault("MsgPreferListNotFound","§c自定义列表 %list% 不存在");
        this.mConfig.addDefault("MsgOptionalParam","可选的参数: ");
        this.mConfig.addDefault("MsgAutoCreateWorldInhertConfig","为世界 \"%world%\" 自动创建了继承配置");
    }

}
