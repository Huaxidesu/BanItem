package cc.bukkitPlugin.banitem.protect;

import java.util.UUID;

/** 由 NBT 标记 ID 指向的物品保护记录；不保留也不改写物品原有数据。 */
public final class ItemMark extends ProtectMark {
    private final String mMaterial;
    private final int mDamage;
    private final String mDisplayName;
    private final int mAmount;

    public ItemMark(String pId, String pMaterial, int pDamage, String pDisplayName, int pAmount,
            UUID pOwner, String pOwnerName, long pActionId, long pCreatedAt) {
        super(pId, pOwner, pOwnerName, pActionId, pCreatedAt);
        this.mMaterial = pMaterial;
        this.mDamage = pDamage;
        this.mDisplayName = pDisplayName;
        this.mAmount = pAmount;
    }

    public String getMaterial() { return this.mMaterial; }
    public int getDamage() { return this.mDamage; }
    public String getDisplayName() { return this.mDisplayName; }
    public int getAmount() { return this.mAmount; }
    @Override public String getKindName() { return "物品"; }

    public ItemMark withId(String pId) {
        return new ItemMark(pId, this.mMaterial, this.mDamage, this.mDisplayName, this.mAmount,
                this.getOwner(), this.getOwnerName(), this.getActionId(), this.getCreatedAt());
    }
}
