package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.command.analyse.ParamConfiscate;
import cc.bukkitPlugin.banitem.command.analyse.ParamFlag;
import cc.bukkitPlugin.banitem.command.analyse.ParamReason;

public class CommandAdd extends ACommandListOp{

    public CommandAdd(CommandExc pExector){
        super(pExector,OperateType.ADD);
        this.registerParam(ParamReason.class);
        this.registerParam(ParamConfiscate.class);
        this.registerParam(ParamFlag.class);
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,String pLabel){
        ArrayList<String> helps=new ArrayList<>();
        if(hasCmdPermission(pSender,"add")){
            helps.add(CFG.cmd_color+this.mMainCmdLabel+" add [参数:值]...");
            helps.add(CFG.help_color+"可选的参数: "+this.getAllowParam());
            helps.add(CFG.help_color+"添加命令物品配置项到指定物品列表");
        }
        return helps;
    }

}
