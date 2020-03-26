package cc.bukkitPlugin.banitem.command.analyse;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import cc.bukkitPlugin.banitem.check.nbtvalue.ANBTValue;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.banitem.util.ResultObj;

public class AnalyseResult extends ResultObj{

    /** 当前操作的玩家,如果是控制台,则为null */
    public Player mCurrentPlayer=null;
    /** 当前手上的物品 */
    public ItemStack mCurrentItem=null;
    /** 物品名字,默认为空 */
    @Deprecated
    public String mItemName="";
    /** NBT Object节点的值 */
    public ANBTValue mNBTObjValue=null;
    /** 变量建立结果 */
    public boolean mBuildError=false;
    /** 变量建立结果 */
    public String mBuildErrorMsg="";
    /** 操作的列表 */
    public NoCaseKey mPreferList;

    /**
     * 此函数用于命令参数建立,设置解析失败消息
     */
    public AnalyseResult buildError(String pErrorMsg){
        if(pErrorMsg==null)
            pErrorMsg="";
        this.mBuildErrorMsg=pErrorMsg;
        this.mBuildError=true;
        return this;
    }

    /**
     * 此函数用于命令参数建立,设置成功解析参数
     */
    public AnalyseResult buildSuccess(){
        this.mBuildError=false;
        return this;
    }
}
