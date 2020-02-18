package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.check.itemlist.ModelItemList;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseResult;
import cc.bukkitPlugin.banitem.command.analyse.ParamDamage;
import cc.bukkitPlugin.banitem.command.analyse.ParamItem;
import cc.bukkitPlugin.banitem.command.analyse.ParamNBTLabel;
import cc.bukkitPlugin.banitem.command.analyse.ParamNBTValue;
import cc.bukkitPlugin.banitem.command.analyse.ParamPreferList;
import cc.bukkitPlugin.banitem.command.analyse.ParamWorld;
import cc.bukkitPlugin.banitem.manager.ItemManager;

public class CommandRemove extends AParamCommand{

    public CommandRemove(CommandExc pExector){
        super(pExector);

        this.registerParam(ParamDamage.class);
        this.registerParam(ParamItem.class);
        this.registerParam(ParamNBTLabel.class);
        this.registerParam(ParamNBTValue.class);
        this.registerParam(ParamWorld.class);
        this.registerParam(ParamPreferList.class);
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

        if(tCmdParam.mCurrentItem!=null&&tCmdParam.mDamage==null&&tCmdParam.mCurrentItem.getType()==tCmdParam.mItem)
            tCmdParam.mDamage=Integer.valueOf(tCmdParam.mCurrentItem.getDurability());

        if(tCmdParam.mNBTLabel!=null&&tCmdParam.mDamage==null){
            if(tCmdParam.mCurrentItem!=null)
                tCmdParam.mDamage=Integer.valueOf(tCmdParam.mCurrentItem.getDurability());
            else tCmdParam.mDamage=-1;
        }

        ItemManager tItemMan=this.mPlugin.getManager(ItemManager.class);
        if(tCmdParam.mPreferList!=null){
            ModelItemList tPreferList=tItemMan.getPreferList(tCmdParam.mPreferList);
            if(tPreferList==null){
                return send(pSender,C("MsgPreferListNotFound","%list%",tCmdParam.mPreferList));
            }
            tPreferList.remove(pSender,tCmdParam);
        }else{
            WorldItemList tItems = tItemMan.getWorldTypeItem(tCmdParam.mWorld);
            if(tCmdParam.mWorld!=null&&!tItems.mWorld.equals(tCmdParam.mWorld)){
                return send(pSender,C("MsgRemoveNoWorldFound","%world%",tCmdParam.mWorld.getRawKey()));
            }
            tItems.remove(pSender,tCmdParam);
        }

        return true;
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,String pLabel){
        ArrayList<String> helps=new ArrayList<>();
        if(hasCmdPermission(pSender)){
            helps.add(CFG.cmd_color+this.mMainCmdLabel+" remove [参数:值]...");
            helps.add(CFG.help_color+C("MsgOptionalParam")+this.getAllowParam());
            helps.add(CFG.help_color+"从指定物品列表移除命令物品配置项");
        }
        return helps;
    }

}
