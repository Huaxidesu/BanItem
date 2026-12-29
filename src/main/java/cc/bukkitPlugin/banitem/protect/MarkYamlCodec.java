package cc.bukkitPlugin.banitem.protect;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import cc.commons.commentedyaml.CommentedSection;
import cc.commons.commentedyaml.CommentedYamlConfig;

/** ProtectMarks.yml 的纯数据编解码；不访问 Bukkit 服务端实例，便于单元测试。 */
public final class MarkYamlCodec {
    public static final int VERSION = 1;

    private MarkYamlCodec() {}

    public static final class LoadResult {
        public final MarkRegistry registry;
        public final List<String> warnings;

        LoadResult(MarkRegistry pRegistry, List<String> pWarnings) {
            this.registry = pRegistry;
            this.warnings = pWarnings;
        }
    }

    public static CommentedYamlConfig encode(MarkRegistry pRegistry) {
        CommentedYamlConfig tCfg = new CommentedYamlConfig();
        tCfg.set("version", Integer.valueOf(VERSION), "标记数据文件版本，请勿手工修改");
        tCfg.set("nextId", Integer.valueOf(pRegistry.getNextId()), "下一个全局序号；删除标记不会使其回退");
        for (BlockMark tMark : pRegistry.getBlocks()) {
            String tPrefix = "blocks." + tMark.getId();
            tCfg.set(tPrefix + ".world", tMark.getWorld());
            tCfg.set(tPrefix + ".x", Integer.valueOf(tMark.getX()));
            tCfg.set(tPrefix + ".y", Integer.valueOf(tMark.getY()));
            tCfg.set(tPrefix + ".z", Integer.valueOf(tMark.getZ()));
            tCfg.set(tPrefix + ".material", tMark.getMaterial());
            tCfg.set(tPrefix + ".data", Integer.valueOf(tMark.getData()));
            tCfg.set(tPrefix + ".owner", tMark.getOwner().toString());
            tCfg.set(tPrefix + ".ownerName", tMark.getOwnerName());
            tCfg.set(tPrefix + ".actionId", Long.valueOf(tMark.getActionId()));
            tCfg.set(tPrefix + ".createdAt", Long.valueOf(tMark.getCreatedAt()));
        }
        for (ItemMark tMark : pRegistry.getItems()) {
            String tPrefix = "items." + tMark.getId();
            tCfg.set(tPrefix + ".material", tMark.getMaterial());
            tCfg.set(tPrefix + ".damage", Integer.valueOf(tMark.getDamage()));
            tCfg.set(tPrefix + ".displayName", tMark.getDisplayName());
            tCfg.set(tPrefix + ".amount", Integer.valueOf(tMark.getAmount()));
            tCfg.set(tPrefix + ".owner", tMark.getOwner().toString());
            tCfg.set(tPrefix + ".ownerName", tMark.getOwnerName());
            tCfg.set(tPrefix + ".actionId", Long.valueOf(tMark.getActionId()));
            tCfg.set(tPrefix + ".createdAt", Long.valueOf(tMark.getCreatedAt()));
        }
        return tCfg;
    }

    public static LoadResult decode(CommentedYamlConfig pCfg) {
        List<String> tWarnings = new ArrayList<String>();
        int tNextId = Math.max(1, pCfg.getInt("nextId", 1));
        MarkRegistry tRegistry = new MarkRegistry(tNextId);

        CommentedSection tBlocks = pCfg.getSection("blocks");
        if (tBlocks != null) {
            for (String sRawId : tBlocks.getKeys(false)) {
                String tId = MarkRegistry.canonicalId(sRawId);
                if (!MarkRegistry.isValidId(tId, "B-")) {
                    tWarnings.add("blocks 下忽略非法方块 ID: " + sRawId);
                    continue;
                }
                CommentedSection s = tBlocks.getSection(sRawId);
                if (s == null || !s.isString("world") || !s.isInt("x") || !s.isInt("y") || !s.isInt("z")
                        || !s.isString("material")) {
                    tWarnings.add("方块标记 " + tId + " 缺少必要字段，已忽略");
                    continue;
                }
                UUID tOwner = parseUuid(s.getString("owner"));
                if (tOwner == null) {
                    tWarnings.add("方块标记 " + tId + " 的 owner 不是合法 UUID，已忽略");
                    continue;
                }
                String tMaterial = s.getString("material");
                if (tMaterial == null || tMaterial.trim().isEmpty()) {
                    tWarnings.add("方块标记 " + tId + " 的 material 为空，已忽略");
                    continue;
                }
                tRegistry.loadBlock(new BlockMark(tId, s.getString("world"), s.getInt("x"), s.getInt("y"), s.getInt("z"),
                        tMaterial.trim(), s.getInt("data", 0), tOwner, s.getString("ownerName", "未知"),
                        s.getLong("actionId", 0L), s.getLong("createdAt", 0L)));
            }
        }

        CommentedSection tItems = pCfg.getSection("items");
        if (tItems != null) {
            for (String sRawId : tItems.getKeys(false)) {
                String tId = MarkRegistry.canonicalId(sRawId);
                if (!MarkRegistry.isValidId(tId, "I-")) {
                    tWarnings.add("items 下忽略非法物品 ID: " + sRawId);
                    continue;
                }
                CommentedSection s = tItems.getSection(sRawId);
                if (s == null || !s.isString("material")) {
                    tWarnings.add("物品标记 " + tId + " 缺少必要字段，已忽略");
                    continue;
                }
                UUID tOwner = parseUuid(s.getString("owner"));
                if (tOwner == null) {
                    tWarnings.add("物品标记 " + tId + " 的 owner 不是合法 UUID，已忽略");
                    continue;
                }
                String tMaterial = s.getString("material");
                if (tMaterial == null || tMaterial.trim().isEmpty()) {
                    tWarnings.add("物品标记 " + tId + " 的 material 为空，已忽略");
                    continue;
                }
                tRegistry.loadItem(new ItemMark(tId, tMaterial.trim(), s.getInt("damage", 0),
                        s.getString("displayName", tMaterial), s.getInt("amount", 1), tOwner,
                        s.getString("ownerName", "未知"), s.getLong("actionId", 0L), s.getLong("createdAt", 0L)));
            }
        }
        return new LoadResult(tRegistry, tWarnings);
    }

    private static UUID parseUuid(String pRaw) {
        if (pRaw == null) return null;
        try {
            return UUID.fromString(pRaw.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
