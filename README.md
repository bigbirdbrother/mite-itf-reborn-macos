# MITE 1.6.4 + ITF-Reborn 17.3.5 macOS 整合包（非官方）

> **非官方个人整合包**：本项目由个人整理，不是 ITF-Reborn / XMCL 官方发布，
> 也不代表原作者立场。主要面向 **macOS（Apple Silicon / arm64）** 运行
> MITE 1.6.4 + ITF-Reborn 17.3.5。

Apple Silicon (arm64) 上的 MITE 1.6.4 客户端，社区原版 + ITF-Reborn 17.3.5，
基于 FishModLoader v3.4.4，从 MITE 资源&闲聊群（1009606363）发布的「MITE R196 多模组整合包 v1.3.3」移植了 96 个 mod。

本仓库负责整合包分发与配置备份。客户端本体、mod、核心 mod 与启动器各有出处：

- [postyizhan/MITE-Installer](https://github.com/postyizhan/MITE-Installer) —— **MITE 客户端本体**：本包的 `versions/1.6.4-MITE/1.6.4-MITE.jar` 按它公布的官方手动安装流程重打包（原版 1.6.4 去签名 + 覆盖 MITE class，重打包后 1868 个 class）
- [MITE 资源&闲聊 2 群（1009606363）](https://qm.qq.com/q/TrpDjllvy2) —— **整合包来源**：「MITE R196 多模组整合包 v1.3.3」出自这个社区群。群号在游戏内「社交信息」面板（`config/social_info.json`）里可见
- [MITE FML 模组介绍](https://www.kdocs.cn/l/cabc4n66CYbJ) —— **mod 的出处索引**：ModdedMITE 社区维护的 mod 总目录，每个 mod 的功能、前置与下载链接都在里面
- [MinecraftIsTooEasy/ITF-Reborn](https://github.com/MinecraftIsTooEasy/ITF-Reborn) —— 核心 mod
- [voxelum/x-minecraft-launcher](https://github.com/voxelum/x-minecraft-launcher) —— XMCL 启动器

## 环境

| 项 | 值 |
|---|---|
| 整合包版本 | MITE-ITF-Reborn-17.3.5 |
| Minecraft | 1.6.4-MITE（社区原版） |
| 核心 mod | ITF-Reborn 17.3.5 |
| 加载器 | FishModLoader v3.4.4 |
| Java | openjdk@17（arm64 原生） |
| 渲染分辨率 | 固定 1280×720（`options.txt` 的 `overrideWidth/overrideHeight`） |
| mod 总数 | 103（本机原有 5 + 移植 97 + 自研 1） |

整合包以 **ITF-Reborn 17.3.5** 作为版本号；`1.6.4-MITE` 只是底层客户端版本，
两者不要混用。XMCL 整合包、实例名和版本 id 都使用 `ITF-Reborn-17.3.5`。

## 快速开始（推荐：XMCL 导入）

> **视频教程**：[MacBook Air M4 玩 MITE-ITF-Reborn 全流程](https://www.bilibili.com/video/BV1iBywzcE4T/)
>
> 与下面的图文步骤是同一套流程，卡住时对照视频看一遍最快。

### 第 1 步：安装 XMCL

打开 [XMCL Releases](https://github.com/voxelum/x-minecraft-launcher/releases/latest)，
在 **Downloads → Mac (arm64)** 处点击 `dmg` 下载安装包。

![XMCL 下载页面](docs/images/xmcl-download-page.png)

### 第 2 步：下载整合包

打开 [Releases](https://github.com/bigbirdbrother/mite-itf-reborn-macos/releases/latest)，
下载 `MITE-ITF-Reborn-17.3.5-xmcl.zip`。

![XMCL 整合包下载页面](docs/images/MITE-ITF-Reborn-17.3.5-xmcl.zip-download-page.png)

### 第 3 步：导入整合包

1. 双击打开 XMCL 的 `dmg`，把 XMCL 拖进「应用程序」目录。
2. 打开终端，去掉 macOS 的隔离属性：

   ```bash
   xattr -cr /Applications/XMCL.app
   ```

3. 启动 XMCL，安装向导一路用默认值；最后一步选择 **LittleSkin** 登录（没有账号就注册一个）。
4. 点击左侧边栏的 `+` → **从本地文件导入**，选择刚下载的 `MITE-ITF-Reborn-17.3.5-xmcl.zip`。

![XMCL 导入整合包](docs/images/import-zip.png)

### 第 4 步：启动游戏

导入完成的实例名形如 `mmc-MITE-ITF-Reborn-17.3.5-<hash>`，点「启动游戏」即可。

![XMCL 导入成功后的 MITE-ITF-Reborn 17.3.5 实例](docs/images/xmcl-import-success.png)

整合包已带好 MITE 客户端、FishModLoader、103 个 mod 和官方资源包；皮肤通过 XMCL 的 LittleSkin 登录自动加载。
详细导入与排错说明见 [share/使用说明.md](share/使用说明.md)。

> 仅在 macOS（Apple Silicon）上实测；Windows / Linux 理论上可用 XMCL 导入，但未经验证。

## 实机截图

macOS（Apple Silicon）上实际跑起来的样子：中文界面正常（调试信息栏也是中文），
右上角是 MapWriter 小地图，底部 HUD、物品栏和 ITF 的数值条都显示正常。

![游戏内实机截图](docs/images/in-game-screenshot.png)

---

## 更多说明

直接启动方式、存档同步、完整 mod 清单（含跳过原因）、HUD 微调、偶发闪退排查、
Git 版本管理与启动参数调整等细节，都收在 **[README-advanced.md](README-advanced.md)** 里。
只想把游戏跑起来的话，本页到「实机截图」为止就够了。

想从 R196 可用 mod 目录里再挑 mod 装，先看 **[README-mods.md](README-mods.md)**：
76 个 mod id 的可用性判定、前置检查、同 id 多版本取舍与建议安装顺序，
外加一份**按可玩性排序**的清单 —— 以「对 MITE-ITF-Reborn 核心玩法的影响程度」从小到大排，
第 1 名是不影响玩法的表现层，最后一名是「你是僵尸」这类颠覆生存前提的 mod。
