package cc.bukkitPlugin.banitem.util;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.bukkit.block.Block;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.nmsutil.NMSUtil;
import cc.bukkitPlugin.commons.nmsutil.nbt.NBTUtil;
import cc.commons.util.StringUtil;
import cc.commons.util.extra.CList;
import cc.commons.util.reflect.ClassUtil;
import cc.commons.util.reflect.MethodUtil;
import cc.commons.util.reflect.filter.MethodFilter;

public class BINBTUtil extends NBTUtil {

    public static final Class<?> clazz_TileEntity;
    @Deprecated
    public static final Method method_CraftWorld_getTileEntityAt;
    public static final Function<Block, Object> B_GetTileEntity;
    public static final Method method_NMSTileEntity_writeToNBT;
    public static final Method method_NMSTileEntity_readFromNBT;

    protected static final HashMap<Class<?>, Field> mNBTTagValueFields = new HashMap<>();

    static {
        //Block writeToNBT>>banitem
        Class<?> clazz_CraftWorld = NMSUtil.getCBTClass("CraftWorld");
        if (MethodUtil.isMethodExist(clazz_CraftWorld, "getTileEntityAt", new Class<?>[]{int.class, int.class, int.class}, true)) {
            method_CraftWorld_getTileEntityAt = MethodUtil.getMethod(clazz_CraftWorld, "getTileEntityAt",
                    new Class<?>[]{int.class, int.class, int.class}, true);

            B_GetTileEntity = (pBlock) -> {
                Object tCraftWorld = pBlock.getWorld();
                if (BINBTUtil.method_CraftWorld_getTileEntityAt.getDeclaringClass().isInstance(tCraftWorld)) {
                    return MethodUtil.invokeMethod(BINBTUtil.method_CraftWorld_getTileEntityAt, tCraftWorld,
                            pBlock.getX(), pBlock.getY(), pBlock.getZ());
                }
                return null;
            };

            clazz_TileEntity = method_CraftWorld_getTileEntityAt.getReturnType();
        } else {
            method_CraftWorld_getTileEntityAt = null;

            final Method method_CraftWorld_getHandle = MethodUtil.getMethodIgnoreParam(clazz_CraftWorld, "getHandle", true).oneGet();
            Class<?> clazz_NMSWorld = method_CraftWorld_getHandle.getReturnType().getSuperclass();
            final Method method_NMSWorld_getTileEntity = MethodUtil.getDeclaredMethod(clazz_NMSWorld, (pMethod) -> {
                return pMethod.getParameterCount() == 1 && pMethod.getParameterTypes()[0].getSimpleName().startsWith("BlockPos")
                        && pMethod.getReturnType().getSimpleName().equals("TileEntity")
                        && !Modifier.isPrivate(pMethod.getModifiers());
            }).oneGet();
            final Constructor<?> constructor_BlockPos = ClassUtil.getConstrouctor(method_NMSWorld_getTileEntity.getParameterTypes()[0], int.class, int.class, int.class);

            B_GetTileEntity = (pBlock) -> {
                return MethodUtil.invokeMethod(method_NMSWorld_getTileEntity,
                        MethodUtil.invokeMethod(method_CraftWorld_getHandle, pBlock.getWorld()),
                        ClassUtil.newInstance(constructor_BlockPos, pBlock.getX(), pBlock.getY(), pBlock.getZ()));

            };

            clazz_TileEntity = method_NMSWorld_getTileEntity.getReturnType();
        }

        String packetPath = ClassUtil.getClassPacket(clazz_TileEntity.getName());
        Class<?> clazz_TileEntityChest;
        if (ClassUtil.isClassLoaded(packetPath + "TileEntityChest")) {
            clazz_TileEntityChest = ClassUtil.getClass(packetPath + "TileEntityChest");
        } else {
            clazz_TileEntityChest = ClassUtil.getClass(packetPath + "ChestTileEntity");
        }

        Object tObj_TileEntityChest = ClassUtil.newInstance(clazz_TileEntityChest);
        Object tObj_NBTTagCompound = NBTUtil.newNBTTagCompound();
        CList<Method> tms = MethodUtil.getDeclaredMethod(clazz_TileEntity, MethodFilter.rpt(void.class, clazz_NBTTagCompound));
        MethodUtil.invokeMethod(tms.get(0), tObj_TileEntityChest, tObj_NBTTagCompound);
        int tPos = 0;
        if (tms.onlyOne()) { //1.9及以上
            method_NMSTileEntity_readFromNBT = tms.get(0);
            tms = MethodUtil.getDeclaredMethod(clazz_TileEntity, MethodFilter.rpt(clazz_NBTTagCompound, clazz_NBTTagCompound));
            tPos = 0;
            for (Method sMethod : tms) {
                if (MethodUtil.isDeclaredMethodExist(clazz_TileEntityChest, sMethod)) {
                    break;
                }
                tPos++;
            }
            method_NMSTileEntity_writeToNBT = tms.get(tPos);
        } else { //1.8及以下
            if (NBTUtil.getNBTTagCompoundValue(tObj_NBTTagCompound).isEmpty())
                tPos = 0;
            else tPos = 1;
            method_NMSTileEntity_readFromNBT = tms.get(tPos);
            method_NMSTileEntity_writeToNBT = tms.get(1 - tPos);
        }
        //Block writeToNBT -END

        mNBTTagValueFields.put(clazz_NBTTagByte, field_NBTTagByte_value);
        mNBTTagValueFields.put(clazz_NBTTagShort, field_NBTTagShort_value);
        mNBTTagValueFields.put(clazz_NBTTagInt, field_NBTTagInt_value);
        mNBTTagValueFields.put(clazz_NBTTagLong, field_NBTTagLong_value);
        mNBTTagValueFields.put(clazz_NBTTagFloat, field_NBTTagFloat_value);
        mNBTTagValueFields.put(clazz_NBTTagDouble, field_NBTTagDouble_value);
        mNBTTagValueFields.put(clazz_NBTTagByteArray, field_NBTTagByteArray_value);
        mNBTTagValueFields.put(clazz_NBTTagString, field_NBTTagString_value);
        mNBTTagValueFields.put(clazz_NBTTagIntArray, field_NBTTagIntArray_value);
    }

    /**
     * 获取方块的NBT的的值域Map
     * 
     * @param pBlock
     *            方块,可以为null
     * @return 可能为null
     */
    public static Map<String, Object> getNBTTagMapFromBlock(Block pBlock) {
        return NBTUtil.getNBTTagCompoundValue(getNBTTagCompound(pBlock));
    }

    /**
     * 获取Bukkit方块的NBT标签
     * 
     * @param pBlock
     *            Bukkit方块实例
     * @return NBTTagCompound实例或者null
     */
    public static Object getNBTTagCompound(Block pBlock) {
        return BINBTUtil.getTileEntityNBT(BINBTUtil.getTileEntity(pBlock), true);
    }

    /**
     * 获取指定位置方块的TileEntity
     * 
     * @param pBlock
     *            方块
     * @return TileEntity实例或null
     */
    public static Object getTileEntity(Block pBlock) {
        if (pBlock == null) return null;

        return B_GetTileEntity.apply(pBlock);
    }

    /**
     * 获取TileEntity实例的NBT信息
     * 
     * @param pObj
     *            TileEntity实例
     * @return NBTTagCompound实例或null
     */
    public static Object getTileEntityNBT(Object pBlockTileEntity, boolean pRemoveIdPos) {
        if (!clazz_TileEntity.isInstance(pBlockTileEntity))
            return null;

        Object tBlockNBT = ClassUtil.newInstance(clazz_NBTTagCompound);
        Object tReturn = MethodUtil.invokeMethod(BINBTUtil.method_NMSTileEntity_writeToNBT, pBlockTileEntity, tBlockNBT);
        if (BINBTUtil.isNBTTagCompound(tReturn)) tBlockNBT = tReturn;

        if (pRemoveIdPos) {
            Map<String, Object> tContent = NBTUtil.getNBTTagCompoundValue(tBlockNBT);
            tContent.remove("x");
            tContent.remove("y");
            tContent.remove("z");
            tContent.remove("id");
        }
        return tBlockNBT;
    }

    public static class TagConvertG {

        public final Class<?> mTagType;
        public final Object mRawTagValue;

        public TagConvertG(Class<?> pTagType, Object pRawTagValue) {
            this.mTagType = pTagType;
            this.mRawTagValue = pRawTagValue;
        }

        @Override
        public int hashCode() {
            return this.mTagType.hashCode() ^ this.mRawTagValue.hashCode();
        }

        @Override
        public boolean equals(Object pObj) {
            return pObj instanceof TagConvertG && ((TagConvertG)pObj).hashCode() == this.hashCode();
        }

    }

    /** 缓存的NBT Tag转换结果 */
    public static final HashMap<TagConvertG, Object> mNBTValueConvertCache = new HashMap<>();

    /**
     * 使用指定的字符串值设置NBT Tag的内部值
     * 
     * @param pTagType
     *            NBT实例
     * @param pRawValue
     *            NBT字符串值
     * @return 是否成功设置
     */
    public static boolean setTagValue(Object pNBTTag, Object pRawValue) {
        if (pNBTTag == null || pRawValue == null)
            return false;

        Field tField = BINBTUtil.mNBTTagValueFields.get(pNBTTag.getClass());
        if (tField == null)
            return false;

        TagConvertG tG = new TagConvertG(pNBTTag.getClass(), pRawValue);
        Object tResult = BINBTUtil.mNBTValueConvertCache.get(tG);
        if (tResult == null) {
            boolean tPutCached = true;
            try {
                if (BINBTUtil.isNBTTagByte(pNBTTag)) {
                    tResult = pRawValue instanceof Number ? ((Number)pRawValue).byteValue() : Byte.parseByte(String.valueOf(pRawValue).trim());
                } else if (BINBTUtil.isNBTTagShort(pNBTTag)) {
                    tResult = pRawValue instanceof Number ? ((Number)pRawValue).shortValue() : Short.parseShort(String.valueOf(pRawValue).trim());
                } else if (BINBTUtil.isNBTTagInt(pNBTTag)) {
                    tResult = pRawValue instanceof Number ? ((Number)pRawValue).intValue() : Integer.parseInt(String.valueOf(pRawValue).trim());
                } else if (BINBTUtil.isNBTTagLong(pNBTTag)) {
                    tResult = pRawValue instanceof Number ? ((Number)pRawValue).longValue() : Long.parseLong(String.valueOf(pRawValue).trim());
                } else if (BINBTUtil.isNBTTagFloat(pNBTTag)) {
                    tResult = pRawValue instanceof Number ? ((Number)pRawValue).floatValue() : Float.parseFloat(String.valueOf(pRawValue).trim());
                } else if (BINBTUtil.isNBTTagDouble(pNBTTag)) {
                    tResult = pRawValue instanceof Number ? ((Number)pRawValue).doubleValue() : Double.parseDouble(String.valueOf(pRawValue).trim());
                } else if (BINBTUtil.isNBTTagString(pNBTTag)) {
                    tResult = String.valueOf(pRawValue);
                } else if (BINBTUtil.isNBTTagByteArray(pNBTTag)) {
                    tPutCached = false;
                    ArrayList<Object> tEles = BINBTUtil.collectEle(pRawValue);
                    byte[] tVals = new byte[tEles.size()];
                    int tCount = 0;
                    for (Object sEle : tEles) {
                        tVals[tCount++] = sEle instanceof Number ? ((Number)sEle).byteValue() : Byte.parseByte(String.valueOf(sEle).trim());
                    }
                    tResult = tVals;
                } else if (BINBTUtil.isNBTTagIntArray(pNBTTag)) {
                    tPutCached = false;
                    ArrayList<Object> tEles = BINBTUtil.collectEle(pRawValue);
                    int[] tVals = new int[tEles.size()];
                    int tCount = 0;
                    for (Object sEle : tEles) {
                        tVals[tCount++] = sEle instanceof Number ? ((Number)sEle).intValue() : Integer.parseInt(String.valueOf(sEle).trim());
                    }
                    tResult = tVals;
                } else if (BINBTUtil.isNBTTagList(pNBTTag)) {
                    Class<?> tTagType = BINBTUtil.getNBTTagListValueType(pNBTTag);
                    if (tTagType == null) return false; // 无法获知内部的类型

                    List<Object> tTagListValue = BINBTUtil.getNBTTagListValue(pNBTTag);
                    tTagListValue.clear();
                    Object tJson = new JSONParser().parse(pRawValue + "");

                    if (tJson instanceof JSONArray) {
                        for (Object sEle : (JSONArray)tJson) {
                            Object tNBTTag = ClassUtil.newInstance(tTagType);
                            if (BINBTUtil.setTagValue(tNBTTag, sEle)) {
                                tTagListValue.add(tNBTTag);
                            }
                        }
                    }
                    return true;
                } else if (BINBTUtil.isNBTTagCompound(pNBTTag)) {
                    Map<String, Object> tCompoundValue = BINBTUtil.getNBTTagCompoundValue(pNBTTag);
                    HashSet<String> tAllKey = new HashSet<>(tCompoundValue.keySet());
                    Object tJson = new JSONParser().parse(pRawValue + "");

                    if (tJson instanceof JSONObject) {
                        JSONObject tJsonMap = (JSONObject)tJson;
                        for (Object sKey : tJsonMap.keySet()) {
                            Object tTagValue = tCompoundValue.get(sKey);
                            if (tTagValue != null) {
                                BINBTUtil.setTagValue(tTagValue, tJsonMap.get(sKey));
                                tAllKey.remove(sKey);
                            }
                        }
                    }

                    for (String sKey : tAllKey) {
                        tCompoundValue.remove(sKey);
                    }

                    return true;
                }
            } catch (NumberFormatException | ParseException ignore) {
                Log.severe("无法将类型为 " + pNBTTag.getClass().getSimpleName() + " 的NBT设置成默认值 " + pRawValue);
                return false;
            }
            if (tResult != null && tPutCached) {
                BINBTUtil.mNBTValueConvertCache.put(tG, tResult);
            }
        }

        if (tResult != null) {
            try {
                tField.setAccessible(true);
                tField.set(pNBTTag, tResult);
                return true;
            } catch (Throwable exp) {
                Log.severe(exp);
            }
        }
        return false;
    }

    private static ArrayList<Object> collectEle(Object pRawNBTValue) {
        ArrayList<Object> tEles = new ArrayList<>();
        if (pRawNBTValue.getClass().getComponentType() != null) {
            int tLen = Array.getLength(pRawNBTValue);
            for (int i = 0; i < tLen; i++) {
                tEles.add(Array.get(pRawNBTValue, i));
            }
        } else if (pRawNBTValue instanceof Collection) {
            tEles.addAll((Collection<? extends Object>)pRawNBTValue);
        } else {
            for (String sEle : StringUtil.split(String.valueOf(pRawNBTValue), ',')) {
                if (!(sEle = sEle.trim()).isEmpty()) {
                    tEles.add(sEle);
                }
            }
        }
        return tEles;
    }
}
