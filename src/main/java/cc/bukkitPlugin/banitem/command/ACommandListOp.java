package cc.bukkitPlugin.banitem.command;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.check.ConfigResult;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.check.nbtvalue.ANBTValue;
import cc.bukkitPlugin.banitem.check.nbtvalue.ExpressNBTValue;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseResult;
import cc.bukkitPlugin.banitem.command.analyse.ParamDamage;
import cc.bukkitPlugin.banitem.command.analyse.ParamItem;
import cc.bukkitPlugin.banitem.command.analyse.ParamNBTLabel;
import cc.bukkitPlugin.banitem.command.analyse.ParamNBTValue;
import cc.bukkitPlugin.banitem.command.analyse.ParamWorld;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.util.LocalLanguage;

public abstract class ACommandListOp extends AParamCommand{

    public enum OperateType{
        ADD,
        CHECK,
        REMOVE;
    }

    private final OperateType mOpType;

    public ACommandListOp(CommandExc pExector,OperateType pOpType){
        super(pExector,pOpType.name().toLowerCase());
        this.mOpType=pOpType;
        // 初始化参数模块
        this.registerParam(ParamItem.class);
        this.registerParam(ParamDamage.class);
        this.registerParam(ParamNBTLabel.class);
        this.registerParam(ParamNBTValue.class);
        this.registerParam(ParamWorld.class);
    }

    @Override
    public boolean execute(CommandSender pSender,String pLabel,String[] pArgs){
        if(!hasCmdPermission(pSender))
            return noPermission(pSender,this.mLastConstructPermisson);
        //一级子命令检查
        if(pArgs.length==1&&pArgs[0].equalsIgnoreCase("help"))
            return help(pSender,pLabel);
        //参数建立
        AnalyseResult tCmdParam=new AnalyseResult();
        if(pArgs.length>0){
            tCmdParam=this.mAnalyseMan.buildParam(pSender,this,pArgs);
            if(tCmdParam.mBuildError)
                return send(pSender,tCmdParam.mBuildErrorMsg);
        }
        //查看生成的参数结果是否有效
        ItemStack itemInHand=null;
        if(pSender instanceof Player){
            Player tPlayer=(Player)pSender;
            itemInHand=tPlayer.getItemInHand();
            if(itemInHand==null||itemInHand.getType()==Material.AIR)
                itemInHand=null;
        }
        if(tCmdParam.mItem==null){ //没有指定物品
            if(itemInHand==null)
                return send(pSender,"&c未指定物品参数[i,item],且手上没有拿着东西");
            tCmdParam.mItem=itemInHand.getType();
        }
        if(tCmdParam.mDamage==null){ //没有指定damage
            if(itemInHand==null){
                if(this.mOpType!=OperateType.REMOVE){
                    return send(pSender,"&c未指定子id参数[d,damage],且手上没有拿着东西");
                }
            }else{
                tCmdParam.mDamage=0+itemInHand.getDurability();
            }
        }
        if(tCmdParam.mNBTLabel==null){ //没有指定NBT标签
            if(tCmdParam.mNBTValue!=null)
                return send(pSender,"&c由于未设置NBT标签参数[nl,nbtlabel],NBT值参数[nv,nbtvalue]指定无效");
        }

        if(tCmdParam.mWorld==null&&pSender instanceof Player)
            tCmdParam.mWorld=NoCaseKey.create(((Player)pSender).getWorld().getName());
        //尝试参数要求的动作
        ConfigResult tResult;
        WorldItemList tWorldTypeItem=this.mPlugin.getManager(ItemManager.class).getWorldTypeItem(tCmdParam.mWorld);
        switch(this.mOpType){
        case ADD:
            if(tCmdParam.mNBTValue!=null){
                if(tCmdParam.mNBTValue.toLowerCase().startsWith(ExpressNBTValue.mHeadMark)){
                    if(!ExpressNBTValue.isValidExpress(tCmdParam.mNBTValue,pSender,true))
                        return true;
                    tCmdParam.mNBTObjValue=new ExpressNBTValue(tCmdParam.mNBTValue.substring(ExpressNBTValue.mHeadMark.length()),false);
                }else{
                    tCmdParam.mNBTObjValue=ANBTValue.createNBTValue(pSender,tCmdParam.mNBTValue);
                    if(tCmdParam.mNBTObjValue==null)
                        return true;
                }
            }
            if(tCmdParam.mNBTValue!=null&&tCmdParam.mNBTValue.toLowerCase().startsWith(ExpressNBTValue.mHeadMark)){
                if(!ExpressNBTValue.isValidExpress(tCmdParam.mNBTValue,pSender,true))
                    return true;
            }
            LocalLanguage<?> tLanMan=LocalLanguage.getInstance(BanItem.getInstance());
            if(itemInHand!=null){
                tCmdParam.mItemName=tLanMan.getName(itemInHand);
            }else{
                tCmdParam.mItemName=tLanMan.getName(new ItemStack(tCmdParam.mItem,1,(short)(tCmdParam.mDamage==null?0:Math.max(0,tCmdParam.mDamage.intValue()))));
            }
            tWorldTypeItem.add(pSender,tCmdParam);
            break;
        case CHECK:
            tResult=tWorldTypeItem.check(pSender,tCmdParam);
            tResult.mWorld=tWorldTypeItem.getWorld();
            if(tResult.mFind){
                send(pSender,"命令参数中的物品与以下配置项相同");
                tResult.sendInfo(pSender);
            }else{
                send(pSender,"&c未发现与以下命令参数物品配置相同的配置:");
                tResult.sendInfo(pSender,"&c  |");
                send(pSender,"&c"+tResult.mUnFitReason);
            }
            break;
        case REMOVE:
            tWorldTypeItem.remove(pSender,tCmdParam);
            break;
        }
        return true;
    }

}
