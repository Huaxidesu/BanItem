package cc.bukkitPlugin.banitem.check.nbtvalue;

import java.util.HashMap;
import java.util.Map;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.util.ClassUtil;
import cc.bukkitPlugin.util.Log;

public abstract class ANBTValue implements Cloneable{

    protected static final HashMap<String,Class<? extends ANBTValue>> mTypeNBT=new HashMap<>();
    protected static final HashMap<Class<? extends ANBTValue>,ANBTValue> mTypeInstance=new HashMap<>();
    
    protected final String mValue;

    static{
        ANBTValue.register(AllNBTValue.class);
        ANBTValue.register(SimpleNBTValue.class);
        ANBTValue.register(RegNBTValue.class);
        ANBTValue.register(ExpressNBTValue.class);
    }
    
    
    protected ANBTValue(){
        this.mValue="";
    }
    
    public ANBTValue(String pValue){
        if(pValue==null)
            throw new IllegalArgumentException("NBT值不能为null");
        this.mValue=pValue;
    }

    /**
     * 注册一个NBT类
     * <p>
     * 注册的类必须同时有一个空构造函数和一个使用以String为参数的构造函数<br>
     * 空构造函数构造的实例只用于获取类信息<br>
     * &lt;init&gt;(String)构造函数用于生成NBT值实例
     * </p>
     * @param pHeadMark     NBT值前缀
     * @param tClazz        类
     */
    public static void register(Class<? extends ANBTValue> tClazz){
        try{
            ANBTValue tInstance=tClazz.newInstance();
            ANBTValue.mTypeNBT.put(tInstance.getHeadMark().toLowerCase(),tClazz);
            ANBTValue.mTypeInstance.put(tClazz,tInstance);
        }catch(Throwable exp){
            Log.severe(exp);
        }
    }
    
    public static ANBTValue createNBTValue(CommandSender pSender,String pValue){
        String tLowCase=pValue.trim().toLowerCase();
        for(Map.Entry<String,Class<? extends ANBTValue>> sEntry : ANBTValue.mTypeNBT.entrySet()){
            if(tLowCase.startsWith(sEntry.getKey())){
                try{
                    return ClassUtil.getInstance(sEntry.getValue(),String.class,pValue.substring(sEntry.getKey().length()));
                }catch(Throwable exp){
                    Log.severe(exp);
                    return null;
                }
            }
        }
        Log.send(pSender,"§c未知类型的NBT值,NBT值必须为以下任一类型: ");
        AllNBTValue.printAllANBTType(pSender,"  - ");
        return null;
    }

    public static void printAllANBTType(CommandSender pSender,String pPrefix){
        for(ANBTValue sNBT : ANBTValue.mTypeInstance.values()){
            Log.send(pSender,pPrefix+sNBT.getDescription());
        }
    }
    
    @Override
    public ANBTValue clone(){
        try{
            return (ANBTValue)super.clone();
        }catch(CloneNotSupportedException e){
            return null;
        }
    }

    public String getRawValue(){
        return this.toString();
    }
    
    @Override
    public boolean equals(Object pObject){
        if(pObject==null||pObject.getClass()!=this.getClass())
            return false;
        return this.hashCode()==pObject.hashCode();
    }

    @Override
    public int hashCode(){
        return this.toString().hashCode();
    }
    
    @Override
    public String toString(){
        return this.getHeadMark()+this.mValue;
    }
    
    /**
     * 检查该值是否符合此NBT
     * @param pValue 要检查的值
     */
    public abstract boolean isInRange(String pValue);
    
    /**
     * 获取该NBT的标志头
     */
    public abstract String getHeadMark();
    
    /**
     * 获取NBT类型的介绍
     */
    public abstract String getDescription();

}
