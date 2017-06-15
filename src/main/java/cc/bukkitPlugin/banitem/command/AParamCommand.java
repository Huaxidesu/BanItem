package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.check.itemlist.ItemHandler;
import cc.bukkitPlugin.banitem.command.analyse.AParam;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseMan;
import cc.bukkitPlugin.banitem.command.analyse.AnalyseResult;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.commons.local.LocalLanguage;
import cc.bukkitPlugin.commons.plugin.command.TACommandBase;
import cc.bukkitPlugin.commons.tellraw.ClickEvent;
import cc.bukkitPlugin.commons.tellraw.Format;
import cc.bukkitPlugin.commons.tellraw.HoverEvent;
import cc.bukkitPlugin.commons.tellraw.Tellraw;
import cc.bukkitPlugin.commons.util.BukkitUtil;
import cc.commons.util.CollUtil;
import cc.commons.util.StringUtil;

/**
 * 一个使用参数的命令
 *
 */
public abstract class AParamCommand extends TACommandBase<BanItem,CommandExc>{

    /** 所有该命令可用的参数模块 */
    private final HashSet<Class<? extends AParam>> mAllowModel=new HashSet<>();
    /** 参数列表,注意使用小写 */
    private final ArrayList<String> mParams=new ArrayList<>();
    /** 参数分析器 */
    protected AnalyseMan mAnalyseMan;
    /** 非解析形式参数的长度 */
    protected int mBaseArgLength=0;

    /**
     * 构建一个使用参数输入的命令
     * <p>
     * {@link #mBaseArgLength}将初始化为0
     * </p>
     * 
     * @param pExector
     *            命令执行器
     */
    public AParamCommand(CommandExc pExector){
        super(pExector);
        preInit(0);
    }

    /**
     * 构建一个使用参数输入的命令
     * 
     * @param pExector
     *            命令执行器
     * @param pBaseArgLength
     *            此命令去掉参数后的参数长度
     */
    public AParamCommand(CommandExc pExector,int pBaseArgLength){
        super(pExector);
        preInit(pBaseArgLength);
    }

    /**
     * 构建一个使用参数输入的命令
     * 
     * @param pExector
     *            命令执行器
     * @param pBaseArgLength
     *            此命令去掉参数后的参数长度
     * @param pCmdLabel
     *            命令的默认标签
     */
    public AParamCommand(CommandExc pExector,int pBaseArgLength,String pCmdLabel){
        super(pExector,pCmdLabel);
        preInit(pBaseArgLength);
    }

    /**
     * 首次初始化时调用
     * 
     * @param pBaseArgLength
     *            此命令去掉参数后的参数长度
     */
    private void preInit(int pBaseArgLength){
        this.mBaseArgLength=pBaseArgLength;
        this.mAnalyseMan=this.mExector.getAnalyManager();
    }

    /**
     * 为该命令注册一个参数模块
     * 
     * @param pClazzParam
     *            参数类
     * @return 是否成功
     */
    protected boolean registerParam(Class<? extends AParam> pClazzParam){
        if(!this.mAllowModel.add(pClazzParam))
            return false;
        AParam tParam=this.mAnalyseMan.getParamModel(pClazzParam);
        if(tParam==null)
            return false;
        for(String sLabel : tParam.getLabels())
            this.mParams.add((sLabel+":").toLowerCase());
        return true;
    }

    /**
     * 在此命令中,此参数模块是否启用
     * 
     * @param pClazzParam
     *            参数模块类
     */
    public boolean isParamAllow(Class<? extends AParam> pClazzParam){
        return this.mAllowModel.contains(pClazzParam);
    }

    /**
     * 获取该命令全部可用的带" : "的模块标签列表
     */
    public ArrayList<String> getAllowParam(){
        return new ArrayList<>(this.mParams);
    }

    /**
     * 根据参数与玩家,分析玩家输入参数
     * <p>
     * 函数中不会发送错误消息<br>
     * {@link AnalyseResult#mBuildError}存储参数分析时是否出错<br>
     * 如果参数分析出错,出错消息会被存储到{@link AnalyseResult#mBuildErrorMsg}中<br>
     * 如果发送者是玩家,玩家会被存储到{@link AnalyseResult#mCurrentPlayer}中<br>
     * 如果发送者是玩家且当前手上有物品,物品会被存储到{@link AnalyseResult#mCurrentItem}中
     * </p>
     * 
     * @param pSender
     *            命令发送者
     * @param pArgs
     *            命令参数
     * @param pNeedItem
     *            是否需要填充物品值
     * @param pNeedDamage
     *            是否需要填充物品子id值
     * @return 参数分析结果,非null
     */
    protected AnalyseResult buildParam(CommandSender pSender,String[] pArgs,boolean pNeedItem,boolean pNeedDamage){
        AnalyseResult tCmdParam=new AnalyseResult();
        if(pArgs.length>this.mBaseArgLength){
            if(this.mBaseArgLength>0)
                pArgs=Arrays.copyOfRange(pArgs,this.mBaseArgLength,pArgs.length);
            tCmdParam=this.mAnalyseMan.buildParam(pSender,this,pArgs);
            if(tCmdParam.mBuildError)
                return tCmdParam;
        }
        // 获取手上的物品
        if(pSender instanceof Player){
            tCmdParam.mCurrentPlayer=Player.class.cast(pSender);
            tCmdParam.mCurrentItem=BukkitUtil.getItemInMainHand(tCmdParam.mCurrentPlayer);
            if(!BukkitUtil.isValidItem(tCmdParam.mCurrentItem))
                tCmdParam.mCurrentItem=null;
        }

        // --------有效性检查,以及默认值的填充--------
        // 物品类型默认值
        if(pNeedItem&&tCmdParam.mItem==null){
            if(tCmdParam.mCurrentItem==null){
                if(tCmdParam.mCurrentPlayer==null)
                    return tCmdParam.buildError("&c后台需要设置物品参数[i,item]");
                else return tCmdParam.buildError("&c未设置物品参数[i,item],且手上没有拿着东西");
            }
            tCmdParam.mItem=tCmdParam.mCurrentItem.getType();
        }
        // 物品子id默认值
        if(pNeedDamage&&tCmdParam.mDamage==null){
            if(tCmdParam.mCurrentItem==null){
                if(tCmdParam.mCurrentPlayer==null)
                    return tCmdParam.buildError("&c后台需要设置物品子id参数[i,item]");
                else return tCmdParam.buildError("&c未设置子id参数[d,damage],且手上没有拿着东西");
            }
            tCmdParam.mDamage=tCmdParam.mCurrentItem.getDurability()+0;
        }
        // 世界默认值
        if(tCmdParam.mWorld==null){
            if(tCmdParam.mCurrentPlayer!=null)
                tCmdParam.mWorld=NoCaseKey.create(((Player)pSender).getWorld().getName());
            else tCmdParam.mWorld=ItemHandler.mDefaultWorld;
        }
        // 物品NBT有效性检查
        if(tCmdParam.mNBTLabel==null&&tCmdParam.mNBTValue!=null)
            return tCmdParam.buildError("&c由于未设置NBT标签参数[nl,nbtlabel],NBT值参数[nv,nbtvalue]设置无效");
        // 物品名字填充
        LocalLanguage<?> tLanMan=LocalLanguage.getInstance(BanItem.getInstance());
        if(tCmdParam.mCurrentItem!=null&&isSameItem(tCmdParam)){
            tCmdParam.mItemName=tLanMan.getName(tCmdParam.mCurrentItem);
        }else if(tCmdParam.mItem!=null){
            tCmdParam.mItemName=tLanMan.getName(new ItemStack(tCmdParam.mItem,1,(short)(tCmdParam.mDamage==null?0:Math.max(0,tCmdParam.mDamage))));
        }

        return tCmdParam;
    }

    private static boolean isSameItem(AnalyseResult pCmdParam){
        if(pCmdParam.mCurrentItem==null)
            return false;
        return pCmdParam.mCurrentItem.getType()==pCmdParam.mItem&&pCmdParam.mCurrentItem.getDurability()==(pCmdParam.mDamage==null?0:pCmdParam.mDamage);
    }

    /**
     * 默认返回当前命令所有可用的参数标签
     * <p>
     * 如果子命令的第一个位不是参数,请重写该方法
     * </p>
     */
    @Override
    public ArrayList<String> getTabSubCmd(CommandSender pSender,String pLabel,String[] pArgs){
        if(CollUtil.isEmpty(pArgs))
            return this.getAllowParam();
        String lastArg=pArgs[pArgs.length-1];
        if(lastArg.isEmpty())
            return this.getAllowParam();
        int pos=lastArg.indexOf(":");
        if(pos!=-1){
            if(pos!=lastArg.length()-1) //如果" : "不在最后的位置,截去多余的
                lastArg=lastArg.substring(0,pos+1);
            if(StringUtil.containsIgnoreCase(this.getAllowParam(),lastArg)){
                lastArg=lastArg.substring(0,lastArg.length()-1);
                AParam tModel=this.mAnalyseMan.getParamModel(lastArg);
                return tModel.tabComplete(pSender,this,pArgs);
            }
        }
        return new ArrayList<String>(StringUtil.getSamePrefixIgnoreCase(this.getAllowParam(),lastArg,true));
    }

    protected void sendJsonInfo(CommandSender pSender,String pPrefix,String pText,String pSuggest){
        this.sendJsonInfo(pSender,new Tellraw(pPrefix,true),pText,pSuggest);
    }

    protected void sendJsonInfo(CommandSender pSender,Tellraw pPrefix,String pText,String pSuggest){
        Tellraw text=new Tellraw(CFG.link_color+pText);
        text.getChatStyle().setFormat(Format.underline);
        text.getChatStyle().setHoverEvent(HoverEvent.Action.show_text,"点击生成删除命令");
        text.getChatStyle().setClickEvent(ClickEvent.Action.suggest_command,pSuggest);
        pPrefix.addExtra(text).sendToPlayer(pSender);
    }

    /**
     * 获取包括子命令自身的参数最大长度
     * <p>
     * 默认返回注册的参数模块的数量+{@link #mBaseArgLength}
     * </p>
     */
    @Override
    public int getMaxArgumentLength(String pLabel){
        return this.mAllowModel.size()+this.mBaseArgLength;
    }

}
