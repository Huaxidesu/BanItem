package cc.bukkitPlugin.banitem.command.analyse;

import cc.bukkitPlugin.banitem.check.nbtvalue.ANBTValue;
import cc.bukkitPlugin.banitem.util.ResultObj;

public class AnalyseResult extends ResultObj{

    /**物品名字,默认为空*/
    public String mItemName="";
    /**NBT Object节点的值*/
    public ANBTValue mNBTObjValue=null;
    /**变量建立结果*/
    public boolean mBuildError=false;
    /**变量建立结果*/
    public String mBuildErrorMsg="";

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
