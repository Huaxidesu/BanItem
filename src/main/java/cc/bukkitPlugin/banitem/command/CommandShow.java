package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.banitem.check.datanode.BanData;
import cc.bukkitPlugin.banitem.check.datanode.DamageData;
import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.check.datanode.NBTData;
import cc.bukkitPlugin.banitem.check.itemlist.ModelItemList;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseMan;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseResult;
import cc.bukkitPlugin.banitem.command.analyse.ParamDamage;
import cc.bukkitPlugin.banitem.command.analyse.ParamItem;
import cc.bukkitPlugin.banitem.command.analyse.ParamWorld;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.commons.Log;
import cc.commons.util.CollUtil;
import cc.commons.util.StringUtil;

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

        send(pSender,"物品禁用信息查询");
        send(pSender,"type: "+tCmdParam.mItem.name()+"("+tCmdParam.mItem.getId()+")");
        send(pSender,"damage: "+(tCmdParam.mDamage==null?"未指定":tCmdParam.mDamage));
        send(pSender," ");

        boolean tFind=false;
        ItemManager tItemMan=this.mPlugin.getManager(ItemManager.class);
        LinkedHashSet<WorldItemList> tWorldList=new LinkedHashSet<>();
        HashSet<NoCaseKey> tPreferList=new HashSet<>();
        ItemData tItemData;

        WorldItemList tWorldItem=tItemMan.getWorldTypeItem(tCmdParam.mWorld);
        tWorldList.add(tWorldItem);
        tWorldList.addAll(tWorldItem.mBuildInhert);
        for(WorldItemList sWorldItem : tWorldList){
            tPreferList.addAll(sWorldItem.mBuildPreferItemList);
            if((tItemData=sWorldItem.mItems.get(tCmdParam.mItem))==null)
                continue;

            tFind=true;
            send(pSender,(tCmdParam.mWorld.equals(sWorldItem.getWorld())?"来自 ":"继承自 ")+sWorldItem.getCategoryDesc()+" 的配置");
            sendItemData(pSender,sWorldItem.getCategoryDesc(),tCmdParam,tItemData,(String)null);
            send(pSender," ");
        }

        for(NoCaseKey sKey : tPreferList){
            ModelItemList tItemList=tItemMan.getPreferList(sKey);
            if(tItemList==null||(tItemData=tItemList.mItems.get(tCmdParam.mItem))==null)
                continue;

            tFind=true;
            String tModelId="自定义列表 "+tItemList.mModleName;
            send(pSender,"继承自 "+tModelId+" 的配置");
            sendItemData(pSender,tModelId,tCmdParam,tItemData,"pl:"+AnalyseMan.wrapIfExistSpace(tItemList.mModleName.getRawKey()));
            send(pSender," ");
        }

        if(!tFind){
            send(pSender,"未发现物品"+tCmdParam.mItem.name()+"("+tCmdParam.mItem.getId()+")的禁用配置");
        }

        return true;
    }

    private void sendItemData(CommandSender pSender,String pCategory,AnalyseResult tCmdParam,ItemData pItemData,String pAppendCmd){
        ArrayList<DamageData> tPrintDamage=new ArrayList<>();
        if(tCmdParam.mDamage!=null){
            DamageData td=pItemData.mDamages.get(tCmdParam.mDamage);
            if(td==null){
                send(pSender,pCategory+" 物品["+tCmdParam.mItem.name()+"]中不存在子ID为["+tCmdParam.mDamage+"]的配置");
                return;
            }
            tPrintDamage.add(td);
        }else tPrintDamage.addAll(pItemData.mDamages.values());

        String tMsgPrefix=CFG.cfg_color+"  >";
        String tJsonPrefix=Log.getMsgPrefix()+" "+tMsgPrefix;
        String tCmdSuggest=this.mMainCmdLabel+" remove i:"+tCmdParam.mItem.getId();
        tCmdSuggest+=StringUtil.isEmpty(pAppendCmd)?"":" "+pAppendCmd;

        sendJsonInfo(pSender,tJsonPrefix,tCmdParam.mItem.name()+"("+tCmdParam.mItem.getId()+")",tCmdSuggest);
        sendBaseInfo(pSender,pItemData,tMsgPrefix+"  ");

        for(DamageData sDamage : tPrintDamage){
            String tDamageSuggest=tCmdSuggest+" d:"+sDamage.mValue;
            sendJsonInfo(pSender,tJsonPrefix+"  ","damage@"+sDamage.mValue+":",tDamageSuggest);
            sendBaseInfo(pSender,sDamage,tMsgPrefix+"    ");

            for(NBTData sData : sDamage.mTypeNBT.keySet()){
                String tNBTLabel=sData.getRawNBTLabel();
                String tNLSuggest=tDamageSuggest+" nl:"+AnalyseMan.wrapIfExistSpace(tNBTLabel);

                String tNVSuggest=tNLSuggest;
                if(sData.mNBTValue!=null){
                    tNVSuggest+=" nv:"+AnalyseMan.wrapIfExistSpace(sData.mNBTValue.getRawValue());
                }
                sendJsonInfo(pSender,tJsonPrefix+"    ",sData.mSectionName+":",tNVSuggest);
                sendBaseInfo(pSender,sData,tMsgPrefix+"      ");

                sendJsonInfo(pSender,tJsonPrefix+"      "+NBTData.SEC_NBT_LABEL+": ",tNBTLabel,tNLSuggest);
                if(sData.mNBTValue!=null)
                    send(pSender,tMsgPrefix+"      "+NBTData.SEC_NBT_VALUE+": "+sData.mNBTValue.getRawValue());
                if(sData.mNBTValue!=null)
                    send(pSender,tMsgPrefix+"      "+NBTData.SEC_DEF_NBT_VALUE+": "+sData.mDefNBTValue);
            }
        }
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
            list.add(CFG.help_color+C("MsgOptionalParam")+this.getAllowParam());
            list.add(CFG.help_color+"显示一个物品的指定或全部Damage配置");
        }
        return list;
    }
}
