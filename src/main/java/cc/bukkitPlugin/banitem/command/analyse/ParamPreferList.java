package cc.bukkitPlugin.banitem.command.analyse;

import java.util.ArrayList;
import java.util.Arrays;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.command.AParamCommand;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;

public class ParamPreferList extends AParam{

    public ParamPreferList(BanItem pPlugin,AnalyseMan pAnalyor){
        super(pPlugin,pAnalyor);
        this.mLabels=new String[]{"pl","PreferList"};
    }

    @Override
    public AnalyseResult handle(CommandSender pSender,AnalyseResult pCmdParam,String pArg){
        pCmdParam.mPreferList=NoCaseKey.create(pArg);
        if(!this.mPlugin.getManager(ItemManager.class).mPreferItemList.containsKey(pCmdParam.mPreferList)){
            return pCmdParam.buildError("自定义禁用列表 "+pCmdParam.mPreferList+" 不存在");
        }
        return pCmdParam.buildSuccess();
    }

    @Override
    public ArrayList<String> tabComplete(CommandSender pSender,AParamCommand pCommand,String[] pArgs){
        ArrayList<String> tTabs=new ArrayList<>();
        if(pArgs==null||pArgs.length==0)
            return tTabs;
        String[] params=pArgs[pArgs.length-1].split(":",2);
        String tLabel=params[0]+":";

        ItemManager tItemMan=this.mPlugin.getManager(ItemManager.class);
        for(NoCaseKey sKey : tItemMan.mPreferItemList.keySet()){
            tTabs.add(tLabel+sKey.getRawKey());
        }
        return tTabs;
    }

    @Override
    public ArrayList<String> getHelp(){
        ArrayList<String> tHelp=new ArrayList<>();
        tHelp.add(CFG.cmd_color+"  "+Arrays.toString(this.mLabels));
        tHelp.add(CFG.help_color+"    设置操作的自定义列表,此参数设置后,world参数将会无效");
        return tHelp;
    }

}
