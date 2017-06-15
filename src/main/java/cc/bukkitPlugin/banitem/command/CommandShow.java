package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.banitem.check.datanode.BanData;
import cc.bukkitPlugin.banitem.check.datanode.DamageData;
import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.check.datanode.NBTData;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseMan;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseResult;
import cc.bukkitPlugin.banitem.command.analyse.ParamDamage;
import cc.bukkitPlugin.banitem.command.analyse.ParamItem;
import cc.bukkitPlugin.banitem.command.analyse.ParamWorld;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.commons.Log;
import cc.commons.util.CollUtil;

public class CommandShow extends AParamCommand{

    public CommandShow(CommandExc pExector){
        super(pExector);

        this.registerParam(ParamDamage.class);
        this.registerParam(ParamItem.class);
        this.registerParam(ParamWorld.class);
    }

    @Override
    public boolean execute(CommandSender pSender,String pLabel,String[] pArgs){
        if(!hasCmdPermission(pSender))
            return noPermission(pSender,this.mLastConstructPermisson);
        if(pArgs.length==1&&pArgs[0].equalsIgnoreCase("help"))
            return help(pSender,pLabel);

        AnalyseResult tCmdParam=buildParam(pSender,pArgs,true,false);
        if(tCmdParam.mBuildError)
            return send(pSender,tCmdParam.mBuildErrorMsg);

        WorldItemList tWorldTypeItem=this.mPlugin.getManager(ItemManager.class).getWorldTypeItem(tCmdParam.mWorld);
        ItemData tItemData=tWorldTypeItem.mItems.get(tCmdParam.mItem);
        if(tItemData==null)
            return send(pSender,"世界 "+tWorldTypeItem.getNamedWorld()+" 中未发现物品["+tCmdParam.mItem.name()+"("+tCmdParam.mItem.getId()+")"+"]的配置");

        ArrayList<DamageData> printDamage=new ArrayList<>();
        if(tCmdParam.mDamage!=null){
            DamageData td=tItemData.mDamages.get(tCmdParam.mDamage);
            if(td==null)
                return send(pSender,"世界 "+tWorldTypeItem.getNamedWorld()+" 物品["+tCmdParam.mItem.name()+"]中不存在子ID为["+tCmdParam.mDamage+"]的配置");
            printDamage.add(td);
        }else printDamage.addAll(tItemData.mDamages.values());

        String prefix=CFG.cfg_color+"  >";
        String jsonPrefix=Log.getMsgPrefix()+" "+prefix;
        send(pSender,"世界:"+tWorldTypeItem.getNamedWorld());
        send(pSender,"damage: "+(tCmdParam.mDamage==null?"未指定":tCmdParam.mDamage));

        String suggest=this.mMainCmdLabel+" remove i:"+tCmdParam.mItem.getId();
        sendJsonInfo(pSender,jsonPrefix,tCmdParam.mItem.name()+"("+tCmdParam.mItem.getId()+")",suggest);
        sendBaseInfo(pSender,tItemData,prefix+"  ");
        for(DamageData sDamage : printDamage){
            String tDamageSuggest=suggest+" d:"+sDamage.mValue;
            sendJsonInfo(pSender,jsonPrefix+"  ","damage@"+sDamage.mValue+":",tDamageSuggest);
            sendBaseInfo(pSender,sDamage,prefix+"    ");

            for(NBTData sData : sDamage.mTypeNBT.keySet()){
                String tNBTLabel=sData.getRawNBTLabel();
                String tNLSuggest=tDamageSuggest+" nl:"+AnalyseMan.wrapIfExistSpace(tNBTLabel);

                String tNVSuggest=tNLSuggest;
                if(sData.mNBTValue!=null){
                    tNVSuggest+=" nv:"+AnalyseMan.wrapIfExistSpace(sData.mNBTValue.getRawValue());
                }
                sendJsonInfo(pSender,jsonPrefix+"    ",sData.mSectionName+":",tNVSuggest);
                sendBaseInfo(pSender,sData,prefix+"      ");

                sendJsonInfo(pSender,jsonPrefix+"      "+NBTData.SEC_NBT_LABEL+": ",tNBTLabel,tNLSuggest);
                if(sData.mNBTValue!=null)
                    send(pSender,prefix+"      "+NBTData.SEC_NBT_VALUE+": "+sData.mNBTValue.getRawValue());
                if(sData.mNBTValue!=null)
                    send(pSender,prefix+"      "+NBTData.SEC_DEF_NBT_VALUE+": "+sData.mDefNBTValue);
            }
        }
        return true;
    }

    private void sendBaseInfo(CommandSender pSender,BanData pData,String pPrefix){
        if(pData.mConfiscate!=null)
            Log.send(pSender,pPrefix+BanData.SEC_CONFISCATE+": "+pData.mConfiscate);
        if(pData.mReason!=null)
            Log.send(pSender,pPrefix+BanData.SEC_REASON+": "+pData.mReason);
        if(CollUtil.isNotEmpty(pData.mFlags)){
            StringBuilder tSB=new StringBuilder();
            for(Flag sFlag : pData.mFlags)
                tSB.append(',').append(sFlag.getName());
            Log.send(pSender,pPrefix+BanData.SEC_Flag+": "+tSB.deleteCharAt(0).toString());
        }
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,String pLabel){
        ArrayList<String> list=new ArrayList<>();
        if(pSender.hasPermission(this.mPluginName+".show")){
            list.add(CFG.cmd_color+this.mMainCmdLabel+" show [参数:值]...");
            list.add(CFG.help_color+"可选的参数: "+this.getAllowParam());
            list.add(CFG.help_color+"显示一个物品的指定或全部Damage配置");
        }
        return list;
    }
}
