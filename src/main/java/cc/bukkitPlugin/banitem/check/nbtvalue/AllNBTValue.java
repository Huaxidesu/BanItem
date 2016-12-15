package cc.bukkitPlugin.banitem.check.nbtvalue;

public class AllNBTValue extends ANBTValue{

    public static final String mHeadMark="*";
    
    
    protected AllNBTValue(){}
    
    public AllNBTValue(String pValue){
        super("*");
    }

    @Override
    public boolean isInRange(String pStrValue){
        return true;
    }

    @Override
    public String getHeadMark(){
        return AllNBTValue.mHeadMark;
    }

    @Override
    public String getDescription(){
        return "值为*,表示所有NBT值";
    }

}
