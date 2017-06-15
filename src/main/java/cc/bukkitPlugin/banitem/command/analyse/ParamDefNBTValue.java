package cc.bukkitPlugin.banitem.command.analyse;

import java.util.ArrayList;
import java.util.Arrays;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.command.AParamCommand;

public class ParamDefNBTValue extends AParam{

    public ParamDefNBTValue(BanItem pPlugin,AnalyseMan pAnalyor){
        super(pPlugin,pAnalyor);
        this.mLabels=new String[]{"dnv","defnbtvalue"};
    }

    @Override
    public AnalyseResult handle(CommandSender pSender,AnalyseResult pCmdParam,String pArg){
        pCmdParam.mDefNBTValue=pArg;
        return pCmdParam.buildSuccess();
    }

    @Override
    public ArrayList<String> tabComplete(CommandSender pSender,AParamCommand pCommand,String[] pArgs){
        return new ArrayList<>(0);
    }

    @Override
    public ArrayList<String> getHelp(){
        ArrayList<String> tHelps=new ArrayList<>();
        tHelps.add(CFG.cmd_color+"  "+Arrays.toString(this.mLabels));
        tHelps.add(CFG.help_color+"    设置物品因某个NBT标签的值被禁用时替换成的默认值");
        return tHelps;
    }

}
