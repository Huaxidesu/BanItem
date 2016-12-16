package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.check.datanode.DamageData;
import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.check.itemlist.NBTItemList;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseResult;
import cc.bukkitPlugin.banitem.command.analyse.ParamDamage;
import cc.bukkitPlugin.banitem.command.analyse.ParamItem;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.util.Function;
import cc.bukkitPlugin.util.Log;
import cc.bukkitPlugin.util.tellraw.Tellraw;

public class CommandNBT extends AParamCommand{

    public CommandNBT(CommandExc pExector){
        super(pExector,1,"nbt");

        this.mSubCmd.add("add");
        this.mSubCmd.add("remove");
        this.mSubCmd.add("show");

        this.registerParam(ParamItem.class);
        this.registerParam(ParamDamage.class);
    }

    @Override
    public boolean execute(CommandSender pSender,String pLabel,String[] pArgs){
        if(pArgs.length==1&&pArgs[0].equalsIgnoreCase("help"))
            return help(pSender,pLabel);

        String tSubLabel=pArgs[0].toLowerCase();
        if(!this.mSubCmd.contains(tSubLabel))
            return unknowChildCommand(pSender,pLabel,tSubLabel);
        if(!hasCmdPermission(pSender,tSubLabel))
            return noPermission(pSender,this.mLastConstructPermisson);

        AnalyseResult tCmdParam=buildbuildParam(pSender,pArgs,true,false);
        if(tCmdParam.mBuildError)
            return send(pSender,tCmdParam.mBuildErrorMsg);

        NBTItemList tItems=this.mPlugin.getManager(ItemManager.class).getNBTItemList();
        if(tSubLabel.equalsIgnoreCase("add")){
            tItems.add(pSender,tCmdParam);
        }else if(tSubLabel.equalsIgnoreCase("remove")){
            tItems.remove(pSender,tCmdParam);
        }else if(tSubLabel.equalsIgnoreCase("show")){
            ItemData tItemData=tItems.getItemData(tCmdParam.mItem);
            if(tItemData==null)
                return send(pSender,"&c未在NBT检查物品列表中发现物品 "+tCmdParam.mItem.name());

            Tellraw tRawPrefix=Log.getMsgPrefixTellraw().addText(CFG.link_color+"  |");
            String tSuggest=this.mMainCmdLabel+" nbt remove i:"+tCmdParam.mItem.name();
            sendJsonInfo(pSender,tRawPrefix.clone(),tCmdParam.mItem.name()+"("+tCmdParam.mItem.getId()+")",tSuggest);
            for(DamageData sDData : tItemData.mDamages.values()){
                String tSubSug=tSuggest+" d:"+sDData.mValue;
                sendJsonInfo(pSender,tRawPrefix.clone().addRawText("  "),ItemData.mDamageSectionPrefix+sDData.mValue,tSubSug);
            }
        }else{
            return unknowChildCommand(pSender,pLabel,tSubLabel);
        }
        return true;
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,String pLabel){
        ArrayList<String> tHelps=new ArrayList<>();
        if(hasCmdPermission(pSender,"add")){
            tHelps.add(CFG.cmd_color+this.mMainCmdLabel+" nbt add");
            tHelps.add(CFG.help_color+"添加 NBT检查物品");
        }
        if(hasCmdPermission(pSender,"show")){
            tHelps.add(CFG.cmd_color+this.mMainCmdLabel+" nbt show");
            tHelps.add(CFG.help_color+"显示输入指令配置中的所有 NBT检查物品");
        }
        if(hasCmdPermission(pSender,"remove")){
            tHelps.add(CFG.cmd_color+this.mMainCmdLabel+" nbt remove");
            tHelps.add(CFG.help_color+"移除 NBT检查物品");
        }
        return tHelps;
    }

    @Override
    public ArrayList<String> getTabSubCmd(CommandSender pSender,String pLabel,String[] pArgs){
        if(pArgs==null||pArgs.length<=1){
            return Function.copy(new ArrayList<String>(),this.mSubCmd);
        }
        return super.getTabSubCmd(pSender,pLabel,pArgs);
    }

}
