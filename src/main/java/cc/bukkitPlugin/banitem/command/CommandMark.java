package cc.bukkitPlugin.banitem.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.protect.BlockMark;
import cc.bukkitPlugin.banitem.protect.ItemMark;
import cc.bukkitPlugin.banitem.protect.MarkRegistry;
import cc.bukkitPlugin.banitem.protect.MarkText;
import cc.bukkitPlugin.banitem.protect.ProtectMarkManager;
import cc.bukkitPlugin.banitem.protect.ProtectMark;
import cc.bukkitPlugin.commons.plugin.command.TACommandBase;

/** /banitem mark 子命令：单次/连续方块标记、手持物品标记、列表/撤回/删除/清空与批量 GUI。 */
public class CommandMark extends TACommandBase<BanItem,CommandExc> {
    private static final int LIST_PAGE_SIZE = 10;

    public CommandMark(CommandExc pExector) {
        super(pExector, 0);
    }

    private ProtectMarkManager manager() { return this.mPlugin.getProtectMarkManager(); }

    @Override
    public boolean execute(CommandSender pSender, String pLabel, String[] pArgs) {
        if (!this.hasCmdPermission(pSender)) return this.noPermission(pSender, this.mLastConstructPermisson);
        ProtectMarkManager tMan = this.manager();
        if (tMan == null) { this.send(pSender, ProtectMarkManager.PREFIX + "§c保护标记管理器尚未就绪，请查看服务器启动日志。"); return true; }
        String tSub = pArgs.length == 0 ? "single" : pArgs[0].toLowerCase(Locale.ROOT);
        boolean tModeCommand = "single".equals(tSub) || "block".equals(tSub) || "multi".equals(tSub) || "continuous".equals(tSub) || "stop".equals(tSub);
        if (pSender instanceof Player && !tModeCommand) tMan.clearClickMode(((Player) pSender).getUniqueId());
        if ("single".equals(tSub)) return this.doDefault(pSender, tMan);
        if ("item".equals(tSub)) return this.doItem(pSender, tMan);
        if ("block".equals(tSub)) return this.doBlock(pSender, tMan);
        if ("multi".equals(tSub) || "continuous".equals(tSub)) return this.doMulti(pSender, tMan);
        if ("stop".equals(tSub)) return this.doStop(pSender, tMan);
        if ("gui".equals(tSub)) return this.doGui(pSender, tMan);
        if ("list".equals(tSub)) return this.doList(pSender, pArgs, tMan);
        if ("undo".equals(tSub)) return this.doUndo(pSender, tMan);
        if ("remove".equals(tSub) || "del".equals(tSub)) return this.doRemove(pSender, pArgs, tMan);
        if ("clear".equals(tSub)) return this.doClear(pSender, tMan);
        if ("clearall".equals(tSub)) return this.doClearAll(pSender, pArgs, tMan);
        if ("help".equals(tSub) || "?".equals(tSub)) {
            for (String sLine : MarkText.helpLines()) this.send(pSender, sLine);
            return true;
        }
        this.send(pSender, ProtectMarkManager.PREFIX + "§c未知子命令 §f" + pArgs[0] + "§c；请输入 §f/banitem mark help§c 查看用法。");
        return true;
    }

    private boolean require(CommandSender pSender, String pPermission) {
        if (pSender.hasPermission(pPermission)) return true;
        this.noPermission(pSender, pPermission);
        return false;
    }

    private boolean doDefault(CommandSender pSender, ProtectMarkManager pMan) {
        if (!(pSender instanceof Player)) return this.consoleNotAllow(pSender);
        Player tPlayer = (Player) pSender;
        if (!this.require(pSender, ProtectMarkManager.PERM_USE)) return true;
        org.bukkit.inventory.ItemStack tHand = tPlayer.getItemInHand();
        if (tHand != null && tHand.getType() != null && tHand.getType().isBlock() && !org.bukkit.Material.AIR.equals(tHand.getType())) {
            pMan.clearClickMode(tPlayer.getUniqueId());
            this.markHeld(tPlayer, tHand, pMan);
            return true;
        }
        pMan.setClickMode(tPlayer, ProtectMarkManager.ClickMode.SINGLE);
        this.send(pSender, ProtectMarkManager.PREFIX + "§a已进入§e单次点击方块标记模式§a：请左键或右键点击要保护的方块；成功标记 1 个后自动退出。");
        this.send(pSender, ProtectMarkManager.PREFIX + "§7当前主手不是方块物品，因此本次不会标记手中物品；要标记手中物品请用 §f/banitem mark item§7。");
        this.send(pSender, ProtectMarkManager.PREFIX + "§7输入 §f/banitem mark stop §7可随时取消。");
        return true;
    }

    private boolean doItem(CommandSender pSender, ProtectMarkManager pMan) {
        if (!(pSender instanceof Player)) return this.consoleNotAllow(pSender);
        if (!this.require(pSender, ProtectMarkManager.PERM_USE)) return true;
        Player tPlayer = (Player) pSender;
        pMan.clearClickMode(tPlayer.getUniqueId());
        if (tPlayer.getItemInHand() == null || tPlayer.getItemInHand().getType() == org.bukkit.Material.AIR) {
            this.send(pSender, ProtectMarkManager.PREFIX + "§c主手为空，请先把要保护的那一叠物品拿在主手，再输入 /banitem mark item。");
            return true;
        }
        this.markHeld(tPlayer, tPlayer.getItemInHand(), pMan);
        return true;
    }

    private void markHeld(Player pPlayer, org.bukkit.inventory.ItemStack pHand, ProtectMarkManager pMan) {
        String tBefore = pHand.getType().name();
        ProtectMarkManager.MarkOutcome tOut = pMan.markHeldItem(pPlayer);
        if (tOut.kind == ProtectMarkManager.MarkOutcome.Kind.OK) {
            ProtectMark tMark = tOut.marks.get(0);
            this.send(pPlayer, ProtectMarkManager.PREFIX + "§a已标记主手物品 §f" + MarkText.describeMark(tMark) + "§a，标记 ID：§b" + tMark.getId() + "§a。");
            this.send(pPlayer, ProtectMarkManager.PREFIX + "§7非管理员取得、持有或使用该叠物品会被立即没收并全服播报；其它物品不受影响。撤销请用 §f/banitem mark undo §7或按 ID 删除。");
        } else if (tOut.kind == ProtectMarkManager.MarkOutcome.Kind.ALREADY) {
            this.send(pPlayer, ProtectMarkManager.PREFIX + "§e这叠物品已有有效标记 §b" + tOut.existing.getId() + "§e（创建者：§f" + tOut.existing.getOwnerName() + "§e），未重复登记。");
        } else if (tOut.kind == ProtectMarkManager.MarkOutcome.Kind.EMPTY) {
            this.send(pPlayer, ProtectMarkManager.PREFIX + "§c主手为空，无法标记。");
        } else {
            this.send(pPlayer, ProtectMarkManager.PREFIX + "§c标记失败：无法写入物品标记或保护数据保存失败，物品与原注册表未被修改。");
        }
        if (tBefore == null) return;
    }

    private boolean doBlock(CommandSender pSender, ProtectMarkManager pMan) {
        if (!(pSender instanceof Player)) return this.consoleNotAllow(pSender);
        if (!this.require(pSender, ProtectMarkManager.PERM_USE)) return true;
        Player tPlayer = (Player) pSender;
        pMan.setClickMode(tPlayer, ProtectMarkManager.ClickMode.SINGLE);
        this.send(pSender, ProtectMarkManager.PREFIX + "§a已进入§e单次点击方块标记模式§a：不处理主手物品，请左键或右键点击要保护的方块；成功后自动退出。");
        this.send(pSender, ProtectMarkManager.PREFIX + "§7输入 §f/banitem mark stop §7可取消；需要连续标记请用 §f/banitem mark multi§7。");
        return true;
    }

    private boolean doMulti(CommandSender pSender, ProtectMarkManager pMan) {
        if (!(pSender instanceof Player)) return this.consoleNotAllow(pSender);
        if (!this.require(pSender, ProtectMarkManager.PERM_USE)) return true;
        Player tPlayer = (Player) pSender;
        pMan.setClickMode(tPlayer, ProtectMarkManager.ClickMode.CONTINUOUS);
        this.send(pSender, ProtectMarkManager.PREFIX + "§a已进入§e连续点击方块标记模式§a：每次左键或右键点击方块都会给它打上保护标记，直到输入 §f/banitem mark stop§a、退出登录、重载或关服。");
        this.send(pSender, ProtectMarkManager.PREFIX + "§7仍可正常使用指令；执行其它管理子命令会结束连续模式。门/床/高花/双箱会自动连同另一半保护。");
        return true;
    }

    private boolean doStop(CommandSender pSender, ProtectMarkManager pMan) {
        if (!(pSender instanceof Player)) return this.consoleNotAllow(pSender);
        if (!this.require(pSender, ProtectMarkManager.PERM_USE)) return true;
        boolean tWas = pMan.clearClickMode(((Player) pSender).getUniqueId());
        this.send(pSender, ProtectMarkManager.PREFIX + (tWas ? "§a已退出等待点击/连续标记模式。" : "§7当前没有处于等待点击或连续标记模式。"));
        return true;
    }

    private boolean doGui(CommandSender pSender, ProtectMarkManager pMan) {
        if (!(pSender instanceof Player)) return this.consoleNotAllow(pSender);
        if (!this.require(pSender, ProtectMarkManager.PERM_GUI)) return true;
        pMan.openMarkMenu((Player) pSender);
        return true;
    }

    private boolean doList(CommandSender pSender, String[] pArgs, ProtectMarkManager pMan) {
        if (!this.require(pSender, ProtectMarkManager.PERM_LIST)) return true;
        if (pArgs.length > 3) { this.send(pSender, ProtectMarkManager.PREFIX + "§c参数过多，用法：/banitem mark list [all|blocks|items] [页码]"); return true; }
        String tFilter = pArgs.length >= 2 ? pArgs[1].toLowerCase(Locale.ROOT) : "all";
        boolean tShowBlocks = "all".equals(tFilter) || "blocks".equals(tFilter) || "block".equals(tFilter);
        boolean tShowItems = "all".equals(tFilter) || "items".equals(tFilter) || "item".equals(tFilter);
        if (!tShowBlocks && !tShowItems) { this.send(pSender, ProtectMarkManager.PREFIX + "§c筛选条件只能是 all、blocks 或 items。"); return true; }
        List<ProtectMark> tShown = new ArrayList<ProtectMark>();
        for (ProtectMark sMark : pMan.getRegistry().snapshot()) {
            if ((sMark instanceof BlockMark && tShowBlocks) || (sMark instanceof ItemMark && tShowItems)) tShown.add(sMark);
        }
        if (tShown.isEmpty()) { this.send(pSender, ProtectMarkManager.PREFIX + "§7当前没有符合条件的保护标记。"); return true; }
        int tPages = (tShown.size() + LIST_PAGE_SIZE - 1) / LIST_PAGE_SIZE;
        int tPage = 1;
        if (pArgs.length >= 3) {
            try { tPage = Integer.parseInt(pArgs[2]); } catch (NumberFormatException e) { this.send(pSender, ProtectMarkManager.PREFIX + "§c页码必须是正整数。"); return true; }
        }
        if (tPage < 1 || tPage > tPages) { this.send(pSender, ProtectMarkManager.PREFIX + "§c页码超出范围：当前共 " + tPages + " 页（1-" + tPages + "）。"); return true; }
        String tLabel = "all".equals(tFilter) ? "全部" : (tShowBlocks ? "方块" : "物品");
        this.send(pSender, "§b===== 保护标记列表（" + tLabel + "） 第 " + tPage + "/" + tPages + " 页 · 共 " + tShown.size() + " 条 =====");
        int tStart = (tPage - 1) * LIST_PAGE_SIZE;
        for (int i = tStart; i < tStart + LIST_PAGE_SIZE && i < tShown.size(); i++) {
            ProtectMark sMark = tShown.get(i);
            boolean tValid = sMark instanceof BlockMark ? pMan.isBlockMarkValid((BlockMark) sMark) : pMan.getRegistry().isLiveItem(sMark.getId());
            String tLine = "§e" + sMark.getId() + " §7[" + sMark.getKindName() + "] §f" + MarkText.describeMark(sMark)
                    + " §7· " + sMark.getOwnerName() + " · " + MarkText.formatTime(sMark.getCreatedAt()) + " · " + (tValid ? "§a有效" : "§c已失效");
            this.send(pSender, tLine);
        }
        this.send(pSender, "§7撤回最近一批：/banitem mark undo；删除一条：/banitem mark remove <ID>；清空自己：/banitem mark clear；清空全部：/banitem mark clearall confirm。");
        if (tPage < tPages) this.send(pSender, "§7下一页：/banitem mark list " + tFilter + " " + (tPage + 1));
        return true;
    }

    private boolean doUndo(CommandSender pSender, ProtectMarkManager pMan) {
        if (!(pSender instanceof Player)) return this.consoleNotAllow(pSender);
        if (!this.require(pSender, ProtectMarkManager.PERM_UNDO)) return true;
        Player tPlayer = (Player) pSender;
        List<ProtectMark> tRemoved = pMan.undoLatest(tPlayer.getUniqueId());
        if (tRemoved == null) { this.send(pSender, ProtectMarkManager.PREFIX + "§c撤回失败：保护数据无法保存，注册表未改变。"); return true; }
        if (tRemoved.isEmpty()) { this.send(pSender, ProtectMarkManager.PREFIX + "§7你当前没有可以撤回的标记（只撤回你自己最近一次仍存在的操作批次）。"); return true; }
        StringBuilder tIds = new StringBuilder();
        for (int i = 0; i < tRemoved.size() && i < 12; i++) { if (i > 0) tIds.append("§7, "); tIds.append("§b").append(tRemoved.get(i).getId()); }
        if (tRemoved.size() > 12) tIds.append("§7 等");
        this.send(pSender, ProtectMarkManager.PREFIX + "§a已撤回最近一次标记操作，共 " + tRemoved.size() + " 条：" + tIds.toString());
        this.send(pSender, ProtectMarkManager.PREFIX + "§7方块立即恢复普通交互与采掘；物品上的旧 NBT 标记随注册记录失效，物品本身不会被自动删除。");
        return true;
    }

    private boolean doRemove(CommandSender pSender, String[] pArgs, ProtectMarkManager pMan) {
        if (!this.require(pSender, ProtectMarkManager.PERM_REMOVE)) return true;
        if (pArgs.length != 2) { this.send(pSender, ProtectMarkManager.PREFIX + "§c用法：/banitem mark remove <标记ID>，例如 B-0001 或 I-0002。"); return true; }
        String tId = MarkRegistry.canonicalId(pArgs[1]);
        ProtectMark tRemoved = pMan.removeMark(tId);
        if (tRemoved == null) { this.send(pSender, ProtectMarkManager.PREFIX + "§c找不到保护标记 §f" + pArgs[1] + "§c，或保护数据无法保存；未删除任何记录。"); return true; }
        this.send(pSender, ProtectMarkManager.PREFIX + "§a已删除保护标记 §b" + tRemoved.getId() + "§a：" + MarkText.describeMark(tRemoved) + "§7（创建者：" + tRemoved.getOwnerName() + "）");
        return true;
    }

    private boolean doClear(CommandSender pSender, ProtectMarkManager pMan) {
        if (!(pSender instanceof Player)) return this.consoleNotAllow(pSender);
        if (!this.require(pSender, ProtectMarkManager.PERM_CLEAR)) return true;
        List<ProtectMark> tRemoved = pMan.clearMine(((Player) pSender).getUniqueId());
        if (tRemoved == null) { this.send(pSender, ProtectMarkManager.PREFIX + "§c清空失败：保护数据无法保存，注册表未改变。"); return true; }
        if (tRemoved.isEmpty()) this.send(pSender, ProtectMarkManager.PREFIX + "§7你名下当前没有保护标记。");
        else this.send(pSender, ProtectMarkManager.PREFIX + "§a已清空你名下的全部保护标记，共 " + tRemoved.size() + " 条；其他管理员名下的标记不受影响。");
        return true;
    }

    private boolean doClearAll(CommandSender pSender, String[] pArgs, ProtectMarkManager pMan) {
        if (!this.require(pSender, ProtectMarkManager.PERM_CLEARALL)) return true;
        if (pArgs.length < 2 || !"confirm".equalsIgnoreCase(pArgs[1])) {
            this.send(pSender, ProtectMarkManager.PREFIX + "§e将会清空全服全部保护标记（当前共 " + pMan.getRegistry().snapshot().size() + " 条），包括其他管理员创建的。");
            this.send(pSender, ProtectMarkManager.PREFIX + "§c如确认，请输入 §f/banitem mark clearall confirm§c；不带 confirm 不会删除任何数据。");
            return true;
        }
        List<ProtectMark> tRemoved = pMan.clearAll();
        if (tRemoved == null) { this.send(pSender, ProtectMarkManager.PREFIX + "§c清空失败：保护数据无法保存，注册表未改变。"); return true; }
        if (tRemoved.isEmpty()) this.send(pSender, ProtectMarkManager.PREFIX + "§7当前没有任何保护标记。");
        else this.send(pSender, ProtectMarkManager.PREFIX + "§a已清空全服全部保护标记，共 " + tRemoved.size() + " 条；所有在线玩家的等待点击模式也已退出。");
        return true;
    }

    @Override
    public ArrayList<String> getHelp(CommandSender pSender, String pLabel) {
        ArrayList<String> tList = new ArrayList<String>();
        if (!pSender.hasPermission("BanItem.cmd.mark")) return tList;
        tList.add(CFG.cmd_color + "/banitem mark [item|block|multi|stop|gui|list|undo|remove|clear|clearall|help]");
        tList.add(CFG.help_color + "设施保护标记：方块/物品保护、批量界面、列表与撤回；详见 /banitem mark help");
        return tList;
    }

    @Override
    public ArrayList<String> getTabSubCmd(CommandSender pSender, String pLabel, String[] pArgs) {
        ArrayList<String> tOut = new ArrayList<String>();
        if (!pSender.hasPermission("BanItem.cmd.mark")) return tOut;
        String[] tSubs = new String[] { "single", "item", "block", "multi", "stop", "gui", "list", "undo", "remove", "clear", "clearall", "help" };
        if (pArgs.length <= 1) {
            String tPrefix = pArgs.length == 0 ? "" : pArgs[0].toLowerCase(Locale.ROOT);
            for (String s : tSubs) if (s.startsWith(tPrefix)) tOut.add(s);
            return tOut;
        }
        String tSub = pArgs[0].toLowerCase(Locale.ROOT);
        ProtectMarkManager tMan = this.manager();
        if ("remove".equals(tSub) || "del".equals(tSub)) {
            if (pArgs.length == 2 && tMan != null) {
                String tPrefix = pArgs[1].toUpperCase(Locale.ROOT);
                for (ProtectMark sMark : tMan.getRegistry().snapshot()) if (sMark.getId().startsWith(tPrefix)) tOut.add(sMark.getId());
            }
            return tOut;
        }
        if ("list".equals(tSub)) {
            if (pArgs.length == 2) {
                String tPrefix = pArgs[1].toLowerCase(Locale.ROOT);
                for (String s : new String[] { "all", "blocks", "items" }) if (s.startsWith(tPrefix)) tOut.add(s);
            } else if (pArgs.length == 3 && tMan != null) {
                int tTotal = "all".equalsIgnoreCase(pArgs[1]) ? tMan.getRegistry().snapshot().size() : ("blocks".equalsIgnoreCase(pArgs[1]) ? tMan.getRegistry().getBlocks().size() : tMan.getRegistry().getItems().size());
                int tPages = Math.max(1, (tTotal + LIST_PAGE_SIZE - 1) / LIST_PAGE_SIZE);
                for (int i = 1; i <= tPages && i <= 100; i++) tOut.add(String.valueOf(i));
            }
            return tOut;
        }
        if ("clearall".equals(tSub) && pArgs.length == 2 && "confirm".startsWith(pArgs[1].toLowerCase(Locale.ROOT))) tOut.add("confirm");
        Collections.sort(tOut);
        return tOut;
    }
}
