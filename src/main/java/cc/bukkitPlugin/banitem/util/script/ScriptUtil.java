package cc.bukkitPlugin.banitem.util.script;

import java.util.List;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineFactory;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;

import cc.bukkitPlugin.commons.Log;

public class ScriptUtil{

    private static ScriptEngineManager mEngineMan=new ScriptEngineManager(ClassLoader.getSystemClassLoader());
    private static ScriptEngine mJSEngine=null;

    static{
        ScriptUtil.mJSEngine=mEngineMan.getEngineByName("JavaScript");
        if(ScriptUtil.mJSEngine==null){
            Log.severe("无法获取JavaScript解析引擎");
            Log.severe("所有可用的解析引擎: ");
            List<ScriptEngineFactory> tEngines=new ScriptEngineManager(ClassLoader.getSystemClassLoader()).getEngineFactories();
            for(ScriptEngineFactory sEngines : tEngines){
                Log.severe("名字列表: "+sEngines.getNames()+"  解析器: "+sEngines.getScriptEngine().getClass().getSimpleName());
            }
        }
    }

    /**
     * 获取默认的脚本解析引擎
     * 
     * @return 脚本解析引擎,可能为null
     */
    public static ScriptEngine getScriptEngine(){
        return ScriptUtil.mJSEngine;
    }

    /**
     * 初始化一个脚本包装引擎
     * 
     * @param pExpress
     *            脚本
     * @param pErrorMsg
     *            错误消息
     * @return 如果初始化成功将返回包装的脚本引擎,否则null
     */
    public static ScriptEngineWapper initScriptEngine(String pExpress,String pErrorMsg){
        ScriptEngineWapper tWEngine=new ScriptEngineWapper(pExpress,null);
        try{
            if(!tWEngine.init()){
                Log.severe(pErrorMsg);
                return null;
            }
        }catch(ScriptException e){
            Log.severe(pErrorMsg,e);
            return null;
        }
        return tWEngine;
    }
}
