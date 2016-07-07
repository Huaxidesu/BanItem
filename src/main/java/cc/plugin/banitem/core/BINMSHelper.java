package cc.plugin.banitem.core;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Map;

import org.bukkit.block.Block;

import cc.util.banitem.ClassHelper;
import cc.util.banitem.NMSHelper;


public class BINMSHelper extends NMSHelper{
    
    public static final Method method_CraftWorld_getTileEntityAt;
    public static final Method method_NMSTileEntity_writeToNBT;
    public static final Method method_NMSTileEntity_readFromNBT;
    
    static{
        //Block writeToNBT>>banitem
        Class<?> clazz_craftWorld=ClassHelper.getCBTClass("CraftWorld");
        method_CraftWorld_getTileEntityAt=ClassHelper.getMethod(clazz_craftWorld,"getTileEntityAt",new Class<?>[]{int.class,int.class,int.class});
        Class<?> clazz_TileEntity=method_CraftWorld_getTileEntityAt.getReturnType();
        String packetPath=NMSHelper.getClassPrefix(clazz_TileEntity.getName());
        Class<?> clazz_TileEntityChest=ClassHelper.getClass(packetPath+"TileEntityChest");
        Object tObj_TileEntityChest=ClassHelper.getInstance(clazz_TileEntityChest);
        Object tObj_NBTTagCompound=ClassHelper.getInstance(clazz_NBTTagCompound);
        ArrayList<Method> tms=ClassHelper.getUnknowMethod(clazz_TileEntity,void.class,clazz_NBTTagCompound);
        ClassHelper.invokeMethod(tObj_TileEntityChest,tms.get(0),tObj_NBTTagCompound);
        int readMethodPos=0;
        if(NMSHelper.getNBTTagMapFromTag(tObj_NBTTagCompound).isEmpty()) readMethodPos=0;
        else readMethodPos=1;
        method_NMSTileEntity_readFromNBT=tms.get(readMethodPos);
        method_NMSTileEntity_writeToNBT=tms.get(1-readMethodPos);
        //Block writeToNBT -END
    }
    
    /**
     * 获取方块的NBT的的值域Map
     * @param pBlock 方块,可以为null
     * @return 可能为null
     */
    public static Map<String,Object> getNBTTagMapFromBlock(Block pBlock){
        return getNBTTagMapFromTag(getNBTTagCompound(pBlock));
    }
    
    /**
     * 获取Bukkit方块的NBT标签
     * @param pBlock Bukkit方块实例
     * @return NBTTagCompound实例或者null
     */
    public static Object getNBTTagCompound(Block pBlock){
        return BINMSHelper.getTileEntityNBT(BINMSHelper.getTileEntity(pBlock));
    }
    
    /**
     * 获取指定位置方块的TileEntity
     * @param pBlock 方块
     * @return TileEntity实例或null
     */
    public static Object getTileEntity(Block pBlock){
        if(pBlock==null) return null;
        Object craftWorld=pBlock.getWorld();
        return ClassHelper.invokeMethod(craftWorld,BINMSHelper.method_CraftWorld_getTileEntityAt,new Object[]{
                pBlock.getX(),pBlock.getY(),pBlock.getZ()
        });
    }
    
    /**
     * 获取TileEntity实例的NBT信息
     * @param pObj TileEntity实例
     * @return NBTTagCompound实例或null
     */
    public static Object getTileEntityNBT(Object pBlockTileEntity){
        if(!method_CraftWorld_getTileEntityAt.getReturnType().isInstance(pBlockTileEntity))
            return null;
        Object tObj_NBTTagCompound=ClassHelper.getInstance(clazz_NBTTagCompound);
        ClassHelper.invokeMethod(pBlockTileEntity,method_NMSTileEntity_writeToNBT,tObj_NBTTagCompound);
        return tObj_NBTTagCompound;
    }
    
}
