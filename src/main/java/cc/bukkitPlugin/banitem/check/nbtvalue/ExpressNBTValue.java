package cc.bukkitPlugin.banitem.check.nbtvalue;

import java.util.List;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineFactory;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.commons.Log;

public class ExpressNBTValue extends ANBTValue{

    public static final String mHeadMark="js|";
    public static final String mPlaceHolder="value";
    private static ScriptEngine mJSEngine;

    static{
        ScriptEngineManager tEngineMan=new ScriptEngineManager(ClassLoader.getSystemClassLoader());
        ExpressNBTValue.mJSEngine=tEngineMan.getEngineByName("JavaScript");
        if(ExpressNBTValue.mJSEngine==null){
            Log.severe("无法获取JavaScript解析引擎");
            Log.severe("所有可用的解析引擎: ");
            List<ScriptEngineFactory> tEngines=new ScriptEngineManager(ClassLoader.getSystemClassLoader()).getEngineFactories();
            for(ScriptEngineFactory sEngines : tEngines){
                Log.severe("名字列表: "+sEngines.getNames()+"  解析器: "+sEngines.getScriptEngine().getClass().getSimpleName());
            }
        }
    }

    private boolean mHasParam;

    protected ExpressNBTValue(){}

    public ExpressNBTValue(String pValue){
        this(pValue,true);
    }
    
    public ExpressNBTValue(String pValue,boolean pTest){
        super(pValue);
        this.mHasParam=ExpressNBTValue.mJSEngine==null||this.mValue.indexOf(ExpressNBTValue.mPlaceHolder)!=-1;
        if(this.mHasParam&&pTest){
            this.mHasParam=ExpressNBTValue.isValidExpress(this.mValue,null,false);
            if(!this.mHasParam){
                Log.severe("JavaScript解析错误,将["+this.mValue+"]作为普通字符串进行比较");
            }
        }
    }

    @Override
    public boolean isInRange(String pValue){
        ExpressNBTValue.mJSEngine.put("value",pValue);
        Object tResult=null;
        try{
            tResult=ExpressNBTValue.mJSEngine.eval(this.mValue);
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
     * <p>函数内会发送错误消息</p>
     * @param pExpress 测试的脚本
     * @param pSender 发送错误消息给谁,可以为null
     * @return 是否正确
     */
    public static boolean isValidExpress(String pExpress,CommandSender pSender,boolean pNotify){
        if(pSender==null)
            pSender=Bukkit.getConsoleSender();
        ExpressNBTValue.sendMsg(pSender,"测试JS脚本["+pExpress+"]",pNotify);
        boolean numbValid=false,stringValid=false;
        String testNumb="12345",testString="abcde";
        // 测试数字计算结果是否正常
        ExpressNBTValue.sendMsg(pSender,"测试数字变量["+testNumb+"]的解析",pNotify);
        ExpressNBTValue.mJSEngine.put(ExpressNBTValue.mPlaceHolder,testNumb);
        Object tResult=ExpressNBTValue.getJsCalcResult(pExpress);
        if(tResult==null){
            ExpressNBTValue.sendMsg(pSender,"解析结果: &c解析失败("+pExpress+")",pNotify);
        }else{
            ExpressNBTValue.sendMsg(pSender,"解析结果: "+tResult+"("+pExpress+")",pNotify);
        }
        if(tResult!=null&&tResult instanceof Boolean)
            numbValid=true;
        // 测试字符串计算结果是否正常
        ExpressNBTValue.sendMsg(pSender,"测试字符串变量["+testString+"]的解析",pNotify);
        ExpressNBTValue.mJSEngine.put(ExpressNBTValue.mPlaceHolder,testString);
        tResult=ExpressNBTValue.getJsCalcResult(pExpress);
        if(tResult==null){
            ExpressNBTValue.sendMsg(pSender,"解析结果: &c解析失败("+pExpress+")",pNotify);
        }else{
            ExpressNBTValue.sendMsg(pSender,"解析结果: "+tResult+"("+pExpress+")",pNotify);
        }
        if(tResult!=null&&tResult instanceof Boolean)
            stringValid=true;

        if(!(numbValid||stringValid)){
            Log.send(pSender,"错误的JS表达式["+pExpress+"],该表达式无法进行JS语法解析或解析结果不是Boolean类型");
        }
        return numbValid||stringValid;
    }

    private static void sendMsg(CommandSender pSender,String pMsg,boolean pNotify){
        if(pNotify){
            Log.send(pSender,pMsg);
        }
    }

    /**
     * 使用指定的值替换表达式的%value%变量并返回计算结果
     * <p>解析错误或参数不正确将返回null</p>
     * @param pExpress JS表达式
     * @param pParam 值
     * @param pNotify 是否显示消息给发送者,如果false将以debug方式显示
     * @return 结果
     */
    private static Object getJsCalcResult(String pConstructExpress){
        if(pConstructExpress==null)
            return null;
        try{
            return ExpressNBTValue.mJSEngine.eval(pConstructExpress);
        }catch(Throwable exp){
            return null;
        }
    }

}
