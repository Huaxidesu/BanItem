package cc.bukkitPlugin.banitem.protect;

import java.util.UUID;

/** 坐标绑定的方块保护记录；material 只用于展示与有效性校验，不比较 data。 */
public final class BlockMark extends ProtectMark {
    private final String mWorld;
    private final int mX;
    private final int mY;
    private final int mZ;
    private final String mMaterial;
    private final int mData;

    public BlockMark(String pId, String pWorld, int pX, int pY, int pZ, String pMaterial, int pData,
            UUID pOwner, String pOwnerName, long pActionId, long pCreatedAt) {
        super(pId, pOwner, pOwnerName, pActionId, pCreatedAt);
        this.mWorld = pWorld;
        this.mX = pX;
        this.mY = pY;
        this.mZ = pZ;
        this.mMaterial = pMaterial;
        this.mData = pData;
    }

    public String getWorld() { return this.mWorld; }
    public int getX() { return this.mX; }
    public int getY() { return this.mY; }
    public int getZ() { return this.mZ; }
    public String getMaterial() { return this.mMaterial; }
    public int getData() { return this.mData; }
    @Override public String getKindName() { return "方块"; }

    public BlockMark withId(String pId) {
        return new BlockMark(pId, this.mWorld, this.mX, this.mY, this.mZ, this.mMaterial, this.mData,
                this.getOwner(), this.getOwnerName(), this.getActionId(), this.getCreatedAt());
    }
}
