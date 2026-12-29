# 项目约定（Agent 必读）

## 常用路径

| 用途 | 路径 |
|---|---|
| 本仓库 / 打包源 / git 工作区 | `/Users/bigbirdbrother/Game/mite-itf` |
| XMCL 实际游玩实例 | `/Users/bigbirdbrother/Game/mc/instances/MITE-ITF-Reborn-17.3.4` |
| 实例 mods（新装 mod 落在这里） | `/Users/bigbirdbrother/Game/mc/instances/MITE-ITF-Reborn-17.3.4/mods` |
| 实例 config | `/Users/bigbirdbrother/Game/mc/instances/MITE-ITF-Reborn-17.3.4/config` |
| 实例存档 | `/Users/bigbirdbrother/Game/mc/instances/MITE-ITF-Reborn-17.3.4/saves` |
| 实例日志 | `/Users/bigbirdbrother/Game/mc/instances/MITE-ITF-Reborn-17.3.4/logs/latest.log` |
| 打包脚本 | `share/build-xmcl-pack.sh` |
| 打包产物 | `share/MITE-ITF-Reborn-17.3.5-xmcl.zip` |
| 版本 / mod 数 / 禁止项常量 | `share/pack.env` |
| 分享包契约校验（唯一实现） | `share/tools/pack-guard.py`（入口 `check-stage` 打包前 / `check-zip` 打包后） |
| 包体校验 / 发版 | `share/verify-pack.sh`（转调 `check-zip`）、`share/release.sh`、`docs/release.md` |

## 规则

- **仓库根目录才是打包源**：`mods/`、`config/`、`options.txt`、`resourcepacks/` 从这里进包；
  `share/build-xmcl-pack.sh` 默认 `GAME_DIR` 就是仓库根目录，不是 XMCL 实例。
- 用户说“我装了某个 mod / 某个配置”时，默认指 **XMCL 实例**目录；
  需要把 jar 或配置同步回仓库对应目录，再重新打包，否则包里不会有。
- 同步时用 `cp` 并校验两边的 SHA-1 / 内容一致；不要只改实例。
- 实例目录是游玩环境，仓库目录是版本管理与发布源；两者不要混用。
- 当前整合包版本常量、预期 mod 数见 `share/pack.env`（当前 17.3.5 / 103）；Minecraft 1.6.4-MITE 只是底层客户端版本。
- 发布仓库：`bigbirdbrother/mite-itf-reborn-macos`，最新 release tag 为 `v17.3.5`。**发版流程（打包、校验、上传、更新 notes）见 `docs/release.md`**；改版本或增删 mod 时同步更新 `share/pack.env` 与文档计数。
- 一次性原型/草稿放 `.scratch/` 或 `share/prototype-*/`（已忽略，不进包）；不要混进 `mods/`、`config/`。
- **MITE 与模组的内部事实**（哪个字段是什么名字、哪个方法写哪个表、某物品叫什么）：
  写进规格、代码注释或 issue 之前，先按 `docs/agents/mite-internals.md` 拿到可复现证据——
  跟到 getter、拿离线探针断言，别只看 setter 字节码就下结论（错过一次，模组会静默失效）。
- **jar 里的文本检索**用 `python3 share/tools/jar-grep.py`（`list` / `grep` / `cat`）：
  bash 的正则 grep 会被本机权限网关拦，`unzip` 遇含中文条目名的 jar 会报 write error。

## 自研 mod 与仓库边界

| 目录 | 仓库归属 | 进分享包？ |
|---|---|---|
| `mod-src/mite-rune-journey/` | 独立 git 仓库，父仓库 `.gitignore` 忽略 | 是：`mods/[符文门寻路]MiteRuneJourney-*.jar` + `config/mite-rune-journey/` |
| `mod-src/mite-ai-assistant/` | 独立 git 仓库，父仓库 `.gitignore` 忽略 | 否：仅本地开发，jar 与 `config/mite-ai-assistant/` 被打包脚本剔除 |
| `mod-src/mite-grill-compat/` | 独立 git 仓库，父仓库 `.gitignore` 忽略 | 是：`mods/[火烤兼容]MiteGrillCompat-*.jar` + `config/mite-grill-compat/` |
| `mod-src/mite-recipe-ban/` | 独立 git 仓库，父仓库 `.gitignore` 忽略 | 是：`mods/[配方禁用]MiteRecipeBan-*.jar` + `config/mite-recipe-ban/` |
| `mod-src/littleskin/` | 源码由父仓库跟踪 | 是：`mods/LittleSkinLoader-*.jar` |

子 mod 仓库有自己的 `AGENTS.md`；改动只在其仓库提交。父仓库的提交/打包/发布只在用户明确要求时执行。

- **自研 mod 是独立 git 仓库**：源码改动只提交到它自己的仓库，父仓库只收**构建产物**（`mods/` 里的 jar）
  与**运行配置**（`config/<mod-id>/`）。
- **并行开工的 worktree 放 `.scratch/wt/<ticket>/`**（父仓库已忽略）：模组的 `build.sh` 从脚本所在目录
  向上找游戏目录，放在 `.scratch/` 下仍能找到 `.fml/remappedJars/`，放在别处就找不到。

## Agent skills

### Issue tracker

需求与规格以 GitHub Issues 形式登记在本仓库（`bigbirdbrother/mite-itf-reborn-macos`），统一用 `gh` CLI 操作。详见 `docs/agents/issue-tracker.md`。

### Triage labels

沿用默认五档：`needs-triage` / `needs-info` / `ready-for-agent` / `ready-for-human` / `wontfix`。详见 `docs/agents/triage-labels.md`。

### Domain docs

单上下文布局：根目录 `GLOSSARY.md` + `docs/adr/`。详见 `docs/agents/domain.md`。

