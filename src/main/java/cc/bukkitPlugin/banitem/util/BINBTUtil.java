package cc.bukkitPlugin.banitem.util;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;

import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.nmsutil.NMSUtil;
import cc.bukkitPlugin.commons.nmsutil.nbt.NBTUtil;
import cc.commons.util.StringUtil;
import cc.commons.util.reflect.ClassUtil;
import cc.commons.util.reflect.MethodUtil;

public class BINBTUtil extends NBTUtil{

    public static final Method method_CraftWorld_getTileEntityAt;
    public static final Method method_NMSTileEntity_writeToNBT;
    public static final Method method_NMSTileEntity_readFromNBT;

    protected static final HashMap<Class<?>,Field> mNBTTagValueFields=new HashMap<>();

    static{
        //Block writeToNBT>>banitem
        Class<?> clazz_CraftWorld=NMSUtil.getCBTClass("CraftWorld");
        method_CraftWorld_getTileEntityAt=MethodUtil.getMethod(clazz_CraftWorld,"getTileEntityAt",new Class<?>[]{int.class,int.class,int.class},true);
        Class<?> clazz_TileEntity=method_CraftWorld_getTileEntityAt.getReturnType();
        String packetPath=ClassUtil.getClassPacket(clazz_TileEntity.getName());
        Class<?> clazz_TileEntityChest=ClassUtil.getClass(packetPath+"TileEntityChest");
        Object tObj_TileEntityChest=ClassUtil.newInstance(clazz_TileEntityChest);
        Object tObj_NBTTagCompound=ClassUtil.newInstance(clazz_NBTTagCompound);
        ArrayList<Method> tms=MethodUtil.getUnknowMethod(clazz_TileEntity,void.class,clazz_NBTTagCompound,true);
        MethodUtil.invokeMethod(tms.get(0),tObj_TileEntityChest,tObj_NBTTagCompound);
        int tPos=0;
        if(tms.size()==1){ //1.9及以上
            method_NMSTileEntity_readFromNBT=tms.get(0);
            tms=MethodUtil.getUnknowMethod(clazz_TileEntity,clazz_NBTTagCompound,clazz_NBTTagCompound,true);
            tPos=0;
            for(Method sMethod : tms){
                if(MethodUtil.isMethodExist(clazz_TileEntityChest,sMethod,true)){
                    break;
                }
                tPos++;
            }
            method_NMSTileEntity_writeToNBT=tms.get(tPos);
        }else{ //1.8及以下
            if(NBTUtil.getNBTTagCompoundValue(tObj_NBTTagCompound).isEmpty())
                tPos=0;
            else tPos=1;
            method_NMSTileEntity_readFromNBT=tms.get(tPos);
            method_NMSTileEntity_writeToNBT=tms.get(1-tPos);
        }
        //Block writeToNBT -END

        mNBTTagValueFields.put(clazz_NBTTagByte,field_NBTTagByte_value);
        mNBTTagValueFields.put(clazz_NBTTagShort,field_NBTTagShort_value);
        mNBTTagValueFields.put(clazz_NBTTagInt,field_NBTTagInt_value);
        mNBTTagValueFields.put(clazz_NBTTagLong,field_NBTTagLong_value);
        mNBTTagValueFields.put(clazz_NBTTagFloat,field_NBTTagFloat_value);
        mNBTTagValueFields.put(clazz_NBTTagDouble,field_NBTTagDouble_value);
        mNBTTagValueFields.put(clazz_NBTTagByteArray,field_NBTTagByteArray_value);
        mNBTTagValueFields.put(clazz_NBTTagString,field_NBTTagString_value);
        mNBTTagValueFields.put(clazz_NBTTagIntArray,field_NBTTagIntArray_value);
    }

    private static interface ITagValueConvert{

        public Object convert(String pTagValueStr);

    }

    /**
     * 获取方块的NBT的的值域Map
     * 
     * @param pBlock
     *            方块,可以为null
     * @return 可能为null
     */
    public static Map<String,Object> getNBTTagMapFromBlock(Block pBlock){
        return NBTUtil.getNBTTagCompoundValue(getNBTTagCompound(pBlock));
    }

    /**
     * 获取Bukkit方块的NBT标签
     * 
     * @param pBlock
     *            Bukkit方块实例
     * @return NBTTagCompound实例或者null
     */
    public static Object getNBTTagCompound(Block pBlock){
        return BINBTUtil.getTileEntityNBT(BINBTUtil.getTileEntity(pBlock),true);
    }

    /**
     * 获取指定位置方块的TileEntity
     * 
     * @param pBlock
     *            方块
     * @return TileEntity实例或null
     */
    public static Object getTileEntity(Block pBlock){
        if(pBlock==null)
            return null;
        Object craftWorld=pBlock.getWorld();
        if(BINBTUtil.method_CraftWorld_getTileEntityAt.getDeclaringClass().isInstance(craftWorld)){
            if(Bukkit.isPrimaryThread()){
                return MethodUtil.invokeMethod(BINBTUtil.method_CraftWorld_getTileEntityAt,craftWorld,new Object[]{pBlock.getX(),pBlock.getY(),pBlock.getZ()});
            }else{
                try{
                    BINBTUtil.method_CraftWorld_getTileEntityAt.invoke(craftWorld,pBlock.getX(),pBlock.getY(),pBlock.getZ());
                }catch(Throwable exp){
                    // ignore
                }
            }
        }
        return null;
    }

    /**
     * 获取TileEntity实例的NBT信息
     * 
     * @param pObj
     *            TileEntity实例
     * @return NBTTagCompound实例或null
     */
    public static Object getTileEntityNBT(Object pBlockTileEntity,boolean pRemoveIdPos){
        if(!method_CraftWorld_getTileEntityAt.getReturnType().isInstance(pBlockTileEntity))
            return null;
        Object tObj_NBTTagCompound=ClassUtil.newInstance(clazz_NBTTagCompound);
        MethodUtil.invokeMethod(BINBTUtil.method_NMSTileEntity_writeToNBT,pBlockTileEntity,tObj_NBTTagCompound);
        if(pRemoveIdPos){
            Map<String,Object> tContent=NBTUtil.getNBTTagCompoundValue(tObj_NBTTagCompound);
            tContent.remove("x");
            tContent.remove("y");
            tContent.remove("z");
            tContent.remove("id");
        }
        return tObj_NBTTagCompound;
    }

    /**
     * 使用指定的字符串值设置NBT Tag的内部值
     * 
     * @param pTagType
     *            NBT实例
     * @param pRawValue
     *            NBT字符串值
     * @return 是否成功设置
     */
    public static boolean setTagValue(Object pNBTTag,Object pRawValue){
        if(pNBTTag==null)
            return false;

        Field tField=BINBTUtil.mNBTTagValueFields.get(pNBTTag.getClass());
        if(tField==null)
            return false;

        Object tValue=BINBTUtil.convertToTagValue(pNBTTag.getClass(),pRawValue);
        if(tValue!=null){
            try{
                tField.set(pNBTTag,tValue);
                return true;
            }catch(Throwable exp){
                Log.severe(exp);
            }
        }
        return false;
    }

    public static class TagConvertG{

        public final Class<?> mTagType;
        public final Object mRawTagValue;

        public TagConvertG(Class<?> pTagType,Object pRawTagValue){
            this.mTagType=pTagType;
            this.mRawTagValue=pRawTagValue;
        }

        @Override
        public int hashCode(){
            return this.mTagType.hashCode()^this.mRawTagValue.hashCode();
        }

        @Override
        public boolean equals(Object pObj){
            return pObj instanceof TagConvertG&&((TagConvertG)pObj).hashCode()==this.hashCode();
        }

    }

    /** 缓存的NBT Tag转换结果 */
    public static final HashMap<TagConvertG,Object> mNBTValueConvertCache=new HashMap<>();

    /**
     * 使用指定的字符串构造指定类型的NBT Tag的内布值
     * 
     * @param pTagType
     *            NBT类型
     * @param pRawValue
     *            NBT字符串值
     * @return NBT内部值,转换失败将返回null
     */
    public static Object convertToTagValue(Class<?> pTagType,Object pRawValue){
        if(pRawValue==null)
            return null;

        TagConvertG tG=new TagConvertG(pTagType,pRawValue);
        Object tResult=BINBTUtil.mNBTValueConvertCache.get(tG);
        if(tResult!=null)
            return tResult;

        try{
            if(pTagType==clazz_NBTTagByte){
                tResult=pRawValue instanceof Number?((Number)pRawValue).byteValue():Byte.parseByte(String.valueOf(pRawValue).trim());
            }else if(pTagType==clazz_NBTTagShort){
                tResult=pRawValue instanceof Number?((Number)pRawValue).shortValue():Short.parseShort(String.valueOf(pRawValue).trim());
            }else if(pTagType==clazz_NBTTagInt){
                tResult=pRawValue instanceof Number?((Number)pRawValue).intValue():Integer.parseInt(String.valueOf(pRawValue).trim());
            }else if(pTagType==clazz_NBTTagLong){
                tResult=pRawValue instanceof Number?((Number)pRawValue).longValue():Long.parseLong(String.valueOf(pRawValue).trim());
            }else if(pTagType==clazz_NBTTagFloat){
                tResult=pRawValue instanceof Number?((Number)pRawValue).floatValue():Float.parseFloat(String.valueOf(pRawValue).trim());
            }else if(pTagType==clazz_NBTTagDouble){
                tResult=pRawValue instanceof Number?((Number)pRawValue).doubleValue():Double.parseDouble(String.valueOf(pRawValue).trim());
            }else if(pTagType==clazz_NBTTagString){
                tResult=String.valueOf(pRawValue);
            }else if(pTagType==clazz_NBTTagByteArray){
                ArrayList<Object> tEles=BINBTUtil.collectEle(pRawValue);
                byte[] tVals=new byte[tEles.size()];
                int tCount=0;
                for(Object sEle : tEles){
                    tVals[tCount++]=sEle instanceof Number?((Number)sEle).byteValue():Byte.parseByte(String.valueOf(sEle).trim());
                }
                tResult=tVals;
            }else if(pTagType==clazz_NBTTagIntArray){
                ArrayList<Object> tEles=BINBTUtil.collectEle(pRawValue);
                int[] tVals=new int[tEles.size()];
                int tCount=0;
                for(Object sEle : tEles){
                    tVals[tCount++]=sEle instanceof Number?((Number)sEle).intValue():Integer.parseInt(String.valueOf(sEle).trim());
                }
                tResult=tVals;
            }
        }catch(NumberFormatException ignore){
        }

        if(tResult!=null){
            BINBTUtil.mNBTValueConvertCache.put(tG,tResult);
        }
        return tResult;
    }

    private static ArrayList<Object> collectEle(Object pRawNBTValue){
        ArrayList<Object> tEles=new ArrayList<>();
        if(pRawNBTValue.getClass().getComponentType()!=null){
            int tLen=Array.getLength(pRawNBTValue);
            for(int i=0;i<tLen;i++){
                tEles.add(Array.get(pRawNBTValue,i));
            }
        }else if(pRawNBTValue instanceof Collection){
            tEles.addAll((Collection<? extends Object>)pRawNBTValue);
        }else{
            for(String sEle : StringUtil.split(String.valueOf(pRawNBTValue),',')){
                if(!(sEle=sEle.trim()).isEmpty()){
                    tEles.add(sEle);
                }
            }
        }
        return tEles;
    }
}
