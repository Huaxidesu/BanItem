package cc.bukkitPlugin.banitem.check.nbtvalue;

public class SimpleNBTValue extends ANBTValue{

    public static final String mHeadMark="normal|";
    
    protected SimpleNBTValue(){}
    
    public SimpleNBTValue(String pValue){
        super(pValue);
    }

    @Override
    public boolean isInRange(String pStrValue){
        return this.mValue.equalsIgnoreCase(pStrValue);
    }

    @Override
    public String getHeadMark(){
        return SimpleNBTValue.mHeadMark;
    }
    
    @Override
    public String getDescription(){
        return "以 "+mHeadMark+" 开头的普通字符串";
    }

}
