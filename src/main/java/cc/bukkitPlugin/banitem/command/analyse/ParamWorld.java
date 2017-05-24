package cc.bukkitPlugin.banitem.command.analyse;

import java.util.ArrayList;
import java.util.Arrays;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.check.itemlist.ItemHandler;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.command.AParamCommand;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.commons.util.CollUtil;

public class ParamWorld extends AParam{

    public ParamWorld(BanItem pPlugin,AnalyseMan pAnalyor){
        super(pPlugin,pAnalyor);
        this.mLabels=new String[]{"w","world"};
    }

    @Override
    public AnalyseResult handle(CommandSender pSender,AnalyseResult pCmdParam,String pArg){
        if(pArg.equalsIgnoreCase(ItemHandler.mDefaultWorld.getRawKey())||pArg.equals("*")){
            pCmdParam.mWorld=ItemHandler.mDefaultWorld;
            return pCmdParam.buildSuccess();
        }
        World tWorld=Bukkit.getWorld(pArg);
        if(tWorld==null){
            return pCmdParam.buildError("世界 "+pArg+" 不存在");
        }
        pCmdParam.mWorld=NoCaseKey.create(pArg);
        WorldItemList tItemList=this.mPlugin.getManager(ItemManager.class).getWorldTypeItem(pCmdParam.mWorld);
        if(!tItemList.getWorld().equals(pCmdParam.mWorld)){
            return pCmdParam.buildError("多世界继承中未配置世界 "+pArg+" ,因此 "+pArg+" 指定无效");
        }else{
            return pCmdParam.buildSuccess();
        }
    }

    @Override
    public ArrayList<String> tabComplete(CommandSender pSender,AParamCommand pCommand,String[] pArgs){
        String tLabel=this.mLabels[0]+':',tPart="";
        if(CollUtil.isNotEmpty(pArgs)){
            String[] tParts=pArgs[pArgs.length-1].toLowerCase().split(":",2);
            if(tParts.length>=1)
                tLabel=tParts[0]+':';
            if(tParts.length>=2)
                tPart=tParts[1];
        }

        ArrayList<String> tFitStrs=new ArrayList<>();
        for(World sWorld : Bukkit.getWorlds()){
            String tCase=sWorld.getName();
            if(tCase.toLowerCase().startsWith(tPart)){
                tFitStrs.add(tLabel+tCase);
                if(tFitStrs.size()>=50)
                    break;
            }
        }
        tFitStrs.add(tLabel+ItemHandler.mDefaultWorld.getRawKey());
        return tFitStrs;
    }

    @Override
    public ArrayList<String> getHelp(){
        ArrayList<String> help=new ArrayList<>();
        help.add(CFG.cmd_color+"  "+Arrays.toString(this.mLabels));
        help.add(CFG.help_color+"    设置操作的世界,\""+ItemHandler.mDefaultWorld.getRawKey()+"\"代表默认世界");
        help.add(CFG.help_color+"    如果未设置,则为默认世界配置");
        return help;
    }

}
