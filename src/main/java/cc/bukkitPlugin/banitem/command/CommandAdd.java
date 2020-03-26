package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.check.itemlist.ModelItemList;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.check.nbtvalue.ANBTValue;
import cc.bukkitPlugin.banitem.check.nbtvalue.ExpressNBTValue;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseResult;
import cc.bukkitPlugin.banitem.command.analyse.ParamConfiscate;
import cc.bukkitPlugin.banitem.command.analyse.ParamDamage;
import cc.bukkitPlugin.banitem.command.analyse.ParamDefNBTValue;
import cc.bukkitPlugin.banitem.command.analyse.ParamFlag;
import cc.bukkitPlugin.banitem.command.analyse.ParamItem;
import cc.bukkitPlugin.banitem.command.analyse.ParamNBTLabel;
import cc.bukkitPlugin.banitem.command.analyse.ParamNBTValue;
import cc.bukkitPlugin.banitem.command.analyse.ParamPreferList;
import cc.bukkitPlugin.banitem.command.analyse.ParamReason;
import cc.bukkitPlugin.banitem.command.analyse.ParamWorld;
import cc.bukkitPlugin.banitem.manager.ItemManager;

public class CommandAdd extends AParamCommand{

    public CommandAdd(CommandExc pExector){
        super(pExector);
        this.registerParam(ParamDamage.class);
        this.registerParam(ParamItem.class);
        this.registerParam(ParamNBTLabel.class);
        this.registerParam(ParamNBTValue.class);
        this.registerParam(ParamDefNBTValue.class);
        this.registerParam(ParamWorld.class);

        this.registerParam(ParamConfiscate.class);
        this.registerParam(ParamFlag.class);
        this.registerParam(ParamReason.class);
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
        if(tCmdParam.mCurrentItem!=null&&tCmdParam.mDamage==null)
            tCmdParam.mDamage=Integer.valueOf(tCmdParam.mCurrentItem.getDurability());

        if(tCmdParam.mNBTValue!=null){
            if(tCmdParam.mNBTValue.toLowerCase().startsWith(ExpressNBTValue.mHeadMark)){
                if(!ExpressNBTValue.isValidExpress(tCmdParam.mNBTValue.substring(ExpressNBTValue.mHeadMark.length()),pSender,true))
                    return true;
                tCmdParam.mNBTObjValue=new ExpressNBTValue(tCmdParam.mNBTValue.substring(ExpressNBTValue.mHeadMark.length()));
            }else{
                tCmdParam.mNBTObjValue=ANBTValue.createNBTValue(pSender,tCmdParam.mNBTValue);
                if(tCmdParam.mNBTObjValue==null)
                    return true;
                tCmdParam.mNBTValue=tCmdParam.mNBTObjValue.getRawValue();
            }
        }
        if(tCmdParam.mNBTLabel!=null&&tCmdParam.mDamage==null){
            if(tCmdParam.mCurrentItem!=null)
                tCmdParam.mDamage=Integer.valueOf(tCmdParam.mCurrentItem.getDurability());
            else tCmdParam.mDamage=-1;
        }

        if((tCmdParam.mConfiscate==null||tCmdParam.mConfiscate)&&tCmdParam.mDefNBTValue!=null){
            send(pSender,"§c注意,如果配置没收,默认NBT值配置会无效");
        }

        ItemManager tItemMan=this.mPlugin.getManager(ItemManager.class);
        if(tCmdParam.mPreferList!=null){
            ModelItemList tPreferList=tItemMan.getPreferList(tCmdParam.mPreferList);
            if(tPreferList==null){
                return send(pSender,"§c自定义列表 "+tCmdParam.mPreferList+" 不存在");
            }
            tPreferList.add(pSender,tCmdParam);
        }else{
            WorldItemList tItems = tItemMan.getWorldTypeItem(tCmdParam.mWorld);
            if (tCmdParam.mWorld != null && !tItems.mWorld.equals(tCmdParam.mWorld)) {
                WorldItemList tNewWorld = this.mPlugin.getManager(ItemManager.class).addNewWorld(tCmdParam.mWorld);
                if (tNewWorld == null || !tNewWorld.mWorld.equals(tCmdParam.mWorld)) {
                    return send(pSender, C("MsgAddNoWorldFound", "%world%", tCmdParam.mWorld.getRawKey()));
                }
                tItems = tNewWorld;
                send(pSender, C("MsgAutoCreateWorldInhertConfig","%world%",tCmdParam.mWorld.getRawKey()));
            }
            tItems.add(pSender,tCmdParam);
        }
        return true;
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,String pLabel){
        ArrayList<String> tHelps=new ArrayList<>();
        if(hasCmdPermission(pSender,"add")){
            tHelps.add(CFG.cmd_color+this.mMainCmdLabel+" add [参数:值]...");
            tHelps.add(CFG.help_color+C("MsgOptionalParam")+this.getAllowParam());
            tHelps.add(CFG.help_color+"添加命令物品配置项到指定物品列表");
        }
        return tHelps;
    }

}
