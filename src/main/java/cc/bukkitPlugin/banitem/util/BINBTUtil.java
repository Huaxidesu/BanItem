package cc.bukkitPlugin.banitem.util;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;

import cc.bukkitPlugin.commons.nmsutil.NMSUtil;
import cc.bukkitPlugin.commons.nmsutil.nbt.NBTUtil;
import cc.commons.util.reflect.ClassUtil;
import cc.commons.util.reflect.MethodUtil;

public class BINBTUtil extends NBTUtil{

    public static final Method method_CraftWorld_getTileEntityAt;
    public static final Method method_NMSTileEntity_writeToNBT;
    public static final Method method_NMSTileEntity_readFromNBT;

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

}
