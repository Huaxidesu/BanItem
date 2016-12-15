package cc.bukkitPlugin.banitem.check.datanode;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.util.config.CommentedSection;
import cc.bukkitPlugin.util.config.CommentedValue;

public class DamageData extends BanData{

    public static final String mNBTSectionPrefix="nbt@";

    /**子id*/
    public final int mValue;
    /**
     * NBT物品设置,Empty代表所有<br>
     * String为NBT的配置节点key
     */
    public LinkedHashMap<NBTData,String> mTypeNBT=new LinkedHashMap<>();

    /**
     * 构造一个简单Damage实例
     * @param pDamage Damage的值
     */
    public DamageData(int pDamage){
        this.mValue=Math.max(-1,pDamage);
    }

    public void mix(DamageData pData){
        if(pData==null||pData.mValue!=this.mValue)
            return;

        if(this.mTypeNBT.isEmpty()){
            return;
        }else if(pData.mTypeNBT.isEmpty()){
            this.mTypeNBT.clear();
        }else{
            for(NBTData sData : pData.mTypeNBT.keySet()){
                this.add(sData.clone());
            }
        }
    }

    @Override
    public boolean load(CommandSender pSender,CommentedSection pSection){
        super.load(pSender,pSection);

        this.mTypeNBT.clear();
        for(Map.Entry<String,CommentedValue> sEntry : pSection.values().entrySet()){
            if((!sEntry.getKey().startsWith(DamageData.mNBTSectionPrefix))||!(sEntry.getValue().getValue() instanceof CommentedSection))
                continue;

            NBTData tData=new NBTData(sEntry.getKey());
            if(tData.load(pSender,(CommentedSection)sEntry.getValue().getValue())){
                this.add(tData);
            }
        }
        return true;
    }

    @Override
    public boolean save(CommandSender pSender,CommentedSection pSection){
        super.save(pSender,pSection);

        Map<String,CommentedValue> tSecValues=pSection.values();
        HashSet<String> tOldKeys=new HashSet<>(tSecValues.keySet());
        for(NBTData sData : this.mTypeNBT.keySet()){
            tOldKeys.remove(sData.mSectionName);
            if(!sData.save(pSender,pSection.getOrCreateSection(sData.mSectionName))){
                pSection.remove(sData.mSectionName); //保存失败或者错误,移除
            }
        }
        for(String sOldKey : tOldKeys){
            if(sOldKey.startsWith(DamageData.mNBTSectionPrefix)){
                pSection.remove(sOldKey);
            }
        }
        return true;
    }

    @Override
    public DamageData clone(){
        DamageData tClone=(DamageData)super.clone();
        tClone.mTypeNBT=new LinkedHashMap<>();
        for(NBTData sData : this.mTypeNBT.keySet()){
            tClone.add(sData.clone());
        }
        return tClone;
    }

    @Override
    public boolean equals(Object pObj){
        return pObj!=null&&pObj.getClass().equals(DamageData.class)&&this.hashCode()==pObj.hashCode();
    }

    @Override
    public int hashCode(){
        return this.toString().hashCode();
    }

    @Override
    public String toString(){
        return new StringBuilder(this.mValue).append('|').append(super.toString()).toString();
    }

    public ArrayList<NBTData> find(String pNBTLabel){
        ArrayList<NBTData> tList=new ArrayList<>();
        for(NBTData sData : this.mTypeNBT.keySet()){
            if(sData.mNBTLabel.equals(pNBTLabel))
                tList.add(sData);
        }
        return tList;
    }

    public NBTData findRaw(String pNBTLabel,String pNBTValue){
        for(NBTData sData : this.mTypeNBT.keySet()){
            if(sData.matchRaw(pNBTLabel,pNBTValue))
                return sData;
        }
        return null;
    }

    public ArrayList<NBTData> remove(String pNBTLabel){
        ArrayList<NBTData> tList=new ArrayList<>();
        Iterator<Map.Entry<NBTData,String>> sIt=this.mTypeNBT.entrySet().iterator();
        while(sIt.hasNext()){
            NBTData tData=sIt.next().getKey();
            if(tData.mNBTLabel.equals(pNBTLabel)){
                sIt.remove();
                tList.add(tData);
            }
        }
        return tList;
    }

    public NBTData removeRaw(String pNBTLabel,String pNBTValue){
        Iterator<Map.Entry<NBTData,String>> sIt=this.mTypeNBT.entrySet().iterator();
        while(sIt.hasNext()){
            NBTData tData=sIt.next().getKey();
            if(tData.matchRaw(pNBTLabel,pNBTValue)){
                sIt.remove();;
                return tData;
            }
        }
        return null;
    }

    public void add(NBTData pData){
        if(pData==null)
            return;

        pData.setParent(this);
        this.mTypeNBT.put(pData,pData.mSectionName);
    }

    public void addAll(Collection<NBTData> pDatas){
        for(NBTData sData : pDatas)
            this.add(sData);
    }

}
