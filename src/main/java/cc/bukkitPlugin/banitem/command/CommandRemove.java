package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.BanItemEnume.OperateType;


public class CommandRemove extends ACommandListOp{

    public CommandRemove(CommandExc pExector){
        super(pExector,OperateType.REMOVE);
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,String pLabel){
        ArrayList<String> helps=new ArrayList<>();
        if(pSender.hasPermission(this.mPluginName+".item.remove")){
            helps.add(CFG.cmd_color+this.mMainCmdLabel+" remove [参数:值]...");
            helps.add(CFG.help_color+"可选的参数: "+this.getAllowParam());
            helps.add(CFG.help_color+"从指定物品列表移除命令物品配置项");
        }
        return helps;
    }

}
