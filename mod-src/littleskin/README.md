# LittleSkin Loader（MITE 1.6.4 + FishModLoader 3.4.4）

让 MITE 1.6.4 的角色皮肤 / 披风从 **LittleSkin**（https://littleskin.cn）拉取，
用自己 LittleSkin 衣橱里当前启用的皮肤。

安装文件：`mods/LittleSkinLoader-1.3.0.jar`

> v1.2.0 修掉了"**正面有裤子、背面和侧面还是内裤**"的问题：
> 覆盖层改成**整块区域**烘焙，不再只贴正面那一小块。
>
> v1.3.0 修掉了"**HD 皮肤（128x128）整个显示错乱**"的问题：
> 按 MCCustomSkinLoader 的规则重写了贴图解析（见第五节）。

### 变更记录

| 版本 | 改了什么 |
|---|---|
| 1.3.0 | **HD 皮肤归一化**：128x128 / 256x256 的皮肤先按比例缩回 64 宽再解析；贴图解析规则按 [MCCustomSkinLoader](https://github.com/xfl03/MCCustomSkinLoader) 的 `parseUserSkin0` / `judgeType0` 重写（ratio 概念、背景色判空、slim 判定）；随附 GPL-3.0 许可 |
| 1.2.0 | 覆盖层烘焙改成**整块区域平移**（腿 16x16 / 臂 16x16 / 身体 24x16），正面、左右侧、背面全部正确；帽子不再烘焙（MITE 原生渲染 `(32,0)` 的现代帽子层）；无 alpha 的 RGB PNG 按纯黑当透明处理 |
| 1.1.0 | 内置完整 Yggdrasil 客户端（authenticate/validate/refresh/profile）；角色 id 直取档案（不校验令牌）；配置文件按游戏目录定位 |
| 1.0.0 | mixin 改写皮肤 URL，走 LittleSkin 公开接口 |

---

## 一、这跟 XMCL / HMCL 的 LittleSkin 登录是什么关系

XMCL、HMCL 里选 LittleSkin 走的是 **Yggdrasil 外置登录**（authlib-injector 那套），
本机 XMCL 的配置里能直接看到：

```
~/Library/Application Support/xmcl/yggdrasil.json
  { "url": "https://littleskin.cn/api/yggdrasil",
    "authlibInjector": { "meta": { "serverName": "LittleSkin",
                                   "implementationName": "Yggdrasil Connect" },
                         "skinDomains": ["littleskin.cn"] } }
```

问题是：**authlib-injector 那套补丁打在 Minecraft 1.7.2+ 的 Yggdrasil 客户端代码上，
而 MITE 1.6.4 的客户端里根本没有这段代码**（整个 `1.6.4-MITE.jar` 里搜不到任何
Yggdrasil / authlib 字样，1868 个 class 全部扫过）。1.6.4 的皮肤地址是硬编码的
`skins.minecraft.net`，启动器换不掉。

所以本 mod 的做法是：**把启动器替游戏做的那套登录，在 mod 里补上**。

| 环节 | XMCL / HMCL | 本 mod |
|---|---|---|
| 认证服务器地址 | `https://littleskin.cn/api/yggdrasil` | 同一个（可配置） |
| authenticate / refresh / validate | authlib-injector | mod 内置（`LittleSkinAuth.java`） |
| 角色选择（availableProfiles / selectedProfile） | 启动器 UI | 配置文件 `profile=` |
| 取当前装扮 | 客户端查 session server 拿 textures | mod 查 `sessionserver/session/minecraft/profile/<uuid>` 拿 textures |
| 把 textures 里的贴图地址用起来 | 客户端内置 | mixin 改写 `AbstractClientPlayer.getSkinUrl()` |

**效果和 XMCL 一致**：登录 → 同步出你的角色名和衣橱 → 进游戏直接就是当前装扮。

---

## 二、怎么用

### 1. 填配置

编辑 `config/littleskin.properties`（第一次启动游戏会自动生成）。

**方式 A：完整登录（推荐，和 XMCL 一样）**

```properties
server=https://littleskin.cn/api/yggdrasil
account=你的LittleSkin账号
password=你的LittleSkin密码
profile=你的角色名          # 想用哪个角色（可留空 = 用登录时选中的那个）
```

启动一次之后，mod 会自动把 `accessToken` 和 `profileId` 写回配置，
**这时可以把 `password` 清空**，之后靠 `refresh` 自动续期，不用再输密码。

**方式 B：不登录，直接用角色 id**

LittleSkin 的 `sessionserver/session/minecraft/profile/<uuid>` 接口不校验令牌，
所以知道角色 id 就能直接拉到当前装扮：

```properties
profile=你的角色名
profileId=<你的角色id>
```

角色 id 在 LittleSkin 角色管理页能看到（也是 XMCL 存档里 `profiles` 下面那个）。

**方式 C：完全不配置**（只按角色名取公开接口）

```properties
# 什么都不填
```

mod 会退化成 `https://littleskin.cn/skin/<角色名>.png`。
实测这个地址返回的**就是衣橱里当前启用的那张**（和 textures 里的地址 md5 完全相同），
所以对"只要皮肤"来说这已经够用了。

### 2. 对齐游戏内 ID

LittleSkin 那边取皮肤用的 key 是**角色名**，而游戏内 ID 来自启动参数 `--username`
（`launch-mite.sh` 第 45 行 `PLAYER="${1:-Player}"`）。

想让别的玩家（装了本 mod 的客户端）也能看到你的皮肤，就把游戏 ID 设成角色名：

```bash
./launch-mite.sh 你的游戏ID
```

mod 启动时如果发现两者不一致，会在日志里提醒你。

### 3. 启动后看日志

```
[LittleSkin] LittleSkin Loader 已加载 | enabled=true, scope=self, server=...
[LittleSkin] 已获取角色档案: 账号 xxx@example.com, 角色 YourProfile (xxxxxxxx...)
[LittleSkin] 注意：这次没有做账号认证。LittleSkin 的 profile 接口不校验令牌，
               只凭角色 id 就能拉到衣橱贴图，所以皮肤能正常用；但要换角色/走完整登录流程，
               请在配置里补上 account + password。
[LittleSkin] 皮肤贴图: https://littleskin.cn/textures/<贴图哈希>
[LittleSkin] skin -> https://littleskin.cn/textures/<贴图哈希>
```

最后一行就是真正被拿去下载的地址——**和 XMCL 存档里那个 textures 地址一模一样**。

> 想知道"到底有没有走账号认证"，看 `已获取角色档案` 后面那句：
> 带 accessToken 时会打印"账号已通过 Yggdrasil 认证"，只有角色 id 时会打印"没有做账号认证"。
> 两种情况皮肤都能正常用，区别只在于能不能换角色、能不能续期令牌。

---

## 三、配置说明

| 键 | 默认值 | 说明 |
|---|---|---|
| `enabled` | `true` | 总开关 |
| `server` | `https://littleskin.cn/api/yggdrasil` | Yggdrasil 服务地址 |
| `account` | 空 | LittleSkin 账号 |
| `password` | 空 | 密码，登录一次后可以删 |
| `accessToken` | 空 | 访问令牌，登录后自动写入 |
| `clientToken` | `mite-littleskin-loader` | 客户端令牌，登录后自动写入 |
| `profile` | 空 | 用哪个角色（角色名），留空 = 服务器选中的 |
| `profileId` | 空 | 角色 id，登录后自动写入 |
| `skinUrl` | `https://littleskin.cn/skin/%s.png` | 公开接口的皮肤模板 |
| `capeUrl` | `https://littleskin.cn/cape/%s.png` | 公开接口的披风模板 |
| `capeEnabled` | `false` | 是否接管披风 |
| `scope` | `self` | `self`=只有自己 / `all`=所有玩家 / `whitelist`=白名单 |
| `whitelist` | 空 | `scope=whitelist` 时生效，逗号分隔 |
| `nameMap` | 空 | `游戏内ID=LittleSkin角色名`，逗号分隔 |
| `modelType` | `auto` | `auto` 自动判断 slim / `wide` 强制宽手臂 / `slim` 强制转宽 |
| `flatten` | `true` | 把 64x64 皮肤第二层的夹克/袖子/裤子整块烘焙进第一层 |
| `flattenHat` | `true` | **已废弃**，留着只为兼容旧配置（见第四节第 3 条） |

改完配置**重启游戏**生效。

> **密码安全**：配置里存了密码时，mod 会把 `config/littleskin.properties` 权限收紧到 `600`（仅本人可读写），
> 并且**任何日志都不会打印密码或令牌**。登录成功后建议把 `password` 删掉。

---

## 四、四个技术坑（已处理）

### 1. 64x64 皮肤 → 64x32

Minecraft 1.8 之后皮肤是 64x64，1.6.4 只认 64x32。
MITE 自己的 `ImageBufferDownload.parseUserSkin` 会自动裁到 64x32（取第一层），
所以现代皮肤**直接能用**。

### 2. HD 皮肤（128x128 / 256x256）整个显示错乱

LittleSkin 上还有 **HD 皮肤**：同一套布局放大 2 倍（128x128）或 4 倍（256x256）。

MITE 的 `parseUserSkin` 是这样干的（字节码逐条还原）：

```java
imageWidth = 64; imageHeight = 32;
BufferedImage tex = new BufferedImage(64, 32, ...);
tex.getGraphics().drawImage(src, 0, 0, null);   // ← 不缩放！超出部分直接裁掉
```

也就是说 **128x128 的皮肤会被裁成左上角 64x32 那一块**：头部区域被当成整张皮肤用，
身体/手臂/腿全取到头部的像素，画面彻底乱掉。

MCCustomSkinLoader 里对应的概念是 `ratio = image.getWidth() / 64`
（见它的 `FakeSkinBuffer.parseUserSkin0`）。本 mod 的处理是：

1. `ratio = width / 64`；
2. 把整张图按比例缩到 **64 x (height/ratio)**（双线性 + alpha 感知插值），
   就地写回原图左上角 —— 正好是 MITE 之后要裁的那块；
3. 之后的覆盖层烘焙、slim 判定都在 64 空间里做。

> HD 皮肤缩到 64 宽后细节会丢一部分，这是 1.6.4 的模型决定的（UV 写死 64x32），
> 原版 1.6.4 客户端也显示不了 HD 皮肤。想要 100% 保真只能换客户端。

### 3. 第二层覆盖层（裤子 / 夹克 / 袖子）被整层丢掉

64x64 皮肤的前 32 行是基础层，后 32 行是覆盖层。1.6.4 没有第二层，
裁到 64x32 之后覆盖层全部消失 —— 表现就是"**角色没穿裤子**"。

mod 在裁剪**之前**（`ImageBufferDownload.parseUserSkin` 方法头）把覆盖层合成回基础层。

**关键点：必须按"整块区域"平移，不能只贴正面那一小块。**

MC 的 `ModelBox` 把一个盒子按固定规则展开到贴图上。设部件区域左上角为 `(u,v)`，
盒子宽/高/深为 `w/h/d`，六个面取的是：

| 面 | 贴图矩形 |
|---|---|
| 左（-X） | `(u, v+d)` `d×h` |
| 右（+X） | `(u+d+w, v+d)` `d×h` |
| 底 | `(u+d, v)` `w×d` |
| 顶 | `(u+d+w, v)` `w×d` |
| **正** | `(u+d, v+d)` `w×h` |
| **背** | `(u+2d+w, v+d)` `w×h` |

所以一条腿（4×12×4）占的是**16×16 的一整块**贴图，而不是"正面 4×12"。
只把正面那 4×12 贴过去的话，两侧和背面还是基础层的裸腿/内裤 —— 这就是
"正面是裤子、侧面是内裤"的根因。

而现代 64x64 皮肤里，覆盖层每个部件的展开方式和基础层同名部件**完全一样**，
只是整体下移 16 行：

```
基础层                       覆盖层
头   (0,0)32x16              帽子 (32,0)32x16
身体 (16,16)24x16            夹克 (16,32)24x16
右臂 (40,16)16x16            右袖 (40,32)16x16
右腿 (0,16)16x16             右裤 (0,32)16x16
```

所以整块平移回去就等价于 MC 1.8 的渲染结果：正面、左右两侧、背面、顶面、底面全对。

左右肢体不用单独处理：MC 里两条腿都用右腿那块贴图、两条胳膊都用右臂那块贴图，
覆盖层里的"左裤/左袖"区块本来就不参与渲染（和原版行为一致）。

**帽子不用烘焙**：MITE 的 `ModelBiped` 自带 `bipedHeadwear`，贴图偏移正好是 `(32,0)`，
也就是现代皮肤的帽子层，1.6.4 原生就能渲染出来；再烘焙一遍反而会把帽子画重。
（所以 `flattenHat` 这个配置项已经废弃。）

> 烘焙用 source-over 合成，和 MC 渲染第二层的方式一致。
> 没有 alpha 通道的 RGB PNG（LittleSkin 上不少皮肤是这种），"透明"在文件里是纯黑，
> 这时按纯黑当透明处理。

**证据**（`docs/` 目录里）：

| 文件 | 内容 |
|---|---|
| `proof-v1.2.0-pants-faces.png` | 腿的左/正/右/背四个面，烘焙前（上）vs 烘焙后（下） |
| `proof-v1.2.0-four-views.png` | 按真实 UV 规则渲染的 正/右/背/左 四视图 |
| `proof-v1.2.0-in-game-brightened.png` | 实机第三人称截图（夜间 + 暂停菜单，亮度提了 3.4 倍才看得清格子） |

### 4. slim（Alex，3 像素手臂）模型

1.6.4 只有一种宽手臂模型，slim 皮肤贴上去手臂会错位。

判定思路和 **MCCustomSkinLoader 的 `judgeType0`** 一致：看右臂四个面里的"第 4 列"
（x = 43 / 47 / 51 / 55，y = 20~31）是不是空的 —— slim 的手臂只有 3 像素宽，
这四列在贴图里都是空的；宽手臂则都有内容。

再加一个信号：第二层左臂正面的第 4 列（x=39）。第二层没画左臂的皮肤就跳过这个信号。

> ⚠️ LittleSkin 上不少皮肤存的是**没有 alpha 通道的 RGB PNG**，
> 这种情况下"空"不是透明而是"和背景色一样"，所以判空时用**背景色比对**
> （背景色取贴图右下角那块没人用的区域），而不是简单判断纯黑。
> 这也是 MCCustomSkinLoader 里 `EQU_BG` 的做法。

修正发生在 MITE 裁剪**之前**（`ImageBufferDownload.parseUserSkin` 方法头），
因为第二层的左臂信息会被 64x32 的裁剪丢掉。

官方 `MojangAPI.fixImageUrl` 里那套 Alex→Steve 转换只在 Mojang 前缀 URL 上触发，
走 LittleSkin 地址时不会经过它，所以这个修正在本 mod 里自己实现。

---

## 五、工作原理

```
Yggdrasil 登录(authenticate/refresh)
        ↓
取角色档案 GET /sessionserver/session/minecraft/profile/<uuid>
        ↓
解 textures 属性(base64 JSON) → SKIN.url / CAPE.url
        ↓
mixin 改写 AbstractClientPlayer.getSkinUrl() / getCapeUrl() 的返回值
        ↓
FishModLoader 的 SkinDownloadThread 直接下载该地址
        ↓
ImageBufferDownload.parseUserSkin 之前：SkinImageFixer
        ├─ 分辨率归一化（128x128 之类先缩回 64 宽）
        ├─ 烘焙第二层覆盖层（夹克/袖子/裤子，整块平移）
        └─ 修正 slim 手臂（四个面都补宽）
        ↓
MITE 裁成 64x32 → 上传 GPU
```

没登录时则退化成 `https://littleskin.cn/skin/<角色名>.png`（实测与上面同一张图）。

**没有改动 MITE 本体 jar**（`versions/1.6.4-MITE/1.6.4-MITE.jar` 保持原样），
全部通过 FishModLoader 的 mixin 机制实现，删掉 `mods/LittleSkinLoader-1.3.0.jar` 即可完全回滚。

---

## 六、从源码重新编译

```bash
cd <游戏目录>/mod-src/littleskin
./build.sh
```

编译 classpath：`.fml/remappedJars/1.6.4-MITE.jar-3.4.4.jar`（开发命名空间，
类名是扁平的 `net.minecraft.*`，和运行时一致）+ `FishModLoader.jar` + `gson`。

> javac 必须加 `-proc:none`：mixin 的注解处理器要求有混淆映射表，
> 而这套运行时跑的本来就是 remapped jar（已经是开发命名空间），不需要 refmap
> ——和 `mods/BreadSkin-1.6.0.jar` 一样（它里面也没有 refmap）。
>
> gson 只用最老的 API（`new JsonParser().parse(...)`），因为 FishModLoader.jar 里
> 也塞了一份老版 gson，编译到最老的那份可以保证任何 gson 都能跑。

### 离线自测

```bash
cd mod-src/littleskin
GSON=../../libraries/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar
javac -nowarn -proc:none -cp "build/classes:$GSON" -d build/testclasses test/AuthTest.java
cd /tmp && java -cp "<绝对路径>/build/classes:<绝对路径>/build/testclasses:$GSON" \
    AuthTest <角色id> <一张皮肤png>
```

会测：认证请求体是否被服务端正确解析、只用角色 id 能不能拉到衣橱贴图、
slim 修正对 RGBA / RGB / 宽手臂分别对不对。

> 角色 id / 账号也可以放在项目根目录 `.env` 的 `LITTLESKIN_PROFILE_ID` /
> `LITTLESKIN_ACCOUNT` / `LITTLESKIN_PROFILE` 里（模板见 `.env.example`）。
> 运行前先 `set -a; . ./.env; set +a` 导出，或直接作为命令行参数传入。

覆盖层烘焙的离线自测（都在 `test/` 下，直接对一张皮肤 png 跑）：

| 工具 | 干什么 |
|---|---|
| `BoxPreview.java` | 按 `ModelBox` 的真实 UV 规则渲染 正/右/背/左 四视图，并单独放大腿的四个面（上排烘焙前、下排烘焙后）；第 4 个参数可传 `2` 按 2 倍布局直接渲染 HD 皮肤 |
| `FaceStrip.java` | 把腿的左/正/右/背四个面在烘焙前后并排画出来（一眼看出"侧面还是内裤"） |
| `LegCheck.java` | 像素级断言：烘焙后四个面 20~28 行必须全是灰格子裤 |
| `RgbTest.java` | 把皮肤转成**没有 alpha 通道的 RGB PNG** 再烘焙，验证"纯黑当透明"的回退逻辑 |
| `SlimTest.java` | slim 判定 + 加宽修正的回归测试（宽手臂不被误改、slim 四个面都补宽） |
| `HdSlimTest.java` | HD 皮肤（128x128）的 slim 回归测试：归一化后加宽仍生效 |
| `SimMite.java` | **逐条模拟 MITE 的 `parseUserSkin`**（裁 64x32 + setAreaOpaque/Transparent），输出"不修正 / 旧实现 / 新实现"三张贴图，用来对比 |

```bash
cd mod-src/littleskin
GSON=../../libraries/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar
javac -nowarn -cp "build/classes:$GSON" -d build/testclasses test/*.java
cd /tmp && java -cp "<绝对路径>/build/classes:<绝对路径>/build/testclasses:$GSON" \
    SimMite /path/to/hd-skin.png      # 会写出 xxx_raw/cur/new_64x32.png
```

实测结果：

* 64x64 皮肤：烘焙后腿的四个面 20~28 行全部是 `FF8C8981 / FF7E7B72 / FF6E6B63` 的灰格子，
  第 29 行是裤脚 `FF454545`，30~31 行是鞋 —— 和 LittleSkin 官网 3D 预览的颜色一致；
* 无 alpha 的 RGB PNG 版本结果完全相同（不会把黑色糊到腿上）；
* 128x128 HD 皮肤：`raw`（不修正）是一团糊，`new` 是完整角色 —— 差别见 `docs/proof-v1.3.0-hd-four-views.png`；
* slim 皮肤：四个面的第 4 列都被补齐（第 4 列 == 第 3 列），宽手臂皮肤不会被误改。

---

## 七、已知限制

1. **服务器不参与**。MITE 服务端不下发皮肤地址（`Packet201PlayerInfo` 里只有
   `playerName/isConnected/ping/level`），所以**别人看不到你的皮肤，除非对方也装了这个 mod**。
   这是 1.6.4 客户端架构决定的，不是本 mod 的问题。
2. **只能给本机玩家用登录态**。别的玩家没有令牌，只能走公开接口按名字取。
3. **角色名区分大小写**，且 LittleSkin 的角色名允许中文（但中文角色名在游戏里
   可能被聊天/玩家列表转码，建议用 ASCII 角色名）。
4. **披风默认关闭**。LittleSkin 的 `textures` 里没有 CAPE 时不会有披风；
   `capeEnabled=true` 会改用公开的 `/cape/<角色名>.png`。
5. 如果自动判定 slim 不准，用 `modelType=wide` / `modelType=slim` 强制。
6. **HD 皮肤会缩到 64 宽**，细节会丢一部分 —— 这是 1.6.4 的模型决定的（UV 写死 64x32），
   原版 1.6.4 客户端同样显示不了 HD 皮肤（它会直接把图裁成左上角一块）。

---

## 八、参考与许可

贴图解析规则参照 **[MCCustomSkinLoader](https://github.com/xfl03/MCCustomSkinLoader)**
（作者 xfl03，**GPL-3.0**）：

* `customskinloader.fake.FakeSkinBuffer.parseUserSkin0` —— `ratio = width / 64` 的 HD 皮肤处理、
  单层皮肤补齐左腿/左臂、以及分层区域的透明/不透明规则；
* `customskinloader.fake.FakeSkinBuffer.judgeType0` —— 用"和背景色一样"来判空像素、
  从而判断 slim（Alex）模型。

该 mod 本身**不能**直接用在 MITE 上：它只支持 MC 1.8+（Forge/Fabric），
要打补丁 `HttpTexture` / `SkinManager` / `TextureManager`，而 1.6.4 里没有这些类。
所以这里只借用它的**规则**，用 FishModLoader 的 mixin 在 1.6.4 上重新实现。

> 本 mod 随附 **GPL-3.0** 许可（见 `LICENSE`），因为贴图解析部分派生自上述 GPL-3.0 项目。

Yggdrasil 外置登录这块则是按 LittleSkin 自己的 Yggdrasil 接口实现的
（`https://littleskin.cn/api/yggdrasil`），和 XMCL / HMCL 里"设置为 LittleSkin"
走的是同一套 authlib-injector 协议。
