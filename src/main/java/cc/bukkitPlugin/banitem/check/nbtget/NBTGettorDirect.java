package cc.bukkitPlugin.banitem.check.nbtget;

public class NBTGettorDirect extends ANBTGettor{

    public NBTGettorDirect(Object pNBT){
        this.mNBT=pNBT;
        this.mInitNBT=true;
    }

    @Override
    public Object getNBT(){
        return this.mNBT;
    }

}
