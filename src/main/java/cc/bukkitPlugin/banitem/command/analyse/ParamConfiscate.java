package cc.bukkitPlugin.banitem.command.analyse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.command.AParamCommand;
import cc.bukkitPlugin.util.Function;


public class ParamConfiscate extends AParam{

    private HashMap<String,Boolean> mAllowCase=new HashMap<>();
    
    public ParamConfiscate(BanItem pPlugin,AnalyseMan pAnalyor){
        super(pPlugin,pAnalyor);
        
        this.mLabels=new String[]{"c","confiscate"};
        this.mAllowCase.put("t",true);
        this.mAllowCase.put("true",true);
        this.mAllowCase.put("yes",true);
        this.mAllowCase.put("f",false);
        this.mAllowCase.put("false",false);
        this.mAllowCase.put("no",false);
        
    }

    @Override
    public AnalyseResult handle(CommandSender pSender,AnalyseResult pCmdParam,String pArg){
        Boolean tResult=this.mAllowCase.get(pArg.toLowerCase());
        if(tResult==null)
            return pCmdParam.buildError("未知的没收选项["+pArg+"]");
        pCmdParam.mConfiscate=tResult;
        return pCmdParam.buildSuccess();
    }

    @Override
    public ArrayList<String> tabComplete(CommandSender pSender,AParamCommand pCommand,String[] pArgs){
        String tLabel=this.mLabels[0]+':',tPart="";
        if(Function.isNotEmpty(pArgs)){
            String[] tParts=pArgs[pArgs.length-1].toLowerCase().split(":",2);
            if(tParts.length>=1)
                tLabel=tParts[0]+':';
            if(tParts.length>=2)
                tPart=tParts[1];
        }

        ArrayList<String> tFitStrs=new ArrayList<>();
        for(String sCase : this.mAllowCase.keySet()){
            if(sCase.startsWith(tPart)){
                tFitStrs.add(tLabel+sCase);
                if(tFitStrs.size()>=50)
                    break;
            }
        }
        return tFitStrs;
    }

    @Override
    public ArrayList<String> getHelp(){
        ArrayList<String> tHelps=new ArrayList<>();
        tHelps.add(CFG.cmd_color+"  "+Arrays.toString(this.mLabels));
        tHelps.add(CFG.help_color+"    设置禁用的物品是否没收");
        tHelps.add(CFG.help_color+"    如果未设置,则默认继承于物品节点的没收配置");
        return tHelps;
    }

}
