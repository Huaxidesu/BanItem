package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.util.plugin.command.TCommandReload;

public class CommandReload extends TCommandReload<BanItem,CommandExc>{

    public CommandReload(CommandExc pExector){
        super(pExector);
        this.mSubCmd.add("list");
    }

    @Override
    public boolean execute(CommandSender pSender,String pLabel,String[] pArgs){
        if(pArgs.length>1)
            return errorArgsNumber(pSender,pArgs.length);
        String cmdLabel="plugin";
        if(pArgs.length>0)
            cmdLabel=pArgs[0];
        if(cmdLabel.equalsIgnoreCase("list")){
            if(!hasCmdPermission(pSender,"list"))
                return noPermission(pSender,this.mLastConstructPermisson);
            this.mPlugin.getManager(ItemManager.class).reloadConfig(pSender);
            return true;
        }else return super.execute(pSender,pLabel,pArgs);
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,String pLabel){
        ArrayList<String> list=new ArrayList<>();
        String tUsagePrefix=CFG.cmd_color+this.mMainCmdLabel+" reload ";
        if(hasCmdPermission(pSender,"plugin")){
            list.add(tUsagePrefix+"[plugin]");
            list.add(CFG.help_color+this.C("HelpReloadPlugin"));
        }
        if(hasCmdPermission(pSender,"config")){
            list.add(tUsagePrefix+" reload config");
            list.add(CFG.help_color+this.C("HelpReloadConfig"));
        }
        if(hasCmdPermission(pSender,"lang")){
            list.add(tUsagePrefix+"lang");
            list.add(CFG.help_color+this.C("HelpReloadLang"));
        }
        if(hasCmdPermission(pSender,"list")){
            list.add(tUsagePrefix+"list");
            list.add(CFG.help_color+"重新加载黑名单,禁用列表,NBT检查名单");
        }
        return list;
    }

    @Override
    protected void onSubCmdHelpWrite(CommandSender pSender,String pLabel,List<String> pHelps,String pSubCmd){}

}
