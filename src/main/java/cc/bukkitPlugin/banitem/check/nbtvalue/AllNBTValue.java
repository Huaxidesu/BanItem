package cc.bukkitPlugin.banitem.check.nbtvalue;


public class AllNBTValue extends ANBTValue{

    public AllNBTValue(){
        super("*");
    }

    @Override
    public boolean isInRange(String pStrValue){
        return true;
    }

}
