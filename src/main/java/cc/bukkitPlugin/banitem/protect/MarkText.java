package cc.bukkitPlugin.banitem.protect;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 命令帮助、书面说明与列表展示的集中文案。 */
public final class MarkText {
    private MarkText() {}

    public static String prefix() { return ProtectMarkManager.PREFIX; }

    public static String describeMark(ProtectMark pMark) {
        if (pMark instanceof BlockMark) {
            BlockMark b = (BlockMark) pMark;
            return "方块 " + materialName(b.getMaterial()) + " §7@ §f" + b.getWorld() + " " + b.getX() + "," + b.getY() + "," + b.getZ();
        }
        ItemMark i = (ItemMark) pMark;
        return "物品 " + i.getDisplayName() + " §7×" + i.getAmount();
    }

    public static String materialName(String pMaterial) {
        if (pMaterial == null) return "未知";
        try {
            org.bukkit.Material tMaterial = org.bukkit.Material.getMaterial(pMaterial);
            if (tMaterial != null) {
                String tName = ProtectMarkManager.safeItemName(new org.bukkit.inventory.ItemStack(tMaterial, 1));
                if (tName != null && !tName.trim().isEmpty() && !tName.equals(pMaterial)) return tName;
            }
        } catch (Throwable ignore) {}
        return pMaterial;
    }

    public static String formatTime(long pMillis) {
        if (pMillis <= 0L) return "未知时间";
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(new Date(pMillis));
    }

    public static List<String> helpLines() {
        List<String> tLines = new ArrayList<String>();
        tLines.add("§b========== 设施保护标记 · 指令说明 ==========");
        tLines.add("§e/banitem mark §7手持方块→标记整叠物品；空手/非方块→进入单次点击方块模式");
        tLines.add("§e/banitem mark item §7强制标记主手整叠物品（任意物品，空手报错）");
        tLines.add("§e/banitem mark block §7不处理手持物，直接进入单次点击方块模式");
        tLines.add("§e/banitem mark multi §7进入连续方块标记模式（别名 continuous）");
        tLines.add("§e/banitem mark stop §7退出等待点击/连续标记模式");
        tLines.add("§e/banitem mark list [all|blocks|items] [页码] §7查看全部保护标记，每页 10 条");
        tLines.add("§e/banitem mark undo §7撤回自己最近一次仍存在的标记操作（整批）");
        tLines.add("§e/banitem mark remove <ID> §7按 ID 删除任意一条标记，如 B-0001 / I-0002");
        tLines.add("§e/banitem mark clear §7清空自己名下的全部标记");
        tLines.add("§e/banitem mark clearall confirm §7清空全服全部标记（先不带 confirm 可看数量）");
        tLines.add("§e/banitem mark gui §7打开批量标记界面（内含管理入口与本书）");
        tLines.add("§e/banitem mark help §7显示本帮助");
        tLines.add("§7权限：命令均需 §fBanItem.cmd.mark.*§7（默认管理员）；保护规则豁免需 §fBanItem.bypass§7。");
        tLines.add("§7保护规则：非管理员不能破坏/使用被标记方块，不能取得/持有/使用被标记物品。");
        tLines.add("§7批量界面：内容区在顶部 27 格；一键标记后仍留在原格；关闭/取回会退还全部物品。");
        tLines.add("§7界面管理：已禁用物品/保护标记列表均可翻页，左键点击条目立即解除；请核对后再点。");
        return tLines;
    }

    public static List<String> bookPages() {
        List<String> tPages = new ArrayList<String>();
        tPages.add("§0§l设施保护标记 · 使用说明\n§0\n§1/banitem mark\n§0手持方块：标记手里整叠物品；空手或拿非方块：进入单次点击方块。\n§1/banitem mark item\n§0强制标记主手整叠物品。\n§1/banitem mark block\n§0不标记手持物，直接进入单次点击方块。");
        tPages.add("§0§1/banitem mark multi\n§0进入连续方块标记；每次左/右键点击即标记。\n§1/banitem mark stop\n§0退出等待点击或连续模式。\n§1/banitem mark list [all|blocks|items] [页码]\n§0查看全部标记，每页 10 条。\n§1/banitem mark undo\n§0撤回自己最近一次操作（整批）。");
        tPages.add("§0§1/banitem mark remove <ID>\n§0按 ID 删除任意一条标记。\n§1/banitem mark clear\n§0清空自己名下全部标记。\n§1/banitem mark clearall confirm\n§0清空全服全部标记。\n§1/banitem mark gui\n§0打开本界面。\n§1/banitem mark help\n§0查看指令帮助。");
        tPages.add("§0§l批量标记操作\n§0把要保护的物品放进顶部三行内容区。\n§0点“一键标记”：新物品写入隐藏标记，已标记的自动跳过；物品留在原格。\n§0可取回、拆分或合并；点“取回全部”或关闭界面时，剩余物品与光标物品全部退回背包，装不下会掉落脚下。\n§0退出登录、重载或关服也会自动退还，不会复制。");
        tPages.add("§0§l管理入口\n§0“已禁用物品管理”：列出禁用列表条目，左键点击即从对应列表解除该物品的全部禁用规则。\n§0“保护标记列表”：列出全部保护标记（含已失效），左键点击即撤销该条保护。\n§0以上操作立即生效并写盘，请先核对名称与来源。\n§0\n§1权限\n§0管理界面需要 BanItem.cmd.mark.gui；不受保护拦截需要 BanItem.bypass。");
        return tPages;
    }
}
