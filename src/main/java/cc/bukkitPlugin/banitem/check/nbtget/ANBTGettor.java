package cc.bukkitPlugin.banitem.check.nbtget;

public abstract class ANBTGettor{

    protected boolean mInitNBT=false;
    protected Object mNBT=null;

    public abstract Object getNBT();
}
