package cc.bukkitPlugin.banitem.command;

import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseMan;
import cc.bukkitPlugin.commons.plugin.command.TCommandExc;
import cc.bukkitPlugin.commons.plugin.command.TCommandHelp;

public class CommandExc extends TCommandExc<BanItem> implements CommandExecutor,TabCompleter{

    protected final AnalyseMan mAnalyseMan;
    
    /**
     * 必须在配置文件启用后才能调用此方法
     * @param pPlugin
     */
    public CommandExc(BanItem pPlugin){
        super(pPlugin,"banitem",true);
        
        this.mAnalyseMan=new AnalyseMan(this.mPlugin);
        this.registerSubCommand();
    }

    protected AnalyseMan getAnalyManager(){
        return this.mAnalyseMan;
    }
    
    protected void registerSubCommand(){
        this.register(new TCommandHelp<BanItem,CommandExc>(this));

        this.register(new CommandAdd(this));
        //this.register(new CommandCheck(this));
        this.register(new CommandNBT(this));
        this.register(new CommandNBTDump(this));
        this.register(new CommandParam(this));
        this.register(new CommandReload(this));
        this.register(new CommandRemove(this));
        this.register(new CommandScan(this));
        this.register(new CommandTp(this));
        this.register(new CommandMark(this));
        this.register(new CommandShow(this));
    }

}