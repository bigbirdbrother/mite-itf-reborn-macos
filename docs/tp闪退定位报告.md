# `/tp` 传送导致游戏闪退定位报告

> 排查范围：MITE 1.6.4 R196 + ITF-Reborn 17.3.5（XMCL 实例 `MITE-ITF-Reborn-17.3.4`）。
> 排查方式：全程只读，仅分析 `crash-reports/`、`logs/` 及 mod jar 字节码；未修改代码、配置或存档。

## 一、结论摘要

**直接崩溃点**：`[死后墓碑]Tombstone-1.0.2.jar` 的 mixin
`com.github.FlyBird.Tombstone.mixins.InventoryPlayerMixin`
用 `@Overwrite` 改写了 `net.minecraft.InventoryPlayer.dropAllItems()`。
该方法在玩家死亡位置放置墓碑方块，然后取该位置的 `TileEntityTome` 并把背包物品塞进去；
**没有检查 `setBlock` 是否成功，也没有检查取到的 `entityTome` 是否为 `null`**。

**触发条件**：`/tp` 把玩家传送到 Y 轴世界高度之外（本次为 `y = -5695.5`）。
MITE/原版逻辑在 `posY < -64` 时调用 `kill()`，`DamageSource.outOfWorld` 被标记为
`setDamageAllowedInCreativeMode()`，因此**创造模式也会被虚空伤害杀死**；
死亡后 `ServerPlayer.onDeath()` 调用 `dropAllItems()`，墓碑在 `y + 1 = -5695` 放置方块失败，
`getBlockTileEntity()` 返回 `null`，第一次遇到非空物品即抛出 `NullPointerException`，
异常在服务端 tick 线程中未被捕获，被包装为 `ReportedException: Ticking player`，
内置服务器崩溃退出，客户端随之闪退。

**结论**：根因在整合包内第三方 mod **Tombstone 1.0.2**（需要改，改 mod 侧 / 整合包侧），
不是原版或 MITE 自身逻辑缺陷，也**不是 `mite-ai-assistant`**（本次崩溃会话根本没有加载该 mod，
日志中也没有任何 `libmiteime.dylib` / IME 记录）。

---

## 二、证据来源说明

本次实际发生崩溃的游玩目录是 XMCL 实例：

- 实例根目录：`/Users/bigbirdbrother/Game/mc/instances/MITE-ITF-Reborn-17.3.4`
- 崩溃报告：`crash-reports/crash-2026-12-19_16.43.10-server.txt`
- 崩溃会话日志：`logs/2026-12-19-1.log.gz`（16:33:33 启动 → 16:43:10 崩溃）
- 崩溃后对照会话日志：`logs/2026-12-19-2.log.gz`（16:45 启动 → 17:03，期间多次 `/tp` 未崩溃）

> 注意：仓库 `/Users/bigbirdbrother/Game/mite-itf/crash-reports/` 下只有 2026-12-08 的两份旧崩溃
> （`PlayerInstance.removePlayer` 越界、`ChunkProviderServer.unloadQueuedChunks` 并发修改），
> 仓库 `logs/latest.log` 是 12-18 的会话；**它们都不是本次 `/tp` 闪退**。

---

## 三、现象与复现条件

### 现象

创造模式下在聊天框执行 `/tp`（目标坐标 Y 为负数且远低于世界底部），命令提示传送成功，
随后玩家受到 `outOfWorld` 伤害并死亡，游戏立即闪退，留下 `Ticking player` 服务端崩溃报告。

### 复现条件

1. 已加载 `[死后墓碑]Tombstone-1.0.2.jar`（实例与仓库 `mods/` 中的 jar SHA-1 一致：
   `05faa7384b68b91d057e5f10e996e61461d8830d`）；
2. 玩家背包内有至少一件非空物品（创造模式一般满足）；
3. `keepInventory` 游戏规则为默认 `false`；
4. 执行 `/tp` 把玩家传送到 Y 轴越界坐标：`floor(y) + 1` 不在 `0..255` 内，
   即 **`y < -1` 或 `y >= 255`**（本次为 `y = -5695.5`）；
5. 玩家在虚空（`posY < -64`）被 `outOfWorld` 伤害击杀（创造模式同样会死）。

### 已验证的对照

- 本次崩溃会话：`16:43:09` 传送到 `9248.5, -5695.5, 70.5` → 死亡 → 崩溃。
- 崩溃后重启的会话（`2026-12-19-2.log.gz`）中：
  - `16:46:25` 传送到 `9248.5, 99.5, 5696.5`（Y 正常）→ 正常，无崩溃；
  - `16:47:37` 传送到 `9248.5, 99.5, -5695.5`（Z 为 -5695.5，Y 正常）→ 正常，无崩溃；
  - `16:56:58` 传送到 `-11567.5, 99.5, 9552.5`（X 为 -11567.5，Y 正常）→ 正常，无崩溃。

说明问题不在 X/Z 或区块边界，而在 **Y 越界后死亡时的墓碑掉落逻辑**。

---

## 四、关键日志与堆栈原文

### 1. 崩溃会话日志（`logs/2026-12-19-1.log.gz`）

```text
[16:43:09] [Server thread/INFO]: [DeepInJack: 将 DeepInJack 传送到 9248.5，-5695.5，70.5]
[16:43:09] [Server thread/INFO]: DeepInJack (id=340) hit by outOfWorld taking 4.0 raw damage vs 0.0 protection, resulting in a loss of 4.0 health: 6.0->2.0
```

```text
[16:43:10] [Server thread/INFO]: DeepInJack 掉出了这个世界
[16:43:10] [Server thread/ERROR]: Encountered an unexpected exception ReportedException
net.minecraft.ReportedException: Ticking player
	at net.minecraft.NetworkListenThread.networkTick(SourceFile:50) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.IntegratedServerListenThread.networkTick(SourceFile:84) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.server.MinecraftServer.updateTimeLightAndEntities(MinecraftServer.java:928) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.server.MinecraftServer.tick(MinecraftServer.java:747) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.IntegratedServer.tick(IntegratedServer.java:155) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.server.MinecraftServer.run(MinecraftServer.java:623) [mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.ThreadMinecraftServer.run(SourceFile:583) [mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
Caused by: java.lang.NullPointerException: Cannot invoke "com.github.FlyBird.Tombstone.TileEntityTome.setInventorySlotContents(int, net.minecraft.ItemStack)" because "entityTome" is null
	at net.minecraft.InventoryPlayer.dropAllItems(InventoryPlayer.java:4436) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.ServerPlayer.onDeath(EntityPlayerMP.java:1500) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.EntityLivingBase.attackEntityFrom(EntityLivingBase.java:1762) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.EntityPlayer.attackEntityFrom(EntityPlayer.java:2363) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.ServerPlayer.attackEntityFrom(EntityPlayerMP.java:1643) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.EntityLivingBase.kill(EntityLivingBase.java:2884) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.Entity.onEntityUpdate(Entity.java:916) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.EntityLivingBase.onEntityUpdate(EntityLivingBase.java:285) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.Entity.onUpdate(Entity.java:697) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.EntityLivingBase.onUpdate(EntityLivingBase.java:3562) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.EntityPlayer.onUpdate(EntityPlayer.java:1177) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.ServerPlayer.onUpdateEntity(EntityPlayerMP.java:1411) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.NetServerHandler.handleFlying(NetServerHandler.java:279) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.Packet10Flying.processPacket(SourceFile:136) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.MemoryConnection.processReadPackets(MemoryConnection.java:85) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.NetServerHandler.networkTick(NetServerHandler.java:72) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	at net.minecraft.NetworkListenThread.networkTick(SourceFile:37) ~[mite-client-1.6.4-MITE.jar-3.4.4.jar:?]
	... 6 more
[16:43:10] [Server thread/ERROR]: This crash report has been saved to: /Users/bigbirdbrother/Game/mc/instances/MITE-ITF-Reborn-17.3.4/crash-reports/crash-2026-12-19_16.43.10-server.txt
```

```text
[16:43:10] [Minecraft main thread/INFO]: #@!@# Game crashed! Crash report saved to: #@!@# /Users/bigbirdbrother/Game/mc/instances/MITE-ITF-Reborn-17.3.4/crash-reports/crash-2026-12-19_16.43.10-server.txt
```

### 2. 崩溃报告（`crash-reports/crash-2026-12-19_16.43.10-server.txt`）

```text
---- Minecraft Crash Report ----
// Sorry :(

Time: 12/19/26, 4:43 PM
MITE Release: 1.6.4 R196

Description: Ticking player

java.lang.NullPointerException: Cannot invoke "com.github.FlyBird.Tombstone.TileEntityTome.setInventorySlotContents(int, net.minecraft.ItemStack)" because "entityTome" is null
	at net.minecraft.InventoryPlayer.dropAllItems(InventoryPlayer.java:4436)
	at net.minecraft.ServerPlayer.onDeath(EntityPlayerMP.java:1500)
	at net.minecraft.EntityLivingBase.attackEntityFrom(EntityLivingBase.java:1762)
	at net.minecraft.EntityPlayer.attackEntityFrom(EntityPlayer.java:2363)
	at net.minecraft.ServerPlayer.attackEntityFrom(EntityPlayerMP.java:1643)
	at net.minecraft.EntityLivingBase.kill(EntityLivingBase.java:2884)
	at net.minecraft.Entity.onEntityUpdate(Entity.java:916)
	...
```

崩溃报告中记录玩家位置：

```text
	Entity Name: DeepInJack
	Entity's Exact location: 9248.50, -256.62, 70.50
	Entity's Block location: World: (9248,-257,70), Chunk: (at 0,-17,6 in 578,4; ...)
	Player Count: 1 / 8; [ServerPlayer['DeepInJack'/340, l='新的世界', x=9248.50, y=-256.62, z=70.50]]
```

> `y = -256.62` 是报告生成时玩家继续下落后所在高度；传送目标为 `-5695.5`，
> 两者都在 `-64` 以下，`Entity.onEntityUpdate` 的 `posY < -64.0` 判定成立。

### 3. 崩溃后对照会话（`logs/2026-12-19-2.log.gz`）

```text
[16:46:25] [Server thread/INFO]: [DeepInJack: 将 DeepInJack 传送到 9248.5，99.5，5696.5]
[16:47:37] [Server thread/INFO]: [DeepInJack: 将 DeepInJack 传送到 9248.5，99.5，-5695.5]
[16:56:58] [Server thread/INFO]: [DeepInJack: 将 DeepInJack 传送到 -11567.5，99.5，9552.5]
```

三次传送均未出现 `outOfWorld` 伤害或崩溃，进一步确认触发点是 **Y 越界**，而非 X/Z 或区块边界。

---

## 五、崩溃点分析

### 1. 完整触发链

```text
/tp 命令
  → ServerPlayer.setPositionAndUpdate(9248.5, -5695.5, 70.5)
  → 玩家 posY = -5695.5（低于 -64）
  → Entity.onEntityUpdate(): posY < -64.0 → kill()
  → EntityLivingBase.kill(): attackEntityFrom(new Damage(DamageSource.outOfWorld, 4.0F))
  → EntityPlayer.attackEntityFrom():
        if (capabilities.disableDamage && !damage.canHarmInCreative()) return null;
        // outOfWorld 已 setDamageAllowedInCreativeMode()，canHarmInCreative() == true
        // 所以创造模式不能免疫，日志显示 6.0 → 2.0
  → 下一 tick 生命值归零 → ServerPlayer.onDeath()
  → 若 !keepInventory → InventoryPlayer.dropAllItems()
  → Tombstone 的 @Overwrite 实现：
        world.setBlock(x, y + 1, z, Blocks.tome.blockID)  // 忽略返回值
        TileEntityTome entityTome = (TileEntityTome) world.getBlockTileEntity(x, y + 1, z);
        // entityTome == null（y + 1 = -5695 越界）
        entityTome.setInventorySlotContents(i, stack)      // NullPointerException
  → 异常沿服务端 tick 向上抛出 → ReportedException: Ticking player
  → IntegratedServer 崩溃、保存 crash report、关闭游戏
```

### 2. 为什么 `entityTome` 是 `null`

- 玩家 `posY = -5695.5`，`Entity.getBlockPosY()` 使用 `MathHelper.floor_double` 得到 `-5696`；
- 墓碑放置位置为 `blockPosY + 1 = -5695`；
- `World.isWithinBlockBounds(x, y, z)` 要求 `0 <= y < 256`（且 x/z 在 ±30,000,000 内），
  因此 `World.setBlock(..., -5695, ...)` 直接返回 `false`；
- `World.getBlockTileEntity(x, y, z)` 开头判断 `y < 0 || y >= 256` 直接返回 `null`；
- Tombstone 的 `dropAllItems()` 对 `setBlock` 的返回值 `pop` 掉不管，对 `entityTome` 也没判空，
  遍历到第一个非空背包物品时调用 `setInventorySlotContents` 即抛出 NPE。

> 崩溃堆栈中的 `InventoryPlayer.java:4436` 是 mixin 合并后的源码行号，实际执行的是
> `[死后墓碑]Tombstone-1.0.2.jar` 中 `InventoryPlayerMixin.dropAllItems()` 的 `@Overwrite` 方法。

### 3. 为什么创造模式也会死亡

- `Entity.onEntityUpdate` 中 `posY < -64.0` 时调用 `kill()` 是原版 1.6.4 就有的虚空击杀逻辑；
- `DamageSource.outOfWorld` 在静态初始化时调用了 `setDamageAllowedInCreativeMode()`；
- `EntityPlayer.attackEntityFrom` 的创造模式免伤判断是
  `if (capabilities.disableDamage && !damage.canHarmInCreative()) return null;`，
  因此 `outOfWorld` 伤害会穿透创造模式；
- 日志 `hit by outOfWorld taking 4.0 raw damage ... 6.0->2.0` 直接证实了这一点。
  这不是 MITE 或整合包改坏的逻辑，而是原版行为。

### 4. `/tp` 命令来源与 Y 范围校验

- MITE 客户端 jar 中 `net.minecraft.CommandServerTp.processCommand` 本身只提示
  `Command 'tp' not available`；
- 实际可用的 `/tp` 由 `[惊奇指令]oh-my-commands-3.0.2.jar` 的
  `moddedmite.ohmycommands.mixins.command.commands.CommandServerTpMixin` 注入并 `cancel()` 后重写；
- 该实现解析坐标时：
  - X/Z：`CommandBase.func_110666_a(sender, pos, arg, -30000000, 30000000)`，有 ±30,000,000 校验；
  - Y：`CommandBase.func_110665_a(sender, posY, arg, 0, 0)`，`min == 0 && max == 0` 时
    **跳过范围校验**，与原版 1.6.4 的 `/tp` 行为一致。
- 所以 `/tp` 接受 `-5695.5` 属于预期行为，是本次崩溃的**触发器**，不是 NPE 的根因。

### 5. 已排除的干扰项

- **`mite-ai-assistant`**：实例 `mods/` 下没有 `[AI助手]MiteAIAssistant-*.jar`（当前实例共 101 个 jar）；
  崩溃会话 `2026-12-19-1.log.gz` 中 `miteime|mite-ai|AI助手` 匹配次数为 0，
  堆栈中也没有 `GuiChat` / `Minecraft.runTick` / `libmiteime.dylib` 相关帧。**与本次崩溃无关。**
- **MithrilCore / Phosphor 线程警告**：`16:43:09` 传送后出现
  `World is owned by 'Server thread' ... but was accessed from thread 'Minecraft main thread'`
  及 `limingzxc.mithrilcore.lighting.LightingEngine.acquireLock` 堆栈。这是客户端渲染线程访问光照引擎的
  软警告（Phosphor 提示未来版本可能硬崩），本次只打印 WARN，没有抛异常，**不是崩溃点**。
- **`getMaxDamage: item is not damageable, ...`**：崩溃前后大量 ERROR 日志是物品伤害值查询噪声，
  未导致异常，不是崩溃原因。
- **旧崩溃**：仓库 `crash-reports/` 的 12-08 崩溃、实例 `crash-reports/` 的 12-12 客户端崩溃
  （TwilightForest `FontRendererMixin` 注入失败）、12-13 服务端崩溃
  （FarmersDelight 引用 FutureMITE 的 `ItemShulkerShell` 类缺失）、以及 12-12 的
  `hs_err_pid27939.log`（`objc_msgSend` 原生崩溃）均与本次 `/tp` 闪退无关。

---

## 六、候选原因（按可能性排序）与验证方式

### 候选 1（最高，直接根因）：Tombstone 1.0.2 的 `dropAllItems` 空指针

- **对象**：`[死后墓碑]Tombstone-1.0.2.jar`
  → `com.github.FlyBird.Tombstone.mixins.InventoryPlayerMixin.dropAllItems()`（`@Overwrite`）。
- **问题**：未判断 `world.setBlock(...)` 是否成功，也未判断 `world.getBlockTileEntity(...)` 是否返回 `null`；
  当死亡位置 `y + 1` 越界（`y < -1` 或 `y >= 255`）时 `entityTome == null`，立即 NPE。
  另外若目标位置所在区块为空（`Chunk.isEmpty()`），`World.setBlock` 也会返回 `false` 并打印
  `setBlock: called for coords in empty chunk`，同样可能触发 NPE。
- **验证方式**：
  1. 临时把 `[死后墓碑]Tombstone-1.0.2.jar` 移出 `mods/`（或改后缀禁用），重启后执行同样的
     `/tp DeepInJack 9248.5 -5695.5 70.5`：预期玩家仍会死亡，但只按原版逻辑掉落物品，**不再崩溃**；
  2. 保留 Tombstone，执行 `/gamerule keepInventory true` 后再同样 `/tp`：因 `ServerPlayer.onDeath`
     跳过 `dropAllItems()`，预期**不崩溃**；
  3. 保留 Tombstone，把目标改到世界内（如 `y = 99.5`）再 `/tp`：预期正常死亡并生成墓碑，不崩溃
     （已由 `2026-12-19-2.log.gz` 的正常会话侧面验证）。
- **修复方向**：在 Tombstone 的 `dropAllItems()` 中判空：若 `setBlock` 失败或 `entityTome == null`，
  回退到原版掉落逻辑（`player.dropPlayerItemWithRandomChoice(stack, true)` 并清空槽位）或直接跳过墓碑；
  也可向 Tombstone 作者反馈并升级到修复版本。

### 候选 2（中，触发条件）：`oh-my-commands` 的 `/tp` 允许 Y 越界

- **对象**：`[惊奇指令]oh-my-commands-3.0.2.jar`
  → `moddedmite.ohmycommands.mixins.command.commands.CommandServerTpMixin`。
- **问题**：Y 坐标使用 `func_110665_a(..., 0, 0)`，不校验上下界，允许把玩家传到 `y < -1` 或 `y >= 255`；
  这是原版 1.6.4 行为，但会触发虚空死亡以及 Tombstone 的边界 NPE。
- **验证方式**：
  - `/tp` 到 `y = 99.5`（已记录）正常；`/tp` 到 `y = -5695.5` 崩溃（已记录）；
  - 可进一步测试 `/tp` 到 `y = 255.5` 或 `y = 300`：按 `floor(y)+1 >= 256` 推断同样会在死亡时触发 NPE；
  - 若要验证该 mod 是否提供 `/tp`：临时禁用 `oh-my-commands` 后 `/tp` 会退回 MITE 的
    `Command 'tp' not available`。
- **修复方向（可选加固）**：在 `oh-my-commands` 的 tp 逻辑中把 Y 钳制到有效建筑高度范围
  （如 `0..255`），或拒绝越界 Y。注意这只是防止触发，**不能替代 Tombstone 侧的判空修复**。

### 候选 3（低，原版/MITE 既有行为）：虚空击杀与创造模式不免伤

- **对象**：`net.minecraft.Entity.onEntityUpdate`（`posY < -64.0 → kill()`）、
  `net.minecraft.DamageSource.outOfWorld`（`setDamageAllowedInCreativeMode()`）、
  `net.minecraft.EntityPlayer.attackEntityFrom`（`disableDamage && !canHarmInCreative()` 判断）。
- **判断**：属于原版 1.6.4 设计，不是 bug；创造模式传送到世界底部以下必然死亡。
- **验证方式**：任意模式 `/tp` 到 `y < -64` 均会触发 `outOfWorld` 伤害/死亡（日志已证实）。
- **是否需要改**：不需要改原版/MITE。

### 候选 4（已排除）：`mite-ai-assistant`（`Minecraft.runTick` / `GuiChat` / `libmiteime.dylib`）

- **排除依据**：
  - 实例 `mods/` 中没有 `[AI助手]MiteAIAssistant-0.3.0.jar`（该 jar 只在仓库 `mods/` 中存在）；
  - 崩溃会话日志中无任何 IME / `mite-ai` 记录；
  - 崩溃堆栈完全落在原版/MITE 类与 Tombstone 类中，无 AI 助手相关帧；
  - 本次也不是原生崩溃（实例仅有一份 12-12 的旧 `hs_err_pid27939.log`，与 12-19 无关）。
- **验证方式**：无需再验证；如仍不放心，可在带 AI 助手的仓库环境复现时对比，但本次实例崩溃与其无关。

### 候选 5（已排除）：区块/实体边界、MithrilCore 线程警告、`getMaxDamage` 噪声

- **排除依据**：
  - 崩溃后对照会话中 `/tp` 到 `z = -5695.5`、`x = -11567.5` 均正常，说明 X/Z 远坐标和区块边界不是原因；
  - MithrilCore/Phosphor 线程警告只是 WARN，无异常抛出；
  - `getMaxDamage` 日志是 MITE 物品查询噪声。
- **验证方式**：禁用 MithrilCore 不影响本次堆栈；对照日志已足以排除。

---

## 七、最终结论：需不需要改、改哪一侧

1. **需要修复，改整合包/第三方 mod 侧，不改原版/MITE。**
   - 根因：`[死后墓碑]Tombstone-1.0.2.jar` 的 `InventoryPlayerMixin.dropAllItems()`
     缺少 `setBlock` 失败与 `entityTome == null` 的判空/兜底逻辑。
   - 触发：`/tp` 把玩家送到 Y 越界坐标（`y < -1` 或 `y >= 255`），
     玩家在虚空死亡后执行 `dropAllItems()`，墓碑方块无法在世界外生成，`TileEntityTome` 为 `null`。
2. **`mite-ai-assistant` 不需要改，也不是本次原因**（实例中未加载）。
3. **原版/MITE 的 `/tp`、虚空击杀、`outOfWorld` 穿透创造模式均不需要改**；`/tp` 的 Y 不设上下界
   是原版 1.6.4 既有行为，`oh-my-commands` 只是复刻了它。
4. **临时规避（不改代码/配置/存档）**：
   - 不要用 `/tp` 把目标传送到 `y < 0` 或 `y >= 255` 的坐标；
   - 若必须在世界外测试，可先 `/gamerule keepInventory true` 避免触发 `dropAllItems()`；
   - 或临时禁用/移除 `[死后墓碑]Tombstone-1.0.2.jar`。
5. **彻底修复建议**：
   - 给 Tombstone 的 `InventoryPlayerMixin.dropAllItems()` 增加判空与回退逻辑
     （`setBlock` 返回 false 或 `entityTome == null` 时退回原版掉落，不再直接调用 `setInventorySlotContents`）；
   - 可选：给 `oh-my-commands` 的 `/tp` 增加 Y 范围校验/钳制，避免其他玩家或命令误传送到世界外；
   - 可选：把该问题反馈给 Tombstone 作者，跟进修复版本。
