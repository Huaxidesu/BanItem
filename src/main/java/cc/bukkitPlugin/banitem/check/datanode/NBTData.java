package cc.bukkitPlugin.banitem.check.datanode;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;

import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.check.ItemCheck;
import cc.bukkitPlugin.banitem.check.nbtvalue.ANBTValue;
import cc.bukkitPlugin.banitem.util.BINBTUtil;
import cc.bukkitPlugin.commons.Log;
import cc.commons.commentedyaml.CommentedSection;
import cc.commons.util.CollUtil;
import cc.commons.util.StringUtil;

public class NBTData extends BanData implements Comparable<NBTData>{

    public static final String SEC_NBT_LABEL="NBTLabel";
    public static final String SEC_NBT_VALUE="NBTValue";
    public static final String SEC_DEF_NBT_VALUE="DefNBTValue";

    public static final String PATH_SPLIT="/|";
    public static final String PATH_SPLIT_REGX="(?<!/)/\\|";
    public static final String PATH_SPLIT_CONVERT="//|";

    /**
     * 获取NBTTagCompound在此NBT路径下的NBT值
     * 
     * @param pTagCompound
     *            NBTTagCompound实例
     * @return NBT值,可能为null
     */
    public static Object getNBTValueForPath(Object pTagCompound,List<String> pPath,boolean pCache){
        if(pPath.isEmpty())
            return pTagCompound;

        Object tNBTValue=null;
        ListIterator<String> tIt=pPath.listIterator();
        while(tIt.hasNext()){
            String sLabel=tIt.next();
            Map<String,Object> tMapValue=pCache?ItemCheck.getTagCompoundValue(pTagCompound):BINBTUtil.getNBTTagCompoundValue(pTagCompound);
            tNBTValue=tMapValue.get(sLabel);
            if(tIt.hasNext()&&!BINBTUtil.isNBTTagCompound(tNBTValue)){
                break;
            }
            pTagCompound=tNBTValue;
        }
        return tNBTValue;
    }

    /**
     * 获取NBTTagCompound在此NBT路径下的NBT值
     * 
     * @param pTagContent
     *            NBTTagCompound内部的Map值
     * @return NBT值,可能为null
     */
    public static Object getNBTValueForPath(Map<String,Object> pTagContent,List<String> pPath,boolean pCache){
        Object tNBTValue=null;
        Map<String,Object> tMapValue=pTagContent;
        ListIterator<String> tIt=pPath.listIterator();
        while(tIt.hasNext()){
            if(CollUtil.isEmpty(pTagContent))
                return null;

            String sLabel=tIt.next();
            tNBTValue=tMapValue.get(sLabel);
            if(tIt.hasNext()){
                if(!BINBTUtil.isNBTTagCompound(tNBTValue))
                    break;
                tMapValue=pCache?ItemCheck.getTagCompoundValue(tNBTValue):BINBTUtil.getNBTTagCompoundValue(tNBTValue);
            }
        }
        return tNBTValue;
    }

    /**
     * 根据NBT路径列表,序列化成路径字符串
     * 
     * @param pPath
     *            路径列表
     * @return 序列化的路径字符串
     */
    public static String serializeNBTPath(List<String> pPath){
        StringBuilder tSBuilder=new StringBuilder();
        ListIterator<String> tListIt=pPath.listIterator();
        while(tListIt.hasNext()){
            tSBuilder.append(serializeNBTPartPath(tListIt.next()));
            if(tListIt.hasNext()){
                tSBuilder.append(PATH_SPLIT);
            }
        }
        return tSBuilder.toString();
    }

    /**
     * 根据路径字符串反序列化NBT路径列表
     * 
     * @param pPathStr
     *            路径字符串
     * @return NBT路径列表
     */
    public static List<String> deserializeNBTPath(String pPathStr){
        List<String> tPath=new ArrayList<>();
        for(String sPart : pPathStr.split(PATH_SPLIT_REGX)){
            if(sPart.isEmpty())
                continue;
            tPath.add(deserializeNBTPartPath(sPart));
        }
        return tPath;
    }

    public static String appendNBTPath(String pPath,String pAppend){
        if(!pPath.isEmpty()){
            pPath+=PATH_SPLIT;
        }
        return pPath+serializeNBTPartPath(pAppend);
    }

    /** 对单段Path进行特殊字符串转义 */
    public static String serializeNBTPartPath(String pPath){
        return pPath.replace(PATH_SPLIT,PATH_SPLIT_CONVERT);
    }

    /** 对单段Path去转义 */
    public static String deserializeNBTPartPath(String pPath){
        return pPath.replace(PATH_SPLIT_CONVERT,PATH_SPLIT);
    }

    public String mSectionName;
    private String mRawNBTLabel=null;
    /** 多级NBTLabel值 */
    private ArrayList<String> mNBTLabels=new ArrayList<>(1);
    public ANBTValue mNBTValue=null;
    public Object mDefNBTValue=null;

    public NBTData(String pSectionName){
        this.mSectionName=pSectionName;
    }

    @Override
    public NBTData clone(){
        NBTData tData=(NBTData)super.clone();
        tData.mNBTValue=this.mNBTValue==null?null:this.mNBTValue.clone();
        tData.mNBTLabels=new ArrayList<>();
        tData.mNBTLabels.addAll(this.mNBTLabels);
        return tData;
    }

    @Override
    public int compareTo(NBTData pData){
        int tResult=StringUtil.compareTo(this.mRawNBTLabel,pData.mRawNBTLabel);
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
        return new StringBuilder(SEC_NBT_LABEL).append(':').append(this.mRawNBTLabel).append('|').append(SEC_NBT_VALUE).append(':').append(this.mNBTValue==null?"":this.mNBTValue.getRawValue()).toString();
    }

    @Override
    public boolean load(CommandSender pSender,CommentedSection pSection){
        super.load(pSender,pSection);
        this.mRawNBTLabel=pSection.getString(SEC_NBT_LABEL,null);
        if(this.mRawNBTLabel==null){
            Log.warn(pSender,"配置项 "+pSection.getCurrentPath()+" 未配置NBTLabel,NBT标签的值");
            return false;
        }
        this.setRawNBTLabel(this.mRawNBTLabel);

        String tValue=pSection.getString(SEC_NBT_VALUE,null);
        if(tValue!=null){
            this.mNBTValue=ANBTValue.createNBTValue(pSender,tValue);
            if(this.mNBTValue==null) // 未知类型的NBT值
                return false;
            this.mDefNBTValue=pSection.get(SEC_DEF_NBT_VALUE,null);
        }
        return true;
    }

    @Override
    public boolean save(CommandSender pSender,CommentedSection pSection){
        if(this.mRawNBTLabel!=null){
            super.save(pSender,pSection);
            pSection.set(SEC_NBT_LABEL,this.mRawNBTLabel);
            if(this.mNBTValue!=null){
                pSection.set(SEC_NBT_VALUE,this.mNBTValue.getRawValue());
            }
            pSection.set(SEC_DEF_NBT_VALUE,this.mDefNBTValue);
            return true;
        }else return false;
    }

    /**
     * 设置NBT路径字符串
     * 
     * @param pNBTLabel
     *            NBT路径字符串
     */
    public void setRawNBTLabel(String pNBTLabel){
        this.mRawNBTLabel=pNBTLabel;
        this.mNBTLabels.clear();
        this.mNBTLabels.addAll(NBTData.deserializeNBTPath(this.mRawNBTLabel));
    }

    /**
     * 获取NBT路径字符串
     */
    public String getRawNBTLabel(){
        return this.mRawNBTLabel;
    }

    /**
     * 获取NBTTagCompound在此NBT路径下的NBT值
     * 
     * @param pTagCompound
     *            NBTTagCompound实例
     * @return NBT值,可能为null
     */
    public Object getNBTValue(Object pTagCompound){
        return getNBTValueForPath(pTagCompound,this.mNBTLabels,true);
    }

    /**
     * 获取NBTTagCompound在此NBT路径下的NBT值
     * 
     * @param pTagContent
     *            NBTTagCompound内部的Map值
     * @return NBT值,可能为null
     */
    public Object getNBTValue(Map<String,Object> pTagContent){
        return getNBTValueForPath(pTagContent,this.mNBTLabels,true);
    }

    /**
     * 检查此NBT节点配置是否设置了默认的NBT值
     * 
     * @return 是否有默认NBT值
     */
    public boolean hasDefValue(){
        return this.mDefNBTValue!=null;
    }

    /**
     * 根据当前的NBT值,获取默认的NBT值
     * 
     * @param pCurrentValue
     *            当前的NBT值
     * @return 转换的默认NBT值
     */
    public Object getDefConvertValue(String pCurrentValue){
        //TODO 更高级的默认值,考虑使用JS
        return this.mDefNBTValue;
    }

    /**
     * 获取此节点的默认NBT值
     * 
     * @return 默认NBT值
     */
    public Object getDefValue(){
        return this.mDefNBTValue;
    }

    public boolean match(String pNBTValue){
        return this.mNBTValue==null||this.mNBTValue.isInRange(pNBTValue);
    }

    public boolean match(String pNBTLabel,String pNBTValue){
        return this.mRawNBTLabel.equals(pNBTLabel)&&(this.mNBTValue==null||this.mNBTValue.isInRange(pNBTValue));
    }

    public boolean matchRaw(String pNBTLabel,String pNBTValue){
        return this.mRawNBTLabel.equals(pNBTLabel)&&(this.mNBTValue==null||this.mNBTValue.getRawValue().equalsIgnoreCase(pNBTValue));
    }

}
