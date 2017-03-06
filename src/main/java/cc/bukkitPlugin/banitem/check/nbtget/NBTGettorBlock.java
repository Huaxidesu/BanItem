package cc.bukkitPlugin.banitem.check.nbtget;

import org.bukkit.block.Block;

import cc.bukkitPlugin.banitem.util.BINBTUtil;

public class NBTGettorBlock extends ANBTGettor{

    private Block mBlock;

    public NBTGettorBlock(Block pItem){
        this.mBlock=pItem;
    }

    @Override
    public Object getNBT(){
        if(!this.mInitNBT){
            this.mInitNBT=true;
            this.mNBT=BINBTUtil.getNBTTagCompound(this.mBlock);
        }
        return this.mNBT;
    }

}
