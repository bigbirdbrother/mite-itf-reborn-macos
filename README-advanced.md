# 进阶说明（整合包细节与维护文档）

> 面向想深入折腾的玩家与本仓库维护者。
> **只想把游戏跑起来的话，看 [README.md](README.md) 就够了。**
>
> 这里收录：不用启动器直接运行、存档同步、完整 mod 清单与跳过原因、HUD 微调、
> 已知无害日志、偶发闪退的排查、Git 版本管理与启动参数调整。

---

## 备选：直接启动（不使用启动器）

仅用于开发调试或没有 XMCL 的环境：

```bash
./launch-mite.sh [玩家名] [最大堆MB] [初始堆MB]

# 例：4G 堆上限 / 2G 初始堆（16GB 内存机器的实测最优值）
./launch-mite.sh Player 4096 2048

# 玩家名也可写在 .env 的 MITE_PLAYER 里，命令行参数优先

# x86_64 回退版（arm64 无手柄支持，需要手柄时用这个）
./launch-mite-x64.sh
```

> 不用 XMCL、直接跑 `launch-mite.sh` 时，LittleSkin 账号仍需写在 `config/littleskin.properties`；
> XMCL 导入的用户不需要。

**必需 JVM 参数，缺了会崩**：

- `-Duser.language=en -Duser.country=US` —— 中文 locale 下 MITE 的 `FontRenderer.charWidth`
  只有 256 项，主菜单渲染会取到索引 7493 抛 `ArrayIndexOutOfBoundsException` 直接崩。
  只改 JVM 内 locale，系统 LANG 不动；游戏内语言仍可在设置里选中文。

> 原先还有一条 `-Dmixin.debug.countInjections=true`，已于 2026-12-12 移除。它原本是给
> FML 3.4.3 兜底用的（那版有三个 loader mixin 描述符写死了混淆名，不开校验会被静默
> 应用，症状是**退出码 0、零异常输出、游戏根本不启动**）；但 FishModLoader 3.4.4 已
> 修复该问题，而且这个开关会让 Mixin 把 `require=0` 的可选注入也判成致命错误——
> 暮色森林的 `FontRendererMixin` 正是 `require=0`（在「更好的游戏设置」用 `@Overwrite`
> 覆盖 `FontRenderer.getCharWidth` 时主动让路），一开这个参数游戏就起不来。
> 万一真遇到「退出码 0、零异常、游戏不启动」，可临时把这条加回 VM 参数，让 Mixin
> 打印出哪些 mixin 无效，再找加载器作者（Q 群 858391850）反馈。

**改了 jar / 资源包或增删 mod 后**，删掉 `.fml/remappedJars/` 清 FML 重映射缓存。

## 存档

存档在 `MITE/saves/1.6.4/`，由 `save-tools/` 同步到独立 GitHub 私有仓库
（地址在项目根目录 `.env` 的 `MITE_SAVES_REPO`，模板见 `.env.example`），本地不保留 git 历史。

真实值统一放在被 `.gitignore` 排除的文件里，仓库只保留模板：

| 文件 | 用途 | 模板 |
|---|---|---|
| `.env` | 存档仓库地址、默认玩家名 | `.env.example` |
| `config/littleskin.properties` | 仅备选直接启动（`launch-mite.sh`）时使用；XMCL 登录不需要 | `config/littleskin.properties.example` |

这两个文件只留在本地；分享请用 `share/build-xmcl-pack.sh`（它会写入空白模板，不会带上 `.env`）。

```bash
./save-tools/snapshot.sh "备注"   # 存一版
./save-tools/restore.sh 2          # 回档：2 = 最新
```

**规矩：存版和回档前先退出游戏**（脚本会检测并在游戏运行时拒绝执行）。

## 已安装的 mod（103 个）

这 103 个 mod 的功能说明、前置与下载链接见 [MITE FML 模组介绍](https://www.kdocs.cn/l/cabc4n66CYbJ)
（ModdedMITE 社区的 mod 总目录）。

> 想继续加 mod，先看 **[README-mods.md](README-mods.md)**：R196 可用 mod 目录里
> 76 个 id 的**可用性判定**与**可玩性排序** —— 后者按「对 MITE-ITF-Reborn 核心玩法的影响程度」
> 从小到大排，第 1 名是不影响玩法的表现层，第 55 名（最后）是「你是僵尸」这类颠覆生存前提的 mod。
> 附缺前置清单、同 id 多版本取舍与推荐安装顺序。

### ITF 深度适配（6 个）

直接引用 ITF 内部类 `net.oilcake.mitelros.*`，与 ITF 严丝合缝。

| mod 文件 | mod id | 版本 | 说明 |
|---|---|---|---|
| `[奇异饰品]uncannybaubles-1.0.5.jar` | `uncannybaubles` | 1.0.5 | Baubles 饰品实现，直接对接 ITF 的 FoodWater |
| `[实用工艺]utilitycraft-1.1.1.jar` | `utilitycraft` | 1.1.1 | 直接对接 ITF 的附魔/铁砧/材料系统，ITF 深度适配 |
| `[更多食物]MoreFood-1.1.1.jar` | `more_food` | 1.1.1 | 对接 ITF 的 ITFRegistry/ITFPlugin，ITF 深度适配 |
| `[简易存储]SimpleStorage-1.0.3.jar` | `ezstorage` | 1.0.3 | 对接 ITF 材料/物品注册表，ITF 深度适配 |
| `[简易背包]simplebackpack-1.0.6.jar` | `simplebackpack` | 1.0.6 | 对接 ITF 物品注册表 + Baubles 槽位 |
| `wgite-1.4.2.jar` | `rwg` | 1.4.2 | RWG 地形生成器，且已适配 ITF 的 ITFBiomes |

### 核心库 / 宿主 mod（11 个）

提供 API、界面和底层能力，是其它 mod 的地基。标「本机原有」的是移植前就在的。

| mod 文件 | mod id | 版本 | 说明 |
|---|---|---|---|
| `EMI-1.1.27.jar` | `emi` | 1.1.27+1.6.4-MITE+fish | 物品浏览器，同时是 8 个 mod 的插件宿主（emi 入口） |
| `ManyLib-2.3.1.jar` | `many-lib` | 2.3.1 | **本机原有** ·  |
| `PinIn-Lib-1.6.0.jar` | `pinin` | 1.6.0 | **本机原有** ·  |
| `[前置]ForgeConfig-0.0.2.jar` | `forge_config` | 0.0.2 | 配置库，本机没有；只有装 MapWriter 时才必须带上 |
| `[更好的游戏设置]BetterGameSetting-MITE-dev-build.202610242209-1.5.0.2.jar` | `better_game_setting` | 1.5.0.2 | 设置界面，LanServerProperties / SocialInfo 依赖它 |
| `[模组菜单]ModMenu-10.1.1.jar` | `modmenu` | 10.1.1 | mod 列表菜单，15 个 mod 的插件宿主 |
| `[饰品栏]Baubles-1.1.3.jar` | `baubles` | 1.1.3 | 饰品栏，3 个 mod 的插件宿主；ITF 要求 >=1.1.1 |
| `conditional-mixin-0.6.4.jar` | `conditional-mixin` | 0.6.4 | **本机原有** ·  |
| `mite-itf-reborn-17.3.5-mc1.6.4-MITE-20261212.jar` | `mite-itf-reborn` | 17.3.5 | **本机原有** · 核心 jar，取自上游 [ITF-Reborn 17.3.5](https://github.com/MinecraftIsTooEasy/ITF-Reborn/releases/tag/17.3.5) 官方发布物，字节可校验 |
| `[锈铁核心]rustedironcore-1.6.2.jar` | `rusted_iron_core` | 1.6.2 | **本机原有** ·  |
| `waila-2.0.8.jar` | `waila` | 2.0.8 | 信息显示核心，ITF 要求 >=2.0.8；是 3 个 mod 的宿主 |

### 独立功能 mod（53 个）

自带玩法或内容，装上直接生效。

| mod 文件 | mod id | 版本 | 说明 |
|---|---|---|---|
| `BetterTips-1.5.2.jar` | `better_tips` | 1.5.2 | 给 Waila/EMI 增强提示信息 |
| `BreadSkin-1.6.0.jar` | `bread_skin` | 1.6.0 | 改面包外观，独立 |
| `ExtraGui-1.3.9-build.2026091000.jar` | `extragui` | 1.3.9 | 扩展 GUI 按钮，独立 |
| `FreeCam-1.0.2.jar` | `freecam` | 1.0.2 | 自由相机，纯客户端独立功能 |
| `LanServerProperties-1.2.1.jar` | `lanserverproperties` | 1.2.1 | 局域网房名配置，需先装 BetterGameSetting |
| `LevelLimit-1.0.1.jar` | `lvllimit` | 1.0.1 | 等级上限，独立 |
| `MapWriter-Mini-Map-MITE-2.0.21.jar` | `map_writer` | 2.0.21 | 小地图，需先装 ForgeConfig（本机没有） |
| `NewMultimine-1.0.1.jar` | `multimine` | 1.0.1 | 连锁挖矿，独立 |
| `oh-my-commands-3.0.2.jar` | `ohmycommands` | 3.0.2 | 命令系统，独立 |
| `RWG-Come-Last-1.0.0.jar` | `rwgcomelast` | 1.0.0 | RWG 最后一个参数，独立 |
| `StartWithTorch-1.0.1.jar` | `start_with_torch` | 1.0.1 | 开局送火把，独立 |
| `StarterKit-1.0.4.jar` | `starter_kit` | 1.0.4 | 开局礼包，独立 |
| `[FPS显著提升]FPSPlus-Ver-B-LF-MITE.jar` | `fpsplus` | Ver-B-LF | FPS 增强，独立 |
| `[一键吃经验]QuickConsume-1.0.0.jar` | `quickconsume` | 1.0.0 | 一键吃经验，独立 |
| `[传送石碑]MITE-WaystonesFork-1.0.3.jar` | `waystones` | 1.0.3 | 传送石碑，MITE 适配版，独立 |
| `[信标增强]BeaconEnhancement-1.0.0.jar` | `beacon_enhancement` | 1.0.0 | 信标增强，独立 |
| `[内测]Wise Inventory-1.0.6.jar` | `wise_inventory` | 1.0.6 | 内测版智能背包，与 Backpack/simplebackpack 功能重叠 |
| `[去你丫的离线惩罚]SODisconnectPenalty.jar` | `sodp` | 1.0.0 | 服务端专用（server 环境），单机用不到 |
| `[容器预览]ContainerPreview-1.0.2.jar` | `containerpreview` | 1.0.2 | 容器预览，独立 |
| `[性能优化]performance_optimization-1.0.2.jar` | `performance_optimization` | 1.0.2 | 性能优化，独立 |
| `[按C大小变]PlayerSizeMod-0.0.4.jar` | `playersize` | 0.0.4 | 按 C 改变玩家大小，独立 |
| `[捕兽笼]mobcage-1.0.5.jar` | `mobcage` | 1.0.5 | 捕兽笼，独立 |
| `[掉落物清理][双端]MiteSweep-1.0(sweep指令).jar` | `mite-sweep` | 1.0-FML3.0.0 | 掉落物清理，双端 |
| `[方块选中框与实体碰撞箱]SelectionBox-1.1.1.jar` | `selection_box` | 1.1.1 | 显示碰撞箱，需先装 ModMenu |
| `[板条箱]Crate Mod-1.0.4.jar` | `cratemod` | 1.0.4 | 板条箱，独立 |
| `[模组更新检查]MITE-Mod-Updater-1.0.1.jar` | `mite-mod-updater` | 1.0.1 | 检查 mod 更新，纯辅助 |
| `[死后墓碑]Tombstone-1.0.2.jar` | `tomestone` | 1.0.2 | 死亡墓碑，独立 |
| `[火把箭矢]TorchArrow-1.0.0.jar` | `torcharrow` | 1.0.0 | 火把箭矢，独立 |
| `[火花]spark-mite-1.10.0.jar` | `spark` | 1.10.0 | 性能分析器（spark），排查卡顿用，独立 |
| `[玩家头像]player_head_hud-0.0.1.jar` | `player_head_hud` | 0.0.1 | HUD 显示玩家头像，独立 |
| `[玩家小人模型]Fancy-Toys-0.4.3.jar` | `fancy_toys` | 0.4.3 | 玩家小人模型，独立 |
| `[玩家救援]playerrevive-1.0.3.jar` | `playerrevive` | 1.0.3 | 玩家救援，独立 |
| `[社交信息]SocialInfo-1.0.0.jar` | `social_info` | 1.0.0 | 社交信息，需先装 BetterGameSetting |
| `[禁用全屏]NoFullScreen-1.0.1.jar` | `no-fullscreen` | 1.0.1 | 禁用全屏，独立 |
| `[筛子]sieve-1.0.4.jar` | `sieve` | 1.0.4 | 筛子，独立 |
| `[经验饰品]Exp-Baubles-1.1.0.jar` | `exp_baubles` | 1.1.0 | Baubles 经验饰品，需先装 Baubles |
| `LittleSkinLoader-1.3.0.jar` | `littleskin` | 1.3.0 | LittleSkin 皮肤加载，独立 |
| `[网络音乐机]netmusic-1.0.3.jar` | `netmusic` | 1.0.3 | 网络音乐机，独立 |
| `[羊毛机]WoolReaper-1.0.0.jar` | `woolreaper` | 1.0.0 | 羊毛机，独立 |
| `[群系传送门]biome_runestone-1.2.0.jar` | `biomerunestone` | 1.2.0 | 群系传送门，独立 |
| `[自动存档备份模组 fml3]AutoBackupClient-1.0.0.jar` | `autobuckupclient` | 1.0.0 | 自动存档备份，纯客户端 |
| `[自动钓鱼]auto-fishing-1.0.2.jar` | `auto-fishing` | 1.0.2 | 自动钓鱼，独立 |
| `[自定义世界]CustomWorld-1.0.jar` | `custom_world` | 1.0-FML3.0.0 | 自定义世界，独立 |
| `[自定义出生群系]SpawnBiomeSelector-1.0.0.jar` | `spawn_biome_selector` | 1.0.0 | 自定义出生群系，独立 |
| `[自定义生命值]HLEditor-1.1.2.jar` | `heal_editor` | 1.1.2 | 生命值编辑，独立 |
| `[附魔预测]MiteEnchantDivine-1.0.2 fml3.3.2.jar` | `mite-enchant-divine` | 1.0.2 | 附魔预测，独立 |
| `[鞘翅]Elytra-v1.0.1-FML3.0.0.jar` | `elytra` | 1.0.1 | 鞘翅，独立 |
| `[高亮挖掘提示]WailaHarvestability-1.2.1.jar` | `wailaharvestability` | 1.2.1 | Waila 挖掘高亮，需先装 Waila |
| `[黑曜石生成器]obsidian-generator-1.0.1.jar` | `obsidian_generator` | 1.0.1 | 黑曜石生成器，独立 |
| `[鼠标手势] _1.6.4_MITE__Mouse_Tweaks_2.3.4.jar` | `mod_mousetweaks` | 2.3.4 | 鼠标滚轮快速移动物品，独立 |
| `simplemusicplayer-1.0.0.jar` | `simplemusicplayer` | 1.0.0 | 简单音乐播放器，独立 |
| `team-1.1.1.jar` | `team` | 1.1.1 | 队伍系统，独立 |
| `[伤害显示]toro-health-2.0.9.jar` | `torohealth` | 2.0.9 | 生命机制，独立 |

### 新增的 15 个 mod（实测可用）

这一批原先在「未安装」名单里，因为与 ITF 有交叉或功能重叠被跳过。
装进实例后**连续实测一天，没有出现崩溃、卡死或存档异常**，所以正式纳入整合包。
（两个例外：副手是 2026-12-12 当天实测加入，当天多次启动正常，还没满一天；
暮色森林功能正常，但它踩过 `-Dmixin.debug.countInjections=true` 这个坑，见下「偶发闪退的三种成因」第 1 条。）
按键绑定与配置已随包带上（`options.txt` 新增 goki_stats / veinminer 两条按键）。

| mod 文件 | mod id | 版本 | 说明 |
|---|---|---|---|
| `AntiqueAtlas-4.4.4-beta1.jar` | `antiqueatlas` | 4.4.4-beta1 | 书籍式世界地图，可无限滚动缩放；与 MapWriter 小地图并存 |
| `backport-terrain-1.0.0.jar` | `bpt` | 1.0.0 | 把 1.7+ 的地形生成搬回 MITE |
| `[更好的地形.海陆变迁]BetterTerrain-0.1.0+FML3.2.0.jar` | `betterterrain` | 0.1.0+FML3.2.0 | 海陆变迁地形生成 |
| `[冒险地牢]roguelike_dungeons-1.0.7.jar` | `roguelike_dungeons` | 1.0.7 | 地牢生成，按群系出主题地牢 |
| `[战斗高塔]battle_towers-1.0.8.jar` | `battle_towers` | 1.0.8 | 战斗高塔，依赖 ManyLib >= 2.3.0 |
| `[天赋技能树]goki_stats-1.0.8.jar` | `goki_stats` | 1.0.8 | 天赋技能树，配置在 `config/GokiStats.json` + `config/gokistats/` |
| `[未来MITE]FutureMITE-1.1.2.jar` | `futuremite` | 1.1.2 | 把高版本客户端特性搬回 1.6.4（与 ITF 有类重叠，实测无冲突） |
| `modern-mite-3.8.4.jar` | `modernmite` | 3.8.4 | 修 MITE bug + 输入法屏蔽，H+C 打开配置 |
| `[秘银核心]MithrilCore-1.0.9.jar` | `mithrilcore` | 1.0.9 | 磷光光照引擎 + 代码优化，依赖 ManyLib >= 2.2.0 |
| `[潜影盒]ShulkerBox-1.1.3.jar` | `shulkerbox` | 1.1.3 | 潜影盒，方块/物品 ID 见 `config/mite-shulkerbox.json` |
| `[纳戒]StorageRing-1.0.4.jar` | `storagering` | 1.0.4 | 纳戒存储，依赖 conditional-mixin + ManyLib |
| `[隐藏职业]NoMoreSkill-1.0.1.jar` | `nomoreskill` | 1.0.1 | 隐藏职业，纯客户端 |
| `veinminer-1.0.3.jar` | `veinminer` | 1.0.3 | 连锁挖矿，与 NewMultimine 并存；配置在 `config/veinminer.json` + `config/veinminer/` |
| `[副手]offhand-3.1.0.jar` | `offhand` | 3.1.0 | 副手功能（副手持物、双持挖掘）；与 Baubles 饰品栏争背包格位；配置在 `config/Offhand.json` |
| `[暮色森林]TwilightForest-MITE-1.0.0.jar` | `twilightforest` | 1.0.0+tf.2.3.8 | MITE 定制版暮色森林，依赖 rusted_iron_core >= 1.5.7；配置在 `config/twilightforest.json`；**别给 JVM 加 `-Dmixin.debug.countInjections=true`**，加了会崩在启动阶段，详见下「偶发闪退的三种成因」第 1 条 |

> 这批 mod 的世界生成类（`bpt` / `betterterrain` / `roguelike_dungeons` / `battle_towers`）
> 会改地形。**已经生成的老世界不会追溯改写**，只有新开的区块会带上它们的地形；
> 装了之后再删掉某个 mod，旧世界里可能残留它的方块和物品（会变成未知方块），想干净回退请重开世界。

### 再新增的 14 个 mod（2026-12-13 实测）

从 R196 可用目录里补装的第二批。这一批**实测全部可跑**：启动正常、进游戏正常、
用刀杀动物不再闪退，种菜触发成就判定也不再报错。

| mod 文件 | mod id | 版本 | 说明 |
|---|---|---|---|
| `InfernalMobs-1.6.6-beta2.jar` | `infernalmobs` | 1.6.6-beta2 | 精英 / 地狱怪变体，会额外掉装备；配置 `config/InfernalMobs.cfg` |
| `MiTE-Atmos [1.0.0].jar` | `miteatmos` | 1.0.0 | MAtmos 的移植（材质与光影）；macOS 上 OpenGL 只有 2.1，实际观感有限 |
| `PogWorld-1.1.0.jar` | `pogworld` | 1.1.0 | 结构生成参数微调。**本机是补丁版**：16→15 个 mixin（摘掉与 `FutureMITE` 抢同一个 `@Redirect` 调用点的村庄 mixin），详见 README-mods.md 第十一节 |
| `[MrCrayfish的家具]MrCrayfishFurniture-1.0.0.jar` | `cfm` | 1.0.0 | 可交互家具（柜子、工作台、画布等）；依赖含水方块 >= 1.0.0 |
| `[一键home]fml3.4.2AutoHome-1.0.1.jar` | `autohome` | 1.0.1 | 按键静默发 `/home` / `/back`；配置 `config/autohome.cfg` |
| `[农夫乐事]farmers-delight-1.0.1.jar` | `farmersdelight` | 1.0.1 | 作物 / 烹饪 / 村庄农田。**本机是补丁版**：重编 2 个类修掉「用刀杀任何动物必崩」，详见 README-mods.md 第十一节；依赖含水方块 1.0.1 |
| `[初始建筑]fangzi-1.0.0.jar` | `fangzi` | 1.0.0 | 建筑 mod：`export` 打包建筑 / `spawn_Building` 一次性生成 |
| `[可以坐]SitMod-1.0.1.jar` | `sit-mod` | 1.0.1 | 右键楼梯或台阶坐下 |
| `[符文门寻路]MiteRuneJourney-0.1.0.jar` | `mite-rune-journey` | 0.1.0 | 符文门寻路罗盘：查询结构坐标并反推符文门四角摆法；配置 `config/mite-rune-journey/`；源码在独立仓库 `mod-src/mite-rune-journey/` |
| `[火烤兼容]MiteGrillCompat-1.0.0.jar` | `mite-grill-compat` | 1.0.0 | 给「有熔炉产物、但没做 MITE 生↔熟配对」的食物补上火烤配对，让它们能用羊毛烤肉法烤熟（农夫乐事培根等）；配置 `config/mite-grill-compat/`；源码在独立仓库 `mod-src/mite-grill-compat/` |
| `[配方禁用]MiteRecipeBan-1.0.0.jar` | `mite-recipe-ban` | 1.0.0 | 让农夫乐事面团不再有熔炼产出（保留切意面与做饺子），MITE 原生面团火烤出面包的正路不变；在熔炉表写入层拦截，规则可配置可关；配置 `config/mite-recipe-ban/`；源码在独立仓库 `mod-src/mite-recipe-ban/` |
| `[含水方块]waterlogged-blocks-1.0.1.jar` | `waterlogged_blocks` | 1.0.1 | 高版本的含水方块行为；是 CFM 与农夫乐事的前置 |
| `[搬运]carryon-1.0.7.jar` | `carryon` | 1.0.7 | 搬运方块实体与生物 |
| `[游戏规则配置]GameRuleConfig-1.1.0+FML3.2.2-Universal.jar` | `gamerule_config` | 1.1.0 | 游戏规则配置界面；配置 `config/GameRules.json` |
| `[物品物理掉落轻量版ItemPhysic-1.0.0.jar` | `itemphysic` | 1.0.0 | 物品掉落物理（轻量版），纯表现层 |
| `[盲盒]BlindBox-1.0.0.jar` | `blindbox` | 1.0.0 | 盲盒物品；配置 `config/BlindBox.cfg` |

> **装过又卸掉的：`pog-loot`（PogLoot）。** 它出厂就把「超级时运」「动物/怪物/沙砾掉落概率最大化」
> 全部开着，玩着很爽但破坏平衡太狠（所有东西必掉、撸沙砾必出物品、动物固定掉 3 个），
> 已从整合包移除。jar 留在 `mods-disabled/` 备用。

> **同样已移除：`randomqualitycrafting`（合成随机品质）。** 它会让「右键切换符文石合成」功能失效，
> 已从 `mods/` 移除，jar 留在 `mods-disabled/` 备用；空出的名额由 `mite-rune-journey` 补上；此后又新增自研 `mite-recipe-ban`（禁农夫乐事面团的熔炼产出），当前 mod 总数为 103。

> **同样已移除：`BetterGrassAndLeaves`（更好的草与树叶）。** 已从 `mods/` 移除，jar 留在 `mods-disabled/` 备用。

> **两个补丁 jar 是本机改过的第三方 mod**，不是上游原版：
> `farmersdelight` 重编了 2 个类（`FutureMITEEntityLootCompat` / `FutureMITEAdvancementCompat`），
> 另外把 `FDEntityDrops$1` 的掉落判定从 `ItemKnife` 放宽到 `ItemDagger`（让 MITE 匕首也按小刀掉落火腿），
> 并移除了农夫乐事自带的 8 个刀类合成配方（避免与 MITE 匕首/小刀合成表冲突）；
> `pogworld` 只改了 `pogworld.mixins.json`。根因、验证方式与回退命令见
> [README-mods.md 第十一节](README-mods.md)。**上游至今没有修好的发布版**。

### 再补装：地精多 home 传送（2026-12-14）

`autohome` 只负责把按键转成聊天命令，真正提供 `/home` 的是这个服务端实现，两个一起装才有效。

| mod 文件 | mod id | 版本 | 说明 |
|---|---|---|---|
| `[地精多home传送]MITETPA-3.1.2+FML3.1.0-Universial.jar` | `mite_tpa` | 3.1.2 | 多命名 home：`/sethome <名字>` / `/home <名字>` / `/listhome` / `/delhome <名字>`，另有 `/back` `/setback` `/tpa`；player 级权限，单人 / 局域网直接可用。按作者说明，装 3.1.2 前必须先删 3.1.1 |

> 首次使用先 `/sethome`（默认 home 名为 `default`）。`autohome` 的默认键位是 `-` → `/back`、`=` → `/home`，
> 想改去「选项 → 控制」，或改 `config/autohome.cfg`（改前退出游戏）。

## 未安装的 mod（11 个）

来自同一个整合包。此前跳过的 26 个里，上一节那 15 个已实测可用并装上，剩下的仍然跳过。
（第二批的 15 个见上一节；完整评估见 [README-mods.md](README-mods.md)。）
R196 可用 mod 目录里其余候选（76 个 id）的完整评估见 [README-mods.md](README-mods.md)。

| mod 文件 | 判定 | 跳过原因 |
|---|---|---|
| `341dev.jar` | C | FishModLoader 作者的开发调试 mod（改写 DevMinecraft），非玩家日常用 |
| `ShadersModCore-dev-build.202610062008-v2.4.1.jar` | C | 光影核心，与 ITF 撞 7 个类；macOS OpenGL 走 Apple 转译层，着色器大概率不生效（实测客户端能起，但光影包要 GLSL 3.30，本机只有 2.1，见下「偶发闪退」） |
| `[内测][多态合成]polymorph-1.0.0.jar` | B | 内测版多态合成，ITF 内部类无交集但建议单独测 |
| `[前置]conditional-mixin-0.6.4.jar` | A | 本机已有 0.6.4 同版本，沿用本机的 |
| `[喜报]xibao-mite-1.0.3.jar` | A | **平台不支持** · OSChecker 只识别 Windows (WIN_X64/WIN_X32)，macOS 上抛 AssertionError「喜报模组不支持该设备」直接阻断启动 |
| `[很多库]ManyLib-2.3.1.jar` | A | 本机已有 2.3.1 同版本，沿用本机的 |
| `[投影生存版]Schematica_survival-0.3.7.jar` | A | 投影类，进世界行为复杂，与 ITF 交叉，建议单独测 |
| `[拼音库]PinIn-Lib-1.6.0.jar` | A | 本机已有 1.6.0 同版本，沿用本机的 |
| `[背包]Backpack-1.2.1.jar` | B | 背包 + Baubles 槽位，与 simplebackpack 重复；声明 breaks baubles<1.1.2 |
| `[钕 优化模组]Neodymium-1.1.1.jar` | C | **实测在本机自我禁用，装与不装完全无差别**。它重写区块渲染要用 GLSL 3.30 的自定义着色器，而 macOS 上 LWJGL2 只能拿到 OpenGL 2.1 兼容上下文（崩溃报告的 System Details 里写着 `OpenGL: Apple M4 GL version 2.1`），模组自己会打印 `Critical: OpenGL 3.3 is not supported.` 和 `Critical: Neodymium has been disabled due to a critical incompatibility.`，渲染器根本不会创建 |
| `[锈铁核心]rustedironcore-1.5.9.jar` | D | 与本机 `rusted_iron_core` 1.6.2 同 id。整包对它的版本要求最高仅 `>=1.5.7`，本机 1.6.2 已全部满足，删掉这份即可，**无需升级** |

判定含义：**A** 直接可用 · **B** 有前提/有交叉 · **C** 不建议 · **D** 冲突或平台不支持 · **—** 本机已有，无需重复安装。

> 本表记录的是原整合包里的喜报 1.0.3；R196 目录里的 1.0.1 没有 OSChecker 断言，
> 判定见 [README-mods.md](README-mods.md)，两个版本不要混为一谈。

### 跳过时特别要记住的两条

**`rusted_iron_core` 只能留一个。** 整合包给的 1.5.9 与本机原有的 1.5.8 是同一个 mod id，
同时放会导致加载器重复注册崩溃。整包 43 条对它的版本要求最高只到 `>=1.5.7`，本机的 1.5.8
已经全部满足 —— 所以**保留 1.5.8、删掉整合包那份**，不用升级。

**别动 Baubles 和 Waila 的版本。** ITF 内置了 `breaks` 规则：`baubles<1.1.1` 和
`waila<2.0.8` 不能共存。当前是 Baubles 1.1.3 和 Waila 2.0.8，正好卡在及格线上。

## HUD 微调（饱和度条与 ITF 水分条重叠）

ITF-Reborn 的水分条固定画在屏幕右下角 `高度-48`（10 个水滴），BreadSkin 的饱和度条
画在 `高度-49`，两者**同一行**，水滴滴在面包图标上（见主 README 的实机截图右下角）。

`config/BreadSkin.json` 里的 **`饱和度的显示高度`** 已从 `0` 改成 `1`：饱和度条整体上移
10px，行位置从 `高度-49` 变成 `高度-59`；两行图标高 9px，行位置相差 11px，中间留出约 2px
空隙，不再重叠。潜水时才出现的氧气泡行会跟着一起上移到 `高度-69`，与饱和度条仍差 10px，
不会撞上。

> 该值也可以在游戏内改：`模组菜单（ModMenu）→ 模组列表 → BreadSkin → 配置 → 饱和度`，
> `类苹果皮模式` 开启时本项无效。
> 已经被 ITF 占用右侧那行的 `高度-48` 无法用配置改；要挪水分条只能自己写 mixin 改 ITF 的
> `GuiInGameDrawer.drawWater`。

## 已知无害的日志项

跑起来后日志里会看到这些，**都不是移植引入的问题**，不用管：

| 日志 | 来源 |
|---|---|
| `Missing resource: textures/blocks/biome_runestone_*.png` | biome_runestone 的资源叫 `_side`/`_top` 后缀，代码却按无后缀名查找 —— 上游 mod 自身的命名不匹配，只影响传送碑外观 |
| `Missing resource: textures/blocks/crops/minecraft:beetroot/*` | MITE 1.6.4 之后的原版作物贴图缺口 |
| `WailaHarvestability` 攻击生物时 NPE | 它没处理 `getBlockHit()` 返回 null（打实体时必然为 null），异常被捕获，战斗照常 |
| `Realms: Server not available!` | Mojang 官方 Realms 云服务下线所致，与 mod 无关 |
| `isItemStackEqual: subtypes are different...` | MITE 自身的物品比较警告 |
| `EMI ... Error reading config` | 首次运行配置文件尚不存在时的一次性报错，EMI 随后正常初始化 |

## 偶发闪退的三种成因（都不在本整合包的 mod 组合内）

2026-12-12 在 XMCL 实例里实测到的崩溃，逐条对应到具体成因：

**1. 暮色森林的 `FontRendererMixin` 注入失败 —— 崩在启动阶段，游戏根本起不来**

```
java.lang.RuntimeException: Mixin transformation of net.minecraft.FontRenderer failed
Caused by: InvalidInjectionException: Injection validation failed: Callback method
  tf$clampIndexWidth(Ljava/lang/String;ILcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)I
  in twilightforest.client.mixins.json:FontRendererMixin expected 1 invocation(s) but 0 succeeded.
```

暮色森林的 `FontRendererMixin` 是 `require=0` 的可选注入；一旦 JVM 带上
`-Dmixin.debug.countInjections=true`，Mixin 就会把「找不到注入点」从警告升级成致命错误——
这正是 2026-12-12 17:02:29 那次崩溃的直接原因。该开关当天 **17:56** 才从
`launch-mite.sh` 移除（提交 `ce7e5da`），而当天上午 09:30 的 `hs_err_pid27939.log`
命令行里还明明白白带着它。崩溃报告在 `crash-reports/crash-2026-12-12_17.02.29-client.txt`，
`Description: Initializing game`。

当天装暮色森林的 6 次启动里崩了 1 次，其余 5 次都正常进游戏；调试开关移除后未再复现。
**暮色森林现在随整合包一起分发。** 万一再遇到「游戏起不来」，先删掉 `mods/` 里那个
暮色森林 jar 即可绕过，存档不受影响。

至于为什么会「找不到注入点」：暮色森林包的是 `FontRenderer.getCharWidth`，
而「更好的游戏设置」用 `@Overwrite` 覆盖了同一个方法——**这一层是推测，日志里没有直接证据**。

**2. 光影核心：着色器链接失败 —— 光影包一加载就崩**

装 ShadersModCore 的那次（2026-12-12 18:35），客户端本身能起来、在单人世界里正常玩了
约 4 分钟才由玩家正常退出，**没有生成崩溃报告**。但关服时它把真实能力打印了出来：

```
OpenGL 2.0 = Y    2.1 = Y    3.0 = N    3.2 = N
Program gbuffers_basic loaded
Info log: /shaders/gbuffers_textured.vsh,/shaders/gbuffers_textured.fsh
Validation Failed: Link error: Program is not successfully linked.
[ERROR]: Failed to load shaders
```

也就是说 **本机只有 OpenGL 2.1，3.0 及以上没有**，需要 3.x 能力的着色器直接链接失败。
「能用」的光影包是那些退回到 2.1 兼容路径的，「一开就崩」的是那些要求 3.0+ 的。
macOS 上不要装光影核心。

**3. JVM 级 SIGSEGV —— 两种签名，都不是 Minecraft 崩溃报告**

特征是 `crash-reports/` 里没有东西，只在实例根目录留下 `hs_err_pid*.log`：

```
# (a) 09:30 那次：崩在 AppKit 线程的鼠标追踪区
# Current thread ... JavaThread "AppKit Thread"
C  [AppKit+0x8c906c] __58-[_NSTrackingAreaAKManager _activeTrackingAreasNeedUpdate]_block_invoke+0x13c

# (b) 07-07 那次：崩在 Apple 的 GL 转译层创建 GL 资源时（主线程）
# Problematic frame:
# C  [AppleMetalOpenGLRenderer+0x17602]  GLRResourceList::addResource(GLRResource*)+0x30
```

(a) 是 LWJGL2 的 macOS 原生层问题，跟 mod 无关；(b) 是 Apple 的 OpenGL 转译层在创建
GL 资源时崩，属于 macOS 跑老 OpenGL 的固有问题，两者都不影响存档，碰到就重启。

## Git 版本管理

本目录已纳入 git，只跟踪环境配置与 mod 组合：

**纳入**：`launch-*.sh`、`mods/`、`config/`、`options.txt`、`client.properties`、
`versions/*.json`、`save-tools/`、`resourcepacks/`、`MITE/world_seeds.txt`

**排除**（见 `.gitignore`）：

| 类别 | 内容 |
|---|---|
| 运行时产物 | `logs/` `crash-reports/` `*.log` `.fml/`（remap 缓存） |
| 存档与玩家数据 | `MITE/saves/` `MITE/stats/` —— 由 save-tools 同步到独立仓库，不重复入历史 |
| 可重新下载的大文件 | `assets/`（149MB）`libraries/`（45MB）`runtime/`（254MB） |
| 废弃实验残留 | `font-backup/` |
| 二进制 | `versions/` 下的 jar 与 dylib natives |
| ITF 运行时导出 | `MITE/reference/` —— ITF 按当前 mod 组合重新生成的代理数据 |
| 各 mod 缓存 | `saves/`（MapWriter 小地图世界缓存）`config/spark/tmp*` |
| 个人凭证 | `config/netmusic-player-vip-cookies.json` —— 填入的是网易云/QQ 音乐 cookie |

```bash
git log --oneline        # 查看历史
git status               # 查看未提交变更

# 回滚到移植 mod 之前的状态
git reset --hard ec2b39e
```

> **注意**：存档不归 git 管。装了这些 mod 之后世界已被写入，
> 之后再删某个 mod，同一个世界里可能残留它生成的方块和物品（会变成未知方块）。
> 想干净回退，重开一个世界。

## 启动参数调整

`launch-mite.sh` 里 `ReservedCodeCacheSize` 256m→384m、`MaxMetaspaceSize` 512m→768m。
原值是按 5 个 mod 测的，mod 数量到 82 时可能触发 CodeCache 满导致降级 JIT（越玩越卡），
或元空间 GC 频繁扫类。堆仍是 4G 上限，内存总占用不变。

```bash
# 想还原成原值
git checkout ec2b39e -- launch-mite.sh
```
