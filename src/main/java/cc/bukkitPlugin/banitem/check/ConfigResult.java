package cc.bukkitPlugin.banitem.check;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.banitem.check.datanode.BanData;
import cc.bukkitPlugin.banitem.check.datanode.DamageData;
import cc.bukkitPlugin.banitem.check.datanode.ItemData;
import cc.bukkitPlugin.banitem.check.datanode.NBTData;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.banitem.util.ResultObj;
import cc.bukkitPlugin.commons.Log;
import cc.commons.util.CollUtil;

/**
 * 编辑的物品配置结果
 */
public class ConfigResult{

    /** 是否查找到该配置 */
    public boolean mFind=true;
    /** 不匹配的原因 */
    public String mUnFitReason="";
    /** 相关的配置 */
    public ItemData mModifiedData;
    /** 在哪个世界,默认为null */
    public NoCaseKey mWorld;
    /** 是否为简单物品 */
    public boolean mIsSimpleItem;

    public ConfigResult(NoCaseKey pWorld,boolean pIsSimpleItem){
        this.mWorld=pWorld;
        this.mIsSimpleItem=pIsSimpleItem;
    }

    public void sendInfo(CommandSender pSender){
        this.sendInfo(pSender,CFG.cfg_color+"  "+ResultObj.LINE);
    }

    /**
     * 将CmdParam中的内容以消息的形式发送给玩家
     * 
     * @param pPrefix
     *            消息前缀
     */
    public void sendInfo(CommandSender pSender,String pPrefix){
        if(this.mModifiedData==null)
            return;

        Log.send(pSender,pPrefix+this.mModifiedData.mMaterial.name()+"("+this.mModifiedData.mMaterial.getId()+")");
        this.sendBaseInfo(pSender,this.mModifiedData,pPrefix+"  ");

        if(CollUtil.isEmpty(this.mModifiedData.mDamages))
            return;
        for(DamageData sDamage : this.mModifiedData.mDamages.values()){
            Log.send(pSender,pPrefix+"  damage@"+sDamage.mValue+":");
            sendBaseInfo(pSender,sDamage,pPrefix+"    ");

            if(CollUtil.isEmpty(sDamage.mTypeNBT))
                continue;
            for(NBTData sData : sDamage.mTypeNBT.keySet()){
                Log.send(pSender,pPrefix+"    "+sData.mSectionName+":");
                sendBaseInfo(pSender,sData,pPrefix+"      ");
                Log.send(pSender,pPrefix+"      "+NBTData.SEC_NBT_LABEL+": "+sData.getRawNBTLabel());
                if(sData.mNBTValue!=null)
                    Log.send(pSender,pPrefix+"      "+NBTData.SEC_NBT_VALUE+": "+sData.mNBTValue.getRawValue());
                if(sData.mDefNBTValue!=null)
                    Log.send(pSender,pPrefix+"      "+NBTData.SEC_DEF_NBT_VALUE+": "+sData.mDefNBTValue);
            }
        }
    }

    private void sendBaseInfo(CommandSender pSender,BanData pData,String pPrefix){
        if(this.mIsSimpleItem)
            return;

        if(pData.mConfiscate!=null)
            Log.send(pSender,pPrefix+BanData.SEC_CONFISCATE+": "+pData.mConfiscate);
        if(pData.mReason!=null)
            Log.send(pSender,pPrefix+BanData.SEC_REASON+": "+pData.mReason);
        if(CollUtil.isNotEmpty(pData.mFlags)){
            StringBuilder tSB=new StringBuilder();
            for(Flag sFlag : pData.mFlags)
                tSB.append(',').append(sFlag.getName());
            Log.send(pSender,pPrefix+BanData.SEC_Flag+": "+tSB.deleteCharAt(0).toString());
        }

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
        return this.setUnfitReason("&c配置中没有 "+pMaterial.name()+"("+pMaterial.getId()+") 这个物品");
    }

    public ConfigResult noDamageFound(int pDamage){
        return this.setUnfitReason("&c配置中没有 "+pDamage+" 这个子id");
    }

    public ConfigResult noNBTLabelFound(String pNBTLabel){
        return this.setUnfitReason("&c配置中没有 "+pNBTLabel+" 这个NBT标签");
    }

    public ConfigResult noNBTValueFound(String pNBTLabel,String pNBTValue){
        return this.setUnfitReason("&c配置中 "+pNBTLabel+" NBT标签没有 "+pNBTValue+" 这个NBT值");
    }

}
