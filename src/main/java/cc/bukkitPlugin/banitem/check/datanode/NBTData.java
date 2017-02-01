package cc.bukkitPlugin.banitem.check.datanode;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.check.nbtvalue.ANBTValue;
import cc.bukkitPlugin.util.Log;
import cc.bukkitPlugin.util.StringUtil;
import cc.bukkitPlugin.util.config.CommentedSection;

public class NBTData extends BanData implements Comparable<NBTData>{

    public static final String SEC_NBT_LABEL="NBTLabel";
    public static final String SEC_NBT_VALUE="NBTValue";

    public String mSectionName;
    public String mNBTLabel=null;
    public ANBTValue mNBTValue=null;

    public NBTData(String pSectionName){
        this.mSectionName=pSectionName;
    }

    @Override
    public NBTData clone(){
        NBTData tData=(NBTData)super.clone();
        tData.mNBTValue=this.mNBTValue==null?null:this.mNBTValue.clone();
        return tData;
    }

    @Override
    public int compareTo(NBTData pData){
        int tResult=StringUtil.compareTo(this.mNBTLabel,pData.mNBTLabel);
        if(tResult==0){
            tResult=StringUtil.compareTo(this.mNBTValue==null?null:this.mNBTValue.getRawValue(),pData.mNBTValue==null?null:pData.mNBTValue.getRawValue());
        }
        return tResult;
    }

    @Override
    public boolean equals(Object pObj){
        if(pObj==this)
            return true;
        return pObj!=null&&pObj.getClass()==NBTData.class&&this.hashCode()==pObj.hashCode();
    }

    @Override
    public int hashCode(){
        return this.toString().hashCode();
    }

    @Override
    public String toString(){
        return new StringBuilder(SEC_NBT_LABEL).append(':').append(this.mNBTLabel).append('|').append(SEC_NBT_VALUE).append(':').append(this.mNBTValue==null?"":this.mNBTValue.getRawValue()).toString();
    }

    @Override
    public boolean load(CommandSender pSender,CommentedSection pSection){
        super.load(pSender,pSection);
        this.mNBTLabel=pSection.getString(SEC_NBT_LABEL,null);
        if(this.mNBTLabel==null){
            Log.warn(pSender,"配置项 "+pSection.getCurrentPath()+" 未配置NBTLabel,NBT标签的值");
            return false;
        }
        String tValue=pSection.getString(SEC_NBT_VALUE,null);
        if(tValue!=null){
            this.mNBTValue=ANBTValue.createNBTValue(pSender,tValue);
            if(this.mNBTValue==null) // 未知类型的NBT值
                return false;
        }
        return true;
    }

    @Override
    public boolean save(CommandSender pSender,CommentedSection pSection){
        if(this.mNBTLabel!=null){
            super.save(pSender,pSection);
            pSection.set(SEC_NBT_LABEL,this.mNBTLabel);
            if(this.mNBTValue!=null){
                pSection.set(SEC_NBT_VALUE,this.mNBTValue.getRawValue());
            }
            return true;
        }else return false;
    }

    public boolean match(String pNBTValue){
        return this.mNBTValue==null||this.mNBTValue.isInRange(pNBTValue);
    }

    public boolean match(String pNBTLabel,String pNBTValue){
        return this.mNBTLabel.equals(pNBTLabel)&&(this.mNBTValue==null||this.mNBTValue.isInRange(pNBTValue));
    }

    public boolean matchRaw(String pNBTLabel,String pNBTValue){
        return this.mNBTLabel.equals(pNBTLabel)&&(this.mNBTValue==null||this.mNBTValue.getRawValue().equalsIgnoreCase(pNBTValue));
    }

}
