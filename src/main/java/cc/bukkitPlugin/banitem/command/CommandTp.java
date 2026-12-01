package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.commons.plugin.command.TACommandBase;
import cc.bukkitPlugin.commons.util.BukkitUtil;

/**
 * 传送到指定玩家所在位置的命令
 * <p>
 * 该命令只用于没收播报末尾的围观按钮,由点击按钮的玩家执行
 * </p>
 */
public class CommandTp extends TACommandBase<BanItem,CommandExc>{

    public CommandTp(CommandExc pExector){
        super(pExector,1);
    }

    @Override
    public boolean execute(CommandSender pSender,String pLabel,String[] pArgs){
        if(!hasCmdPermission(pSender))
            return noPermission(pSender,this.mLastConstructPermisson);
        if(!(pSender instanceof Player))
            return consoleNotAllow(pSender);
        if(pArgs.length!=1)
            return errorArgsNumber(pSender,pArgs.length);

        Player tSender=(Player)pSender;
        Player tTarget=Bukkit.getPlayerExact(pArgs[0]);
        if(tTarget==null)
            return send(pSender,"§c玩家 "+pArgs[0]+" 当前不在线,无法传送");
        if(tTarget.equals(tSender))
            return send(pSender,"§c你已经在该玩家所在的位置了");

        tSender.teleport(tTarget);
        return send(pSender,"§a已传送到 "+tTarget.getName()+" 所在的位置");
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,String pLabel){
        ArrayList<String> list=new ArrayList<>();
        if(pSender.hasPermission(this.mPluginName+".cmd.tp")){
            list.add(CFG.cmd_color+this.mMainCmdLabel+" tp [玩家名]");
            list.add(CFG.help_color+"传送到指定玩家所在的位置");
            list.add(CFG.help_color+"用于没收播报末尾的围观按钮");
        }
        return list;
    }

    @Override
    public ArrayList<String> getTabSubCmd(CommandSender pSender,String pLabel,String[] pArgs){
        ArrayList<String> players=new ArrayList<>();
        for(Player sPlayer : BukkitUtil.getOnlinePlayers()){
            if(sPlayer==null)
                continue;
            players.add(sPlayer.getName());
        }
        return players;
    }
}
