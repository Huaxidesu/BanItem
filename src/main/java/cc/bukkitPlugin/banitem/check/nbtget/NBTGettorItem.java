package cc.bukkitPlugin.banitem.check.nbtget;

import org.bukkit.inventory.ItemStack;

import cc.bukkitPlugin.commons.nmsutil.nbt.NBTUtil;

public class NBTGettorItem extends ANBTGettor{

    private ItemStack mItem;

    public NBTGettorItem(ItemStack pItem){
        this.mItem=pItem;
    }

    @Override
    public Object getNBT(){
        if(!this.mInitNBT){
            this.mInitNBT=true;
            this.mNBT=NBTUtil.getItemNBT(this.mItem);
        }
        return this.mNBT;
    }

}
