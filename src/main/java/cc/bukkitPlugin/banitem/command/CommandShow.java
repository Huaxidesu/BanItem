package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;
import java.util.Set;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.banitem.check.datanode.BanData;
import cc.bukkitPlugin.banitem.check.datanode.DamageData;
import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.check.datanode.NBTData;
import cc.bukkitPlugin.banitem.check.itemlist.ItemHandler;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseResult;
import cc.bukkitPlugin.banitem.command.analyse.ParamDamage;
import cc.bukkitPlugin.banitem.command.analyse.ParamItem;
import cc.bukkitPlugin.banitem.command.analyse.ParamWorld;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.util.Function;
import cc.bukkitPlugin.util.Log;

public class CommandShow extends AParamCommand{

    public CommandShow(CommandExc pExector){
        super(pExector,"show");
        this.registerParam(ParamItem.class);
        this.registerParam(ParamDamage.class);
        this.registerParam(ParamWorld.class);
    }

    @Override
    public boolean execute(CommandSender pSender,String pLabel,String[] pArgs){
        if(!pSender.hasPermission(this.mPluginName+"."+this.getCommandLabel()))
            return noPermission(pSender);
        AnalyseResult tCmdParam=this.mAnalyseMan.buildParam(pSender,this,pArgs);
        if(tCmdParam.mBuildError)
            return send(pSender,tCmdParam.mBuildErrorMsg);

        if(tCmdParam.mItem==null){
            if(!(pSender instanceof Player))
                return send(pSender,"&c参数[i,item]是必须的");
            Player tPlayer=(Player)pSender;
            ItemStack tItem=tPlayer.getItemInHand();
            if(tItem==null||tItem.getType()==Material.AIR)
                return send(pSender,"&c未指定参数[i,item],且手上没有拿着东西");
            tCmdParam.mItem=tItem.getType();
        }

        if(tCmdParam.mWorld==null&&pSender instanceof Player)
            tCmdParam.mWorld=NoCaseKey.create(((Player)pSender).getWorld().getName());
        ItemHandler tWorldTypeItem=this.mPlugin.getManager(ItemManager.class).getWorldTypeItem(tCmdParam.mWorld);

        ItemData tDamageList=tWorldTypeItem.getItemData(tCmdParam.mItem);
        if(tDamageList==null)
            return send(pSender,"世界 "+tWorldTypeItem.getNamedWorld()+" 中未发现物品["+tCmdParam.mItem.name()+"("+tCmdParam.mItem.getId()+")"+"]的配置");
        ArrayList<DamageData> printDamage=new ArrayList<>();
        if(tCmdParam.mDamage!=null){
            DamageData td=tDamageList.mDamages.get(tCmdParam.mDamage);
            if(td==null)
                return send(pSender,"世界 "+tWorldTypeItem.getNamedWorld()+" 物品["+tCmdParam.mItem.name()+"]中不存在子ID为["+tCmdParam.mDamage+"]的配置");
            printDamage.add(td);
        }else printDamage.addAll(tDamageList.mDamages.values());

        String prefix=CFG.cfg_color+"  |";
        String jsonPrefix=Log.getMsgPrefix()+" "+prefix;
        send(pSender,"世界:"+tWorldTypeItem.getNamedWorld());
        send(pSender,"damage: "+(tCmdParam.mDamage==null?"未指定":tCmdParam.mDamage));
        
        String suggest="/banitem remove i:"+tCmdParam.mItem.getId();
        sendJsonInfo(pSender,jsonPrefix,tCmdParam.mItem.name()+"("+tCmdParam.mItem.getId()+")",suggest);
        for(DamageData sDamage : printDamage){
            suggest+=" d:"+sDamage.mValue;
            sendJsonInfo(pSender,jsonPrefix+"  ","damage@"+sDamage.mValue+":",suggest);

            send(pSender,prefix+"    reason: "+sDamage.getReason());
            Set<NBTData> tNBTDatas=sDamage.mTypeNBT.keySet();
            if(!tNBTDatas.isEmpty()){
                send(pSender,prefix+"    nbt:");
                for(NBTData sData : tNBTDatas){
                    String tCmd=suggest+" nl:"+sData.mNBTLabel;
                    String tText=sData.mNBTLabel;
                    if(sData.mNBTValue!=null){
                        tCmd+=" nv:"+sData.mNBTValue.getRawValue();
                        tText+=": "+sData.mNBTValue.getRawValue();
                    }
                    sendJsonInfo(pSender,jsonPrefix+"      ",tText,tCmd);
                }
            }
        }
        return true;
    }
    
    private void sendBaseInfo(CommandSender pSender,BanData pData,String pPrefix){
        if(pData.mConfiscate!=null)
            Log.send(pSender,pPrefix+"Confiscate: "+pData.mConfiscate);
        if(pData.mReason!=null)
            Log.send(pSender,pPrefix+"Reason: "+pData.mReason);
        if(Function.isNotEmpty(pData.mFlags)){
            StringBuilder tSB=new StringBuilder();
            for(Flag sFlag : pData.mFlags)
                tSB.append(',').append(sFlag.getName());
            Log.send(pSender,pPrefix+"Flags: "+tSB.deleteCharAt(0).toString());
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

    @Override
    public int getMaxArgumentLength(String pLabel){
        return 3;
    }

}
