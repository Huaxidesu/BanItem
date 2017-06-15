package cc.bukkitPlugin.banitem.check;

import org.bukkit.inventory.ItemStack;

import cc.bukkitPlugin.banitem.check.datanode.BanData;

/**
 * 禁用物品检查结果
 */
public class CheckResult{

    /** 是否匹配到 */
    public boolean mFind=false;
    /** 在NBT的第几层匹配到,从0开始 */
    public int mDeep=0;
    /** 是否设置了默认的NBT值,如果此项为true,那么将不会从NBT中移除此物品 */
    public boolean mSetDefNBTValue=false;
    /** 存放从NBT中移除物品的后的新物品 */
    public ItemStack mHandledItem=null;
    /** 匹配到的禁用配置 */
    public BanData mCheckedData=null;

    public static CheckResult notFind(){
        CheckResult tResult=new CheckResult();
        tResult.mFind=false;
        return tResult;
    }

    /**
     * 物品本身被禁用
     * 
     * @param pData
     *            被禁用的数据值
     */
    public static CheckResult find(BanData pData){
        return CheckResult.find(pData,0);
    }

    /**
     * 检查到禁用的物品
     * 
     * @param pData
     *            被禁用的数据值
     * @param pDeep
     *            第几层NBT搜索到的
     */
    public static CheckResult find(BanData pData,int pDeep){
        CheckResult tResult=new CheckResult();
        tResult.mFind=true;

        tResult.mCheckedData=pData;
        tResult.mDeep=pDeep;
        return tResult;
    }

}
