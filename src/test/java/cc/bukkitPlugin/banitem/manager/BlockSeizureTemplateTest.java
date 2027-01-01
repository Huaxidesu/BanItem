package cc.bukkitPlugin.banitem.manager;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** 方块没收快照的占位符渲染测试，不依赖 Bukkit 服务器。 */
public class BlockSeizureTemplateTest {

    private static BlockSeizure target(String player, String world, int x, int y, int z, String block, String reason) {
        return new BlockSeizure(player, world, x, y, z, block, reason);
    }

    @Test
    public void rendersBlockFieldsAndKeepsUnknownPlaceholders() {
        BlockSeizure t = target("Alice", "world", -142, 74, -172, "§e荧石", "测试：禁用荧石方块");
        String template = "§f%player% §7在 §b%world% §7被没收了禁用方块 §f%block% §8(%reason%§8) §9%x%,%y%,%z% %item%";
        String expected = "§fAlice §7在 §bworld §7被没收了禁用方块 §f§e荧石 §8(测试：禁用荧石方块§8) §9-142,74,-172 %item%";
        assertEquals(expected, SeizureMan.formatBlockTemplate(template, t));
    }

    @Test
    public void blockCoordinatesComeFromSnapshotRatherThanAnotherLocation() {
        BlockSeizure t = target("Alice", "DIM-1", 301, 64, -88, "下界岩", "禁用");
        assertEquals("Alice|DIM-1|301|64|-88|下界岩|禁用",
                SeizureMan.formatBlockTemplate("%player%|%world%|%x%|%y%|%z%|%block%|%reason%", t));
    }

    @Test
    public void nullAndEmptyValuesNeverRenderLiteralNull() {
        BlockSeizure t = target("Alice", "world", 1, 2, 3, null, null);
        assertEquals("Alice||1|2|3||", SeizureMan.formatBlockTemplate("%player%|%reason%|%x%|%y%|%z%|%block%|%reason%", t));
        assertEquals("||0|0|0||", SeizureMan.formatBlockTemplate("%player%|%world%|%x%|%y%|%z%|%block%|%reason%",
                target("", "", 0, 0, 0, "", "")));
    }

    @Test
    public void insertedValuesAreNotScannedAgainForPlaceholders() {
        BlockSeizure t = target("%world%", "%x%", 1, 2, 3, "%reason%", "%player% 与 %block% 以及 $5 \\ 文本");
        assertEquals("%world%|%x%|1|2|3|%reason%|%player% 与 %block% 以及 $5 \\ 文本",
                SeizureMan.formatBlockTemplate("%player%|%world%|%x%|%y%|%z%|%block%|%reason%", t));
    }

    @Test
    public void nullTemplateBecomesEmptyAndMissingTargetLeavesTemplateUnchanged() {
        BlockSeizure t = target("Alice", "world", 1, 2, 3, "荧石", "禁用");
        assertEquals("", SeizureMan.formatBlockTemplate(null, t));
        assertEquals("%player%", SeizureMan.formatBlockTemplate("%player%", null));
    }
}
