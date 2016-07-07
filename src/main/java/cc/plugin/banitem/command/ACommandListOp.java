package cc.plugin.banitem.command;

import java.util.Map;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import cc.plugin.banitem.command.analyse.AnalyseResult;
import cc.plugin.banitem.command.analyse.ParamDamage;
import cc.plugin.banitem.command.analyse.ParamItem;
import cc.plugin.banitem.command.analyse.ParamListType;
import cc.plugin.banitem.command.analyse.ParamNBTLabel;
import cc.plugin.banitem.command.analyse.ParamNBTValue;
import cc.plugin.banitem.core.BanItemEnume.ListType;
import cc.plugin.banitem.core.BanItemEnume.OperateType;
import cc.plugin.banitem.core.BINMSHelper;

public abstract class ACommandListOp extends AParamCommand{

    private final OperateType mOpType;
    private final String mStrOpType;

    public ACommandListOp(CommandExc pExector,OperateType pOpType){
        super(pExector);
        // 确定子命令标签
        this.mOpType=pOpType;
        this.mStrOpType=pOpType.name().toLowerCase();
        // 初始化参数模块
        this.registerParam(ParamListType.class);
        this.registerParam(ParamItem.class);
        this.registerParam(ParamDamage.class);
        this.registerParam(ParamNBTLabel.class);
        this.registerParam(ParamNBTValue.class);
    }

    @Override
    public boolean execute(CommandSender pSender,String[] pArgs){
        if(!pSender.hasPermission(this.mPluginName+".item."+this.mStrOpType))
            return noPermission(pSender);
        //一级子命令检查
        if(pArgs.length==1&&pArgs[0].equalsIgnoreCase("help"))
            return help(pSender);
        //参数建立
        AnalyseResult tAnalyseResult=new AnalyseResult();
        if(pArgs.length>0){
            tAnalyseResult=this.mExector.getAnalyseManager().buildParam(pSender,this,pArgs);
            if(tAnalyseResult.mBuildError)
                return send(pSender,tAnalyseResult.mBuildErrorMsg);
        }
        //查看生成的参数结果是否有效
        if(tAnalyseResult.mListType==null){   //没有指定操作列表
            tAnalyseResult.mListType=ListType.BAN;
        }
        ItemStack itemInHand=null;
        if(pSender instanceof Player){
            Player tPlayer=(Player)pSender;
            itemInHand=tPlayer.getItemInHand();
            if(itemInHand==null||itemInHand.getType()==Material.AIR)
                itemInHand=null;
        }
        if(tAnalyseResult.mItem==null){                  //没有指定物品
            if(itemInHand==null)
                return send(pSender,"&c未指定物品参数[i,item],且手上没有拿着东西");
            tAnalyseResult.mItem=itemInHand.getType();
        }
        if(tAnalyseResult.mDamage==null&&tAnalyseResult.mOperate!=OperateType.REMOVE){    //没有指定damage并且不是remove操作
            if(itemInHand==null)
                return send(pSender,"&c未指定子id参数[d,damage],且手上没有拿着东西");
            tAnalyseResult.mDamage=itemInHand.getDurability();
        }
        if(tAnalyseResult.mNBTLabel==null){             //没有指定NBT标签
            if(tAnalyseResult.mNBTValue!=null)
                return send(pSender,"&c由于未设置NBT标签参数[nl,nbtlabel],NBT值参数[nv,nbtvalue]指定无效");
        }else{
            if(tAnalyseResult.mListType==ListType.NBT)  //NBT检查列表不能指定NBT检查参数
                return send(pSender,"&cNBT检查列表不能指定NBT参数");
            if(tAnalyseResult.mNBTValue==null&&tAnalyseResult.mOperate!=OperateType.REMOVE){
                Map<String,Object> tNBTContents=BINMSHelper.getNBTTagMapFromItem(itemInHand);
                Object tNBTNode=(tNBTContents==null?null:tNBTContents.get(tAnalyseResult.mNBTLabel));
                if(tNBTNode==null)
                    return send(pSender,"&c物品无("+tAnalyseResult.mNBTLabel+")这个NBT标签,必须手动指定NBT值参数[nv,nbtvalue]");
                tAnalyseResult.mNBTValue=BINMSHelper.getNBTBaseValue(tNBTNode);
            }
        }
        tAnalyseResult.mOperate=this.mOpType;
        //尝试参数要求的动作
        AnalyseResult result=null;
        switch(tAnalyseResult.mOperate){
        case ADD:
            this.mPlugin.getItemChecker().add(pSender,tAnalyseResult);
            break;
        case CHECK:
            result=this.mPlugin.getItemChecker().check(tAnalyseResult);
            if(result.mFind){
                send(pSender,"命令参数中的物品与以下配置项相同");
                result.sendInfo(pSender);
            }else{
                send(pSender,"&c未发现与以下命令参数物品配置相同的配置:");
                result.sendInfo(pSender,"&c  |");
                send(pSender,"&c"+result.mUnFitReason);
            }
            break;
        case REMOVE:
            this.mPlugin.getItemChecker().remove(pSender,tAnalyseResult);
            break;
        case TEST:
            result=this.mPlugin.getItemChecker().test(tAnalyseResult);
            if(result.mFind){
                send(pSender,"命令参数中的物品配置符合以下配置项");
                result.sendInfo(pSender);
            }else{
                send(pSender,"&c未发现适合以下命令参数物品配置的配置");
                result.sendInfo(pSender,"&c  |");
                send(pSender,"&c"+result.mUnFitReason);
            }
            break;
        }
        return true;
    }

    @Override
    public int getMaxArgumentLength(){
        return Integer.MAX_VALUE;
    }

}
