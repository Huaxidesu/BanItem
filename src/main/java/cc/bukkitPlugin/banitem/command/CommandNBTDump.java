package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.Map;

import org.bukkit.ChatColor;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BlockIterator;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.util.BINBTUtil;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.nmsutil.nbt.NBTUtil;
import cc.bukkitPlugin.commons.plugin.command.TACommandBase;
import cc.bukkitPlugin.commons.tellraw.ClickEvent;
import cc.bukkitPlugin.commons.tellraw.Color;
import cc.bukkitPlugin.commons.tellraw.Format;
import cc.bukkitPlugin.commons.tellraw.HoverEvent;
import cc.bukkitPlugin.commons.tellraw.Tellraw;
import cc.bukkitPlugin.commons.util.BukkitUtil;
import cc.commons.util.CollUtil;

public class CommandNBTDump extends TACommandBase<BanItem,CommandExc>{

    public CommandNBTDump(CommandExc pExector){
        super(pExector,"nbtdump");
    }

    @Override
    public boolean execute(CommandSender pSender,String pLabel,String[] pArgs){
        if(!hasCmdPermission(pSender))
            return noPermission(pSender,this.mLastConstructPermisson);
        if(!(pSender instanceof Player))
            return consoleNotAllow(pSender);
        Player tPlayer=(Player)pSender;
        if(pArgs.length>1)
            return errorArgsNumber(pSender,pArgs.length);
        if(pArgs.length==1){
            if(pArgs[0].equalsIgnoreCase("help")){
                return help(pSender,pLabel);
            }else{
                return unknowChildCommand(pSender,pLabel,pArgs[0]);
            }
        }

        Map<String,Object> tContent;
        int tDamage=0;
        ItemStack tItem=BukkitUtil.getItemInMainHand(tPlayer);
        if(BukkitUtil.isValidItem(tItem)){
            tDamage=tItem.getDurability();
            tContent=NBTUtil.getNBTTagCompoundValueFromItem(tItem);
            if(CollUtil.isEmpty(tContent))
                return send(pSender,"&c当前手上的物品没有NBT");
        }else{
            Block tTargetBlock=null;
            Iterator<Block> tItr=new BlockIterator(tPlayer,8);
            while(tItr.hasNext()){
                Block tBlock=tItr.next();
                if(BukkitUtil.isValidBlock(tBlock)){
                    tTargetBlock=tBlock;
                    break;
                }
            }
            if(tTargetBlock==null)
                return send(pSender,"&c你必须在距离为8内盯着任意方块");
            tDamage=tTargetBlock.getData();
            tContent=BINBTUtil.getNBTTagMapFromBlock(tTargetBlock);
            if(CollUtil.isEmpty(tContent))
                return send(pSender,"&c当前注视着的方块没有NBT("+tTargetBlock.getX()+","+tTargetBlock.getY()+","+tTargetBlock.getZ()+")");
        }

        send(pSender,ChatColor.YELLOW+"================================");
        ArrayList<String> keyList=new ArrayList<>(tContent.keySet());
        Collections.sort(keyList,new Comparator<String>(){

            @Override
            public int compare(String pStr1,String pStr2){
                int result=pStr1.compareToIgnoreCase(pStr2);
                if(result!=0)
                    return result;
                return pStr1.compareTo(pStr2);
            }

        });
        Tellraw tPrefix=Tellraw.cHead(Log.getMsgPrefix()+"     "+CFG.cfg_color);
        for(String sKey : keyList){
            Tellraw tPrefixCopy=tPrefix.clone();
            Object tValue=tContent.get(sKey);
            if(tValue==null)
                continue;
            if(BINBTUtil.clazz_NBTTagCompound.isInstance(tValue)||BINBTUtil.clazz_NBTTagList.isInstance(tValue)){
                Tellraw copy=new Tellraw(CFG.link_color+"复制",Color.blue);
                copy.getChatStyle().setFormat(Format.underline);
                copy.getChatStyle().setHoverEvent(HoverEvent.Action.show_text,"点击复制容器值到聊天栏");
                copy.getChatStyle().setClickEvent(ClickEvent.Action.suggest_command,NBTUtil.getNBTBaseValueWithoTypeSuffix(tValue));
                tPrefixCopy.addExtra(copy);
                tPrefixCopy.addText("  ");
                Tellraw nbtLabel=new Tellraw(sKey,Color.dark_gray);
                nbtLabel.getChatStyle().setFormat(Format.strikethrough);
                nbtLabel.getChatStyle().setHoverEvent(HoverEvent.Action.show_text,"该节点为容器");
                tPrefixCopy.addExtra(nbtLabel);
            }else{
                String strValue=NBTUtil.getNBTBaseValueWithoTypeSuffix(tValue);
                Tellraw copy=new Tellraw(CFG.link_color+"复制",Color.blue);
                copy.getChatStyle().setFormat(Format.underline);
                copy.getChatStyle().setHoverEvent(HoverEvent.Action.show_text,"点击复制命令到聊天栏");
                copy.getChatStyle().setClickEvent(ClickEvent.Action.suggest_command,"/banitem add d:"+tDamage+" nl:"+sKey+" nv:"+strValue);
                tPrefixCopy.addExtra(copy);
                tPrefixCopy.addText("  ");
                Tellraw nbtLabel=new Tellraw(CFG.cfg_color+sKey,Color.light_purple);
                nbtLabel.getChatStyle().setHoverEvent(HoverEvent.Action.show_text,"值: "+strValue);
                tPrefixCopy.addExtra(nbtLabel);
            }
            tPrefixCopy.sendToPlayer(tPlayer);
        }
        send(pSender,ChatColor.YELLOW+"=============END================");
        return true;
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender,String pLabel){
        ArrayList<String> list=new ArrayList<>();
        if(hasCmdPermission(pSender)){
            list.add(CFG.cmd_color+this.mMainCmdLabel+" nbtdump");
            list.add(CFG.help_color+"列出手上物品的NBT节点,如果手上没东西");
            list.add(CFG.help_color+"将会尝试列出鼠标所指方块的NBT节点");
        }
        return list;
    }
}
