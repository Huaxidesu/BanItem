package cc.bukkitPlugin.banitem.protect;

import java.util.UUID;

/** 设施保护标记的公共字段；实例不可变，更新注册表时整批替换。 */
public abstract class ProtectMark {
    private final String mId;
    private final UUID mOwner;
    private final String mOwnerName;
    private final long mActionId;
    private final long mCreatedAt;

    protected ProtectMark(String pId, UUID pOwner, String pOwnerName, long pActionId, long pCreatedAt) {
        this.mId = pId;
        this.mOwner = pOwner;
        this.mOwnerName = pOwnerName == null ? "未知" : pOwnerName;
        this.mActionId = pActionId;
        this.mCreatedAt = pCreatedAt;
    }

    public String getId() { return this.mId; }
    public UUID getOwner() { return this.mOwner; }
    public String getOwnerName() { return this.mOwnerName; }
    public long getActionId() { return this.mActionId; }
    public long getCreatedAt() { return this.mCreatedAt; }

    /** 标记类型，用于列表和反馈。 */
    public abstract String getKindName();

    /** 从 B-0001 / I-0002 提取全局序号，无法解析时返回 Integer.MAX_VALUE。 */
    public int sequence() {
        if (this.mId == null) return Integer.MAX_VALUE;
        int tDash = this.mId.indexOf('-');
        if (tDash < 0 || tDash + 1 >= this.mId.length()) return Integer.MAX_VALUE;
        try {
            return Integer.parseInt(this.mId.substring(tDash + 1));
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }
}
