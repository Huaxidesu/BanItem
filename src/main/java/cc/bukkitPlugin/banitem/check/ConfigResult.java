package cc.bukkitPlugin.banitem.check;

import org.bukkit.Material;

import cc.bukkitPlugin.banitem.util.ResultObj;

public class ConfigResult extends ResultObj{

    /**是否查找到该配置*/
    public boolean mFind=true;
    /**不匹配的原因*/
    public String mUnFitReason="";

    /**
     * 此函数用于禁用列表检查,设置原因使用
     * @param pReason 原因
     * @return find为true的实例
     */
    public static ConfigResult find(String pReason){
        return new ConfigResult().setFind(true).setUnfitReason(pReason);
    }

    /**
     * 此函数用于列表检查,设置原因使用
     * @param pReason 原因
     * @return find为true的实例
     */
    public static ConfigResult notFind(){
        return new ConfigResult().setFind(false);
    }

    /**
     * 此函用于配置物品匹配检查
     */
    public ConfigResult setFind(boolean pFind){
        this.mFind=pFind;
        return this;
    }

    public ConfigResult setUnfitReason(String pReason){
        this.mUnFitReason=(pReason==null?"":pReason);
        this.mFind=false;
        return this;
    }

    public ConfigResult noItemFound(Material pMaterial){
        this.mItem=pMaterial;
        return this.setUnfitReason("&c配置中没有["+pMaterial.name()+"("+pMaterial.getId()+")]这个物品");
    }

    public ConfigResult noDamageFound(int pDamage){
        this.mDamage=pDamage;
        return this.setUnfitReason("&c配置中没有["+pDamage+"]这个子id");
    }

    public ConfigResult noNBTLabelFound(String pNBTLabel){
        this.mNBTLabel=pNBTLabel;
        return this.setUnfitReason("&c配置中没有["+pNBTLabel+"]这个NBT标签");
    }

    public ConfigResult noNBTValueFound(String pNBTLabel,String pNBTValue){
        this.mNBTValue=pNBTValue;
        return this.setUnfitReason("&c配置中["+pNBTLabel+"]NBT标签没有["+pNBTValue+"]这个NBT值");
    }

}
