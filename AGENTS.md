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

## 规则

- **仓库根目录才是打包源**：`mods/`、`config/`、`options.txt`、`resourcepacks/` 从这里进包；
  `share/build-xmcl-pack.sh` 默认 `GAME_DIR` 就是仓库根目录，不是 XMCL 实例。
- 用户说“我装了某个 mod / 某个配置”时，默认指 **XMCL 实例**目录；
  需要把 jar 或配置同步回仓库对应目录，再重新打包，否则包里不会有。
- 同步时用 `cp` 并校验两边的 SHA-1 / 内容一致；不要只改实例。
- 实例目录是游玩环境，仓库目录是版本管理与发布源；两者不要混用。
- 当前整合包版本：ITF-Reborn **17.3.5**（Minecraft 1.6.4-MITE 只是底层客户端版本）。
- 发布仓库：`bigbirdbrother/mite-itf-reborn-macos`，最新 release tag 为 `v17.3.5`。

## Agent skills

### Issue tracker

需求与规格以 GitHub Issues 形式登记在本仓库（`bigbirdbrother/mite-itf-reborn-macos`），统一用 `gh` CLI 操作。详见 `docs/agents/issue-tracker.md`。

### Triage labels

沿用默认五档：`needs-triage` / `needs-info` / `ready-for-agent` / `ready-for-human` / `wontfix`。详见 `docs/agents/triage-labels.md`。

### Domain docs

单上下文布局：根目录 `GLOSSARY.md` + `docs/adr/`。详见 `docs/agents/domain.md`。

