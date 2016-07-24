package cc.bukkitPlugin.banitem.check.nbtvalue;


public class SimpleNBTValue extends ANBTValue{

    public SimpleNBTValue(String pValue){
        super(pValue);
    }

    @Override
    public boolean isInRange(String pStrValue){
        return this.mValue.equals(pStrValue);
    }

}
