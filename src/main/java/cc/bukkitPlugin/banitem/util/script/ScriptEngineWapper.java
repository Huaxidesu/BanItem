package cc.bukkitPlugin.banitem.util.script;

import java.lang.reflect.Field;
import java.util.Map;

import javax.script.Bindings;
import javax.script.Compilable;
import javax.script.CompiledScript;
import javax.script.ScriptEngine;
import javax.script.ScriptException;
import javax.script.SimpleBindings;

import cc.commons.util.reflect.FieldUtil;
import cc.commons.util.reflect.filter.FieldFilter;

public class ScriptEngineWapper{

    public static interface FailCallBack{

        public Object call(Map<String,Object> pPlaceHolder);

    }

    private final static Field field_SimpleBindings_map=FieldUtil.getDeclaredField(SimpleBindings.class,FieldFilter.t(Map.class)).first();

    /** 当前的脚本引擎,为null是表示初始化失败 */
    private ScriptEngine mJSEngine;
    /** 脚本 */
    public final String mScript;
    /** 编译的脚本 */
    private CompiledScript mCompScript;
    private final SimpleBindings mBindings=new SimpleBindings();

    private FailCallBack mCallBack=null;

    /**
     * 构建脚本包装实例
     * 
     * @param pScript
     *            脚本
     * @param pCallBack
     *            在脚本初始化时,用于代替运算的方法
     */
    public ScriptEngineWapper(String pScript,FailCallBack pCallBack){
        this(pScript,pCallBack,(ScriptEngine)null);
    }

    /**
     * 构建脚本包装实例
     * 
     * @param pScript
     *            脚本
     * @param pCallBack
     *            在脚本初始化时,用于代替运算的方法
     * @param pEngine
     *            包装的脚本引擎
     */
    public ScriptEngineWapper(String pScript,FailCallBack pCallBack,ScriptEngine pEngine){
        this.mScript=pScript;
        this.mCallBack=pCallBack;
        this.mJSEngine=pEngine;
    }

    /**
     * 初始化脚本引擎
     * 
     * @return 是否初始化成功
     * @throws ScriptException
     *             脚本编译错误
     */
    public boolean init() throws ScriptException{
        if(this.mJSEngine==null){
            this.mJSEngine=ScriptUtil.getScriptEngine();
        }
        if(this.mJSEngine instanceof Compilable){
            Compilable tCompEngine=(Compilable)this.mJSEngine;
            try{
                this.mCompScript=tCompEngine.compile(this.mScript);
            }catch(Throwable exp){
                this.mJSEngine=null;
                throw exp;
            }
        }
        return this.mJSEngine!=null;
    }

    /**
     * 获取绑定器
     * <p>
     * 可以用于计算前的数值绑定以及计算后的结果获取
     * </p>
     * 
     * @return 键值绑定器
     */
    public Bindings getBindings(){
        return this.mBindings;
    }

    public FailCallBack getCallBack(){
        return this.mCallBack;
    }

    /**
     * 计算脚本
     * <p>
     * >绑定数据将使用上一次运行时绑定的数据
     * </p>
     * 
     * @return 计算结果
     * @throws ScriptException
     *             脚本计算时发生错误
     */
    public Object calc() throws ScriptException{
        return this.calc((Map<String,Object>)null);
    }

    /**
     * 计算脚本
     * 
     * @param pPlaceHolder
     *            绑定的变量,如果未null,则使用上一次的绑定结果
     * @return 计算结果
     * @throws ScriptException
     *             脚本计算时发生错误
     */
    @SuppressWarnings("unchecked")
    public Object calc(Map<String,Object> pPlaceHolder) throws ScriptException{
        if(this.mJSEngine==null){
            if(this.mCallBack!=null){
                if(pPlaceHolder==null){
                    pPlaceHolder=(Map<String,Object>)FieldUtil.getFieldValue(field_SimpleBindings_map,this.mBindings);
                }
                return this.mCallBack.call(pPlaceHolder);
            }
        }else{
            if(pPlaceHolder!=null){
                this.mBindings.clear();
                this.mBindings.putAll(pPlaceHolder);
            }
            if(this.mCompScript!=null){
                return this.mCompScript.eval(this.mBindings);
            }else{
                return this.mJSEngine.eval(this.mScript,this.mBindings);
            }
        }
        return null;

    }

}
