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

public class ParamNBTLabel extends AParam{

    public ParamNBTLabel(BanItem pPlugin,AnalyseMan pAnalyor){
        super(pPlugin,pAnalyor);
        this.mLabels=new String[]{"nl","nbtlabel"};
    }

    @Override
    public AnalyseResult handle(CommandSender pSender,AnalyseResult pCmdParam,String pArg){
        pCmdParam.mNBTLabel=pArg;
        return pCmdParam.buildSuccess();
    }

    @Override
    public ArrayList<String> getHelp(){
        ArrayList<String> help=new ArrayList<>();
        help.add(CFG.cmd_color+"  "+Arrays.toString(this.mLabels));
        help.add(CFG.help_color+"    设置配置的物品的NBT标签");
        help.add(CFG.help_color+"    Tab补全会尝试读取当前手上物品的NBT标签");
        return help;
    }

    @Override
    public ArrayList<String> tabComplete(CommandSender pSender,AParamCommand pCommand,String[] pArgs){
        ArrayList<String> tList=new ArrayList<>();
        if(pArgs==null||pArgs.length==0)
            return tList;
        String[] params=pArgs[pArgs.length-1].split(":",2);
        String tLabel=params[0]+":";
        // Tab补全时不需要做严格的检查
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
        if(tNBTTag==null)
            return tList;

        List<String> tPathParts;
        if(params.length==2&&!params[1].isEmpty()){
            tPathParts=NBTData.deserializeNBTPath(params[1]);
        }else{
            tPathParts=new ArrayList<>(0);
        }
        String tPartLabel=tPathParts.isEmpty()?"":tPathParts.remove(tPathParts.size()-1);
        tNBTTag=NBTData.getNBTValueForPath(tNBTTag,tPathParts,false);
        boolean tDeep=false;

        while(BINBTUtil.isNBTTagCompound(tNBTTag)){
            Map<String,Object> tNBTContents=BINBTUtil.getNBTTagCompoundValue(tNBTTag);
            String tPathPrefix=NBTData.serializeNBTPath(tPathParts),tFindLabel=null;
            int tCatchCount=0;
            tNBTTag=null;
            for(Map.Entry<String,Object> sEntry : tNBTContents.entrySet()){
                String tKey=sEntry.getKey();
                if(tKey.toLowerCase().startsWith(tPartLabel)){
                    tCatchCount++;
                    tList.add(tLabel+AnalyseMan.wrapIfExistSpace(NBTData.appendNBTPath(tPathPrefix,tKey)));
                    tFindLabel=tKey;
                    tNBTTag=sEntry.getValue();
                    if(tList.size()>=100)
                        return tList;
                }
            }
            if(tCatchCount==1&&!tDeep){
                tDeep=true;
                tPathParts.add(tFindLabel);
                tPartLabel="";
            }else{
                break;
            }
        }

        return tList;
    }

}
