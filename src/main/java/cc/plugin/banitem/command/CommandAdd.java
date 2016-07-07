package cc.plugin.banitem.command;

import java.util.ArrayList;

import org.bukkit.command.CommandSender;

import cc.plugin.banitem.CFG;
import cc.plugin.banitem.command.analyse.ParamReason;
import cc.plugin.banitem.core.BanItemEnume.OperateType;

public class CommandAdd extends ACommandListOp{

    public CommandAdd(CommandExc pExector){
        super(pExector,OperateType.ADD);
        this.registerParam(ParamReason.class);
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,boolean pAll){
        ArrayList<String> helps=new ArrayList<>();
        if(pSender.hasPermission(this.mPluginName+".item.add")){
            helps.add(CFG.cmd_color+this.mMainCmdLabel+" add [参数:值]...");
            helps.add(CFG.help_color+"可选的参数: "+this.getAllowParam());
            helps.add(CFG.help_color+"添加命令物品配置项到指定物品列表");
        }
        return helps;
    }

}
