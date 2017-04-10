package cc.bukkitPlugin.banitem.check.nbtvalue;

import javax.script.ScriptEngine;
import javax.script.ScriptException;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.util.script.ScriptEngineWapper;
import cc.bukkitPlugin.banitem.util.script.ScriptUtil;
import cc.bukkitPlugin.commons.Log;

public class ExpressNBTValue extends ANBTValue{

    public static final String mHeadMark="js|";
    public static final String mPlaceHolder="value";

    private ScriptEngineWapper mScriptEngine=null;

    protected ExpressNBTValue(){}

    public ExpressNBTValue(String pValue){
        super(pValue);
        this.mScriptEngine=ScriptUtil.initScriptEngine(this.mValue,"NBT禁用脚本 "+this.mValue+" 初始化错误");
        if(this.mScriptEngine==null){
            Log.severe("将["+this.mValue+"]作为普通字符串进行比较");
        }
    }

    @Override
    public boolean isInRange(String pValue){
        if(this.mScriptEngine==null){
            return this.mValue.equals(pValue);
        }

        this.mScriptEngine.getBindings().put(mPlaceHolder,pValue);
        Object tResult=null;
        try{
            tResult=this.mScriptEngine.calc();
        }catch(ScriptException exp){
            Log.severe("JavaScript型的NBT值["+this.mValue+"]解析错误",exp);
            return false;
        }

        if(tResult instanceof Boolean){
            return ((Boolean)tResult).booleanValue();
        }else{
            Log.warn("JavaScript型的NBT值["+this.mValue+"]解析的结果不是Boolean类型");
            return false;
        }

    }

    @Override
    public String getHeadMark(){
        return ExpressNBTValue.mHeadMark;
    }

    @Override
    public String getDescription(){
        return "以 "+mHeadMark+" 开头的JavaScript表达式";
    }

    /**
     * 测试脚本是否正确
     * <p>
     * 函数内会发送错误消息
     * </p>
     * 
     * @param pExpress
     *            测试的脚本
     * @param pSender
     *            发送错误消息给谁,可以为null
     * @return 是否正确
     */
    public static boolean isValidExpress(String pExpress,CommandSender pSender,boolean pNotify){
        sendMsg(pSender,"测试JS脚本["+pExpress+"]",pNotify);
        boolean numbValid=false,stringValid=false;
        String testNumb="12345",testString="abcde";

        ScriptEngine tEngine=ScriptUtil.getScriptEngine();
        if(tEngine==null){
            sendMsg(pSender,"§c无可用的脚本引擎",true);
            return false;
        }
        // 测试数字计算结果是否正常
        sendMsg(pSender,"测试数字变量["+testNumb+"]的解析",pNotify);
        numbValid=calc(pSender,tEngine,pExpress,testNumb,pNotify);
        // 测试字符串计算结果是否正常
        ExpressNBTValue.sendMsg(pSender,"测试字符串变量["+testString+"]的解析",pNotify);
        stringValid=calc(pSender,tEngine,pExpress,testString,pNotify);

        if(!(numbValid||stringValid)){
            Log.send(pSender,"错误的JS表达式["+pExpress+"],该表达式无法进行JS语法解析或解析结果不是Boolean类型");
        }
        return numbValid||stringValid;
    }

    private static boolean calc(CommandSender pSender,ScriptEngine pEngine,String pExpress,String pValue,boolean pNotify){
        try{
            pEngine.put(ExpressNBTValue.mPlaceHolder,pValue);
            Object tResult=pEngine.eval(pExpress);
            if(tResult==null){
                ExpressNBTValue.sendMsg(pSender,"解析结果: &c解析失败,返回结果为null("+pExpress+")",pNotify);
            }else{
                ExpressNBTValue.sendMsg(pSender,"解析结果: "+tResult+"("+pExpress+")",pNotify);
            }
            return (tResult!=null&&(tResult instanceof Boolean))?((Boolean)tResult).booleanValue():false;
        }catch(Throwable exp){
            ExpressNBTValue.sendMsg(pSender,"解析结果: §c无法解析脚本,脚本可能存在错误("+pExpress+")",pNotify);
            return false;
        }
    }

    private static void sendMsg(CommandSender pSender,String pMsg,boolean pNotify){
        if(pNotify){
            Log.send(pSender,pMsg);
        }
    }

}
