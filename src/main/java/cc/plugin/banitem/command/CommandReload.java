package cc.plugin.banitem.command;

import java.util.ArrayList;
import org.bukkit.command.CommandSender;

import cc.plugin.banitem.CFG;

public class CommandReload extends ACommandBase{

    private final ArrayList<String> mSubCommand=new ArrayList<>();
    
    public CommandReload(CommandExc pExector){
        super(pExector);
        this.mSubCommand.add("all");
        this.mSubCommand.add("config");
        this.mSubCommand.add("help");
        this.mSubCommand.add("lang");
        this.mSubCommand.add("list");
    }

    @Override
    public boolean execute(CommandSender pSender,String[] pArgs){
        String cmdLabel="all";
        if(pArgs.length>0) cmdLabel=pArgs[0];
        if(cmdLabel.equalsIgnoreCase("all")){
            if(!pSender.hasPermission(this.mPluginName+".reload.all"))
                return noPermission(pSender);
            this.mPlugin.reloadPlugin();
            return send(pSender,this.C("CmdPluginReloaded"));
        }else if(cmdLabel.equalsIgnoreCase("config")){
            if(!pSender.hasPermission(this.mPluginName+".reload.config"))
                return noPermission(pSender);
            this.mPlugin.reloadConfig();
            return send(pSender,this.C("CmdConfigReloaded"));
        }else if(cmdLabel.equalsIgnoreCase("help")){
            if(!pSender.hasPermission(this.mPluginName+".reload.help"))
                return noPermission(pSender);
            return help(pSender);
        }else if(cmdLabel.equalsIgnoreCase("lang")){
            if(!pSender.hasPermission(this.mPluginName+".reload.lang"))
                return noPermission(pSender);
            this.mPlugin.getLangManager().reloadConfig();
            return send(pSender,this.C("CmdLangReloacded"));
        }else if(cmdLabel.equalsIgnoreCase("list")){
            if(!pSender.hasPermission(this.mPluginName+".reload.list"))
                return noPermission(pSender);
            if(this.mPlugin.getItemChecker().reloadConfig())
                return send(pSender,"已经重载黑名单,禁用,NBT检查列表");
            else return send(pSender,"&c加载列表时发生了错误,请检查控制台输出");
        }else return unKnowChildCommand(pSender,cmdLabel);
    }

    @Override
    public ArrayList<String> getHelp(CommandSender sender,boolean pAll){
        ArrayList<String> list=new ArrayList<>();
        if(pAll&&sender.hasPermission(this.mPluginName+".reload.help")){
            list.add(CFG.cmd_color+this.mMainCmdLabel+" reload help");
            list.add(CFG.help_color+this.C("HelpReloadHelp"));
        }
        if(sender.hasPermission(this.mPluginName+".reload.all")){
            list.add(CFG.cmd_color+this.mMainCmdLabel+" reload [all]");
            list.add(CFG.help_color+this.C("HelpReloadAll"));
        }
        if(sender.hasPermission(this.mPluginName+".reload.config")){
            list.add(CFG.cmd_color+this.mMainCmdLabel+" reload config");
            list.add(CFG.help_color+"重载插件配置");
        }
        if(sender.hasPermission(this.mPluginName+".reload.lang")){
            list.add(CFG.cmd_color+this.mMainCmdLabel+" reload lang");
            list.add(CFG.help_color+this.C("HelpReloadLang"));
        }
        if(sender.hasPermission(this.mPluginName+".reload.list")){
            list.add(CFG.cmd_color+this.mMainCmdLabel+" reload list");
            list.add(CFG.help_color+"重新加载黑名单,禁用列表,NBT检查名单");
        }
        return list;
    }
   
    @Override
    public ArrayList<String> getSubCommand(){
        return this.mSubCommand;
    }
    
    @Override
    public int getMaxArgumentLength(){
        return 2;
    }
    
}
