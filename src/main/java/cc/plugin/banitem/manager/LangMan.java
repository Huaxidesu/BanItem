package cc.plugin.banitem.manager;

import cc.util.banitem.filemanager.ALangManager;
import cc.util.banitem.pluginmodel.ABukkitPlugin;


public class LangMan extends ALangManager{

    public LangMan(ABukkitPlugin pPlugin){
        super(pPlugin,"lang.yml","1.0");
    }
    
    @Override
    public boolean reloadConfig(){
        if(!super.reloadConfig()) return false;
        this.checkUpdate();
        this.addDefaults();
        return this.saveConfig();
    }
    
    @Override
    protected void addDefaults(){
        this.mConfig.addDefault("CmdErrorHappedWhenHandlerCmd","&c在处理命令时发生了错误");
        this.mConfig.addDefault("CmdUnknowCommand","&c未知的命令");
        this.mConfig.addDefault("CmdUnknowChildCommand","&c未知的子命令");
        this.mConfig.addDefault("CmdNoPermitDoThisCommand","&c没有权限执行该命令");
        this.mConfig.addDefault("CmdConfigReloaded","已经重载配置");
        this.mConfig.addDefault("CmdPluginReloaded","已经重载插件");
        this.mConfig.addDefault("CmdConsoleNotAllow","&c控制台不允许执行该命令");
        this.mConfig.addDefault("CmdGetHelp","获取帮助");
        this.mConfig.addDefault("CmdLangReloacded","已经重载语言文件");
        this.mConfig.addDefault("MsgErrorHappendPlaceContanctAdmin","&c插件发生了内部错误,请联系管理员");
        this.mConfig.addDefault("HelpReloadHelp","&2获取有关子命令reload的帮助");
        this.mConfig.addDefault("HelpReloadLang","&2重载语言文件,部分语言可能会有延迟");
        this.mConfig.addDefault("HelpReloadAll","&2重载插件配置");
        this.mConfig.addDefault("WordInput","输入");
        this.mConfig.addDefault("HelpBanHelp","&2获取有关/banitem ban相关指令的帮助");
        this.mConfig.addDefault("HelpBanAddHelp","&2添加手上的物品到封禁列表");
        this.mConfig.addDefault("HelpBanCheckHelp","&2检查手上的物品是否在封禁列表");
        this.mConfig.addDefault("HelpBanRemoveHelp","&2从封禁列表移除手上的物品");
        this.mConfig.addDefault("HelpBanuseHelp","&2获取有关/banitem use相关指令的帮助");
        this.mConfig.addDefault("HelpBanuseAddHelp","&2添加手上的物品到禁用列表");
        this.mConfig.addDefault("HelpBanuseCheckHelp","&2检查手上的物品是否在禁用列表");
        this.mConfig.addDefault("HelpBanuseRemoveHelp","&2从禁用列表移除手上的物品");
        this.mConfig.addDefault("MsgThisItemIsBaned","&c该物品已被封禁");
        this.mConfig.addDefault("MsgThisItemIsBanedUseFlag","&c该物品已被限制使用权限");
        this.mConfig.addDefault("MsgThisBlockIsBaned","&c该方块已被封禁,禁止交互");
        this.mConfig.addDefault("MsgYouShouldHoldItemInHand","&c你的手上应该拿着东西");
        this.mConfig.addDefault("MsgAlreadyAddItemToBanList","已经添加物品%item%到封禁列表");
    }

}
