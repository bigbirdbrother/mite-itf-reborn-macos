# 可选 mod 评估（R196 可用包 × ITF-Reborn）

> 配套：[README.md](README.md) · [README-advanced.md](README-advanced.md)
>
> **两个维度，不混为一谈：**
>
> - **可用性** —— 装不装得上（依赖齐不齐、和已装 mod 冲不冲突、macOS 能不能跑）。
> - **可玩性影响** —— 装上之后，游戏变成什么样。
>
> 本表**按可玩性影响从小到大排序**。第 1 名是「装不装都无所谓」的，
> 最后一名是「装上等于换一个游戏」的。
>
> **这是安装前的静态评估，不是实测记录。** 判定依据是每个 jar 的 `fml.mod.json`、
> mixin 注入点、配置类的默认值（`javap` 读常量池）和本项目已确认的 ITF 限制。
> 标「可直接装」只代表依赖齐全、没发现硬冲突；真正装之前请先备份存档，按批次加，
> 见文末「装之前的三条规矩」。

## 本机基线

| 项 | 值 |
|---|---|
| 客户端 | MITE 1.6.4（社区原版） |
| 核心 mod | ITF-Reborn **17.3.5**（实例 `mods/` 里的核心 jar）· 百科词条 [MITE：重生](https://www.mcmod.cn/class/3288.html) |
| 加载器 | FishModLoader 3.4.4 |
| 关键前置 | rusted_iron_core 1.6.2、ManyLib 2.3.1、Baubles 1.1.3、Waila 2.0.8、EMI 1.1.27、BetterGameSetting 1.5.0.2、ForgeConfig 0.0.2 |
| 实例规模 | 评估基线：`mods/` 下 **85** 个 jar（85 个不同 mod id，含核心与前置）。**2026-12-13 实装**：追加装了 16 个候选 mod（其中 `pog-loot` 装完当天又卸掉）→ **100** 个 jar / 100 个唯一 id。**2026-12-14** 再补装 `mite_tpa` → **101** 个 jar / 101 个唯一 id。**2026-12-19** 移除 `randomqualitycrafting`（会破坏右键切换符文石合成），补入自研 `mite-rune-journey` → 仍为 **101** 个 jar / 101 个唯一 id。**2026-12-28** 再补入自研 `mite-grill-compat`（按熔炉产物补 MITE 生↔熟火烤配对，让农夫乐事培根之类也能用羊毛烤肉法烤熟）→ **102** 个 jar / 102 个唯一 id。**2026-12-28** 再补入自研 `mite-recipe-ban`（禁农夫乐事面团的熔炼产出，保留切意面与做饺子）→ **103** 个 jar / 103 个唯一 id。其中 **`pogworld` 与 `farmersdelight` 装的是本机自打的补丁版**（上游有 bug，装原版必崩，补丁内容与回退方式见第十一节）；**`pog-loot` 已从 `mods/` 移除**（破坏平衡，见第三档明细） |
| 候选来源 | 本地 R196 可用 mod 目录：94 个文件（89 个 jar + 5 个说明）→ **76 个 mod id**（同 id 多版本已合并）。**已按本文档的档位拆成 10 个子目录**（`T0-零影响/` … `T5-颠覆/` `作弊-调试/` `装不上-重复旧版/` `macOS-不建议/` `仅服务端/`），目录说明见该目录下的 [分类索引.md](<../../Downloads/fml3.x加载器的mod(R196可用)/分类索引.md>) |

---

## 怎么读这份表

### 核心玩法基线

MITE-ITF-Reborn 的「核心玩法」是这 6 条。任何 mod 好不好玩，先看它动没动这 6 条：

| # | 轴 | 内容 |
|---|---|---|
| ① | **生存压力** | ITF 的 `FoodStatsMixin` 自己维护 `water` / `hungerWater` / `nutrition` / `starve_progress` / `dehydration_progress` / `malnourished_progress` —— 饥饿、水分、脱水、营养不良一起算；**没有原版的自然回血** |
| ② | **夜与血月威胁** | 黑暗刷怪、夜里比白天危险、血月有周期 |
| ③ | **死亡惩罚** | 死一次掉光物品、护甲和经验 |
| ④ | **进阶阶梯** | 采集 → 制作 → 金属档（铜 / 镍 / 银 / 金 / 钨钢 / 乌鲁 / 远古金属 / 秘银…）→ 更深矿层；金属档之间用**金属币**（`ICoinMaterial`）串联 |
| ⑤ | **成长系统** | 品质、附魔 / 铁砧、图腾、诅咒与祝福 |
| ⑥ | **群系与深度风险收益** | 不同群系不同危险，不同矿层不同产出 |

> 这 6 条不是从 mod 名猜的，是从 `mite-itf-reborn-17.3.5` 里读出来的：
> `feat/FoodWater`（水分）、`mixins/util/FoodStatsMixin`（饥饿 / 水分 / 脱水判定）、
> `feat/quality/`（品质）、`feat/anvil/`（铁砧）、`feat/TotemUse`（图腾）、
> `util/CurseExtend`（诅咒）、`enchantment/`（自定义附魔）、`world/biome/`（群系）、
> `material/EnumEquipmentMaterials`（装备材质）、`config/MITE-ITF-Reborn.json`（挑战 / 实验性玩法开关）。
>
> **等级范围**：本机装了 `LevelLimit`，`config/Level-Limit.json` 把等级限制在 **−40 ~ 200**。
> 金属档的**具体先后顺序以 MITE 本体为准**（本体 jar 是混淆的，读不出排序表），这里只列档位名称。

### 表格列说明

| 列 | 含义 |
|---|---|
| **名称** | jar 文件名里的 `【中文名】`；文件名没有 `【】` 时用 mod 自带的 `name` 字段（所以少数行是英文） |
| **版本 · 作者** | jar 的 `fml.mod.json` 里声明的 `version` 与 `authors` |
| **端 · 前置** | `environment`（双端 / 客户端 / 服务端）+ `depends`；**加粗的是本机没有的前置**，加粗项要先装 |
| **资料** | `[百科]` = MC百科（mcmod.cn）词条；`[GitHub]` = 社区仓库；`[上游]` = 原版 Java 模组的仓库；`[社区站]` = ModdedMITE 社区站；`[原版帖]` = 原版模组的论坛帖。多个来源全列。⚠️ `minecraftforum.net` 开了 Cloudflare 验证，脚本访问会拿到 403，浏览器点开正常 |

> **关于 MC百科覆盖度**：76 个里 **22 个**在 mcmod.cn 有对应词条，其中大部分词条对应的是**原版 Java 模组**
> （MITE 移植版通常没有单独词条，比如 `craftguide` 给的是 [G键合成表-MITE](https://www.mcmod.cn/class/15091.html)）。
> 另外 36 个给的是社区 GitHub 仓库 / 上游原版页；**58 个有链接，18 个确实一条都没有**（见下）。
>
> 链接来源是**可核对的**，不是猜的：
>
> - **模组自己声明的** —— `fml.mod.json` 的 `contact.homepage` / `contact.sources` 字段。逐个 jar 解包读过，
>   一共 **19 个**模组在里面写了自己的主页（比如 `cursed-ring` 写的是百科物品页 `item/447586`，
>   `polymorph` 写的是 `postyizhan/polymorph_MITE`，`freelook` 写的是上游 `jeffinitup/mite-freelook`，
>   `raw-input` 写的是百科 `class/8667`）。
>   **本表的 GitHub / 百科链接优先用这一手来源。**
> - **MC百科检索** —— 按中文名、英文名、mod id 分词回退检索 `mcmod.cn/modlist.html`，再人工逐条核对词条标题。
>   只留**名字能对上**的词条，误配的一律丢掉（比如 `ping` 曾误配到「野营」、`dragonfly` 误配到
>   `DragonFly Model Library`）。
> - **社区目录** —— ModdedMITE 社区站的[历史模组目录](https://minecraftistooeasy.github.io/pages/fml3-mods.html)
>   和 199 个社区 GitHub 仓库。
>
> **仍然没有链接的 18 个**（`modern_skin` `lavainpipes` `autohome` `gamerule_config` `pogworld` `experience`
> `nonaturalhealthregeneration` `dragonfly` `softcore` `funnier-mite` `no-flesh-in-world` `auto_backup_world`
> `graphic_fixes` `perfopt` `vanilla_stack` `mite_dev_kit` `mitedev` `mite_tpa`）是**确认过检索不到的**：
> 它们是 MITE 专属或社区内部 mod，mcmod.cn 没有词条，社区站目录里也没有条目，jar 里也没写主页。
> 这类就留 `—`，不拿别的 mod 的词条硬凑。
>
> 其中 `mite_tpa` 特别说明一下：它的作者是地精科技站的站主（jar 里的包名是 `ga.mite.mitemod.tpa`），
> 但**地精科技站并没有收录这个 mod 的 jar**（站点的 41 个下载文件全是传送管理器、坐标获取、存档修改器这类
> 外部小工具），所以也没有给它链接 —— 作者的站 ≠ 这个 mod 的页面。

### 影响档位

| 档 | 名称 | 含义 |
|---|---|---|
| **T0** | 零影响 | 纯视觉 / 音频 / HUD，不碰任何数值和规则 |
| **T1** | 便利 | 只降低操作摩擦，不改数值、不写存档 |
| **T2** | 扩充 | 加内容、加支线，规则骨架不动 |
| **T3** | 变数 | 改难度、节奏或获取效率 |
| **T4** | 改写 | 直接改写核心机制的数值或门槛 |
| **T5** | 颠覆 | 换掉生存前提本身 |
| **作弊** | 绕过 | 不是「改玩法」，是**跳过**玩法 |

### 可用性标记

| 结论 | 含义 |
|---|---|
| ✅ 可直接装 | 依赖全满足，未发现同 id 或硬冲突；仍需按批次实测 |
| ⚠️ 先看前提 | 依赖能满足但需配套安装；或与已装 mod 功能 / 按键 / HUD 重叠，需要取舍 |
| ⛔ 装不上 | 硬前置缺失（本机没有、候选目录里也没有），或只是重复旧版 |
| 🚫 macOS 不建议 | 平台 / 硬件原因基本无效 |
| 🖥️ 仅服务端 | `environment: server`，单人客户端根本不加载 |

### 结论速览

| 分类 | 数量 |
|---|---|
| T0 零影响 | 11 |
| T1 便利 | 4 |
| T2 扩充 | 12 |
| T3 变数 | 15 |
| T4 改写 | 9 |
| T5 颠覆 | 4 |
| 作弊 / 调试 | 6 |
| ⛔ 装不上 / 重复旧版 | 6 |
| 🚫 macOS 不建议 | 4 ※ |
| 🖥️ 仅服务端 | 6 |
| **合计** | **76** |

> ※ `raw-input` 对玩法零影响（仍排在 T0 排序表里），但它**只能在 Windows 上工作**，jar 已挪进候选目录的 `macOS-不建议/`，所以同时计入 macOS 一栏；合计仍按 76 个 mod id 去重计。

---

## 一、可玩性排序总表

**装上不影响你玩 MITE → 装上等于换一个游戏。** 第 55 名就是「你是僵尸」。

| # | mod id | 名称 | 版本 · 作者 | 端 · 前置 | 档 | 可用性 | 一句话影响 | 资料 |
|---|---|---|---|---|---|---|---|---|
| 1 | `bgal` | BetterGrassAndLeaves | `1.0.0` · Poersch、Xy_Luce | 客户端 · ForgeConfig≥0.0.1, RIC≥1.3.5 | T0 | ✅ | 草 / 树叶贴图 + 血迹粒子，零数值改动 | [社区站](https://minecraftistooeasy.github.io/) · [GitHub](https://github.com/MinecraftIsTooEasy/BetterGrassAndLeaves) |
| 2 | `entityculling` | 实体渲染机制优化 | `1.0.2` · limingzxc、tr7zw | 客户端 · — | T0 | ✅ | 异步射线剔除被挡住的实体 | [百科](https://www.mcmod.cn/class/3629.html) |
| 3 | `itemphysic` | 物品物理掉落 (ItemPhysic) | `1.0.0` · limingzxc | 客户端 · — | T0 | ✅ | 掉落物落地物理动画 | [百科](https://www.mcmod.cn/class/932.html) · [GitHub](https://github.com/MinecraftIsTooEasy/ItemPhysics) |
| 4 | `miteatmos` | MiTE Atmos | `1.0.0` · Hurricaaane、jeffyjamzhd | 双端 · BetterGameSetting≥1.2.3 | T0 | ✅ | MAtmos 大气 / 天空渲染移植 | [上游](https://github.com/makamys/MAtmos) · [GitHub](https://github.com/MinecraftIsTooEasy/mite-atmos) |
| 5 | `pixel_gallery` | 像素画廊 | `1.0.0` · hahahha | 双端 · — | T0 | ✅ | 自定义画作进原版画池 | [GitHub](https://github.com/MinecraftIsTooEasy/Pixel-Gallery) |
| 6 | `time_display` | 时间显示 | `1.4.1` · Xy_Lose、Debris | 客户端 · ManyLib≥1.0.0 | T0 | ✅ | HUD 叠加天数 / 时间 / 坐标 | [百科](https://www.mcmod.cn/class/6686.html) · [GitHub](https://github.com/MinecraftIsTooEasy/MITE-Time-Display) |
| 7 | `transparent-gui` | Transparent GUI | `1.0.0` · jeffyjamzhd | 双端 · — | T0 | ✅ | GUI 半透明 | [社区站](https://minecraftistooeasy.github.io/) |
| 8 | `health_hud` | 生命条显示 | `1.1.1` · Wensc、Xy_Lose | 客户端 · ManyLib≥2.0.1 | T0 | ⚠️ | 生物头顶血条；与 toro_health 的 HUD 抢位置 | [GitHub](https://github.com/MinecraftIsTooEasy/mite-health-hud) |
| 9 | `raw-input` | 鼠标原始输入 | `1.0.0` · xCuri0、Fluorides… | 客户端 · ManyLib≥2.2.0 | T0 | 🚫 | 原始鼠标输入，**只支持 Windows**；macOS 上默认开启 → **视角完全转不动**，别装 | [百科](https://www.mcmod.cn/class/8667.html) · [上游](https://github.com/xCuri0/RawInputMod) |
| 10 | `modern_skin` | 现代化皮肤 | `0.1.0-Test` · Xy_Lose | 客户端 · — | T0 | ⚠️ | 改皮肤下载 / 渲染链；与 LittleSkinLoader 同用要实测 | — |
| 11 | `xibao` | 服务器进不去就发喜报 | `1.0.1` · Teacon、paulzzh… | 客户端 · ManyLib≥2.1.0 | T0 | ⚠️ | 断线时播喜报；**别升级到 1.0.3**（本项目早前在原整合包里实测过 1.0.3 会因 macOS 断言直接阻断启动） | [百科](https://www.mcmod.cn/class/7186.html) · [GitHub](https://github.com/MinecraftIsTooEasy/XiBao-MITE) |
| 12 | `invtweaks` | R键整理 | `1.0.4` · limingzxc | 客户端 · — | T1 | ⚠️ | 背包排序 + 自动补充；与 Mouse Tweaks / Wise Inventory 重叠 | [百科](https://www.mcmod.cn/class/73.html) |
| 13 | `craftguide` | G键合成 | `1.0.3` · limingzxc | 客户端 · — | T1 | ⚠️ | G 键配方查询；与 EMI 重叠，二选一 | [百科·MITE](https://www.mcmod.cn/class/15091.html) · [百科](https://www.mcmod.cn/class/106.html) |
| 14 | `freelook` | 自由观察 | `1.1.0` · jeffyjamzhd | 客户端 · ManyLib≥2.2.0 | T1 | ⚠️ | 自由镜头 + 缩放；与已装 FreeCam 重叠 | [百科](https://www.mcmod.cn/class/1816.html) · [上游](https://github.com/jeffinitup/mite-freelook) · [GitHub](https://github.com/MinecraftIsTooEasy/mite-freelook) |
| 15 | `ping` | 信息共享 | `1.0.1` · limingzxc、dmillerw | 双端 · — | T1 | ✅ | 准星标记方块并广播坐标，多人用 | [百科](https://www.mcmod.cn/class/1740.html) |
| 16 | `sit-mod` | 可以坐 | `1.0.1` · XiaoYu233、Debris | 双端 · — | T2 | ✅ | 右键楼梯 / 台阶坐下，零循环影响 | [GitHub](https://github.com/MinecraftIsTooEasy/SitMod-MITE) |
| 17 | `polymorph` | 多态合成（内测版） | `1.0.0` · postyizhan | 双端 · RIC≥1.3.5 | T2 | ⚠️ | 配方冲突消歧，**纯 UI**，且遵守 MITE 禁配方规则 | [百科](https://www.mcmod.cn/class/2895.html) · [GitHub](https://github.com/postyizhan/polymorph_MITE) |
| 18 | `newshopprogression` | 新商店阶段解锁附属 | `1.0.0` · Inf1nlty | 双端 · ManyLib≥2.3.0, **newshop>=1.0.6**, RIC≥1.5.0 | T2 | ⚠️ | 给商店加阶段门槛；**默认每件 stage 0 无限买**；需先装 newshop | [GitHub](https://github.com/MinecraftIsTooEasy/NewShop-Progression) |
| 19 | `newshop` | 新商店 | `1.1.0` · Inf1nlty | 双端 · EMI*, ManyLib≥2.3.0, RIC≥1.5.0 | T2 | ✅ | 金币商店 + 交易行；**默认每件物品写 `0.00,0.00` 即禁用** | [GitHub](https://github.com/MinecraftIsTooEasy/NewShop) |
| 20 | `lavainpipes` | 管道岩浆 | `1.0.0` · Wensc、Debris… | 双端 · — | T2 | ✅ | 新增「管道岩浆」物品，漏斗搬运用，opt-in | — |
| 21 | `random_spawn_point` | 随机出生点 | `1.0.0` · hahahha | 双端 · — | T2 | ✅ | `/retpa` 随机出生点；**首次登录不强制**（默认 false） | [GitHub](https://github.com/MinecraftIsTooEasy/Random-Spawn-Point) |
| 22 | `carryon` | 搬运 | `1.0.2` · Tschipp、Purplicious_Cow… | 双端 · — | T2 | ✅ | 潜行 + 持物搬方块 / 生物；**只搬被动动物，敌对生物搬不走** | [百科](https://www.mcmod.cn/class/1081.html) · [GitHub](https://github.com/MinecraftIsTooEasy/CarryOn) |
| 23 | `waterlogged_blocks` | 含水方块 | `1.0.0` · Inf1nlty | 双端 · RIC≥1.5.7 | T2 | ✅ | 高版本含水方块，水能装进方块搬；**状态存 chunk NBT** | [GitHub](https://github.com/MinecraftIsTooEasy/WaterloggedBlocks-MITE) |
| 24 | `schematica_survival` | 投影生存版 | `0.1.4` · hahahha | 双端 · RIC≥1.5.0 | T2 | ⚠️ | 投影打印机：**要材料 + 每 32 格 1 颗绿宝石**，不白嫖 | [GitHub](https://github.com/MinecraftIsTooEasy/Schematica-survival) |
| 25 | `backpack` | 背包 | `1.2.1` · FlyBird | 双端 · RIC≥1.3.7 | T2 | ⚠️ | 可放置 / 可佩戴的额外背包；与 simplebackpack 重复、抢 Baubles 槽 | [GitHub](https://github.com/MinecraftIsTooEasy/Backpack) |
| 26 | `spirecraft` | 杀戮尖塔 | `1.0.0` · limingzxc | 双端 · RIC≥1.5.5 | T2 | ✅ | **独立维度**肉鸽卡牌爬塔，进出还原背包，不进主世界进度 | [GitHub](https://github.com/limingzxc/spire) |
| 27 | `cfm` | MrCrayfish的家具 | `1.0.0` · MrCrayfish | 双端 · ManyLib≥2.3.0, RIC≥1.6.0, **waterlogged_blocks>=1.0.0** | T2 | ⚠️ | 892 件家具；床走 MITE 原生 Bed；自带食物比原版还弱；**需配合 waterlogged_blocks** | [百科](https://www.mcmod.cn/class/263.html) · [GitHub](https://github.com/MinecraftIsTooEasy/MrCrayfishFurniture-MITE) |
| 28 | `emperorqin` | 我是秦始皇 | `1.0.0` · Inf1nlty | 双端 · — | T3 | ✅ | 皮肤切换 + **一只专属无敌坐骑猪**（名字唬人，其实不换身份） | [GitHub](https://github.com/MinecraftIsTooEasy/Emperor-Qin) |
| 29 | `autohome` | 一键home | `1.0.1` · Wan | 客户端 · — | T3 | ⚠️ | **已装**。侧键静默发 `/home` `/back`（默认键码 12 / 13）；**本身不传送**，已与 `mite_tpa` 配套 | — |
| 30 | `mite_tpa` | 地精多home传送 | `3.1.2` · yuezhuxue、Xy_Lose | 双端 · — | T3 | ⚠️ | **已装 3.1.2**。多个命名 home + 免费快速旅行；和 `dragonfly` 二选一（与 AutoHome 是配套关系） | — |
| 31 | `cursed-ring` | 七咒之戒 | `1.0.9` · Aizistral、Debris | 双端 · Baubles≥1.1.1, ManyLib≥2.2.0, RIC≥1.3.3 | T3 | ✅ | 戒指：受伤害 ×2 / 对怪伤害 −50% / 经验 ×4，自愿佩戴才生效 | [百科](https://www.mcmod.cn/class/22564.html) · [百科·物品](https://www.mcmod.cn/item/447586.html) · [GitHub](https://github.com/MinecraftIsTooEasy/CursedRing) |
| 32 | `wither` | 你是一只凋灵 | `1.0.0` · ZXiao、albert721 | 双端 · RIC≥1.3.5 | T3 | ✅ | 玩家变凋灵皮肤 + 回血 / 爆炸 / 夜视 / 凋灵头颅四个技能 | [原版帖](https://www.minecraftforum.net/forums/mapping-and-modding-java-edition/minecraft-mods/1286681-1-5-1-you-are-the-wither-mod-be-the-wither-v1-8) |
| 33 | `smpmod` | Multiplayer Commands | `1.0` · B, Cubed | 双端 · — | T3 | ✅ | BTW 多人指令；**`/tpaccept` 会清空背包并扣血**，且与 mite_tpa 抢 `/tpa` | [GitHub](https://github.com/MinecraftIsTooEasy/SMP-Commands) |
| 34 | `gamerule_config` | 游戏规则配置 | `1.1.0` · Xy_Lose | 双端 · ManyLib≥1.0.0 | T3 | ⚠️ | 客户端可**强制覆写 9 条 gamerule**（含 keepInventory、自然回血、刷怪、日夜） | — |
| 35 | `fangzi` | 初始建筑 | `1.0.0` · wensc， wan | 客户端 · — | T3 | ⚠️ | 放一个方块 → **免费生成整栋预设建筑**；单人可用，多人不同步 | [百科](https://www.mcmod.cn/class/14455.html) |
| 36 | `afk_guard` | 挂机保护 | `1.0.0` · hahahha | 双端 · — | T3 | ✅ | 挂机时饥饿伤害被夹住不低于 1.5 心（300 秒后生效） | [GitHub](https://github.com/MinecraftIsTooEasy/AFK-Guard) |
| 37 | `infernalmobs` | 稀有精英怪 (AtomicStryker's Infernal Mobs) | `1.6.6-beta2` · Atomic Stryker、Xy_Luce | 双端 · RIC≥1.4.1 | T3 | ⚠️ | 1/15 怪物变精英，25 种词缀，精英掉 MITE 铜 / 银 / 金装备 | [百科](https://www.mcmod.cn/class/380.html) · [GitHub](https://github.com/MinecraftIsTooEasy/InfernalMobs) |
| 38 | `randomqualitycrafting` | 合成随机品质 | `0.0.2` · hahahha、AI | 双端 · ManyLib≥2.3.0, RIC≥1.5.0 | T3 | 🚫 | **所有合成物强制随机品质**，耐久 0.6~3.5 倍 + 1~3 条词缀。**会让右键切换符文石合成失效，已从 `mods/` 移除**；jar 在 `mods-disabled/` | [GitHub](https://github.com/MinecraftIsTooEasy/RandomQualityCrafting) |
| 39 | `blindbox` | 盲盒 | `1.0.0` · Inf1nlty | 双端 · RIC≥1.5.0 | T3 | ✅ | 2.5% 怪掉盲盒，**默认池里有钻石和附魔铁剑**（池子读自类内注释，jar 里不含 `BlindBox.cfg`，实机再确认）——抽奖跳档 | [GitHub](https://github.com/MinecraftIsTooEasy/Blind-Box) |
| 40 | `pog-loot` | PogLoot | `1.0.5` · Debris | 双端 · ManyLib≥2.1.0, RIC≥1.3.9 | T3 | 🚫 | 超级时运默认开、箱子只留宝藏、掉落拉满、作物必生长。**本机实测后已卸载**（见第三档明细）；jar 在 `mods-disabled/` | [GitHub](https://github.com/MinecraftIsTooEasy/PogLoot-MITE) |
| 41 | `farmersdelight` | 农夫乐事 | `1.0.0` · vectorwing、Inf1nlty | 双端 · RIC≥1.6.0, **waterlogged_blocks>=1.0.0** | T3 | ⚠️ | 作物 / 烹饪 / 村庄农田；**饿的时候能靠 ComfortPotion 慢慢回血**；需含水方块 1.0.1。**上游 1.0.0/1.0.1 原版有 bug（杀动物必崩），本机装的是自打补丁版**（第十一节） | [百科](https://www.mcmod.cn/class/2820.html) · [GitHub](https://github.com/MinecraftIsTooEasy/FarmersDelight-MITE) |
| 42 | `pogworld` | PogWorld | `1.1.0` · Debris | 双端 · ManyLib* | T3 | ⚠️ | 四个维度 + 各类结构的生成参数；所有「绕过 MITE 条件」开关默认关。**上游原版与已装的 `FutureMITE` 抢同一个 `@Redirect` 注入点 → 启动即崩；本机装的是摘掉冲突 mixin 的补丁版**（第十一节） | — |
| 43 | `experience` | 开局-40级 | `1.0.0` · FlyBird | 双端 · — | T4 | ✅ | **首次登录** `addExperience(-800)`，直接把经验打成负数；顺带注册「石砖墙」方块 | — |
| 44 | `nonaturalhealthregeneration` | 禁止自然回血 | `1.0.0` · huanglanmu | 双端 · — | T4 | ✅ | 每 tick 把 MITE 的 `FoodStats.heal_progress` 清零；但 **ITF 自己 shadow 了一个 `heal_progress` 字段**做饥饿判定，这招在 ITF 下基本没作用 —— 属冗余 | — |
| 45 | `wait_up` | 稍等一下 | `1.0.0` · hahahha | 双端 · RIC≥1.5.0 | T4 | ⚠️ | ITF 感知的进度门（维度 / 秘银 / 献祭经验 / 巫妖城堡） | [GitHub](https://github.com/MinecraftIsTooEasy/Wait-Up) |
| 46 | `custom-moon-phases` | 自定义月相 | `1.0.0` · Inf1nlty | 双端 · ManyLib≥2.3.0, RIC≥1.5.0 | T4 | ✅ | **替换原生月相循环**：血月 32 天、蓝月 128 天、丰收月 32 天 | [GitHub](https://github.com/MinecraftIsTooEasy/Custom-Moon-Phases) |
| 47 | `worldprogressionlock` | 世界阶段锁定 | `1.0.0` · Inf1nlty | 双端 · ManyLib≥2.3.0 | T4 | ⚠️ | 地下第 16 天 / 地狱 32 天 / 末地 64 天，**4 个开关默认全开** | [GitHub](https://github.com/MinecraftIsTooEasy/WorldProgressionLock) |
| 48 | `keep-inventory-mod` | 死亡不掉落 | `1.0.2` · huix、Debris | 双端 · RIC* | T4 | ⚠️ | 死亡不掉落（默认开），经验只掉 1/3 | [百科](https://www.mcmod.cn/class/523.html) · [GitHub](https://github.com/MinecraftIsTooEasy/mite-keep-inventory) |
| 49 | `softcore` | Softcore | `1.2` · Tesseract | 双端 · — | T4 | ⚠️ | 新建世界可选软核 / 中核 / 硬核，**默认是软核**；与 CustomWorld 抢同一个 mixin | — |
| 50 | `funnier-mite` | 趣味的MITE | `1.1.2` · mgdcm | 双端 · ManyLib≥2.0.0 | T4 | ✅ | 0 级只有 3 点血 / 3 格饱食、时间暂停默认开、沙砾必不出沙砾 | — |
| 51 | `dragonfly` | 调整机制优化体验 | `1.0` · Tesseract | 双端 · — | T4 | ⚠️ | 开局 10 血 10 饥饿、死亡快捷栏 + 盔甲不掉、经验 100% 掉落、移除负等级 | — |
| 52 | `no-flesh-in-world` | 世界无动物 | `1.0.0` · Debris | 双端 · — | T5 | ⚠️ | 从所有群系移除牛 / 鸡 / 羊 / 猪 / 马 —— 肉、皮、骨、羊毛断供 | — |
| 53 | `noanimalsafterbloodmoon` | 血月后无动物 | `1.0.0` · Inf1nlty | 双端 · ManyLib≥2.3.0, RIC≥1.5.0 | T5 | ✅ | 第一次血月后清空动物并禁止刷新（延后版的 52） | [GitHub](https://github.com/MinecraftIsTooEasy/No-Animals-After-Blood-Moon) |
| 54 | `eternalnight` | EternalNight | `1.0.2` · huanglanmu | 双端 · — | T5 | ✅ | **第 4 天起世界永久停在深夜** —— 没有白天就没有日照和种植 | [GitHub](https://github.com/MinecraftIsTooEasy/EternalNight) |
| 55 | `youarethezombie` | 你是僵尸 | `1.0.8` · GlorifiedPig、huanglanmu… | 双端 · ManyLib≥2.0.0, RIC≥1.4.0 | T5 | ✅ | **玩家变亡灵**：白天烧、只能白天睡、僵尸骷髅不再打你、22 种新怪 | [百科](https://www.mcmod.cn/class/12912.html) |

---

## 二、mod 元数据与资料索引

按 **mod id** 排的完整索引（76 个，含装不上 / macOS 不建议 / 仅服务端的那些）。
「入口点」是 `fml.mod.json` 里声明的 `entrypoints`，「挂」是它作为插件挂在哪个宿主 mod 上。
「mixin」是 `fml.mod.json` 里声明的 mixin 配置数。

**「简介」按这个优先级取**：MC百科词条概述 → jar 自带的 `description` → 社区 GitHub 仓库描述 → 手写摘要。
词条链接只给**对得上的**，宁缺毋滥。

| mod id | 英文名 | 入口点 | mixin | 词条 / 项目页 | 简介 |
|---|---|---|---|---|---|
| `bgal` | BetterGrassAndLeaves | client, preLaunch | 1 | [社区站](https://minecraftistooeasy.github.io/) · [GitHub](https://github.com/MinecraftIsTooEasy/BetterGrassAndLeaves) | Better Grass & Leaves |
| `entityculling` | EntityCulling | client, preLaunch | 1 | [百科](https://www.mcmod.cn/class/3629.html) | Entity Culling 是一款轻量级的客户端优化模组，可以中止游戏对与玩家之间有阻隔的实体的渲染。 |
| `itemphysic` | ItemPhysic | client, preLaunch | 1 | [百科](https://www.mcmod.cn/class/932.html) · [GitHub](https://github.com/MinecraftIsTooEasy/ItemPhysics) | Just simple ItemPhysics |
| `miteatmos` | MiTE Atmos | main | 1 | [上游](https://github.com/makamys/MAtmos) · [GitHub](https://github.com/MinecraftIsTooEasy/mite-atmos) | Port of MAtmos r25 to Minecraft is Too Easy |
| `pixel_gallery` | Pixel Gallery | main, preLaunch | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/Pixel-Gallery) | Load custom paintings from local folders and register into van… |
| `time_display` | TimeDisplay | main | 1 | [百科](https://www.mcmod.cn/class/6686.html) · [GitHub](https://github.com/MinecraftIsTooEasy/MITE-Time-Display) | A mod diplay time on your MITEmod screen |
| `transparent-gui` | Transparent GUI | main | 1 | [社区站](https://minecraftistooeasy.github.io/) | Allows for translucent/transparent GUI textures |
| `health_hud` | Health Hud | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/mite-health-hud) | mite血条显示-fml1.* |
| `raw-input` | RawInput | client, modmenu | 1 | [百科](https://www.mcmod.cn/class/8667.html) · [上游](https://github.com/xCuri0/RawInputMod) | 允许你使用鼠标的原始输入（JInput 实现，**Windows 专用**） |
| `modern_skin` | ModernSkin | client | 1 | — | 改皮肤下载 / 渲染链的现代化实现，与本机 LittleSkinLoader 功能重叠 |
| `xibao` | XiBao | client, modmenu, preLaunch | 1 | [百科](https://www.mcmod.cn/class/7186.html) · [GitHub](https://github.com/MinecraftIsTooEasy/XiBao-MITE) | 此模组将在和服务器断开连接或无法加入服务器后显示喜报。 |
| `invtweaks` | Inventory-Tweaks Mod | client, preLaunch | 1 | [百科](https://www.mcmod.cn/class/73.html) | 这个客户端模组可以让玩家在单人游戏和多人游戏中轻松管理物品栏。 |
| `craftguide` | CraftGuide | client, preLaunch | 1 | [百科·MITE](https://www.mcmod.cn/class/15091.html) · [百科](https://www.mcmod.cn/class/106.html) | CraftGuide is a Minecraft mod started back in October 2011, |
| `freelook` | MiTE Freelook | main, modmenu | 1 | [百科](https://www.mcmod.cn/class/1816.html) · [上游](https://github.com/jeffinitup/mite-freelook) · [GitHub](https://github.com/MinecraftIsTooEasy/mite-freelook) | FreeLook 给予了玩家不需改变身体位置而移动头部的能力！就像许多第一人称射击游戏（FPS）一样， |
| `ping` | Ping | main, preLaunch | 1 | [百科](https://www.mcmod.cn/class/1740.html) | Inspired by Portal 2, this mod brings the Ping tool into Minec… |
| `sit-mod` | SitMod | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/SitMod-MITE) | 允许你右键楼梯或台阶并坐下 |
| `polymorph` | Polymorph | client, main | 2 | [百科](https://www.mcmod.cn/class/2895.html) · [GitHub](https://github.com/postyizhan/polymorph_MITE) | 当正在合成的配方被多个不同合成表使用时，可通过点击合成界面的切换按钮，并在出现的列表中选择不同的成品。 |
| `newshopprogression` | NewShop Progression | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/NewShop-Progression) | Stage unlocks and world-wide purchase limits for NewShop. |
| `newshop` | New Shop | main, modmenu | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/NewShop) | Adds an in-game configurable item shop (GUI, paging, hotkey, |
| `lavainpipes` | LavaInPipes | main | 1 | — | 让漏斗搬运「管道岩浆」物品的 opt-in 实现，物品落地即消失 |
| `random_spawn_point` | Random Spawn Point | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/Random-Spawn-Point) | `/retpa` 在 12 个群系里随机选出生点；首次登录不强制 |
| `carryon` | CarryOn | main | 1 | [百科](https://www.mcmod.cn/class/1081.html) · [GitHub](https://github.com/MinecraftIsTooEasy/CarryOn) | Pick up and carry tile entities and living entities |
| `waterlogged_blocks` | Waterlogged Blocks | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/WaterloggedBlocks-MITE) | Provides high-version-style waterlogged block behavior for MIT… |
| `schematica_survival` | Schematica_survival | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/Schematica-survival) | 投影打印机：生存模式要付材料 + 每 32 方块 1 颗绿宝石 |
| `backpack` | Backpack | baubles, main, registry | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/Backpack) | a backpack mod for mite |
| `spirecraft` | Spire - Slay the Spire in MITE | client, main, registry | 1 | [GitHub](https://github.com/limingzxc/spire) | Roguelike deck-building dungeon crawler mod for MITE. |
| `cfm` | MrCrayfish's Furniture Mod | carryon, client, emi, main, modmenu, waila | 1 | [百科](https://www.mcmod.cn/class/263.html) · [GitHub](https://github.com/MinecraftIsTooEasy/MrCrayfishFurniture-MITE) | MrCrayfish 的家具是一个始于 2011 年的经典家具模组，如果你想好好装修你的房子，那你一定需要这个模组！ |
| `emperorqin` | You Are The Emperor Qin | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/Emperor-Qin) | Now you are the emperor Qin lol |
| `autohome` | AutoHome | client, main | 1 | — | 支持指定按键一键静默发送 /back 和 /home |
| `mite_tpa` | MITETPA | main | 1 | — | 多个命名 home + 免费快速旅行的传送 mod，地精科技站出品 |
| `cursed-ring` | CursedRing | emi, main, modmenu, preLaunch, registry | 1 | [百科](https://www.mcmod.cn/class/22564.html) · [百科·物品](https://www.mcmod.cn/item/447586.html) · [GitHub](https://github.com/MinecraftIsTooEasy/CursedRing) | 诅咒与祝福并存的戒指, 能否在MITE中带着它通关呢? |
| `wither` | Your Are The Wither Mod | main | 1 | [原版帖](https://www.minecraftforum.net/forums/mapping-and-modding-java-edition/minecraft-mods/1286681-1-5-1-you-are-the-wither-mod-be-the-wither-v1-8) | You Are The Wither |
| `smpmod` | Multiplayer Commands | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/SMP-Commands) | Adds new commands to enliven the BTW multiplayer experience. |
| `gamerule_config` | GameRuleConfig | main | 1 | — | 客户端可强制覆写 9 条 gamerule（含 keepInventory、自然回血） |
| `fangzi` | Fangzi Building Mod | client, main | 1 | [百科](https://www.mcmod.cn/class/14455.html) | 建筑MOD-支持/export x1 y1 z1 x2 y2 z2打包建筑, |
| `afk_guard` | AFK Guard | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/AFK-Guard) | Protects idle players from starvation damage. |
| `infernalmobs` | Infernal Mobs | client, main | 1 | [百科](https://www.mcmod.cn/class/380.html) · [GitHub](https://github.com/MinecraftIsTooEasy/InfernalMobs) | 1/15 怪物变精英，25 种词缀，精英掉 MITE 铜 / 银 / 金装备 |
| `randomqualitycrafting` | RandomQualityCrafting | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/RandomQualityCrafting) | Mite mod - random quality on crafting |
| `blindbox` | Blind Box | main, newshop | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/Blind-Box) | Adds a default blind box item and a configurable custom blind… |
| `pog-loot` | PogLoot | main, preLaunch | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/PogLoot-MITE) | 超级时运、箱子只留宝藏、掉落拉满、作物必生长（默认开） |
| `farmersdelight` | Farmer's Delight | carryon, client, emi, main | 2 | [百科](https://www.mcmod.cn/class/2820.html) · [GitHub](https://github.com/MinecraftIsTooEasy/FarmersDelight-MITE) | A cozy farming and cooking expansion for Minecraft! |
| `pogworld` | PogWorld | main | 1 | — | Allow you to tweak world structure generations |
| `experience` | Experience | main | 1 | — | 首次登录 `addExperience(-800)`，把经验直接打成负数 |
| `nonaturalhealthregeneration` | NoNaturalHealthRegeneration | main | 1 | — | 每 tick 清零 `heal_progress`；MITE 本来就没自然回血 |
| `wait_up` | Wait Up | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/Wait-Up) | Locks access to the Underworld, Nether, |
| `custom-moon-phases` | Custom Moon Phases | main, modmenu | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/Custom-Moon-Phases) | Configurable special moon schedules for MITE. |
| `worldprogressionlock` | World Progression Lock | main, modmenu | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/WorldProgressionLock) | Locks underworld, nether, and end progression behind configura… |
| `keep-inventory-mod` | KeepInventoryMod | main | 1 | [百科](https://www.mcmod.cn/class/523.html) · [GitHub](https://github.com/MinecraftIsTooEasy/mite-keep-inventory) | mite死亡不掉落-fml1.* |
| `softcore` | Softcore | — | 1 | — | 为你的MITE选择难度 |
| `funnier-mite` | FunnierMITE | main, preLaunch | 1 | — | 对游戏做出趣味的调整！一个精彩的挑战由你而生！ |
| `dragonfly` | Dragonfly | preLaunch | 1 | — | 开局 10 血 10 饥饿、死亡不掉快捷栏与盔甲、经验 100% 掉落 |
| `no-flesh-in-world` | NoFleshInWorld | main | 1 | — | 从所有群系移除牛 / 鸡 / 羊 / 猪 / 马 → 肉皮骨羊毛断供 |
| `noanimalsafterbloodmoon` | No Animals After Blood Moon | main, modmenu | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/No-Animals-After-Blood-Moon) | Makes the overworld enter no-animal mode after the first Blood… |
| `eternalnight` | EternalNight | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/EternalNight) | 第 4 天起世界永久停在深夜，没有白天就没有日照 |
| `youarethezombie` | You Are The Zombie | client, main | 1 | [百科](https://www.mcmod.cn/class/12912.html) | 疲倦于扮演一个可怜的史蒂夫？这个 Mod 让你成为一只僵尸！ |
| `animalrefresh` | Animal Refresh | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/AnimalRefresh) | Add a command to "respawn" animals. (server only) |
| `auto_backup_players` | AutoBackupPlayers | server | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/mite-auto-backup-players) | 自动备份玩家存档-fml1.* |
| `auto_backup_world` | AutoBackupWorld | server | 1 | — | 服务端自动备份世界存档，纯备份不影响玩法 |
| `carpet` | Carpet | main, modmenu | 1 | [百科](https://www.mcmod.cn/class/2361.html) · [GitHub](https://github.com/MinecraftIsTooEasy/Carpet) | Carpet 是一款为原版 MC 玩法带来的革新性模组，提升了玩家对游戏的控制力和理解度。 |
| `extreme-forging-additions` | Extreme Forging Additions | main, modmenu | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/Extreme-Forging-Additions) | 锻造台配方 + 护甲 / 工具升级，直接改金属阶梯 |
| `graphic_fixes` | Graphic Fixes Mod | client, preLaunch | 1 | — | Fix the graphical errors that occur when running Minecraft wit… |
| `hydroxide` | Hydroxide | client | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/MITE-Hydroxide) | super client mod |
| `mite_dev_kit` | MITEDEVKit | main | 1 | — | 开发者调试工具包（`/stoneair` `/fullyair` `/hour` 等指令，均为 OP 级） |
| `mitedev` | MITEDev | — | 1 | — | MITE Dev |
| `modslinker` | ModsLinker | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/ModsLinker) · [社区站](https://minecraftistooeasy.github.io/) | ModsLinker is a mod that links mods together. |
| `more-metal-pieces` | More-Metal-Pieces | itf-reborn, main, modmenu · 挂 ITF-Reborn | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/More-Metal-Pieces) | 额外的金属粒 / 锭配方 |
| `neodymium` | Neodymium | main, modmenu, preLaunch | 1 | [百科](https://www.mcmod.cn/class/8761.html) · [GitHub](https://github.com/limingzxc/MITE-Neodymium) | Neodymium is a mod that reimplements chunk rendering in MITE u… |
| `ommc` | OhMyMiteClient | client, modmenu | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/OhMyMiteClient) | Some useful cheating tweaks 一些有用的作弊功能 |
| `perfopt` | Performance Optimization | main | 1 | — | 性能优化；与已装的 `performance_optimization` 1.0.2 重复旧版 |
| `progresslimiter` | Progress Limiter | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/ProgressLimiter) | Limit the development speed of players on the server to preven… |
| `server-password-mod` | ServerPasswordMod | main | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/ServerPassword-MITE) | 服务端密码登录门禁，客户端进不去服务器时输密码 |
| `shaders_mod_core` | ShadersModCore | client | 1 | [百科](https://www.mcmod.cn/class/2321.html) · [GitHub](https://github.com/MinecraftIsTooEasy/ShadersModCore) | GL Shader Loader |
| `timekeeper` | TimeKeeper | server | 1 | [GitHub](https://github.com/MinecraftIsTooEasy/TimeKeeper) | Server only mod, records the time when last player leaves, |
| `vanilla_stack` | Vanilla Stack | main | 1 | — | 堆叠上限改回原版（方块 64、物品 127），取消 MITE 的往返惩罚 |
| `ysmu` | Yes Steve Model | main | 1 | [百科](https://www.mcmod.cn/class/22563.html) · [GitHub](https://github.com/MinecraftIsTooEasy/Yes-Steve-Model-Unofficial-MITE) | 这个 Mod 是是，史蒂夫模型 |
| `ysmu_model_expansion` | Yes Steve Model: Model Expansion | main | 0 | [GitHub](https://github.com/MinecraftIsTooEasy/Yes-Steve-Model-Repo-MITE) | Optional model expansion addon for the MITE port of Yes Steve… |

---

## 三、各档明细

### T0 · 零影响（11 个）

只动渲染、音频、HUD，不碰任何玩法数值。装不装都行。

| mod id | 说明 |
|---|---|
| `bgal` | mixin 只到 `BlockGrassMixin` / `BlockLeavesBaseMixin` / `RenderBlocksMixin` / `TextureMapMixin`，再加一个 `bloodFX` 粒子 |
| `entityculling` | 异步射线剔除被方块挡住的实体与方块实体；纯客户端 |
| `itemphysic` | 唯一的 client mixin 是 `RenderItemMixin` |
| `miteatmos` | MAtmos 大气 / 天空 / 云渲染移植，依赖 BetterGameSetting ≥1.2.3（本机 1.5.0.2） |
| `pixel_gallery` | 从本地文件夹加载画作注册进原版画池，登录时同步 |
| `time_display` | HUD 叠加天数 / 时间 / 坐标；`Display_Day_Only` 等配置只管显示 |
| `transparent-gui` | 透明化 `GuiChest` / `GuiCrafting` / `GuiEnchantment` / `GuiFurnace` / `GuiInventory` / `GuiRepair` |
| `health_hud` | 在生物头顶渲染血条。**与已装 `toro_health` 抢左上角 HUD**，二选一 |
| `raw-input` | 唯一 mixin 是 `MinecraftMixin`（`loadWorld` TAIL 注入）。**它靠 JInput 读原始鼠标**：JInput 的 `RawInputEnvironmentPlugin` 静态块先判 `os.name.startsWith("Windows")`，macOS 直接 `supported=false` → 枚举到 0 个鼠标 → `RawInputHandler.mouseControllers` 保持 null → 后台 `getMouseThread` 抛 NPE，`dx`/`dy` 永远是 0；而 `RawMouseHelper.mouseXYChange()` 又**完全不读 LWJGL 的 `Mouse.getDX()`**，所以 **macOS 上一装就视角转不动**。配置项「鼠标原始输入」**默认 true**，启动即替换 `Minecraft.mouseHelper` |
| `modern_skin` | 改皮肤下载 / 渲染链。**本机有 LittleSkinLoader 1.3.0，同用要实测** |
| `xibao` | 断线 / 崩溃时播喜报动画。**1.0.1 全 jar 搜 `os.name` / `Mac OS` / `platform` 零命中**，没有平台断言。1.0.3 有 —— 本项目早前在原整合包里实测过，它抛 `AssertionError`「喜报模组不支持该设备」直接阻断启动（见 [README-advanced.md](README-advanced.md)），**别升级** |

### T1 · 便利（4 个）

降低操作摩擦，不改数值、不写存档。

| mod id | 说明 |
|---|---|
| `invtweaks` | 背包排序 + 快捷键 + **自动补充**。功能与已装 Mouse Tweaks、Wise Inventory 重叠，**三选一** |
| `craftguide` | G 键开配方查询界面（自带拼音库）。与 EMI 重复，**二选一** |
| `freelook` | 自由镜头 + 缩放，**不移动玩家**。与已装 FreeCam 重叠，**二选一** |
| `ping` | 准星标记方块，坐标广播给全服。多人向，单机装了没用 |

### T2 · 扩充（12 个）

加内容、加支线，规则骨架不动。

| mod id | 说明 | 注意 |
|---|---|---|
| `sit-mod` | 7 个类，右键楼梯 / 台阶坐下，**零循环影响** | — |
| `polymorph` | 改写 `CraftingManager.findMatchingRecipe`，把冲突配方列出来让你选；**选中结果直接取自 `IRecipe.getCraftingResult()`**，不新增配方不改产物，还主动过滤 MITE 的禁配方规则 | 内测版，建议单独测一轮 |
| `newshopprogression` | **前置**：`depends` 里有 `newshop >= 1.0.6`，得先装 newshop。给 NewShop 加阶段解锁 + 全服限购。默认条目全是 `stage:0,limit:-1`（**不设防**）；阶段靠**玩家付钱**升级，和世界天数无关 | 想拿它当进度门槛用，必须把钻石 / 秘银钉到 `stage ≥ 1` |
| `newshop` | 金币商店 + 玩家交易行 + 收购箱。`GoodsConfigDefaultWriter` 给每个物品写的是 `=0.00,0.00`，而文件头明写「价格 0,0 表示禁用」→ **不配 `NewShop.cfg` 商店一件东西都不卖** | 起始余额 100.00，存玩家 NBT `shop_money` |
| `lavainpipes` | 「管道岩浆」物品：漏斗把岩浆源换成该物品搬运；物品落地即消失、**不能进玩家背包** | opt-in 物品，不影响其它机制 |
| `random_spawn_point` | `/retpa` 在 12 个群系里随机选出生点。`forceRandomSpawnOnFirstLogin` **默认 false**，不改首次出生 | 会改探索起点 |
| `carryon` | 潜行 + 持物拾取方块实体与生物。`canPlayerPickUpEntity` 判定：**只有 `EntityAnimal` 和幼年村民能搬，敌对生物一律不行**；方块要 `hasTileEntity()` | 搬运不减速 |
| `waterlogged_blocks` | 高版本含水方块行为，水桶能回收含水方块里的水；水存在方块 NBT 里 | **写 chunk NBT** —— 删掉这个 mod 后老存档的含水状态会丢 |
| `schematica_survival` | 投影打印机。生存模式**禁止直接粘贴**（`paste_disabled` 提示），要用打印机方块，打印消耗材料 + 每 32 方块 1 颗绿宝石（`requireEmerald=true`），不复制实体、打印出的容器为空 | 加速建造但要付钱 |
| `backpack` | 可放置 / 可佩戴的额外箱子背包（占 Baubles 背饰槽）。**全 jar 搜 `weight` / `capacity` 零命中** —— 它不碰负重判定，只是多了个箱子 | 与已装 simplebackpack 重复，**二选一**；`breaks baubles<1.1.2`，本机 1.1.3 满足 |
| `spirecraft` | **独立维度**的肉鸽卡牌爬塔：3 层、遗物、武器词条、铜 / 铁 / 秘银 / 精金甲。进塔时把主世界背包与护甲存进 `SavedMainInventory` / `SavedArmorInventory`，出来还原 | 平行支线，不注入主世界进度与战利品 |
| `cfm` | 892 个家具方块 + 26 物品 + 434 配方。**床委托 MITE 原生 `Bed.activateBed`，不新增跳夜机制**；自带熟肉只有 4 饱食 / 2 饱和，**比原版面包（5/6）还弱** | **前置**：`depends` 里有 `waterlogged_blocks >= 1.0.0`，要先装含水方块。唯一真风险是礼盒：`/cfmpresent` 需要 OP 权限 2，内置 `lucky` 礼盒 1/9 出钻石。玩家自己合成的无签名礼盒**没有产出** |

### T3 · 变数（15 个）

改变难度、节奏或获取效率 —— 玩法还在，但味道变了。

| mod id | 方向 | 说明 |
|---|---|---|
| `emperorqin` | 更容易 | **名字唬人**：`EntityPigMixin` 把专属猪的受伤直接 `setReturnValue` 取消、移除 AI 任务、可骑乘，NBT 存 `EmperorQinOwner`。**不换玩家身份**，就是给一只无敌坐骑猪 + 皮肤切换 |
| `autohome` | 更容易 | 纯客户端侧键转发 `/home` `/back` `/setback`（默认键码 12 / 13）。**它自己不提供传送**，必须配 `mite_tpa` 之类才有意义。**本机已与 `mite_tpa` 一起装** |
| `mite_tpa` | 更容易 | 多个命名 home + `/back` + `/tpa`。`getRequiredPermissionLevel()` 返回 −1 → **player 级，任何人可用**；`whitelist=0` 默认不限白名单。免费快速旅行把「走回去」的成本抹掉，是这三个里对 ④ 冲击最大的。**本机已装 3.1.2** |
| `cursed-ring` | 两极 | 佩戴后：受伤害 ×2、受击退 ×2、盔甲效力 −30%、**对怪伤害 −50%**；换来 +1 抢夺 / 屠宰 / 时运、**经验 ×4**、附魔能力 +0.33。`MandatoryWear`（首次进世界强制佩戴）**默认 false** | 
| `wither` | 更容易 | 玩家换成凋灵皮肤 + 四个技能：凋灵头颅、回血（+1 血，CD 500 tick）、爆炸（强度 4.0）、夜视。**没改任何基础属性**，但白送了一条回血途径 |
| `smpmod` | 更严 / 有陷阱 | BTW 多人指令。**`/tpaccept` 会清空背包并扣血**（提示 `CAUTION: Your inventory will be WIPED!!`）；`/smite` `/spawn` `/tpabove` 是 OP 级。另外它也注册 `/tpa`，**和 `mite_tpa` 撞车** |
| `gamerule_config` | 默认中性，配后极强 | `GameRulesMixin` 注入 `getGameRuleOverrideBooleanValue` 并**无条件覆写** 9 条规则：`doFireTick` `mobGriefing` `keepInventory` `doMobSpawning` `doMobLoot` `doTileDrops` `commandBlockOutput` `naturalRegeneration` `doDaylightCycle`。默认值与原版一致 → **不改配置时中性**；一旦改写，它是比单个作弊 mod 覆盖面更大的基线开关 |
| `fangzi` | 更容易 | `BlockSpawnBuilding` 一放就读 `spawn_building.json` 铺出整栋建筑，方块本身是 torch + wood + cobblestone 无序配方 → **实质绕过采集→制作阶梯**。`environment: client`，多人只客户端生成、不同步 |
| `afk_guard` | 更容易（仅挂机） | 挂机玩家饥饿伤害被夹住，不会低于 `minimum_starvation_health`（默认 3.0 = 1.5 心）；`protection_delay_seconds` 默认 300 秒 |
| `infernalmobs` | 更难 | 1/15 怪物变精英（`eliteRarity=15`），25 种 `MM_*` 词缀（1UP / Berserk / Lifesteal / Quicksand / Regeneration…），精英掉落表里明确有 MITE 的铜 / 银 / 金装备 |
| `randomqualitycrafting` | 两极 | **所有合成物强制随机品质**（wretched 3% / poor 12% / average 65% / fine 9% / excellent 6% / superb 3% / masterwork 1.5% / legendary 0.5%），耐久系数 0.6~3.5 倍，再随机 1~3 条词缀，另加一个重铸台。🚫 **已卸载**：会让右键切换符文石合成失效；jar 在 `mods-disabled/` |
| `blindbox` | 更容易 | `EntityLivingMixin` 让 2.5% 概率的怪掉盲盒。**默认池里有 1 颗钻石和一把附魔铁剑（锋利 II + 耐久 I）** —— 在 MITE 里钻石是深层资源，这是抽奖式跳档。⚠️ 这条池子是从类内注释读到的（jar 里**不含** `BlindBox.cfg`，是运行时生成的），实机首次启动后建议看一眼 `config/BlindBox.cfg` 确认 |
| `pog-loot` | 更容易 | 36 个 mixin 覆盖矿石 / 箱子 / 怪物 / 动物 / 作物。默认开的有：**超级时运**、箱子强制满数 + 只留宝藏、附魔书强制满级、怪物与动物掉落概率拉满、**作物必生长且随机刻从 3 提到 10**、树叶掉树苗 / 木棍概率提升约 10 倍。**好消息**：矿脉大小覆写、以及绕过 MITE 天数门槛的三个开关**默认都是关的**<br>🚫 **2026-12-13 实测后已卸载。** 玩着很爽，但破坏平衡太狠。49 项配置**全部等于出厂默认**（不是你改的），「必掉」是 mod 自带行为：<br>· `超级时运` → `BlockMixin` 把 `dropBlockAsEntityItem` 里的 `Random.nextFloat()` **恒改成 0.0f** ⇒ 所有方块掉落判定恒成功<br>· `沙砾掉落概率最大化` → `GravelDropListener` 把「掉成沙砾」「燧石碎屑」概率改成 **0** ⇒ 沙砾必出燧石、不掉沙砾本体<br>· `动物掉落战利品概率最大化` → 动物 mixin 把 `dropFewItems` 里的 `Random.nextInt(3)` **恒改成 2** ⇒ 每次固定掉 3 个<br>· `怪物掉落战利品概率最大化` → 怪物必掉 + 稀有掉落概率恒 1.0<br>· 树叶 / 草 / 灌木 / 创世之书那几项是**真概率档位**（能精确调），但**只要 `超级时运` 开着它们就完全不生效**<br>**想削弱的话**：关掉上面 5 个开关，数值档位自行调（`树叶更新时掉落物品概率` 等 8 项有 0.0–1.0 的滑条）。但注意「动物/怪物掉落最大化」是**布尔开关只有开/关**，要 75% 这种中间值只能改字节码。<br>另：**上游源码 bug** —— `PogLootConfig.java` 里 `GoldSize` 和 `IronSize` 的配置名都写成「金矿大小」，后者覆盖前者 ⇒ 金矿脉真正的 4 被吃掉了（`矿脉大小覆写` 关着时无影响）。 |
| `farmersdelight` | 净偏更容易 | **前置**：需 `waterlogged_blocks >= 1.0.1` + `rusted_iron_core >= 1.6.2`（本机 1.6.2 ✓）。自带营养模型（satiation / nutrition / phytonutrients）。**不接管 MITE 的水分**，作物不比小麦强（cabbage 2 / tomato 1）。真正的机制改动是两个药水：`ComfortPotion` 在**饥饿时**让你每 4 秒回 1 点血（MITE 本来没有自然回血），`NourishmentPotion` 反过来强制清零饥饿防止屯粮。另外 `ComponentVillageFieldMixin` 把村庄农田改种成 FD 作物<br>⚠️ **2026-12-13 实测：原版杀任何动物必崩**（`NoClassDefFoundError: ItemShulkerShell`，见第十一节）。本机装的是自打补丁版 |
| `pogworld` | 接近中性 | 16 个 mixin 覆盖 Overworld / End / Nether / Underworld 的区块提供器和矿井 / 要塞 / 村庄 / 地牢生成器。**所有「跳过 MITE 条件」的开关默认全 false**（村庄天数门槛、神殿 2000 格限制、矿井离出生点越近越少…）；唯一常驻改动是结构间距 40 / 20。<br>⛔ **2026-12-13 实测：上游原版启动即崩。** 它的 `world.structure.MapGenVillageMixin` 和已装的 **`FutureMITE`** 往**同一个调用点** `@Redirect` `World.getDayOfWorld()I`；Mixin 一个调用点只能有一个 redirector，先应用的 FutureMITE 占了坑，PogWorld 这边 0/1 命中 → `Critical injection failure` → 直接崩在 `main` 阶段（`BackportTerrain` 触发 `MapGenVillage` 加载时暴露）。<br>**同一个目标类被多个 mod 注入本身不要紧**（`@Inject` 可以共存），**两个 `@Redirect` 抢同一个调用点才会炸**。PogWorld 与 `rusted_iron_core` / `ITF-Reborn` / `FutureMITE` 的其它 15 个 mixin 只是同目标类叠加，实际都能跑；唯一致命的就是这个 redirect。<br>✅ **本机已装补丁版**：从 `pogworld.mixins.json` 里摘掉 `world.structure.MapGenVillageMixin`（16→15），村庄那部分本来就与 FutureMITE 重叠，其余 15 个 mixin（矿井 / 要塞 / 地牢 / 下界桥 / 传送门房 / 末地-地狱-下界区块生成器）全部保留 |

### T4 · 改写（9 个）

直接改写核心机制的数值或门槛。

| mod id | 方向 | 说明 |
|---|---|---|
| `experience` | 更难 | `PlayerListener.onPlayerLoggedIn` 里 **`addExperience(-800)`**，而且只在 `firstLogin()` 时执行一次。作者把它标为「-40 级」；但 MITE 本体的 jar 是混淆的，**经验曲线读不出来**，−800 点到底对应几级不能从 jar 断定。本机 `LevelLimit` 允许的等级范围是 **−40 ~ 200**，所以这个 mod 大概是把你按到下限附近（`min_level` 正好是 −40）。顺带注册「石砖墙」方块（jar 的 lang 里有 `tile.stonebrickWall.name=石砖墙`） |
| `nonaturalhealthregeneration` | 更难（冗余） | `NoNaturalHealthRegenerationMixin` 在 `FoodStats.onUpdate` 尾部把 `heal_progress` 写成 0 → 自然回血永远走不完。**但 MITE 基线本来就没有自然回血**，装它是拿一个冗余 mod 去重复已有规则 |
| `wait_up` | 配后更难 | 三个 mod 里唯一**深度对接 ITF** 的：`MixinITFRBContainerEnchantReserver` / `MixinITFRBEnchantReserverInputSlot`（ITF 的经验储存器）、`MixinITFRBWorldGenUnderworldCastle`（ITF 巫妖城堡）、`MixinItemRock`（ITF 的石头）、`MixinWorldGenMinable`（矿脉）。配置项包括三个维度的解锁天数、下界石英 / 绿宝石 / 钻石 / 青金石献祭经验、地下世界高阶矿脉倍率与距离、巫妖城堡距离。**默认值：三个天数锁全是 0（= 关闭）、献祭经验 50 / 250 / 500 / 25（= 原版）、秘银与钻石倍率 1.0（= 不变）、ITF 兼容开**。唯一默认生效的是 **`blockMetalNuggetToCoinRecipes = true`（禁止金属粒合成金属币）**。→ **装完不配 = 几乎无影响，配了 = 直接改写 ITF 进度梯子** |
| `custom-moon-phases` | 改节律 | `WorldMoonPhaseMixin` 接管 `World.isBloodMoon` / `isBlueMoon`，**整条替换原生月相循环**。默认：血月间隔 32 天（首日 32，优先级 3）、蓝月 128 天（优先级 4）、丰收月 32 天（首日 24，优先级 2）。它改成多稀有无从 jar 判定 |
| `worldprogressionlock` | 更难 | **4 个开关默认全开**：地下世界第 16 天、地狱第 32 天、末地门框第 64 天才解锁；未解锁连黑曜石门都建不了（符文门除外）。和 `wait_up` 功能重叠，**二选一** |
| `keep-inventory-mod` | 更容易 | `MixinEntityPlayer` 的 `getExperienceValue` 被 `@Overwrite`：保留物品时返回 0，否则只掉 `experience/3`。`keepInventory` **默认 true**、`keepInventoryTime` 默认 0（永久）、`DropExperience` 默认 1.0。**死亡不掉落是默认开的** |
| `softcore` | 更容易 + 有坑 | `GuiCreateWorldMixin` 把 `core` 字段默认成 0 = **软核**（死亡不掉落、只掉 2/3 经验）。四种核：软核 / 中核（掉 1/3 物品、掉全部经验）/ mite（硬核原版）/ hardcore。**装上之后新建世界默认是更容易的那个**，老世界不受影响。⚠️ 它的 `GuiCreateWorldMixin` + `WorldSettingsMixin` 和**已装的 `CustomWorld` 撞同一个注入点** |
| `funnier-mite` | 更难 | `FoodStatsMixin.getNutritionLimit` / `EntityPlayerMixin.getHealthLimit` 把上限改成「初始值×2 + 等级/5×2」的公式。配置默认：**「血量上限的下限」= 3、「饱食度上限的下限」= 3、「心之经验」= 5** → **0 级只有 3 点血 / 3 格饱食**。另外「瞬息万变」时间倍速 1~16×、**时间暂停默认开**、`BlockGravelMixin` 让**沙砾必不出沙砾**（改出铜 / 银 / 金粒、秘银 / 精金粒等） |
| `dragonfly` | 更容易 | 用 ASM hook 而不是 mixin，行为硬编码：**开局 10 血 / 10 饥饿**（`clamp(level/5*2+10, 10, 20)`）、**死亡时快捷栏 0–8 与盔甲不掉**（`dropAllItems` 循环只丢 9–35）、**经验 100% 掉落**、**移除负等级**、地下世界气温 0.2（不能种作物）、死亡不回满饥饿、下雪群系刷怪降到 1/4、河流群系刷动物、禁离线惩罚；附带 `/tpa` `/sethome` `/coord` `/gamerule` `/tp` `/time` |

### T5 · 颠覆（4 个）

**这四个是本文档的重点：它们改的不是难度，是「你在玩什么游戏」。**

| # | mod id | 颠覆了什么 |
|---|---|---|
| 52 | `no-flesh-in-world`（1.0.0 世界无动物） | `BiomeGenBaseMixin.removeAnimalsThatProvidesMeat` 从**所有群系**的 `spawnableCreatureList` 里移除牛 / 鸡 / 羊 / 猪 / 马 → **肉、皮、骨、羊毛全部断供**，MITE 的食物与材料循环从根上塌了 |
| 53 | `noanimalsafterbloodmoon` | 同一个效果的延后版：第一次血月后进入无动物模式，**清掉已加载的动物 + 阻止新生成 + 阻止区块加载**。`enable` / `clear` / `block` 三个开关**默认全开**，触发方式默认「首次血月」 |
| 54 | `eternalnight` | `ETERNAL_NIGHT_DAY` **默认 4**：从第 4 天起，`totalWorldTime % 24000 == 20` 时把时间重写成 14000 → **世界永久停在深夜**。没有白天就没有日照，种植和昼夜节律全部失效，每一天都是「熬一夜」 |
| 55 | `youarethezombie` | 见下 |

#### 为什么「你是僵尸」排在最后

它不是「难度调高了」，是**把你从人类生存者变成另一个物种**，然后重写整个世界的规则：

- **你是亡灵**：治疗药水效果反转成伤害；玩家白天在天空下会燃烧（戴头盔能挡，但每 tick 掉 1 点耐久，耐久没了头盔碎）
- **昼夜颠倒**：白天能睡、晚上**不能**睡；第一天开始时间被改成 19 点
- **生态倒转**：普通僵尸和骷髅**不再主动攻击你**，改去攻击新加的 22 种「史蒂夫」生物；铁傀儡改为攻击你；村民见你逃走
- **食物替换**：奖励箱里的面包和苹果换成腐肉；腐肉饱食度和饱和度提到 5；僵尸 100% 掉落腐肉
- **世界改造**：新增怪物酒馆、忍者宝箱、火法师方块；村庄按建筑类型生成不同史蒂夫
- **而且是默认全开**：`use_zombie_skin` / `new_world_at_night` / `higher_rotten_nutrition` / `main_world_steve_above_63` / `spider_behavior_reverse` **五个配置布尔默认全是 true**

> 作者自 1.0.4 起声明兼容 ITF-RB，所以它**能装上**——问题从来不是兼容性，是它装上之后 MITE-ITF-Reborn 那套「人类在夜里熬到天亮」的生存循环就不成立了。
> **想玩就单独开一个世界，别往主线存档里加。**

---

## 四、作弊 / 调试：不是「影响大」，是「把玩法绕过去了」（6 个）

这几个不参与上面的排序 —— 它们不是把游戏改得更好或更差，而是**让你不用玩**。
单人和朋友一起玩时都可以装；**自己存档想认真玩的时候请卸掉**。

| mod id | 说明 |
|---|---|
| `mitedev` | **最强**：`DevMinecraft.injectClinit` 硬编码 `in_dev_mode=true`、`inDevMode()` 直接返回 `iconst_1` —— 把 MITE 的开发者模式强开，绕过全部服务端校验 |
| `carpet` | `EntityPlayerInvincibleMixin`（**无敌**）、`MinecraftServerTickControllerMixin` / `WorldServerTickControllerMixin` / `MinecraftClientTickRateMixin`（**`/tick freeze` / `/tick step` / `/tick rate`**）、刷怪上限、假玩家。**本移植版没有上游的 `requiresCarpet` 二次开关**，`/tick` 对 OP 直接开放 |
| `ommc` | 作弊客户端：长按 / 周期左键（自动攻击，间隔默认 10 刻）、**快速飞行**、**创造 ↔ 生存切换**、自动合成、自动前进 / 跳跃 / 潜行、工具武器自动切换、低血量自动退出。**没有 reach 和 x-ray**。默认全部关闭，按键手动开 |
| `hydroxide` | X 射线透视 + 无摔落伤害 + 目标信息。模块构造器不初始化 `enable` → **默认关闭**，按键切换 |
| `mite_dev_kit` | `/stoneair` `/fullyair` `/hour` 等调试指令，**三个都是 OP 级（权限 2）**；另有 `In Dev Mode` 开关 |
| `vanilla_stack` | 堆叠上限改回原版：方块 64 / 32 / 16 / 1，物品 127 / 64 / 32 / 16 / 1。MITE 故意把堆叠做小来惩罚往返，**这一条等于取消那个惩罚** —— 所以它归在这里，不归 T3 |

---

## 五、装不上 / 重复旧版（6 个）

| mod id | 缺什么 | 说明 |
|---|---|---|
| `modslinker` | `mite_ite >= 2.0.17`、`extreme >= 0.1.6.13`、`bex >= 3.0.9` | 三个 ITE 系前置本机和候选目录都没有。**它本来是游戏性很重的 mod**（把矿脉生成、战利品表、附魔、怪物、刷怪全接起来），可惜装不上 |
| `extreme-forging-additions` | `mite_ite >= 2.0.27` | 锻造台配方 + 护甲 / 工具升级，直接改金属阶梯 |
| `more-metal-pieces` | `moremetals >= 1.2.0` | 额外金属粒 / 锭 |
| `ysmu` | `geckolib_mite >= 1.0.0` | 玩家模型与动画（纯外观） |
| `ysmu_model_expansion` | `ysmu >= 1.0.0` → ysmu 自己因缺 geckolib 已经坏了 | 传递性损坏 |
| `perfopt` | 依赖其实**满足**（只要 `fishmodloader >= 3.0.0`） | 但它和**已装的 `performance_optimization` 1.0.2 同作者**，mixin 列表是 1.0.2 的子集 —— 是**重复旧版**，不是缺前置，**别装** |

> `modslinker` / `extreme-forging-additions` / `more-metal-pieces` / `ysmu` / `ysmu_model_expansion` 这 5 个在本机和候选目录里都缺前置，
> 放进去只会在加载期刷红。要用得先从 ModdedMITE 社区补齐 `mite_ite` / `extreme` / `bex` / `moremetals` / `geckolib_mite`。

---

## 六、macOS 上装不了或没意义（3 个）

| mod id | 原因 |
|---|---|
| `neodymium` | 区块渲染要 **OpenGL 3.3**，macOS 只给到 2.1 → 模组打印 `Critical: OpenGL 3.3 is not supported.` 后**自我禁用**，渲染器根本不创建，装与不装没差别。（另有小坑：它的 `fml.mod.json` 的 `description` 里有未转义换行，严格 JSON 解析器会报错；**但 FishModLoader 能容忍** —— 本机 `logs/latest.log` 里它被正常枚举进 `Loading 86 mods`，所以这不是装不上的原因） |
| `shaders_mod_core` | 光影包要 GLSL 3.30，macOS 只有 GL 2.1，着色器链接直接失败 |
| `graphic_fixes` | 修 Intel 核显色块；Apple Silicon 用不上。依赖满足，能加载，只是没用 |

---

## 七、仅服务端（6 个）

`environment: server` 的 mod 在单人客户端不会被加载（现有实例的 `sodp` 也不在
`Loading N mods` 列表里）。要开专用服时再放进服务端 `mods/`。

| mod id | 版本 | 对玩法的影响 |
|---|---|---|
| `[自动存世界档][服务端]autobackup-FML3.0.0.jar` | `auto_backup_world` 1.2.1 | 无影响，纯备份 |
| `AutoBackupPlayers-0.1.0.jar` | `auto_backup_players` 0.1.0 | 无影响，纯备份 |
| `[服务器密码登录系统]ServerPasswordMod-1.0.1.jar` | `server-password-mod` 1.0.1 | 无影响，登录门禁 |
| `[服务器模组动物刷新]AnimalRefresh-1.0.0.jar` | `animalrefresh` 1.0.0 | **更容易**：清掉已加载区块的刷怪标记 → 动物重新刷新。`/animalrefresh` 是 OP 级 |
| `[服务器无人时间回溯]TimeKeeper-1.0.0.jar` | `timekeeper` 1.0.0 | **更容易**：空服时把世界时间回溯到上次无人时刻 → 上线不会撞上夜里或血月 |
| `[服务端模组防内卷]ProgressLimiter-1.0.1.jar` | `progresslimiter` 1.0.1 | **更难**：地下无夜视待满 300 秒叠加「挖掘疲劳 II / 缓慢 II / 虚弱 II」；主世界脚下光照 < 15 持续 60 秒开始每次掉 1 点血 |

> `animalrefresh` / `timekeeper` / `progresslimiter` 三个是**真会影响玩法的服务端 mod**，
> 只是单人客户端加载不了。真开服时按想要的难度挑：想让服更卷就装 ProgressLimiter，想让玩家舒服就装 TimeKeeper。

---

## 八、同 id 多版本怎么选

只留一份，别把两个版本同时丢进 `mods/`。

| id | 留这个 | 丢掉 / 注意 |
|---|---|---|
| `carryon` | `[搬运]carryon-1.0.7.jar` | 1.0.2 / 1.0.5 / 1.0.6 都删。1.0.6 起 `breaks offhand<3.1.0`（本机 offhand 3.1.0 ✓） |
| `carpet` | `[地毯]carpet-1.0.5.jar` | 删 1.0.4；1.0.5 要 RIC ≥1.6.0（本机 1.6.2） |
| `farmersdelight` | `[农夫乐事]farmers-delight-1.0.1.jar` | 删 1.0.0；1.0.1 要含水方块 1.0.1 + RIC ≥1.6.2（本机 1.6.2）。**注意：1.0.0 和 1.0.1 的 FutureMITE 兼容层代码完全一样，两个版本都崩，降级无用**（补丁见第十一节） |
| `waterlogged_blocks` | `[含水方块]waterlogged-blocks-1.0.1.jar` | 删 1.0.0 |
| `mite_tpa` | `[地精多home传送]MITETPA-3.1.2+FML3.1.0-Universial.jar` | 删 3.1.1（作者说明：用新版前先移除旧版） |
| `newshop` | `[新商店]newshop-1.1.1.jar` | 删 1.1.0 |
| `ommc` | `[MITE生电]ommc-1.4.4.jar` | 删 1.4.2 |
| `schematica_survival` | `[投影生存版]Schematica_survival-0.2.0.jar` | 删 0.1.4 |
| `wait_up` | `[稍等一下]wait_up-1.0.1.jar` | 删 1.0.0 |
| `no-flesh-in-world` | **二选一** | 1.0.0 = 世界无动物（**T5 颠覆**，排第 52）；1.0.1 = 动物打不死（血量设成 `Double.MAX_VALUE`，**T3 变数**，肉随便取但杀不死）。**语义相反，不是升级关系** |
| `modslinker` | 1.0.1（仍缺前置） | 1.0.0 也缺同样的 `mite_ite` / `extreme` / `bex` |
| `xibao` | `[服务器进不去就发喜报]XiBao-Mite-1.0.1.jar` | **1.0.1 没有 macOS 断言**（本次实测）；1.0.3 会阻断 macOS 启动（本项目早前实测），**别升级** |

---

## 九、装之前的三条规矩

1. **同 id 只留一份**，按上一节选版本。
2. **一次只加一批**：删掉 `.fml/remappedJars/` 清 FML 重映射缓存，启动后看
   `logs/latest.log` 的 `Loading N mods` 和 `crash-reports/`；出问题先删最后加的那批 jar。
3. **会写世界的 mod 不能随便回退**：PogWorld、PogLoot、农夫乐事、CFM、含水方块等会改世界生成、
   往存档里写方块 / 物品 / chunk NBT。老存档只影响新生成的区块；删掉 mod 后旧区块可能留下未知方块，
   含水方块的水也会丢。想干净回退就重开世界。

> **第 4 条：查一下有没有两个 mod 抢同一个 `@Redirect` 调用点。**
> 这是唯一一类「装了才发现、而且是启动即崩」的冲突 —— 崩在 `main` 阶段的 entrypoint 里，
> 日志长这样：
>
> ```
> InjectionError: Critical injection failure: Redirector noDayCheck(Lnet/minecraft/World;)I
>   in pogworld.mixins.json:world.structure.MapGenVillageMixin failed injection check, (0/1) succeeded
> ```
>
> 判据很明确：
>
> - **同一个目标类被多个 mod 注入 → 不要紧**。`@Inject` 在同一个点可以共存，多个 mod 一起改同一个类很常见
>   （本机 102 个 jar 里 `net.minecraft.ItemStack` 有 6 个 mod 注入、`net.minecraft.WorldServer` 有 6 个，都正常跑）。
> - **两个 `@Redirect` / `@ModifyExpressionValue` 抢同一个调用点 → 炸**。Mixin 一个调用点只能有一个 redirector，
>   后应用的那个会 0/1 命中然后直接抛 `InjectionError`。
> - 谁赢取决于 **mixin 应用顺序**，和 jar 装的时间先后无关。
>
> 查法：解包每个 jar 的 `*.mixins.json` → 读每个 mixin 类的 `@Mixin(value=[class ...;])` 拿到**真正注入的目标类**
> → 再看它的 `@Redirect` / `@ModifyExpressionValue` 的 `method` + `at` 组合是否和别的 mod 重合。
> **注意别只比 mixin 类名**，要比 `@Mixin` 指向的目标类。
>
> 本机已知的一处：`pogworld` ↔ `FutureMITE`，都在 `MapGenVillage.canSpawnStructureAtCoords` 里
> redirect `World.getDayOfWorld()`。**已用「摘掉 PogWorld 那个 mixin」的方式解决**（补丁与回退见第十一节）；
> 如果换一个不带 `MapGenVillage` redirect 的 mod 组合，两边可以同时留着。

> **T4 / T5 的 mod 单独开世界。** 这 13 个里有 **11 个装完立刻就改规则**：
> `youarethezombie`（五个开关全开）、`eternalnight`（第 4 天永夜）、`no-flesh-in-world`（无动物）、
> `noanimalsafterbloodmoon`（血月后清场）、`worldprogressionlock`（4 开关全开）、
> `funnier-mite`（3 心 3 格 + 时间暂停）、`keep-inventory-mod`（默认不掉落）、
> `softcore`（新世界默认软核）、`dragonfly`（开局与死亡规则硬编码）、
> `custom-moon-phases`（替换月相循环）、`experience`（首次登录 −800 经验）。
> 剩下两个是 `wait_up`（天数锁默认全 0，不配等于没装）和 `nonaturalhealthregeneration`（在 ITF 下基本无效）。
> **这些装在主线存档上有一半是覆盖不回来的。**

---

## 十、建议的入手顺序

按「对核心玩法的影响从小到大」来，一轮只加一批：

1. **第 1 批 · 纯表现（T0）**：EntityCulling、ItemPhysic、Time-Display、transparent-gui、
   PixelGallery、BetterGrassAndLeaves、MiTE-Atmos、XiBao。
   不动玩法，坏了也只影响观感。
2. **第 2 批 · 便利（T1）**：Inventory Tweaks、FreeLook、Ping。
   和已装的 Mouse Tweaks / Wise Inventory / FreeCam **三选一**，别叠。
3. **第 3 批 · 内容（T2）**：`waterlogged_blocks` → CFM + 农夫乐事 → CarryOn → NewShop（+ Progression）。
   这批主要影响存档结构，装完先备份。
4. **第 4 批 · 单独一轮（T3）**：Spire（独立维度，最安全）→ CursedRing → InfernalMobs → PogLoot。
   **PogLoot 装完记得把「超级时运」和几个「掉落概率最大化」关掉**，否则掉落节奏立刻变样。
   —— ⚠️ 实测这些开关**出厂就是开的**，装上就已经满掉落；本机最后还是把它卸了。
5. **第 5 批 · 大改（T4）**：先确认自己要哪个难度。
   - 想要更严：WorldProgressionLock（或 WaitUp，二选一）+ FunnierMITE + CustomMoonPhases
   - 想要更松：KeepInventoryMod + Softcore（**注意 Softcore 会把新世界默认变成软核**）+ Dragonfly
   - 这批**必须新开世界**。
6. **第 6 批 · 颠覆（T5）**：只在新开的实验世界里试。
   **你是僵尸排最后** —— 它把「你是人类、要熬到天亮」这件事整个拿掉了。
7. **作弊（另算）**：ommc / Hydroxide / kit 工具 / DevHackMod / Carpet / Vanilla Stack
   单独一个游戏实例，**别和上面混**。

---

## 十一、本机打的两个补丁（2026-12-13）

这两个 mod 的**上游原版在本机必崩**，而且**上游没有修好的版本可换**：

- `FarmersDelight-MITE`：仓库只有一次提交（`Initial commit`，2026-12-12）、**没有任何 release**，
  源码与 jar 里的字节码**完全一致**。
- `FutureMite`：最新 release 就是本机装的 `V1.1.2`，仓库 master 里**从来没有**潜影 / 猪灵 / 羊驼实体类
  （只有 17 张 `*_shulker_box.png` 贴图）。

所以只能在本机打补丁。**原件都留着**，随时可以回退。

### 补丁 1 · 农夫乐事 `FutureMITEEntityLootCompat`

**症状**：进游戏**用刀**杀任何动物 → 崩。

> 刀是前置条件：`FDEntityDrops$1.onLoot` 在 offset 71–93 会先检查玩家手持物是不是 `ItemKnife`，
> 不是刀就直接 return，根本走不到兼容层。所以徒手打怪没事、拿刀才炸 —— 这个条件很容易被误当成「随机崩」。

```
java.lang.NoClassDefFoundError: com/github/fly6ird/futuremite/items/ItemShulkerShell
  at vectorwing.farmersdelight.loot.FDEntityDrops$1.onLoot(FDEntityDrops.java:44)
  at net.minecraft.EntityLivingBase.onDeath(EntityLivingBase.java:1867)
Caused by: java.lang.ClassNotFoundException: com.github.fly6ird.futuremite.items.ItemShulkerShell
```

**根因**：农夫乐事的 FutureMITE 兼容层硬引用了 **4 个 FutureMITE 里根本不存在的类**：

| 引用的类 | FutureMITE 1.1.2 |
|---|---|
| `com.github.fly6ird.futuremite.entities.EntityShulker` | ❌ 不存在 |
| `com.github.fly6ird.futuremite.items.ItemShulkerShell` | ❌ 不存在 |
| `com.github.fly6ird.futuremite.entities.EntityHoglin` | ❌ 不存在 |
| `com.github.fly6ird.futuremite.entities.EntityLlama` | ❌ 不存在 |

（`EntityRabbit` / `Items` / `Blocks` 是存在的。）MITE 生态里潜影盒由**独立 mod `shulkerbox 1.1.3`** 提供，
类在 `limingzxc.shulkerbox.*` 下，包名根本不同 —— 农夫乐事的作者写错了包名。
`FDEntityDrops$1.onLoot` 先 `FishModLoader.hasMod("futuremite")` → true → 调用兼容层 → 类一链接就炸。

**还有第二颗雷**：`FutureMITEAdvancementCompat` 读了 FutureMITE `Blocks` 里也不存在的
`beetrootCrop` / `glowBerryVine`。而成就 `farmersdelight:main/plant_all_crops`
（`forge:mod_loaded futuremite` 那个分支）恰好要解析 `minecraft:beetroots` 和 `minecraft:cave_vines`
→ 玩家种菜触发成就判定时 `NoSuchFieldError`。

**补丁内容**（用 `javac` 重编两个类，class 版本 61 = Java 17，与原 jar 一致）：

> ⚠️ **一个坑：重编的类必须全部塞进同一个 class 文件。**
> 补丁第一版把反射逻辑写进了嵌套类 `FutureMITEEntityLootCompat$ShulkerSupport`，
> `zip -u` 只更新了两个顶层类文件 → **嵌套类没进 jar** → 一杀动物照样
> `NoClassDefFoundError`。离线 A/B 测试当时也没暴露，因为测试用的是编译输出目录而不是 jar 本体。
> 现在的做法：**全部逻辑塞进单个 class 文件**，并且**验证时 classpath 里只放 jar、不放编译输出目录**。

- `FutureMITEEntityLootCompat`
  - `dropScavengedRabbitHide` —— **保留原样**（`EntityRabbit` / `Items.rabbitHide` 都在，兔子皮照掉）
  - `dropScavengedShell` —— 改成用反射去问独立 mod `shulkerbox`（`limingzxc.shulkerbox.entity.EntityShulker`
    与 `limingzxc.shulkerbox.item.Items.Shulker_Shell`）；找不到就静默跳过。
    ⚠️ `Shulker_Shell` 是在 `registerItems` 事件里赋值的、不是静态初始化，所以
    **这条路径没法离线验证，也没在游戏里实测过** —— 拿不到就当不掉落，不会崩
  - `dropScavengedHoglinHam` / `isLlama` / `dropScavengedLlamaLeather` —— 清空
    （本机**没有任何 mod 提供猪灵和羊驼实体**，这三个功能本来就是死的）
- `FutureMITEAdvancementCompat` —— 去掉 `beetroots` / `cave_vines` 两个分支，落到默认 `null`
  （MITE 1.6.4 本来就没有甜菜和洞穴藤，这俩 id 本就解析不出来）

**验证**（A/B 链接测试，裸 JVM 复现同样的链接步骤）：

| | 原版 jar | 补丁 jar |
|---|---|---|
| 5 个方法链接 + 调用 | `NoClassDefFoundError: ItemShulkerShell` | ✅ 全部通过 |
| `minecraft:beetroots` | `NoSuchFieldError: beetrootCrop` | ✅ 返回 `null` |
| `minecraft:cave_vines` | `NoSuchFieldError: glowBerryVine` | ✅ 返回 `null` |

**副作用**：调用方 `FDEntityDrops$1` 一个字没动，5 个方法的描述符逐一核对过，零漂移。
**唯一的行为损失**：猪灵火腿、羊驼皮革两个掉落 —— 但没有对应实体，本来也触发不了。

### 补丁 2 · PogWorld `pogworld.mixins.json`

**症状**：装了 `pogworld` → 启动即崩。

```
InjectionError: Critical injection failure: Redirector noDayCheck(Lnet/minecraft/World;)I
  in pogworld.mixins.json:world.structure.MapGenVillageMixin failed injection check, (0/1) succeeded
```

**根因**：PogWorld 的 `MapGenVillageMixin.noDayCheck` 与 FutureMITE 的 `MapGenVillageMixin.redirectGetDayOfWorld`
都往 `MapGenVillage.canSpawnStructureAtCoords` 里的**同一个 `INVOKE World.getDayOfWorld()I`** 上挂 `@Redirect`。
Mixin 一个调用点只能有一个 redirector，谁后应用谁 0/1 命中 → 直接抛 `InjectionError`。

**补丁内容**：只改 `pogworld.mixins.json`，把 `world.structure.MapGenVillageMixin` 这一行删掉（16 → 15 个 mixin）。
**没有动任何字节码**，jar 里其余 28 个条目逐字节相同。
村庄那部分本来就与 FutureMITE 重叠，其余 15 个 mixin（矿井 / 要塞 / 地牢 / 下界桥 / 传送门房 /
末地-地狱-下界区块生成器 / 黑铁匠 / 遗迹 / 末地传送门房）全部保留。

### 回退

原件在实例的 `mods-backup-before-patch-20261213/`：

```bash
cd "/Users/bigbirdbrother/Game/mc/instances/MITE-ITF-Reborn-17.3.4"
cp "mods-backup-before-patch-20261213/[农夫乐事]farmers-delight-1.0.1.jar" mods/
cp "mods-backup-before-patch-20261213/PogWorld-1.1.0.jar" mods/
```

想彻底不要农夫乐事，把上面第一行换成 `rm "mods/[农夫乐事]farmers-delight-1.0.1.jar"`；
不要 PogWorld 则第二行换成 `rm "mods/PogWorld-1.1.0.jar"`。

> **注意**：农夫乐事和 PogLoot、CFM 一样会往存档里写方块 / 物品 / chunk NBT，回退前先备份存档。

### 打完之后怎么验

| # | 动作 | 期望 |
|---|---|---|
| 1 | 启动游戏 | 不崩；日志**预期** `Loading 106 mods`（103 个 mod + `fishmodloader` + `java` + `minecraft`）。`sodp` 的 `fml.mod.json` 写的是 `"environment": "server"`，**据此外推**客户端不会加载它 —— 日志里没有明说，只是没出现在列表中 |
| 2 | 拿农夫乐事的**刀**杀牛 / 兔子 | 不崩；**兔子额外掉 1 张兔皮**（`dropScavengedRabbitHide` 保住了） |
| 3 | 杀潜影（装了 `shulkerbox` 的话） | 潜影壳照掉（走反射路径） |
| 4 | 种甜菜 / 任何作物触发 `plant_all_crops` 成就判定 | 不崩（原来这里会 `NoSuchFieldError`） |
| 5 | 看 `logs/latest.log` 与 `crash-reports/` | 没有新崩溃报告 |

两个补丁都**只在首次加载时走一次链接**，进游戏后不会再触发。
若还崩，`crash-reports/` 里最新的那份直接贴过来即可。
