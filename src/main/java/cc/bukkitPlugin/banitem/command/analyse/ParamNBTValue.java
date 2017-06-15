package cc.bukkitPlugin.banitem.command.analyse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BlockIterator;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.check.datanode.NBTData;
import cc.bukkitPlugin.banitem.command.AParamCommand;
import cc.bukkitPlugin.banitem.util.BINBTUtil;
import cc.bukkitPlugin.commons.nmsutil.nbt.NBTUtil;

public class ParamNBTValue extends AParam{

    public ParamNBTValue(BanItem pPlugin,AnalyseMan pAnalyor){
        super(pPlugin,pAnalyor);
        this.mLabels=new String[]{"nv","nbtvalue"};
    }

    @Override
    public AnalyseResult handle(CommandSender pSender,AnalyseResult pCmdParam,String pArg){
        pCmdParam.mNBTValue=pArg;
        return pCmdParam.buildSuccess();
    }

    @Override
    public ArrayList<String> getHelp(){
        ArrayList<String> help=new ArrayList<>();
        help.add(CFG.cmd_color+"  "+Arrays.toString(this.mLabels));
        help.add(CFG.help_color+"    设置配置物品的NBT标签的值");
        help.add(CFG.help_color+"    可以使用/banitem nbtdump命令来查看物品NBT的值");
        help.add(CFG.help_color+"    Tab补全会尝试读取当前手上的物品的NBT值并和设定的NBT标签对应");
        return help;
    }

    @Override
    public ArrayList<String> tabComplete(CommandSender pSender,AParamCommand pCommand,String[] pArgs){
        ArrayList<String> tList=new ArrayList<>();
        if(pArgs==null||pArgs.length==0)
            return tList;
        String[] params=pArgs[pArgs.length-1].split(":",2);
        String tLabel=params[0]+":";
        ItemStack checkItem=null;
        Object tNBTTag=null;
        if(pSender instanceof Player){
            Player tPlayer=(Player)pSender;
            checkItem=tPlayer.getItemInHand();
            if(checkItem!=null&&checkItem.getType()!=Material.AIR){
                tNBTTag=NBTUtil.getItemNBT(checkItem);
            }else{
                Block tblock=null;
                Iterator<Block> itr=new BlockIterator(tPlayer,8);
                while(itr.hasNext()){
                    tblock=itr.next();
                    if(tblock!=null&&tblock.getType()!=Material.AIR)
                        break;
                }
                tNBTTag=BINBTUtil.getNBTTagCompound(tblock);
            }
        }
        if(tNBTTag==null){
            return tList;
        }

        AnalyseResult tCmdParam=this.mAnalyor.buildParam(pSender,pCommand,pArgs,true);
        String tNBTLabel=null;
        if(tCmdParam.mNBTLabel!=null){
            List<String> tPathParts=NBTData.deserializeNBTPath(tCmdParam.mNBTLabel);
            if(tPathParts.size()>=1){
                tNBTLabel=tPathParts.remove(tPathParts.size()-1);
                Object tTargetNBTTag=NBTData.getNBTValueForPath(tNBTTag,tPathParts,false);
                if(NBTUtil.isNBTTagCompound(tTargetNBTTag)){
                    tNBTTag=tTargetNBTTag;
                }else{
                    // 此路径下无NBTTagCompound,Label不约束
                    tNBTLabel=null;
                }
            }else{
                tNBTLabel=tCmdParam.mNBTLabel;
            }
        }

        String tValuePart="";
        if(params.length==2){
            tValuePart=params[1].toLowerCase();
        }

        Map<String,Object> tNBTContents=BINBTUtil.getNBTTagCompoundValue(tNBTTag);
        for(Map.Entry<String,Object> sEntry : tNBTContents.entrySet()){
            if(tNBTLabel!=null&&!tNBTLabel.equals(sEntry.getKey()))
                continue;

            String sNBTStringValue=NBTUtil.getNBTBaseValueWithoTypeSuffix(sEntry.getValue());
            if(sNBTStringValue.toLowerCase().startsWith(tValuePart)){
                tList.add(tLabel+AnalyseMan.wrapIfExistSpace(sNBTStringValue));
                if(tList.size()>=100)
                    return tList;
            }
        }

        return tList;
    }

}
