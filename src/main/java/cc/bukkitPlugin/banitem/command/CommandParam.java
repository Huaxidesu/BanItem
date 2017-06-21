package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.command.analyse.AParam;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseMan;
import cc.bukkitPlugin.commons.plugin.command.TACommandBase;

public class CommandParam extends TACommandBase<BanItem,CommandExc>{

    /**参数分析器*/
    protected final AnalyseMan mAnalyseMan;

    public CommandParam(CommandExc pExector){
        super(pExector,1);

        this.mAnalyseMan=pExector.getAnalyManager();
        this.mSubCmd.addAll(this.mAnalyseMan.keySet());
    }

    @Override
    public boolean execute(CommandSender pSender,String pLabel,String[] pArgs){
        if(!hasCmdPermission(pSender))
            return noPermission(pSender,this.mLastConstructPermisson);
        if(pArgs.length==0||pArgs[0].equalsIgnoreCase("help"))
            return send(pSender,this.mAnalyseMan.getHelp());

        if(pArgs.length==1){
            AParam tModel=this.mAnalyseMan.getParamModel(pArgs[0]);
            if(tModel==null)
                return send(pSender,"§c不存在使用["+pArgs[0]+"]标签的参数模块");
            else return send(pSender,tModel.getHelp());
        }else return errorArgsNumber(pSender,pArgs.length);
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,String pLabel){
        ArrayList<String> tHelps=new ArrayList<>();
        if(hasCmdPermission(pSender)){
            tHelps.add(CFG.cmd_color+this.mMainCmdLabel+" param [参数标签]");
            tHelps.add(CFG.help_color+"获取插件命令参数的说明");
        }
        return tHelps;
    }
}
