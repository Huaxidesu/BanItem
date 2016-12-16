package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.Map;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BlockIterator;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.util.BINMSUtil;
import cc.bukkitPlugin.util.CCBukkit;
import cc.bukkitPlugin.util.Function;
import cc.bukkitPlugin.util.Log;
import cc.bukkitPlugin.util.nbt.NBTUtil;
import cc.bukkitPlugin.util.plugin.command.TACommandBase;
import cc.bukkitPlugin.util.tellraw.ClickEvent;
import cc.bukkitPlugin.util.tellraw.Color;
import cc.bukkitPlugin.util.tellraw.Format;
import cc.bukkitPlugin.util.tellraw.HoverEvent;
import cc.bukkitPlugin.util.tellraw.Tellraw;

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
        ItemStack tItem=CCBukkit.getItemInMainHand(tPlayer);
        if(CCBukkit.isValidItem(tItem)){
            tDamage=tItem.getDurability();
            tContent=NBTUtil.getNBTTagMapFromItem(tItem);
            if(Function.isEmpty(tContent))
                return send(pSender,"&c当前手上的物品没有NBT");
        }else{
            Block tBlock=null;
            Iterator<Block> itr=new BlockIterator(tPlayer,8);
            while(itr.hasNext()){
                tBlock=itr.next();
                if(tBlock!=null&&tBlock.getType()!=Material.AIR)
                    break;
            }
            if(!CCBukkit.isValidBlock(tBlock))
                return send(pSender,"&c你必须在距离为8内盯着任意方块");
            tDamage=tBlock.getData();
            tContent=BINMSUtil.getNBTTagMapFromBlock(tBlock);
            if(Function.isEmpty(tContent))
                return send(pSender,"&c当前注视着的方块没有NBT");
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
        Tellraw tPrefix=Log.getMsgPrefixTellraw().addText("    "+CFG.cfg_color).setLastJsonExtraAsMainStyle();
        for(String sKey : keyList){
            Tellraw tPrefixCopy=tPrefix.clone();
            Object tValue=tContent.get(sKey);
            if(tValue==null)
                continue;
            if(BINMSUtil.clazz_NBTTagCompound.isInstance(tValue)||BINMSUtil.clazz_NBTTagList.isInstance(tValue)){
                Tellraw copy=new Tellraw(CFG.link_color+"复制",Color.blue);
                copy.getChatStyle().setFormat(Format.underline);
                copy.getChatStyle().setHoverEvent(HoverEvent.Action.show_text,"点击复制容器值到聊天栏");
                copy.getChatStyle().setClickEvent(ClickEvent.Action.suggest_command,NBTUtil.getNBTBaseValue(tValue));
                tPrefixCopy.addExtra(copy);
                tPrefixCopy.addText("  ");
                Tellraw nbtLabel=new Tellraw(sKey,Color.dark_gray);
                nbtLabel.getChatStyle().setFormat(Format.strikethrough);
                nbtLabel.getChatStyle().setHoverEvent(HoverEvent.Action.show_text,"该节点为容器");
                tPrefixCopy.addExtra(nbtLabel);
            }else{
                String strValue=NBTUtil.getNBTBaseValue(tValue);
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
