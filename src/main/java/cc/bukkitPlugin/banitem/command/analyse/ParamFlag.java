package cc.bukkitPlugin.banitem.command.analyse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.banitem.command.AParamCommand;
import cc.bukkitPlugin.util.Function;
import cc.bukkitPlugin.util.StringUtil;


public class ParamFlag extends AParam{

    public ParamFlag(BanItem pPlugin,AnalyseMan pAnalyor){
        super(pPlugin,pAnalyor);
        this.mLabels=new String[]{"f","flag"};
    }

    @Override
    public AnalyseResult handle(CommandSender pSender,AnalyseResult pCmdParam,String pArg){
        ArrayList<String> rawFlags=StringUtil.splitNoEmpty(pArg,',');
        HashSet<Flag> tFlags=new HashSet<>();
        for(String sRawFlag : rawFlags){
            sRawFlag=sRawFlag.trim();
            if(sRawFlag.isEmpty())
                continue;
            if(sRawFlag.equals("*")||sRawFlag.equalsIgnoreCase("all")||sRawFlag.equalsIgnoreCase("any")){
                tFlags.addAll(Function.asList(Flag.values()));
                break;
            }else{
                Flag tFlag=Flag.getFlag(sRawFlag);
                if(tFlag==null){
                    return pCmdParam.buildError("未知的Flag名称["+sRawFlag+"]");
                }
                tFlags.add(tFlag);
            }
        }
        if(!tFlags.isEmpty()){
            pCmdParam.mFlags=tFlags;
        }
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
        for(Flag sFlag : Flag.values()){
            String tCase=sFlag.getName();
            if(tCase.toLowerCase().startsWith(tPart)){
                tFitStrs.add(tLabel+tCase);
                if(tFitStrs.size()>=50)
                    break;
            }
        }
        tFitStrs.add(tLabel+"*");
        tFitStrs.add(tLabel+"all");
        tFitStrs.add(tLabel+"any");
        return tFitStrs;
    }

    @Override
    public ArrayList<String> getHelp(){
        ArrayList<String> tHelps=new ArrayList<>();
        tHelps.add(CFG.cmd_color+"  "+Arrays.toString(this.mLabels));
        tHelps.add(CFG.help_color+"    设置物品禁用的权限,用逗号分隔多个权限");
        tHelps.add(CFG.help_color+"    如果未设置,则默认继承于物品节点的权限");
        return tHelps;
    }

}
