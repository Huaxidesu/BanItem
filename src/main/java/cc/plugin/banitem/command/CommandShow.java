package cc.plugin.banitem.command;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import cc.plugin.banitem.CFG;
import cc.plugin.banitem.check.Damage;
import cc.plugin.banitem.check.DamageList;
import cc.plugin.banitem.check.ItemCheck;
import cc.plugin.banitem.command.analyse.AnalyseResult;
import cc.plugin.banitem.command.analyse.ParamDamage;
import cc.plugin.banitem.command.analyse.ParamItem;
import cc.plugin.banitem.command.analyse.ParamListType;
import cc.plugin.banitem.core.BanItemEnume.ListType;
import cc.util.banitem.JsonExtra;
import cc.util.banitem.JsonExtra.ClickAction;
import cc.util.banitem.JsonExtra.Color;
import cc.util.banitem.JsonExtra.HoverAction;
import cc.util.banitem.JsonExtra.Style;


public class CommandShow extends AParamCommand{

    public CommandShow(CommandExc pExector){
        super(pExector);
        this.registerParam(ParamItem.class);
        this.registerParam(ParamDamage.class);
        this.registerParam(ParamListType.class);
    }
        
    @Override
    public boolean execute(CommandSender pSender,String[] pArgs){
        if(!pSender.hasPermission(this.mPluginName+".show"))
            return noPermission(pSender);
        AnalyseResult tCmdParam=this.mExector.getAnalyseManager().buildParam(pSender,this,pArgs);
        if(tCmdParam.mBuildError)
            return send(pSender,tCmdParam.mBuildErrorMsg);
        if(tCmdParam.mListType==null)
            tCmdParam.mListType=ListType.BAN;
        if(tCmdParam.mItem==null){
            if(!(pSender instanceof Player))
                return send(pSender,"&c参数[i,item]是必须的");
            Player tPlayer=(Player)pSender;
            ItemStack tItem=tPlayer.getItemInHand();
            if(tItem==null||tItem.getType()==Material.AIR)
                return send(pSender,"&c未指定参数[i,item],且手上没有拿着东西");
            tCmdParam.mItem=tItem.getType();
        }
        ItemCheck itemCheck=this.mPlugin.getItemChecker();
        HashMap<Material,DamageList> oplist=itemCheck.selcetCheckList(tCmdParam.mListType);
        
        DamageList tDamageList=oplist.get(tCmdParam.mItem);
        if(tDamageList==null)
            return send(pSender,tCmdParam.mListType.getName()+"中未发现物品["+tCmdParam.mItem.name()+"]的配置");
        ArrayList<Damage> printDamage=new ArrayList<>();
        if(tCmdParam.mDamage!=null){
            Damage td=tDamageList.get(tCmdParam.mDamage);
            if(td==null)
                return send(pSender,tCmdParam.mListType.getName()+"物品["+tCmdParam.mItem.name()+"]不存在子ID为["+tCmdParam.mDamage+"]的配置");
            printDamage.add(td);
        }else printDamage.addAll(tDamageList.values());
        
        String prefix=CFG.cfg_color+"  |";
        String jsonPrefix=this.mPlugin.getChatPrefix()+" "+prefix;
        String opListLabel=tCmdParam.mListType.name().toLowerCase();
        send(pSender,"当前查询列表: "+tCmdParam.mListType.getName());
        send(pSender,"damage: "+(tCmdParam.mDamage==null?"未指定":tCmdParam.mDamage));
        send(pSender,prefix+tCmdParam.mItem.name());
        for(Damage sDamage : printDamage){
            String suggest="/banitem remove t:"+opListLabel+" i:"+tCmdParam.mItem.getId()+" d:"+sDamage.mValue;
            if(tCmdParam.mListType==ListType.NBT){
                this.sendJsonInfo(pSender,jsonPrefix+"  ","damage@"+sDamage.mValue+": {}",suggest);
                continue;
            }else this.sendJsonInfo(pSender,jsonPrefix+"  ","damage@"+sDamage.mValue+":",suggest);
            if(tCmdParam.mListType==ListType.NBT) continue;
            send(pSender,prefix+"    reason: "+sDamage.getReason());
            Set<String> nbtLabels=sDamage.getNBTLabelSet();
            if(nbtLabels.isEmpty())
                send(pSender,prefix+"    nbt: {}");
            else{
                send(pSender,prefix+"    nbt:");
                for(String snbtLabel : nbtLabels){
                    this.sendJsonInfo(pSender,jsonPrefix+"      ",snbtLabel,suggest+" nl:"+snbtLabel);
                    ArrayList<String> nbtValues=sDamage.getNBTValues(snbtLabel);
                    for(String snbtValue : nbtValues)
                        this.sendJsonInfo(pSender,jsonPrefix+"        ",snbtValue,suggest+" nl:"+snbtLabel+" nv:"+snbtValue);
                }
            }
        }
        return true;
    }

    private void sendJsonInfo(CommandSender pSender,String pPrefix,String pText,String pSuggest){
        JsonExtra container=new JsonExtra(pPrefix,Color.aqua);
        JsonExtra text=new JsonExtra(CFG.link_color+pText,Color.blue);
        text.setStyle(Style.underline);
        text.setHoverEvent(HoverAction.show_text,"点击生成删除命令");
        text.setClickEvent(ClickAction.suggest_command,pSuggest);
        container.addExtra(text);
        container.sendToPlayer(pSender);
    }
    
    @Override
    public ArrayList<String> getHelp(CommandSender pSender,boolean pAll){
        ArrayList<String> list=new ArrayList<>();
        if(pSender.hasPermission(this.mPluginName+".show")){
            list.add(CFG.cmd_color+this.mMainCmdLabel+" show [参数:值]...");
            list.add(CFG.help_color+"可选的参数: "+this.getAllowParam());
            list.add(CFG.help_color+"显示一个物品的指定或全部Damage配置");
        }
        return list;
    }
    
    @Override
    public ArrayList<String> getSubCommand(){
        return this.getAllowParam();
    }
    
    @Override
    public int getMaxArgumentLength(){
        return 4;
    }

}
