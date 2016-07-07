package cc.plugin.banitem.command;

import java.util.ArrayList;

import org.bukkit.command.CommandSender;

import cc.plugin.banitem.CFG;
import cc.plugin.banitem.command.analyse.AParam;
import cc.plugin.banitem.command.analyse.AnalyseMan;

public class CommandParam extends AParamCommand{

    private final AnalyseMan mAnalyseMan;
    private ArrayList<String> mSubCommand=new ArrayList<>();
    private ArrayList<AParam> mModels=new ArrayList<>();
    
    public CommandParam(CommandExc pExector){
        super(pExector);
        this.mAnalyseMan=this.mExector.getAnalyseManager();
        this.mSubCommand.addAll(this.mAnalyseMan.keySet());
        this.mModels.addAll(this.mAnalyseMan.valueSet());
    }

    @Override
    public boolean execute(CommandSender pSender,String[] pArgs){
        if(!pSender.hasPermission(this.mPluginName+".viewparam"))
            return noPermission(pSender);
        if(pArgs.length==0) return send(pSender,this.mAnalyseMan.getHelp());
        if(pArgs.length==1){
            AParam tModel=this.mAnalyseMan.getParamModel(pArgs[0]);
            if(tModel==null) return send(pSender,"&c不存在使用["+pArgs[0]+"]标签的参数模块");
            else return send(pSender,tModel.getHelp());
        }else return help(pSender);
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,boolean pAll){
        ArrayList<String> list=new ArrayList<>();
        if(pSender.hasPermission(this.mPluginName+".viewparam")){
            list.add(CFG.cmd_color+this.mMainCmdLabel+" param [参数标签]");
            list.add(CFG.help_color+"获取插件命令参数的说明");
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

    @Override
    public boolean isParamAllow(Class<? extends AParam> pClazzModel){
        return true;
    }

}
