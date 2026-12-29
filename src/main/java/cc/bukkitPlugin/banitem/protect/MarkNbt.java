package cc.bukkitPlugin.banitem.protect;

import org.bukkit.inventory.ItemStack;

import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.nmsutil.NMSUtil;
import cc.bukkitPlugin.commons.nmsutil.nbt.NBTUtil;
import cc.bukkitPlugin.commons.util.BukkitUtil;

/** 只读写 ItemStack 根 tag 下的 BanItemProtect 字符串，不展开、不触碰其它 NBT 键。 */
public final class MarkNbt {
    public static final String KEY = "BanItemProtect";

    private MarkNbt() {}

    /** 读取原始标记 ID；物品没有该键、键不是字符串或读取异常时返回 null。 */
    public static String readId(ItemStack pItem) {
        if (!BukkitUtil.isValidItem(pItem)) return null;
        try {
            Object tTag = NBTUtil.getItemNBT(pItem);
            if (tTag == null) return null;
            Object tValue = NBTUtil.invokeNBTTagCompound_get(tTag, KEY);
            if (!NBTUtil.isNBTTagString(tValue)) return null;
            String tId = NBTUtil.getNBTTagStringValue(tValue);
            if (tId == null) return null;
            tId = tId.trim();
            return tId.isEmpty() ? null : tId;
        } catch (Throwable t) {
            Log.warn("读取物品保护标记失败: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            return null;
        }
    }

    /**
     * 写入或移除专有键，返回应当放回槽位的 ItemStack。
     * pId 为 null 或空串时删除该键；失败返回 null，调用方保持原槽位不变。
     */
    public static ItemStack writeId(ItemStack pItem, String pId) {
        if (!BukkitUtil.isValidItem(pItem)) return null;
        try {
            Object tNMS = NMSUtil.getItemHandle(pItem);
            boolean tIsHandle = tNMS != null;
            if (!tIsHandle) tNMS = NMSUtil.asNMSItemCopy(pItem);
            if (tNMS == null) return null;
            if (pId == null || pId.trim().isEmpty()) {
                Object tExistingTag = NBTUtil.getItemNBT_NMS(tNMS);
                if (tExistingTag != null) NBTUtil.invokeNBTTagCompound_remove(tExistingTag, KEY);
            } else {
                Object tTag = NBTUtil.getOrCreateItemNBT_NMS(tNMS);
                if (tTag == null) return null;
                NBTUtil.invokeNBTTagCompound_set(tTag, KEY, NBTUtil.newNBTTagString(pId.trim()));
            }
            return tIsHandle ? pItem : NMSUtil.getCBTItem(tNMS);
        } catch (Throwable t) {
            Log.warn("写入物品保护标记失败: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            return null;
        }
    }
}
