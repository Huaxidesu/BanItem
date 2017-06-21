package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.bukkit.ChatColor;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BlockIterator;

import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.check.datanode.NBTData;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseMan;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseResult;
import cc.bukkitPlugin.banitem.command.analyse.ParamNBTLabel;
import cc.bukkitPlugin.banitem.util.BINBTUtil;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.nmsutil.nbt.NBTUtil;
import cc.bukkitPlugin.commons.tellraw.ClickEvent;
import cc.bukkitPlugin.commons.tellraw.Color;
import cc.bukkitPlugin.commons.tellraw.Format;
import cc.bukkitPlugin.commons.tellraw.HoverEvent;
import cc.bukkitPlugin.commons.tellraw.Tellraw;
import cc.bukkitPlugin.commons.util.BukkitUtil;

public class CommandNBTDump extends AParamCommand{

    public CommandNBTDump(CommandExc pExector){
        super(pExector,0,"nbtdump");

        this.registerParam(ParamNBTLabel.class);
    }

    @Override
    public boolean execute(CommandSender pSender,String pLabel,String[] pArgs){
        if(!hasCmdPermission(pSender))
            return noPermission(pSender,this.mLastConstructPermisson);
        if(pArgs.length==1&&pArgs[0].equalsIgnoreCase("help"))
            return help(pSender,pLabel);

        if(!(pSender instanceof Player))
            return consoleNotAllow(pSender);
        Player tPlayer=(Player)pSender;

        AnalyseResult tCmdParam=buildParam(pSender,pArgs,false,false);
        if(tCmdParam.mBuildError)
            return send(pSender,tCmdParam.mBuildErrorMsg);

        Object tNBTTag=null;
        int tDamage=0;
        ItemStack tItem=BukkitUtil.getItemInMainHand(tPlayer);
        if(BukkitUtil.isValidItem(tItem)){
            tDamage=tItem.getDurability();
            tNBTTag=NBTUtil.getItemNBT(tItem);
            if(NBTUtil.getNBTTagCompoundValue(tNBTTag).isEmpty())
                return send(pSender,"§c当前手上的物品没有NBT");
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
                return send(pSender,"§c你必须在距离为8内盯着任意方块");
            tDamage=tTargetBlock.getData();
            tNBTTag=BINBTUtil.getNBTTagCompound(tTargetBlock);
            if(NBTUtil.getNBTTagCompoundValue(tNBTTag).isEmpty())
                return send(pSender,"§c当前注视着的方块没有NBT("+tTargetBlock.getX()+","+tTargetBlock.getY()+","+tTargetBlock.getZ()+")");
        }

        String tPathStr=tCmdParam.mNBTLabel==null?"":tCmdParam.mNBTLabel;
        List<String> tPathParts=new ArrayList<>(0);
        if(tCmdParam.mNBTLabel!=null){
            tPathParts=NBTData.deserializeNBTPath(tPathStr);
            Object tTargetNBT=NBTData.getNBTValueForPath(tNBTTag,tPathParts,false);
            String tSeePath=tPathStr.replace(NBTData.PATH_SPLIT_REGX,"/");
            if(tTargetNBT==null){
                return send(pSender,"§cNBT路径  "+tSeePath+" 下无NBT值");
            }else if(!BINBTUtil.isNBTTagCompound(tTargetNBT)){
                return send(pSender,"§cNBT路径  "+tSeePath+" 下的NBT值类型不是容器类型,因此无法显示详细");
            }
            tNBTTag=tTargetNBT;
        }

        send(pSender,ChatColor.YELLOW+"================================");
        send(pSender,ChatColor.YELLOW+"    当前路径: ./"+tPathStr.replaceAll(NBTData.PATH_SPLIT_REGX,"/"));

        Tellraw tPrefix=Tellraw.cHead(Log.getMsgPrefix()+"     "+CFG.cfg_color);

        if(!tPathParts.isEmpty()){ // 返回上一级导航
            String tLastLabel=tPathParts.remove(tPathParts.size()-1);

            Tellraw tReturnBtn=new Tellraw(CFG.link_color+"返回上一级",Color.blue);
            tReturnBtn.getChatStyle().setFormat(Format.underline);
            String tFloorPath=AnalyseMan.wrapIfExistSpace(NBTData.serializeNBTPath(tPathParts));
            tReturnBtn.getChatStyle().setHoverEvent(HoverEvent.Action.show_text,"./"+tFloorPath.replaceAll(NBTData.PATH_SPLIT_REGX,"/"));
            tReturnBtn.getChatStyle().setClickEvent(ClickEvent.Action.run_command,"/banitem nbtdump "+(tFloorPath.isEmpty()?"":"nl:"+tFloorPath));
            tPrefix.clone().addExtra(tReturnBtn).sendToPlayer(tPlayer);

            tPathParts.add(tLastLabel);
        }

        Map<String,Object> tContent=BINBTUtil.getNBTTagCompoundValue(tNBTTag);
        ArrayList<String> tKeyList=new ArrayList<>(tContent.keySet());
        Collections.sort(tKeyList,new Comparator<String>(){

            @Override
            public int compare(String pStr1,String pStr2){
                int result=pStr1.compareToIgnoreCase(pStr2);
                if(result!=0)
                    return result;
                return pStr1.compareTo(pStr2);
            }

        });

        for(String sKey : tKeyList){
            Tellraw tPrefixCopy=tPrefix.clone();
            Object tValue=tContent.get(sKey);
            if(tValue==null)
                continue;
            if(BINBTUtil.isNBTTagCompound(tValue)||BINBTUtil.isNBTTagList(tValue)){
                Tellraw copy=new Tellraw(CFG.link_color+"复制",Color.blue);
                copy.getChatStyle().setFormat(Format.underline);
                copy.getChatStyle().setHoverEvent(HoverEvent.Action.show_text,"点击复制容器值到聊天栏");
                copy.getChatStyle().setClickEvent(ClickEvent.Action.suggest_command,NBTUtil.getNBTBaseValueWithoTypeSuffix(tValue));
                tPrefixCopy.addExtra(copy);
                tPrefixCopy.addText("  ");

                Tellraw tNBTLabel;
                if(BINBTUtil.isNBTTagCompound(tValue)){
                    tNBTLabel=new Tellraw(sKey,Color.blue);
                    tNBTLabel.getChatStyle().addFormat(Format.underline);
                    tNBTLabel.getChatStyle().setHoverEvent(
                            HoverEvent.Action.show_text,
                            "类型:"+tValue.getClass().getSimpleName()+"\n点击展开");
                    tNBTLabel.getChatStyle().setClickEvent(
                            ClickEvent.Action.run_command,
                            "/banitem nbtdump nl:"+AnalyseMan.wrapIfExistSpace(NBTData.appendNBTPath(tPathStr,sKey)));
                }else{
                    tNBTLabel=new Tellraw(sKey,Color.dark_gray);
                    tNBTLabel.getChatStyle().addFormat(Format.strikethrough);
                    tNBTLabel.getChatStyle().setHoverEvent(
                            HoverEvent.Action.show_text,
                            "类型:"+tValue.getClass().getSimpleName()+"\n无法展开");
                }
                tPrefixCopy.addExtra(tNBTLabel);
            }else{
                String strValue=NBTUtil.getNBTBaseValueWithoTypeSuffix(tValue);
                Tellraw copy=new Tellraw(CFG.link_color+"复制",Color.blue);
                copy.getChatStyle().setFormat(Format.underline);
                copy.getChatStyle().setHoverEvent(
                        HoverEvent.Action.show_text,
                        "点击复制命令到聊天栏");
                copy.getChatStyle().setClickEvent(
                        ClickEvent.Action.suggest_command,
                        "/banitem add"
                                +" d:"+tDamage
                                +" nl:"+AnalyseMan.wrapIfExistSpace(NBTData.appendNBTPath(tPathStr,sKey))
                                +" nv:"+AnalyseMan.wrapIfExistSpace(strValue));
                tPrefixCopy.addExtra(copy);
                tPrefixCopy.addText("  ");
                Tellraw nbtLabel=new Tellraw(CFG.cfg_color+sKey,Color.light_purple);
                nbtLabel.getChatStyle().setHoverEvent(
                        HoverEvent.Action.show_text,
                        "类型:"+tValue.getClass().getSimpleName()+"\n值: "+strValue);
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
