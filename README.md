#BanItem

本仓库是 Huaxidesu/BanItem，fork 自上游 Imcc/BanItem（https://gitee.com/Imcc/BanItem），
在其基础上增加了「没收违禁物品时向全服播报，并附带可点击的围观传送按钮」。上游版权与许可沿用原仓库。

---

##Bukkit 1.7.2-1.13 禁用插件

* [构建站](https://ci.uraniummc.cc/job/BanItem/)
* 主要功能
  + 根据NBT的值(支持JavaScript,正则表达式解析)来禁用物品和地上的方块
  + 在NBT上搜索,移除禁用物品
  + 玩家切换手上物品时检查物品权限
  + 玩家登陆时检查背包栏,和已经支持的mod的背包来检查物品权限
  + 当前支持的背包有 Baubles饰品背包,匠魂背包,旅行者装备背包
  + 使用命令检查指定玩家背包
  + 区块加载时没收黑名单方块(默认关闭)
  + 没事无聊可以看看物品的NBT
  + 没收物品或移除禁用方块时向全服播报,并附带可点击的围观传送按钮(本分支新增)
* 项目依赖
  +  [Bukkit-Commons-PluginBase](https://gitee.com/Imcc//Bukkit-Commons-PluginBase)
  +  [Bukkit-Commons-NMSUtil](https://gitee.com/Imcc//Bukkit-Commons-NMSUtil)
  +  [Bukkit-Commons-Local](https://gitee.com/Imcc//Bukkit-Commons-Local)

---

## 方块没收播报

非管理员直接点击或挖掘命中禁用规则、规则允许没收且方块确实被移除后，插件向全服播报一次，并沿用 `[围观]` 按钮。是否移除仍由原规则与 `BlocksNotSetToAir` 决定；只拒绝交互、管理员豁免或保护标记拦截时不会播报方块没收。

方块正文使用 `SeizureBroadcast.BlockTemplate`，默认内容为“被没收了禁用方块”，支持 `%player%`、`%world%`、`%x%`、`%y%`、`%z%`、`%block%`、`%reason%`。坐标和名称来自被移除的方块，不是玩家位置。原有逐件 `Template`、整包 `InventoryTemplate`、物品名冷却和单次汇总上限继续只用于物品路径；方块每次实际移除单独播报。

受保护标记的方块优先按保护逻辑处理，不因同时命中禁用规则而被没收。

---

## 设施保护标记（3.3.0）

管理员可用 `/banitem mark ...` 为方块或具体的一叠物品打保护标记。全部子命令默认需要 OP（`BanItem.cmd.mark` 及各子权限）；豁免统一复用 `BanItem.bypass`。非管理员试图破坏受保护方块时会被阻止并全服播报；取得、持有或使用被标记物品时按禁用物品路径没收，播报同样汇总物品名与件数。

| 命令 | 用途 |
|---|---|
| `/banitem mark` 或 `/banitem mark single` | 主手为方块物品时标记该叠物品；否则进入单次点击方块模式（左键或右键均可）。 |
| `/banitem mark item` | 强制标记主手的整叠物品。 |
| `/banitem mark block` | 不处理主手物品，进入单次点击方块模式；成功后自动退出。 |
| `/banitem mark multi`（别名 `continuous`） | 连续方块标记，直到 `stop`、退出登录或重载。 |
| `/banitem mark stop` | 退出点击标记模式。 |
| `/banitem mark gui` | 打开 54 格批量标记界面；按提示放入物品后点「一键标记」。关闭、取回、重载或退出时退还暂存物品。 |
| `/banitem mark list [all\|blocks\|items] [页码]` | 查看保护标记列表。 |
| `/banitem mark undo` | 撤回自己最近一次操作批次。 |
| `/banitem mark remove <ID>`（别名 `del`） | 按 ID 删除任一标记。 |
| `/banitem mark clear` | 清空自己名下的全部标记。 |
| `/banitem mark clearall confirm` | 清空全服标记；不带 `confirm` 只预览数量。 |
| `/banitem mark help` | 显示完整用法。 |

- 数据保存于 `plugins/BanItem/ProtectMarks.yml`（先写临时文件再替换）；`/banitem reload` 与重启后重新载入。物品标记仅写入物品 NBT 的 `BanItemProtect` 键，不改动其它 NBT；撤销后旧标签自动失效。
- GUI 内另有「使用说明」成书逐页列出全部命令与界面用法，「已禁用物品管理」可查看各禁用列表并单击解除单条 Material 规则，「保护标记列表」可查看并单击撤销标记。
- 主要配置：`config.yml` 的 `ProtectMark.Enable` 控制拦截总开关；`SeizureBroadcast.ProtectPrefix` / `ProtectTemplate` 控制方块破坏尝试的全服播报前缀与正文。
- 3.3.0 起没收播报兼容 `HorizonChat` 的新旧跨服桥类名；原 3.2.6 的禁用物品、NBT 检查、没收播报与围观传送保持原行为。
