package cc.bukkitPlugin.banitem.check.nbtvalue;

/**
 * 此值只用于临时存储NBT值
 * @author 聪聪
 *
 */
public class WrapNBTValue extends ANBTValue{

    public WrapNBTValue(String pValue){
        super(pValue);
    }

    @Override
    public boolean isInRange(String pValue){
        throw new UnsupportedOperationException();
    }

    @Override
    public String getHeadMark(){
        return "";
    }

    @Override
    public String getDescription(){
        throw new UnsupportedOperationException();
    }

}
