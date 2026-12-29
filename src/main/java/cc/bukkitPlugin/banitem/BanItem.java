package cc.bukkitPlugin.banitem;

import cc.bukkitPlugin.banitem.api.invGettor.InvGettorManager;
import cc.bukkitPlugin.banitem.check.ItemCheck;
import cc.bukkitPlugin.banitem.command.CommandExc;
import cc.bukkitPlugin.banitem.listener.BlockListener;
import cc.bukkitPlugin.banitem.listener.ChunkListener;
import cc.bukkitPlugin.banitem.listener.PlayerListener;
import cc.bukkitPlugin.banitem.manager.ConfigManager;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.manager.LangManager;
import cc.bukkitPlugin.banitem.manager.PermissionMan;
import cc.bukkitPlugin.banitem.manager.SeizureMan;
import cc.bukkitPlugin.banitem.protect.MarkListener;
import cc.bukkitPlugin.banitem.protect.ProtectMarkManager;
import cc.bukkitPlugin.commons.plugin.ABukkitPlugin;

public class BanItem extends ABukkitPlugin<BanItem>{

    private PlayerListener mPL;
    private BlockListener mBL;
    private MarkListener mMarkListener;
    private CommandExc mCmdExc;

    /**
     * 此函数中不要进行模块间的互相调用<br />
     * 调用操作请在reload函数中进行
     */
    public void onEnable(){
        //注册管理器
        this.setLangManager(new LangManager(this));
        this.registerManager(this.getLangManager());
        this.setConfigManager(new ConfigManager(this));
        this.registerManager(this.getConfigManager());
        this.registerManager(new PermissionMan(this));
        this.registerManager(new ItemCheck(this));
        this.registerManager(new ItemManager(this));
        //没收播报管理器,需在ItemCheck之后注册,ItemCheck在检查背包时会调用该管理器
        this.registerManager(new SeizureMan(this));
        //设施保护标记管理器：在配置重载阶段载入 ProtectMarks.yml，命令与监听器通过它访问注册表
        this.registerManager(new ProtectMarkManager(this));
        //初始化API
        this.registerManager(InvGettorManager.getInstance());
        //注册监听器
        this.mPL=new PlayerListener(this);
        this.mBL=new BlockListener(this);
        this.mMarkListener=new MarkListener(this);
        new ChunkListener(this);
        //绑定命令管理器
        this.mCmdExc=new CommandExc(this);
        //初始化管理器并载入配置
        this.reloadPlugin(null);
    }

    public CommandExc getCommandExc(){
        return this.mCmdExc;
    }

    public ConfigManager getConfigManager(){
        return (ConfigManager)super.getConfigManager();
    }

    public SeizureMan getSeizureMan(){
        return this.getManager(SeizureMan.class);
    }

    public ProtectMarkManager getProtectMarkManager(){
        return this.getManager(ProtectMarkManager.class);
    }

    public static BanItem getInstance(){
        return ABukkitPlugin.getInstance(BanItem.class);
    }

}