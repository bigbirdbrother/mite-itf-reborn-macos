# MITE 1.6.4 整合包 · AI 聊天机器人 + RAG 知识库 · 实现计划

> 状态：**Round 3 · 全部问题已闭合，P0 实施中**。
> 计划定稿：13 条问题全部有结论（见第 6 节）；命令执行能力**不做**（Q11）。
> 目标模组：`mite-ai-assistant`，显示名「AI 助手」，产物 `mods/[AI助手]MiteAIAssistant-<ver>.jar`。

---

## 1. 目标与范围

**要的东西**：在 MITE 1.6.4 整合包里，游戏内输入 `/ai <问题>`，用本机 Ollama 的
`qwen3:4b` 回答，答案回到聊天栏；后续接上 `MITF-Scrapy/output` 抓下来的 MITE 知识库，
让模型基于真实资料回答（配方、生物、机制），并在最后阶段支持"生成命令 → 用户确认 → 执行"。

**明确不做**（本轮/本阶段边界）：
- 不做服务端/多人联机版（纯客户端，单机整合包场景）。
- 不做游戏内脚本方案（实例里没有 OpenComputers / ComputerCraft / 任何 Lua 运行时，此路已封）。
- **不做命令执行能力**（Q11 已定：彻底不做。模型不会生成可执行命令，也不存在"审批执行"这套东西）。
- 不向公网发数据，只连 `127.0.0.1:11434`。

---

## 2. 已核实的事实（含对原任务书的三处纠正）

| # | 事实 | 依据 |
|---|---|---|
| F1 | **JDK 8 其实存在**：`1.8.0_472 (arm64) Zulu 8.90.0.19`，路径 `/Library/Java/JavaVirtualMachines/zulu-8.jdk` | `java_home -V` |
| F2 | **根本不需要 ForgeGradle / MCP**：本仓库已有可用的 MITE mod 构建链，`mod-src/littleskin/build.sh` 直接 `javac` 编译 + `jar` 打包 | 见该文件 |
| F3 | **运行时是 JRE 17**（`runtime/jre-17-x64/bin/java`），FishModLoader `v3.4.4`，不是 Java 8 运行时 | `launch-mite-x64.sh:14` |
| F4 | **编译 classpath 现成**：`.fml/remappedJars/1.6.4-MITE.jar-3.4.4.jar`（已 remap 成 `net.minecraft.*` 扁平类名，与运行时一致）+ `FishModLoader.jar` + `gson-2.10.1.jar` | 同上 + `libraries/` |
| F5 | **命令接入点存在**：FishModLoader 提供 `net.xiaoyu233.fml.reload.event.CommandRegisterEvent`（`register(ICommand)`）与 `HandleChatCommandEvent`（拿到原始 `/ai ...` 字符串、`ICommandSender`、`EntityPlayer`、`World`） | `javap` FishModLoader.jar |
| F6 | **聊天上屏 API**：`EntityClientPlayerMP.sendChatToPlayer(ChatMessageComponent)`；组件用 `ChatMessageComponent.createFromText(...).setColor(EnumChatFormatting.X)` | 字节码反查 + `mods/[模组更新检查]MITE-Mod-Updater-1.0.1.jar` 实证 |
| F7 | **异步 + 回主线程的成熟范式就在同实例里**：MITE-Mod-Updater 用 `MinecraftMixin` 注入 tick，`UpdateNotifier` 持 `ExecutorService` 跑 HTTP，tick 里出队再发聊天 | 反编译该类实证 |
| F8 | **Mixin 在 1.6.4-MITE 上可用**（spongepowered mixin + MixinExtras 都在 FishModLoader 里），`littleskin` 已用 | jar 内容 |
| F9 | **`qwen3:4b` 已装好**（2026-12-18 实测）：`2.497 GB`，Q4_K_M，4.0B 参数，`context_length = 262144`，能力 `completion / tools / thinking`；生成实测 **35.2 tok/s**（M 系列本机）。原 `llama3.3:latest` 确为 hy-mt3-1.8b 换 tag（1.8B 翻译模型），不能当对话模型 | `/api/tags`、`/api/show`、`/api/chat` 实测 |
| F10 | **`qwen3-embedding:0.6b` 已装好**（2026-12-18 实测）：`639 MB`，Q8_0，595.78M 参数，**embedding 维度 1024**，`context_length = 32768`，能力含 `embedding`；`/api/embed` 支持批量 `input: []`，返回**已 L2 归一化**（范数实测 1.0）的向量 | `/api/show`、`/api/embed` 实测 |
| F11 | **知识库规模**：`output/md` 下 248 个 `.md`，合计 **480,910 字节**（≈16 万汉字）。集中在 `物品方块/`(182)、`游戏设定/`(24)、`附魔魔咒/`(14)、`生物实体/`(14)、`BUFF-DEBUFF/`(7)；单文件最大 `recipes.md` 74KB、`changelog.md` 68KB | `find`/`du` |
| F12 | 16 万 token 级别远超实用上下文预算 → **必须检索，不能全量塞** | 由上推得 |
| F13 | **`think` 参数有坑**（Ollama 0.40.19 实测）：传 `"think": false` 时，qwen3 的推理过程**被塞进 `content`**（把答案污染成思考流水账）；不传或传 `true` 时，推理进 `thinking` 字段、`content` 干净 | 三次对比实测 |
| F14 | **向量检索小样本实测通过**：3 条问题对 3 条资料的 top-1 全中，且与次优有明显间隔（0.825 vs 0.355 / 0.705 vs 0.276 / 0.836 vs 0.397）；warm 单次 query 向量化约 16ms，3 条资料批量约 160ms | 实测脚本 |
| F15 | **下载阶段有卡点**：`ollama pull` 在「verifying sha256 digest」阶段可能长时间无进度，杀掉 CLI 重跑一次即可（成品不会重复下载） | 两次 pull 均复现 |

结论：原任务书里"环境缺口 = 没 JDK 8 / 得上 ForgeGradle 1.2 + MCP"**不成立**，
两个模型也已就位并实测可用。剩余风险集中在 ①1.6.4 老 API 的细节对齐 ②检索质量调优 ③长文本上屏体验。

---

## 3. 技术选型

### 3.1 构建链（沿用仓库既有范式，不引入 Gradle）
- 目录：`mod-src/mite-ai-assistant/src/main/java/...`、`src/main/resources/fml.mod.json`、
  `src/main/resources/mite-ai-assistant.mixins.json`。
- 构建脚本：仿 `mod-src/littleskin/build.sh` 写一份 `mod-src/mite-ai-assistant/build.sh`：
  `javac -cp 游戏remappedJar:FishModLoader.jar:gson.jar` → `jar` → 拷进 `mods/`。
- 不用 ForgeGradle/MCP：remapped jar 的类名和运行时一致，不需要 refmap，
  `-proc:none` 关注解处理器（与 littleskin 完全一致）。
- 依赖：`fml.mod.json` 声明 `id: "mite-ai-assistant"`、`name: "AI 助手"`、
  `depends.fishmodloader >= 3.0.0`、`environment: client`。
  JSON 用运行时已有的 gson，不额外打包库。

### 3.2 入口与命令（Q5 已定：CommandRegisterEvent）
- 入口：`implements net.fabricmc.api.ModInitializer`（FishModLoader 支持 Fabric 风格入口，littleskin 实证）。
- 命令：**用 `CommandRegisterEvent` 注册 `ICommand` 实现**（能进 `/help`、有标准 usage/权限描述）。
  若 P0 实测在单机 integrated server 下不生效，才回退到 `HandleChatCommandEvent`；
  回退只作为兜底，不作为并行方案。
- 命令形态：`/ai <问题>`、`/ai reset`（清会话记忆）、`/ai status`（连通性/模型/索引状态）。
- 触发方式：**只认 `/ai` 前缀**，不劫持普通聊天（Q9）。

### 3.3 HTTP 与 Ollama 调用（Q7 已定：直接做流式）
- `HttpURLConnection`（不引第三方 HTTP 库），`POST http://127.0.0.1:11434/api/chat`。
- **从 P0 起就按流式设计**：请求体固定 `"stream": true`，逐行读 JSONL，
  每行取 `message.content` 增量，`"done": true` 收尾。不做"先非流式、后补流式"的过渡阶段。
- 请求体：`model: "qwen3:4b"` / `messages[]` / `stream: true` / `options.num_ctx`（建议 8192）。
- **不传 `think` 字段**（Q12）：实测传 `false` 会把推理塞进 `content` 污染答案（F13），
  不传时 `content` 干净、推理走 `thinking` 字段。代码里只读 `message.content`，
  `thinking` 增量仅在 `/ai debug` 时计数展示。
- 流式期间 `content` 增量要等推理结束才开始到达（qwen3 先想后答），
  所以"首字延迟"实际等于推理耗时；这期间的观感由 3.5 的"思考中"状态兜住。
- 超时：连接 3s、读 300s（4B 模型冷启动要加载权重；流式中途卡住也要靠读超时收尾）。
- 错误一律翻译成人话回聊天栏：连不上 / 模型不存在（提示 `ollama pull`）/ 超时 / 流中断。

### 3.4 线程模型（关键，别把游戏卡住）
- 命令处理里**绝不做网络请求**。
- `SingleThreadExecutor` 跑检索 + HTTP 流式读；每读到一段增量就投进 `ConcurrentLinkedQueue`。
- `MinecraftMixin` 注入客户端 tick，每 tick 出队 → 按 3.5 的节流规则上屏。
- 与 MITE-Mod-Updater 的做法一致（F7），风险已实证为零。
- 同一时刻只允许一个在飞请求（排队或直接拒绝，防连点）；`/ai` 新请求来时直接中断上一条流。

### 3.5 输出形态（流式 + 聊天栏节流）
- 1.6.4 的聊天栏**不能原地更新一行**，所以"流式"落地为：按增量块逐条追加，
  而不是每个 token 一条。
- 节流规则：累积缓冲里新增 ≥ `renderMinChars`（默认 24）或遇到 `。！？；\n` 时，
  取一段发一条；避免刷屏又不至于等太久。
- 单条 ≤ ~180 字符；总条数上限 `renderMaxLines`（默认 12），超出后停止追加，
  结尾补一条 `(输出过长，已截断)`。
- 请求发出时先回一条 `⏳ 思考中…`（推理阶段 `content` 为空，必须有这个反馈）。
  若 `/ai debug`，在思考阶段按秒刷新一条 `思考中 Ns / N 字` 的计数提示。
- 答案结束后补一条带耗时与来源的行：`✓ 3.2s · 来源: 物品方块/xxx.md`（来源从 P2 起）。
- 不做 GUI 面板（Q6），只在聊天栏展示。

### 3.6 配置与语料目录（Q4 已定：外部可热替换）
- 配置根目录：`config/mite-ai-assistant/`
  - `config.json`：`baseUrl`、`model`、`embeddingModel`、`kbDir`、`indexFile`、`timeoutSec`、
    `maxHistoryTurns`、`topK`、`minScore`、`renderMinChars`、`renderMaxLines`、`debug`
  - `kb/`：语料 md（外部可热替换，直接放 `output/md` 的内容即可）
  - `index.bin`：由 `kb/` 生成的向量索引（可随时删掉重建）
- 语料**不进 jar、不进打包产物**：jar 只带代码与默认 `config.json`；
  `kb/` 与 `index.bin` 由用户/维护者放到实例的 config 目录。
- 热替换语义：本回合不监听文件变化；改完 `kb/` 后执行 `/ai reload` 重新建索引
  （或在启动时检测 `kb/` 内 md 的 mtime 与索引指纹不一致则提示重建）。
- 按仓库规则：仓库根 `config/` 是打包源，实例 `config/` 是游玩环境，两边同步并校验。

### 3.7 RAG 方案（已定：B · 向量检索）
| 方案 | 做法 | 状态 |
|---|---|---|
| A. 词法检索 | 按 md 小节切块 → 中文 bigram 倒排 + BM25 → top-K | 降级为**后续可选增强**，不作起步方案 |
| **B. 向量检索（已采用）** | 用 `qwen3-embedding:0.6b` 给语料块离线算向量 → 存本地索引 → 查询时算 1 次向量 → 余弦 top-K | **P2 起步方案** |
| C. 混合 | B 召回 top-50 → A/LLM 重排 top-5 | 后续可选增强 |

**B 方案的具体形态（尺寸已按实测校准）**
- embedding 端点：`POST http://127.0.0.1:11434/api/embed`，`model: "qwen3-embedding:0.6b"`，
  支持 `input: [文本数组]` 批量送入（建索引时按批 32~64 调，减少往返）。
- **维度 1024，返回已 L2 归一化**（F10 实测）→ 余弦相似度 = 直接点积，代码里不用再归一化。
- 切块：按 md 的 `##` 小节切，块 ≤ ~800 字，元数据带 `文件相对路径 + 小节标题`。
  248 个文件估 1500~2500 块。
- 索引体积：1024 维 × float32 = 每块 4KB，2000 块 ≈ **8 MB**（不是几十 MB），
  用自定义二进制格式（头 + 元数据段 + float32 向量段），`ByteBuffer` 直接读，
  不要写 JSON / 不要 base64。
- 索引里存一份块原文（480KB 原文，压缩后更小），这样运行期只依赖索引文件，
  不要求玩家机器上放着 `output/md`。
- 索引与语料都放在 `config/mite-ai-assistant/`（`kb/` + `index.bin`），见 3.6。
- 查询期：1 次 `/api/embed`（warm 约 16ms/条，F14）+ 纯 Java 点积 top-K，无 LLM 参与。
- 索引文件带指纹（embedding 模型名 + 维度 + 切块策略版本），不符则拒绝加载并提示重建。
- 若后续实测召回不足，再加 A（BM25）做混合：只增加一个倒排索引，不动现有链路。

### 3.8 会话记忆（Q8 已定：仅内存）
- 每玩家一个内存环形缓冲（最近 N 轮 user/assistant），单机场景一个玩家即够。
- `/ai reset` 清空；**不落盘**，退出游戏即丢。

---

## 4. 分阶段落地顺序

### P0 · 骨架 + 流式管道（喂假 token 也要能"流"起来）
1. 建 `mod-src/mite-ai-assistant` + `build.sh` + `fml.mod.json` + `mixins.json`；
2. 用 `CommandRegisterEvent` 注册 `/ai`，`/ai ping` → 固定字符串回聊天栏（不做网络）；
3. tick 队列 + 流式渲染器：`/ai demo` 用一条**内置假 token 流**（定时喂字符串）
   验证"增量追加 + 节流 + 条数上限截断"这套渲染逻辑；
4. 日志打印加载行、配置路径、索引路径。
- 验收：`/ai ping` 出字；`/ai demo` 能逐条滚动、不刷屏、不掉帧；日志无异常；退出正常。
- 为什么先做假流：流式是 Q7 定死的形态，渲染节流是最容易翻车的一环，
  先把它和网络解耦验证，P1 接真模型时就只剩 JSONL 解析。

**P0 实施结果（2026-12-18）**

代码与产物：
- `mod-src/mite-ai-assistant/`：`build.sh`、`fml.mod.json`、`mite-ai-assistant.mixins.json`
- 类：`AIAssistantMod`（入口）、`AiEvents`（接 `CommandRegisterEvent`）、`CommandAI`（`/ai ping`、`/ai demo`）、
  `AiConfig`（`config/mite-ai-assistant/config.json`）、`AiRuntime`（tick 出队）、
  `render/StreamRenderer`（纯逻辑节流）、`render/GameChatSink`、`demo/DemoStream`、`mixin/MinecraftMixin`
- 产物：`mods/[AI助手]MiteAIAssistant-0.1.0.jar`（18.5 KB，24 项）

已实测通过：
1. **渲染逻辑用例 13 项全 PASS**（`test/StreamRendererTest.java`，不依赖游戏）：
   节流门槛、句末提前吐、超长硬切 180 字、条数上限截断 + 提示行、finish 刷尾与 idle。
2. **mod 被加载器识别**：启动日志 `- mite-ai-assistant 0.1.0`、`Selecting config mite-ai-assistant.mixins.json`。
3. **mixin 成功注入**：`Mixing MinecraftMixin from mite-ai-assistant.mixins.json into net.minecraft.Minecraft`，
   全程无 `InvalidInjection` / mixin error。
4. **入口执行**：`[AI助手] AI 助手 0.1.0 已加载 | /ai ping、/ai demo`。
5. **命令注册在单机 integrated server 生效**（唯一的运行时未知项，已闭环）：
   进入世界瞬间日志 `[AI助手] /ai 命令已注册`（2026-12-18 19:03:34）。
6. **`/ai demo` 实机输出**：聊天栏逐条滚动，末尾为
   `…（输出过长，已截断）` + `✓ 演示结束 · 12 条 · 3.9s`。
7. **配置文件自动生成**：`config/mite-ai-assistant/config.json`，内容为默认四个渲染参数。

验证环境补充（重要）：
- **MITE 把存档写在 `MITE/saves/1.6.4/`**，不是 `saves/`。仓库 `saves/` 与 XMCL 实例 `saves/`
  里都只有 `mapwriter_sp_worlds` 缓存，没有可玩存档；实际存档在 `MITE/saves/1.6.4/`（`新的世界`、`新的世界 (2)`）。
- 键盘注入不可用：`osascript` 发送按键报错 1002（运行环境没有辅助功能授权），只能截图观察，
  无法脚本化敲命令。`/ai ping` 的回复文字因此未直接捕获（它与 demo 走同一条命令分发路径）。
- `/ai demo` 的假数据按句切分正好撞满 12 条上限，所以演示自身触发了截断；
  若要完整演示，需把 `DEMO_TEXT` 压到 8–9 句内，或把 `renderMaxLines` 默认值调大。

### P1 · 最小闭环：真·流式单轮问答
1. 配置读取（`config/mite-ai-assistant/config.json`，缺失则写默认值）；
2. `OllamaClient`：`HttpURLConnection` + `stream:true`，逐行读 JSONL，
   取 `message.content` 增量、`done` 收尾、`error` 报错；
3. 线程模型（Executor + 队列 + tick 出队）接 3.5 节流规则；
4. "⏳ 思考中…" 提示、耗时行、错误人话化、新请求中断旧流。
- 验收：`/ai 你好` 先出"思考中"，随后增量滚动，3–10s 结束并给出耗时；
  Ollama 关掉时人话报错且不卡帧；连发两次 `/ai` 只有后一条生效。

### P2 · RAG 检索（向量方案 B）
1. 建索引脚本（跑在开发机，不进游戏）：`config/mite-ai-assistant/kb/*.md` →
   按 `##` 小节切块（块 ≤ ~800 字，带文件路径/标题元数据）→ 批量调 `/api/embed`
   （`qwen3-embedding:0.6b`）→ 写 `index.bin`（float32 定长 + 元数据表 + 模型名/维度/切块版本指纹）；
2. 检索器：query 调 1 次 `/api/embed` → 点积 top-K（默认 4–6 块，`minScore` 过滤）；
3. prompt 模板：系统提示（你是 MITE 1.6.4 助手，只用资料回答，答不出就说不知道）+ 资料块 + 问题；
4. 结束行附来源文件；`/ai reload` 重建索引；`/ai status` 报索引块数与指纹。
- 验收：问"铁砧怎么做""狼怎么驯服""附魔台怎么用"等 10 条真实问题，答案与语料一致且来源正确；
  Ollama 未启动 / embedding 模型缺失 / 索引缺失时，降级为纯问答并明确提示"知识库不可用"。
- 备注：BM25（原 A 方案）与混合重排（C）作为**后续可选增强**，不在 P2 起步范围。

### P3 · 会话记忆（流式已在 P0/P1 完成，这里只剩记忆）
1. 多轮 messages 拼装（最近 `maxHistoryTurns` 轮）+ `/ai reset`；
2. `/ai status` 汇总：模型、模型是否在线、索引指纹、当前记忆轮数。
- 验收：连续追问能接上文；`/ai reset` 后立刻失忆；记忆不跨对局。
- 命令执行能力（原 P4）按 Q11 结论**取消，不再排期**。

---

## 5. 风险与对策

| 风险 | 对策 |
|---|---|
| 1.6.4 反混淆类名/方法签名细节记错 | 一律 `javap -cp .fml/remappedJars/...` 现场核对，不靠记忆；先写最小样例验证 |
| **`think:false` 把推理混进正文**（已实测复现） | **不传 `think` 字段**（Q12 已定），只取 `message.content`；`thinking` 仅在 debug 计数 |
| **聊天栏不能原地刷新**，流式容易刷屏 | 按 3.5 节流：新增 ≥24 字符或遇句末标点才发一条；总条数上限 12；超出截断提示 |
| **推理阶段 `content` 为空**，看着像卡住 | 先发"⏳ 思考中…"；debug 模式下刷新"思考中 Ns"计数 |
| 流中断 / 半句话 | 读超时收尾 + 已输出部分保留 + 明确标"（中断）" |
| 4B 中文生成速度（实测 35 tok/s） | 常规回答 3–8s 结束；超时设 300s 覆盖冷启动 |
| 480KB 语料塞不进上下文 | 必须检索（P2），P1 阶段不带语料 |
| 向量索引体积（1024 维 × 数千块 ≈ 8MB） | 二进制定长格式，`ByteBuffer` 读；放 `config/mite-ai-assistant/`，不进 jar |
| 语料/模型变更导致索引失效 | 索引带指纹（模型名 + 维度 + 切块版本），不符则拒绝加载并提示 `/ai reload` |
| `ollama pull` 卡在 verifying 阶段 | 见 F15：杀掉 CLI 重跑即可，已下载的 blob 不会重下 |
| 检索命中率低 | 先看 top-K 命中；不够时加 BM25 混合或 LLM 重排（A/C 增强项） |
| 客户端 tick mixin 与其它 mod 冲突 | 注入点选最通用的 tick 方法，最高优先级 + 失败可降级为"仅命令回调时出队" |
| 打包/发布同步遗漏 | 按 AGENTS.md：改仓库根，跑 `share/build-xmcl-pack.sh`，再同步实例并校验 |

---

## 6. 问题清单与结论（Round 1 → Round 2）

> 状态标记：✅ 已由用户决定并写入正文 ｜ ⏳ 仍待用户确认

**Q1 · 文档位置与命名**（✅ 已决）：保持 `docs/AI-聊天机器人-实现计划.md`。

**Q2 · 模型下载**（✅ 已决：现在就下载，且已完成）：
- `qwen3:4b` → 已装，**2.497 GB**，Q4_K_M，4.0B，上下文 262144，能力 `completion/tools/thinking`，
  实测 **35.2 tok/s**，中文问答可用。
- `qwen3-embedding:0.6b` → 已装，**639 MB**，Q8_0，595.78M，**维度 1024**，上下文 32768，
  `/api/embed` 批量可用、返回已归一化向量。
- 过程备注：两次 `pull` 都在 `verifying sha256 digest` 阶段长时间静默，杀掉 CLI 重跑后成功（已记入 F15）。

**Q3 · 检索方案**（✅ 已决：选 B）：
用 `qwen3-embedding:0.6b` 做向量检索；BM25（A）与混合重排（C）降为后续可选增强。
已同步到 3.7 与 P2。附带实测证据：3 条检索小样本 top-1 全中（F14）。

**Q4 · 语料投递方式**（✅ 已决：外部目录，可热替换）：
语料放 `config/mite-ai-assistant/kb/`，不进 jar、不进打包产物；`index.bin` 同目录。
已同步到 3.6/3.7/P2。

**Q5 · 命令注册方式**（✅ 已决：`CommandRegisterEvent`）：
按推荐执行；`HandleChatCommandEvent` 仅作实测失败时的兜底。已同步到 3.2/P0。

**Q6 · 输出形态**（✅ 已决：只做聊天栏）：不做 GUI 面板。已同步到 3.5。

**Q7 · 流式**（✅ 已决：**直接做流式**）：
不做"先非流式、后补流式"的分阶段安排；P0 起就按 `stream:true` 设计，
P0 用内置假 token 流先把渲染节流跑通，P1 接真模型。已同步到 3.3/3.5/4 章。

**Q8 · 会话记忆**（✅ 已决：仅内存）：`maxHistoryTurns` 轮 + `/ai reset`，不落盘。已同步到 3.8/P3。

**Q9 · 触发方式**（✅ 已决：只用 `/ai`）：不劫持普通聊天。已同步到 3.2。

**Q10 · 联机/服务端**（✅ 已决：只客户端单机）。已同步到第 1 节。

**Q11 · P4 命令执行**（✅ 已决：**完全不做**）：
不生成可执行命令、不做审批、不做白名单。原 P4 阶段已从第 4 章删除，不保留任何"以后可能做"的铺垫。

**Q12 · 思维链**（✅ 已决：**不传 `think` 字段**）：
依 F13 实测，不传时 `content` 干净、推理进 `thinking`；不传 `false`。已同步到 3.3。

**Q13 · 模组命名**（✅ 已决）：mod id `mite-ai-assistant`，显示名「AI 助手」，
产物 `mods/[AI助手]MiteAIAssistant-<ver>.jar`。已同步到 3.1 与文档头。

---

## 7. 下一步

13 条问题全部闭合，进入实施。**P0 已开工**（骨架 + 流式渲染管道，见第 4 章），
P0 完成后再依次进入 P1（真流式问答）、P2（向量 RAG）、P3（会话记忆）。

编码阶段才需要敲定的下游细节（Round 3 候选，先记录、暂不决策）：
切块粒度与 top-K 具体值、prompt 模板措辞、`/ai status` 的输出字段、
索引构建脚本放 `mod-src/mite-ai-assistant/tools/` 还是 `share/`、
是否把索引构建并入 `share/build-xmcl-pack.sh` 流程。

---

## 8. macOS 输入法 spike（独立支线，2026-12-18）

**背景**：1.6.4 的聊天栏在 macOS 上打不出中文。外部方案 `postyizhan/IngameIME-1.6.4`
不可用（Windows 专用 JNI DLL + Forge coremod 接入 + GPL-3.0），已放弃，改为自研，不借鉴其代码。

**目标（只有一个）**：验证 macOS 上能否接到 Minecraft 1.6.4（LWJGL2）窗口的输入法提交文本，
把字符串打进日志。本轮**不做**聊天栏注入、**不做**预编辑渲染。

**做法**：
- 自写 JNI dylib（`src/main/native/mac_ime.m`），`System.load` 绝对路径加载；
- 运行时遍历 `NSApp` 的窗口取 `keyWindow/mainWindow` 的 `contentView`（不写死类名）；
- 用 Objective-C runtime 给该 view 的类补 `NSTextInputClient` 方法：
  `insertText:replacementRange:`、`insertText:`、`setMarkedText:selectedRange:replacementRange:`、
  `unmarkText`、`hasMarkedText`、`markedRange`、`selectedRange`、
  `firstRectForCharacterRange:actualRange:`、`attributedSubstringForProposedRange:actualRange:`、
  `doCommandBySelector:`；
- 替换 view 的 `keyDown:`（先 `interpretKeyEvents:`，再调原实现，保证游戏按键不受影响），
  另装一个 `NSKeyDown` 本地事件监听作兜底（LWJGL2 可能自己拉事件队列），
  两条路用同一 event 指针去重；
- 加载/安装失败只打日志，不抛进 tick。

**构建**（已并入 `mod-src/mite-ai-assistant/build.sh`）：
```
clang -dynamiclib -O2 -arch arm64 -framework Cocoa \
  -I<jdk17>/include -I<jdk17>/include/darwin \
  -o build/native/libmiteime.dylib src/main/native/mac_ime.m
```
产物复制到 `config/mite-ai-assistant/native/libmiteime.dylib`（不进 jar，最省事）。

**验证进展（2026-12-18，三轮实测）**

| 轮次 | 改动 | 结果 |
|---|---|---|
| 1 | 补 `NSTextInputClient` 方法 + 替换 `keyDown:` + 本地监听，调 `interpretKeyEvents:` | 监听器每键都触发、`interpretKeyEvents` 也确实在调，但 `setMarkedText:`/`insertText:` **一次都没有** → 输入法未接管 |
| 2 | 覆盖 `-inputContext` 自建上下文 + `class_addProtocol` + `[ctx activate]` | 进程 **SIGABRT**：`-[MacOSXOpenGLView validAttributesForMarkedText]: unrecognized selector` → 缺一个必需方法 |
| 3 | 补 `validAttributesForMarkedText`，去掉错线程的 activate | 上下文能创建、不崩了，但按键后 **AppKit 线程卡死**（日志停在"已为 view 创建 NSTextInputContext"，Java 线程仍在渲染） |

**已确证的结论（这些是确定事实，不是猜测）**
- LWJGL2 的窗口 view 是 `MacOSXOpenGLView`，**自带 `keyDown:`**，可被替换；
  `NSKeyDown` 本地监听能稳定收到每一次按键。
- 该 view **默认没有可用的 `NSTextInputContext`**（`[view inputContext]` 为 nil），
  所以 `interpretKeyEvents:` 不会把事件交给输入法 —— 这是第 1 轮失败的唯一原因。
- 触碰文本输入系统对线程极其敏感：
  - 在 **Java 主线程**创建/激活上下文 → SIGTRAP / SIGABRT；
  - 即使放在事件线程，`[ctx activate]` 与"从 AppKit 内部回调 `-inputContext`"都会把 **AppKit 线程卡死**。

**下一步（第 4 轮该怎么做，已明确方向）**
1. **不再覆盖 `-inputContext`**：让 AppKit 自己去拿上下文，避免它在我们不掌握的时机回调；
2. 只在**按键事件回调里**（AppKit 事件线程）创建 `NSTextInputContext`，且**不要调 `activate`**，
   直接 `handleEvent:`；
3. 原生侧日志改为**直接写文件**（`config/mite-ai-assistant/ime.log`）+ stdout，
   不再从 AppKit 线程回调 JVM，彻底排除 JNI 与 Java 锁的交互风险；
4. 先做一个"不碰 view、只验证事件线程能否安全创建上下文并 handleEvent"的极小实验，
   确认不卡死后再叠加 view 补丁。

**第 4 轮已落地（2026-12-18 20:xx）**
- 三条都改了：不覆盖 `-inputContext`、不调 `activate`、原生日志只写
  `config/mite-ai-assistant/ime.log` + stdout（不再回调 JVM）。
- 额外加了保险：**IME 处理默认关闭**，必须 `/ai ime on` 才生效，重启自动复位。
  这样即使仍然卡死，也不会影响正常游玩（按键在关闭状态下直接放行，不碰 AppKit 文本系统）。
- 启动实测（ime.log）：
  `第 4 轮启动` → `窗口 view 类 = MacOSXOpenGLView` → `NSTextInputClient 方法已就位`
  → `已替换 view 的 keyDown:` → `已安装 NSKeyDown 本地事件监听`
  → `桥接安装完成（IME 处理默认关闭，用 /ai ime on 打开）`，无崩溃。
- 待验证的仍是最后一步：`/ai ime on` 后打拼音，看 ime.log 里是否出现
  `★ insertText:replacementRange: 收到 N 字：…`。
- 回滚方式：把 `config/mite-ai-assistant/native/libmiteime.dylib` 改名加 `.disabled` 即可。

**第 5 轮（2026-12-18）：修"候选框能弹出但选词进不了输入框"**
根因（日志实证）：
1. `logs` 里 `handleEvent 返回 接管=YES` 有 85 次，但 `insertText`/`setMarkedText` 为 0 次 →
   `class_getInstanceMethod` 会查父类，而 `NSView` 继承链本来就有 `insertText:` 和
   `doCommandBySelector:`（NSResponder 老 API），`addMethodIfAbsent` 因此跳过安装，
   输入法调的是父类空实现；
2. 第 4 轮只写日志，没有把提交文本回写到 `GuiChat.inputField`。

修复：
- `installMethod` 对继承自父类的方法也强制 `class_replaceMethod`，并用
  `method_getImplementation(now) == imp` 校验（`class_replaceMethod` 返回值是旧实现，
  新增时返回 NULL，不能拿它判断成败）；
- 原生新增带锁 C 队列与 `nativePoll()`，把 `setMarkedText:`(P) / `insertText:`(C) /
  `unmarkText`(X) 事件交给 Java；Java 在 tick 里把 preedit 写到输入框尾部，提交时用最终
  文本替换掉 preedit（反射取 `GuiChat.inputField`）；
- Java 每 tick 调 `nativeSetChatOpen()`：只有聊天框打开且 `/ai ime on` 才接管输入法；
  被输入法接管的按键从本地监听器返回 `nil`，防止 LWJGL 再把拼音字母敲进输入框；
  未组字时的 Enter/Esc 放行给游戏（发送聊天 / 关闭聊天框）。
- 启动实测：`ime.log` 显示 `NSTextInputClient 方法已就位（含覆盖父类 insertText:/doCommandBySelector:）`，
  无崩溃；待用户验证选词后输入框是否替换为中文。

**第 6 轮（2026-12-18）：用户反馈"选词进不了框、退格也失效"**
日志实证：
- `insertText:` 触发 45 次，但都是单字母（`insertText: 收到 1 字：n`），`setMarkedText: 0 次`、
  `unmarkText: 0 次` → 输入法根本没进入组字，上下文没有 `activate`，系统不把输入法路由进来；
- 用户按退格时走 `doCommandBySelector: deleteBackward:`，我们只打了日志、又把按键吞掉 → 退格失效；
- 有些字母变成 `doCommandBySelector: noop:`，同样被吞 → 字母丢失。

第 6 轮修复：
1. 在 AppKit 事件线程上首次创建上下文后调用 `[gContext activate]`（先用独立 Cocoa 小程序验证
   `activate` 在 main/AppKit 线程不会卡死，`currentInputContext` 在真实 App 中应非空）；
2. 只有"这次 `handleEvent` 真的产生了输入法事件（gEventSeq 增长）"才吞掉按键，否则放行给游戏；
3. 未组字时退格/方向键/Enter/Esc 一律放行给游戏（恢复正常编辑与发送）；
4. `doCommandBySelector:` 在组字期间收到 `deleteBackward:`/`deleteForward:` 时发 'D' 事件，
   Java 从预编辑尾部删一个字符。

**第 6 轮实测结果（已成功，日志实证）**：
- `[本地监听] 输入上下文已 activate` 之后，中文输入法提交成功：
  `★ insertText: 收到 3 字：啊舒服`，服务端日志出现 `<P0Tester> asfd啊舒服`；
- 发现残留问题：组字期间（拼音 a/s/f/d）该输入法没有 setMarkedText 回调，之前
  "只有产生事件才吞键"的逻辑把拼音字母放行给了 LWJGL，导致输入框里同时出现 `asfd` + `啊舒服`；
- 同时修复 `firstRectForCharacterRange:` 的日志异常（改成先转窗口坐标再转屏幕坐标 + try/catch）。

**第 7 轮（收尾）**：聊天框打开且 IME 开启时，被输入法接管的按键一律吞掉（不再要求必须产生回调），
避免拼音字母漏进输入框；未组字时 Enter/Esc/退格/方向键仍放行给游戏。
已知限制：组字中的拼音不会在输入框里做预编辑显示（系统候选窗仍正常弹出），
等确认选词后能干净地只留下中文，再决定是否做预编辑渲染。

**第 7 轮实测结果（用户测试，日志实证，已通过）**：
- `activate` 后组字/提交正常：`nihao`→`你好`、`liu liu liu`→`六六六`、`keyile`→`可以了`
  （中间夹着组字态退格，说明退格交给了输入法，不再误删输入框文字）；
- 未组字时退格仍正常放行给游戏；
- 已修复的问题：
  1. 快速输入时拼音漏进输入框 → 新增 `GuiChatMixin`，IME 开启时在 `GuiChat.keyTyped`
     入口屏蔽普通字符键，文字统一由输入法提交事件写入；控制键放行；
  2. 组字中的退格：原生侧用 `gComposing` 判断（该输入法不回调 setMarkedText，
     以"按键被接管但未产生提交"推断组字），组字时退格/Enter/Esc 交给输入法，
     非组字时放行给游戏；
  3. `firstRectForCharacterRange:` 的 `Exception raised accessing first rect`：该方法被
     非主线程调用，改为在主线程的 `engageInputMethod` 里预先算好候选窗屏幕坐标并缓存，
     回调只返回缓存矩形。

**当前状态**：**IME spike 通过**，用户确认快速输入、组字中退格、非组字退格全部正常。
使用方式：进存档按 `T` 打开聊天后输入 `/ai ime on`（默认关闭，重启自动复位）。
产物：`mods/[AI助手]MiteAIAssistant-0.1.0.jar`、
`config/mite-ai-assistant/native/libmiteime.dylib`（均在仓库根目录，可随包分发）。
残留限制：组字中的拼音不在输入框做预编辑显示（系统候选窗正常），后续按需再补。
