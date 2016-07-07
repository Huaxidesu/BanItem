package cc.plugin.banitem;

import org.bukkit.command.PluginCommand;
import org.bukkit.event.HandlerList;

import cc.plugin.banitem.api.ModAPIMan;
import cc.plugin.banitem.check.ItemCheck;
import cc.plugin.banitem.command.CommandExc;
import cc.plugin.banitem.listener.BlockListener;
import cc.plugin.banitem.listener.PlayerListener;
import cc.plugin.banitem.manager.ConfigMan;
import cc.plugin.banitem.manager.LangMan;
import cc.plugin.banitem.manager.PermissionMan;
import cc.util.banitem.pluginmodel.ABukkitPlugin;
import cc.util.banitem.pluginmodel.INeedConfig;

public class BanItem extends ABukkitPlugin{

    private PlayerListener mPL;
    private BlockListener mBL;
    private ItemCheck mBanChecker;
    private PermissionMan mPermissionMan;
    private CommandExc mCmdExc;

    public BanItem(){
        super("BanItem");
        this.prefix="§c[§7BanItem§c]§b";
        this.logpre="[BanItem]";
    }

    public static BanItem getInstance(){
        return (BanItem)BanItem.mInstance;
    }

    /**
     * 此函数中不要进行模块间的互相调用<br />
     * 调用操作请在reload函数中进行
     */
    public void onEnable(){
        info("插件开始初始化!");
        ModAPIMan.init();
        this.mLangManager=new LangMan(this);
        this.mConfigManager=new ConfigMan(this);
        this.mPermissionMan=new PermissionMan(this);
        this.mBanChecker=new ItemCheck(this);
        this.mPL=new PlayerListener(this);
        this.mBL=new BlockListener(this);
        this.mCmdExc=new CommandExc(this);
        PluginCommand cmd=this.getCommand("banitem");
        if(cmd!=null){
            cmd.setExecutor(this.mCmdExc);
            cmd.setTabCompleter(this.mCmdExc);
        }
        this.reloadPlugin();
        info("插件初始化完毕!");
    }

    @Override
    public void onDisable(){
        this.mClearModel.clear();
        this.mConfigModels.clear();
        HandlerList.unregisterAll(this.mBL);
        HandlerList.unregisterAll(this.mPL);
        this.mBanChecker.saveConfig();
        this.mConfigManager.saveConfig();
    }

    public CommandExc getCommandExc(){
        return this.mCmdExc;
    }

    public PermissionMan getPermissionManager(){
        return this.mPermissionMan;
    }

    public ItemCheck getItemChecker(){
        if(this.mBanChecker==null) this.mBanChecker=new ItemCheck(this);
        return this.mBanChecker;
    }

    public ConfigMan getConfigManager(){
        if(this.mConfigManager==null) this.mConfigManager=new ConfigMan(this);
        return (ConfigMan)this.mConfigManager;
    }

    /**
     * 重载插件所有配置
     */
    @Override
    public void reloadPlugin(){
        // 先重载依赖最低的插件,然后重载被依赖度最高的插件
        this.mLangManager.reloadConfig();
        this.reloadConfig();
        this.mBanChecker.reloadConfig();
    }

    /**
     * 只重载配置文件和IReload模块
     */
    @Override
    public void reloadConfig(){
        if(!this.mConfigManager.reloadConfig()) return;
        this.prefix=CFG.chat_prefix+CFG.chat_color;
        for(INeedConfig sReloadModel : this.mConfigModels){
            sReloadModel.setConfig();
        }
        this.info("所有模块已经读入配置");
    }

}
