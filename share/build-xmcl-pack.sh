#!/bin/bash
# 构建 XMCL 可导入的 MITE 1.6.4 + ITF-Reborn 17.3.5 整合包 (MultiMC/Prism 格式)
#
# 版本命名：整合包版本 = ITF-Reborn 17.3.5（Minecraft 1.6.4 只是底层客户端版本）。
# XMCL 里显示的版本 id 为 ITF-Reborn-17.3.5；MITE 客户端 jar 的 maven 坐标
# 仍保留 com.mite:mite-client:1.6.4-MITE，因为那是客户端本体自己的版本号。
#
# ============================ 为什么用 MultiMC/Prism 格式 ============================
# XMCL 的 CurseForge / Modrinth / MCBBS 三种导入器, 都要求"游戏版本"来自 Mojang 官方
# manifest, 而 MITE 是改过的客户端 (1.6.4-MITE.jar), 三种格式都无法把自定义版本 json
# 带进 XMCL。只有 MMC 格式的 patches/ 机制能生成独立版本 json (mainClass / legacy
# 参数 / 额外库), 并能用 MMC-hint:local 携带无法下载的库:
#   packages/instance/modpack.ts              getMmcVersionFromManifest
#   xmcl-runtime/util/mmcStandaloneVersion.ts persistMmcStandaloneVersion
#
# ============================ 关键设计决策 (每条都有实测依据) ============================
# 1. MITE 客户端 jar 必须是 classpath 上"第一个含 net.minecraft.client.main.Main 的 jar"。
#    FishModLoader 的 LaunchDelegate.findMinecraftPath() 取的是这个 class 的 CodeSource
#    (FishModLoader.jar 里 net/xiaoyu233/fml/relaunch/LaunchDelegate.class 反编译可见:
#     System.getProperty("minecraft.path") 为空时 → loadClass(mainClass).getProtectionDomain()
#     .getCodeSource().getLocation())。
#    → classpath 上只要还有第二个含该 class 的 jar(比如原版 1.6.4 client.jar),
#      Knot 就会加载到"没被 FML 重映射过"的那份, rustedironcore 的 ClientMainMixin
#      立刻报 "expected 1 invocation(s) but 0 succeeded / No refMap loaded"。
#      实测: 把原版 1.6.4 client.jar 放到 classpath 末尾 → 必崩; 只有 MITE jar 一份 → 正常。
#    → 所以 MITE jar 必须是 libraries 列表的第一个, 而且版本 json 不能有 downloads.client,
#      否则 XMCL 会把 versions/<clientVersion>/<clientVersion>.jar 追加到 classpath 末尾。
#    → 绝对不要手写 -Dminecraft.path: 它一旦与 classpath 里的路径字符串不完全一致
#      (例如 /tmp vs /private/tmp 这种软链), FML 就无法把该条目从 Knot classpath 里排除,
#      同样会退化成"未重映射的 class" → 同样的 mixin 报错。
#
# 2. 依赖全部本地化 (MMC-hint:local)。导入时 persistMmcStandaloneVersion 会把它们按
#    maven 坐标拷进 <sharedRoot>/libraries/ , 所以除 assets 外不需要任何下载,
#    也不依赖 libraries.minecraft.net / GitHub 的可达性。
#
# 3. natives 按 os.arch 分流, 并且**随包携带**(native 条目 + 同坐标的 local 副本条目):
#    XMCL 的 checkNatives 只从 libraries/ 里已有的 jar 解压到
#    <sharedRoot>/versions/<version.id>/<version.id>-natives, 而 legacy "natives" 映射
#    决定的是带 classifier 的路径, 所以要用一条带 classifier 坐标的 local 条目把文件
#    放到那个精确路径上。
#    Apple Silicon 用社区 arm64 构建 (Dungeons-Guide/lwjgl
#    2.9.4-20150209-mmachina.2-syeyoung.1), 其余平台用官方 2.9.4。
#    Java 端的 lwjgl/lwjgl_util 与官方 2.9.4-nightly-20150209 逐字节相同(已 diff 验证),
#    所以统一用官方那份。natives 与 Java 端版本必须都是 2.9.4, 否则 AppKit Thread SIGSEGV。
#
# 4. 必需 JVM 参数通过 patches 的 "+jvmArgs" 传入 → 落到实例的 vmOptions:
#    -Duser.language=en -Duser.country=US  (中文 locale 下 MITE FontRenderer 数组越界直接崩)
#    注: 原先还有一条 -Dmixin.debug.countInjections=true, 已于 2026-12-12 移除 ——
#    FishModLoader 3.4.4 已修复那三个坏 mixin 的描述符; 且该开关会把 require=0 的
#    可选注入(如暮色森林 FontRendererMixin)误判成致命错误, 导致游戏起不来。
#    注意: 实例 vmOptions 是"原样"传给 JVM 的, 不做 ${} 替换; 只有版本 json 的
#    arguments.jvm 才会替换 ${natives_directory} 等占位符。所以 natives 路径由
#    legacy 版本自动生成的 "-Djava.library.path=${natives_directory}" 提供
#    (packages/core/version.ts normalizeVersionJson:906-943), 我们不自己写 arguments。
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=pack.env
source "$HERE/pack.env"
GAME_DIR="${GAME_DIR:-$(cd "$HERE/.." && pwd)}"
OUT_DIR="${OUT_DIR:-$HERE}"
WORK="$(mktemp -d)"
PACK="$WORK/$PACK_ID"
ZIP="$OUT_DIR/$PACK_ZIP"

trap 'cd /; rm -rf "$WORK" 2>/dev/null || true' EXIT

mkdir -p "$PACK"/{minecraft,patches,libraries} "$OUT_DIR"

# ---------------------------------------------------------------- 1. 实例游戏目录
# minecraft/ 前缀 = 实例的 gameDir (mods / config / options.txt / 资源包)
cp -R "$GAME_DIR/mods"        "$PACK/minecraft/"
cp -R "$GAME_DIR/config"      "$PACK/minecraft/"
# AI 助手是本机自研开发中的 mod（jar 与 config/mite-ai-assistant 均被根仓库 .gitignore 排除），
# 不进分享包，避免把本地知识库/输入法日志一起发出去。
find "$PACK/minecraft/mods" -maxdepth 1 \( -name '*MiteAIAssistant-*.jar' -o -name '*MagicConchAIAssistant-*.jar' \) -delete
rm -rf "$PACK/minecraft/config/mite-ai-assistant"
rm -rf "$PACK/minecraft/config/spark/tmp" "$PACK/minecraft/config/spark/tmp-client"
cp "$GAME_DIR/options.txt"   "$PACK/minecraft/"
mkdir -p "$PACK/minecraft/resourcepacks"
cp "$GAME_DIR/resourcepacks/"*.zip "$PACK/minecraft/resourcepacks/" 2>/dev/null || true
# 使用说明 / 技术说明随实例一起走, 好友解压后直接能看
# (包内用 ASCII 文件名: macOS 自带的 zip 会把非 ASCII 文件名按本地代码页存成乱码)
cp "$OUT_DIR/使用说明.md" "$PACK/minecraft/README.md" 2>/dev/null || true
cp "$OUT_DIR/技术说明.md" "$PACK/minecraft/TECH-NOTES.md" 2>/dev/null || true
# LittleSkin 账号配置: 分享包不能带本人账号, 写一份空模板,
# 让好友自己填 account / profile (或直接用 XMCL 的 LittleSkin 账号 + mod 内登录)
cat > "$PACK/minecraft/config/littleskin.properties" <<'EOF'
# LittleSkin Loader for MITE 1.6.4 + FishModLoader
#
# ---- 用法 ----
# 1) 先在 XMCL 里登录 LittleSkin 账号(可选; XMCL 的 authlib-injector 对 1.6.4 无效,
#    真正干活的是这个 mod 自己在游戏内做 Yggdrasil 认证)
# 2) 第一次用: 在下面填 account(= LittleSkin 邮箱/用户名) 和 password, 保存后重启游戏,
#    mod 会自动登录并把 accessToken / profileId 写回本文件
# 3) 之后可以把 password 清空, 靠 refresh 续期
# 4) profile 填 LittleSkin 角色名; 留空 = 用登录时选中的角色
#
# 注意: 游戏内 ID 与 LittleSkin 角色名不一致时, 别的装了本 mod 的玩家看不到你的皮肤,
#       可以在下面的 nameMap 里写 "游戏内ID=LittleSkin角色名"
server=https://littleskin.cn/api/yggdrasil
account=
password=
accessToken=
clientToken=mite-littleskin-loader
profile=
profileId=

# ---- 皮肤来源 ----
# skinUrl/capeUrl 里的 %s 会被替换成 LittleSkin 角色名
skinUrl=https://littleskin.cn/skin/%s.png
capeUrl=https://littleskin.cn/cape/%s.png
capeEnabled=false
# scope: self=只有自己 / all=所有玩家 / whitelist=白名单
scope=self
whitelist=
# nameMap: 游戏内ID=LittleSkin角色名, 多个用逗号分隔
nameMap=
# modelType: auto=自动判断 slim / wide=强制宽手臂 / slim=强制转宽
modelType=auto
# flatten: 把 64x64 皮肤第二层的夹克/袖子/裤子烘焙进第一层(1.6.4 只有单层模型)
flatten=true
# flattenHat: 烘焙时是否包含帽子
flattenHat=true
enabled=true
EOF

# NetMusic 的 VIP cookie 是个人凭证(网易云 / QQ 音乐登录态),
# 绝对不能进分享包。上面 cp -R config 时会把它一起复制过来, 这里换成空模板。
# 历史上 v17.3.4-r2 就是因为漏了这一步, 把 cookie 原样打进了公开的 release。
cat > "$PACK/minecraft/config/netmusic-player-vip-cookies.json" <<'EOF'
{
  "players": {}
}
EOF

# ---------------------------------------------------------------- 2. 本地库
# XMCL 按 maven 坐标推导本地库文件名 (packages/core/version.ts LibraryInfo.resolve):
#   <groupPath>/<artifact>/<version>/<artifact>-<version>.jar
# 文件名必须与坐标严格一致, 否则报 "Cannot find local library ..."。
copy_local_lib() { # $1=group  $2=artifact  $3=version[:classifier]  $4=source jar
  local gpath ver cls
  gpath="$(printf '%s' "$1" | tr '.' '/')"
  ver="${3%%:*}"
  cls=""
  case "$3" in *:*) cls="${3#*:}";; esac
  mkdir -p "$PACK/libraries/$gpath/$2/$ver"
  if [ -n "$cls" ]; then
    cp "$4" "$PACK/libraries/$gpath/$2/$ver/$2-$ver-$cls.jar"
  else
    cp "$4" "$PACK/libraries/$gpath/$2/$ver/$2-$ver.jar"
  fi
}

# 官方可下载但我们选择随包携带的库, 先缓存到本地再拷贝
LIBCACHE="$WORK/libcache"
mkdir -p "$LIBCACHE"
fetch_lib() { # $1=url  $2=文件名
  if [ ! -f "$LIBCACHE/$2" ]; then
    curl -sfL -o "$LIBCACHE/$2" "$1"
  fi
}

MC_LIB=https://libraries.minecraft.net
# LWJGL Java 端 (2.9.4, 与 natives 配套; 官方版与社区 arm64 版逐字节相同)
fetch_lib "$MC_LIB/org/lwjgl/lwjgl/lwjgl/2.9.4-nightly-20150209/lwjgl-2.9.4-nightly-20150209.jar" lwjgl-2.9.4-nightly-20150209.jar
fetch_lib "$MC_LIB/org/lwjgl/lwjgl/lwjgl_util/2.9.4-nightly-20150209/lwjgl_util-2.9.4-nightly-20150209.jar" lwjgl_util-2.9.4-nightly-20150209.jar
# LWJGL 官方 natives (x64 mac / windows / linux)
fetch_lib "$MC_LIB/org/lwjgl/lwjgl/lwjgl-platform/2.9.4-nightly-20150209/lwjgl-platform-2.9.4-nightly-20150209-natives-osx.jar" lwjgl-platform-natives-osx.jar
fetch_lib "$MC_LIB/org/lwjgl/lwjgl/lwjgl-platform/2.9.4-nightly-20150209/lwjgl-platform-2.9.4-nightly-20150209-natives-windows.jar" lwjgl-platform-natives-windows.jar
fetch_lib "$MC_LIB/org/lwjgl/lwjgl/lwjgl-platform/2.9.4-nightly-20150209/lwjgl-platform-2.9.4-nightly-20150209-natives-linux.jar" lwjgl-platform-natives-linux.jar
# jinput 官方 natives (arm64 没有构建, 键鼠不受影响)
fetch_lib "$MC_LIB/net/java/jinput/jinput-platform/2.0.5/jinput-platform-2.0.5-natives-osx.jar" jinput-platform-natives-osx.jar
fetch_lib "$MC_LIB/net/java/jinput/jinput-platform/2.0.5/jinput-platform-2.0.5-natives-windows.jar" jinput-platform-natives-windows.jar
fetch_lib "$MC_LIB/net/java/jinput/jinput-platform/2.0.5/jinput-platform-2.0.5-natives-linux.jar" jinput-platform-natives-linux.jar
# 社区 arm64 natives (Apple Silicon)
fetch_lib "https://github.com/Dungeons-Guide/lwjgl/releases/download/2.9.4-20150209-mmachina.2-syeyoung.1/lwjgl-platform-2.9.4-nightly-20150209-natives-osx-arm64.jar" lwjgl-platform-natives-osx-arm64.jar

# MITE 客户端 jar —— 必须是 classpath 的第一个
copy_local_lib "com.mite" "mite-client" "1.6.4-MITE" \
  "$GAME_DIR/versions/1.6.4-MITE/1.6.4-MITE.jar"
# FishModLoader (MITE 的加载器)
copy_local_lib "net.xiaoyu233.fishmodloader" "fishmodloader" "v3.4.4" \
  "$GAME_DIR/libraries/net/xiaoyu233/fishmodloader/fishmodloader/v3.4.4/FishModLoader.jar"
# argo (MITE 的小工具库)
copy_local_lib "argo" "argo" "2.25_fixed" \
  "$GAME_DIR/libraries/argo/argo/2.25_fixed/argo-2.25_fixed.jar"
# LWJGL Java 端
copy_local_lib "org.lwjgl.lwjgl" "lwjgl" "2.9.4-nightly-20150209" \
  "$LIBCACHE/lwjgl-2.9.4-nightly-20150209.jar"
copy_local_lib "org.lwjgl.lwjgl" "lwjgl_util" "2.9.4-nightly-20150209" \
  "$LIBCACHE/lwjgl_util-2.9.4-nightly-20150209.jar"
# 1.6.4 的其余依赖(与本机 launch-mite.sh 的 classpath 一致)
copy_local_lib "net.sf.jopt-simple" "jopt-simple" "5.0.4" \
  "$GAME_DIR/libraries/net/sf/jopt-simple/jopt-simple/5.0.4/jopt-simple-5.0.4.jar"
copy_local_lib "com.paulscode" "codecjorbis" "20101023" \
  "$GAME_DIR/libraries/com/paulscode/codecjorbis/20101023/codecjorbis-20101023.jar"
copy_local_lib "com.paulscode" "codecwav" "20101023" \
  "$GAME_DIR/libraries/com/paulscode/codecwav/20101023/codecwav-20101023.jar"
copy_local_lib "com.paulscode" "libraryjavasound" "20101123" \
  "$GAME_DIR/libraries/com/paulscode/libraryjavasound/20101123/libraryjavasound-20101123.jar"
copy_local_lib "com.paulscode" "librarylwjglopenal" "20100824" \
  "$GAME_DIR/libraries/com/paulscode/librarylwjglopenal/20100824/librarylwjglopenal-20100824.jar"
copy_local_lib "com.paulscode" "soundsystem" "20120107" \
  "$GAME_DIR/libraries/com/paulscode/soundsystem/20120107/soundsystem-20120107.jar"
copy_local_lib "org.bouncycastle" "bcprov-jdk15on" "1.47" \
  "$GAME_DIR/libraries/org/bouncycastle/bcprov-jdk15on/1.47/bcprov-jdk15on-1.47.jar"
copy_local_lib "com.google.guava" "guava" "32.1.2-jre" \
  "$GAME_DIR/libraries/com/google/guava/guava/32.1.2-jre/guava-32.1.2-jre.jar"
copy_local_lib "com.google.guava" "guava" "28.0" \
  "$GAME_DIR/libraries/com/google/guava/guava/28.0/guava-28.0.jar"
copy_local_lib "org.apache.commons" "commons-lang3" "3.14.0" \
  "$GAME_DIR/libraries/org/apache/commons/commons-lang3/3.14.0/commons-lang3-3.14.0.jar"
copy_local_lib "commons-io" "commons-io" "2.15.1" \
  "$GAME_DIR/libraries/commons-io/commons-io/2.15.1/commons-io-2.15.1.jar"
copy_local_lib "net.java.jinput" "jinput" "2.0.5" \
  "$GAME_DIR/libraries/net/java/jinput/jinput/2.0.5/jinput-2.0.5.jar"
copy_local_lib "net.java.jutils" "jutils" "1.0.0" \
  "$GAME_DIR/libraries/net/java/jutils/jutils/1.0.0/jutils-1.0.0.jar"
copy_local_lib "com.google.code.gson" "gson" "2.10.1" \
  "$GAME_DIR/libraries/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar"
copy_local_lib "it.unimi.dsi" "fastutil" "8.5.12" \
  "$GAME_DIR/libraries/it/unimi/dsi/fastutil/8.5.12/fastutil-8.5.12.jar"
copy_local_lib "org.ow2.asm" "asm" "9.3" \
  "$GAME_DIR/libraries/org/ow2/asm/asm/9.3/asm-9.3.jar"
copy_local_lib "org.ow2.asm" "asm-analysis" "9.3" \
  "$GAME_DIR/libraries/org/ow2/asm/asm-analysis/9.3/asm-analysis-9.3.jar"
copy_local_lib "org.ow2.asm" "asm-commons" "9.3" \
  "$GAME_DIR/libraries/org/ow2/asm/asm-commons/9.3/asm-commons-9.3.jar"
copy_local_lib "org.ow2.asm" "asm-tree" "9.3" \
  "$GAME_DIR/libraries/org/ow2/asm/asm-tree/9.3/asm-tree-9.3.jar"
copy_local_lib "org.ow2.asm" "asm-util" "9.3" \
  "$GAME_DIR/libraries/org/ow2/asm/asm-util/9.3/asm-util-9.3.jar"

# natives 的本地副本: 坐标里带 classifier, 文件名必须带 classifier,
# 这样 persistMmcStandaloneVersion 才会把它放到 legacy natives 映射算出的那个精确路径。
copy_local_lib "org.lwjgl.lwjgl" "lwjgl-platform" "2.9.4-nightly-20150209:natives-osx" \
  "$LIBCACHE/lwjgl-platform-natives-osx.jar"
copy_local_lib "org.lwjgl.lwjgl" "lwjgl-platform" "2.9.4-nightly-20150209:natives-windows" \
  "$LIBCACHE/lwjgl-platform-natives-windows.jar"
copy_local_lib "org.lwjgl.lwjgl" "lwjgl-platform" "2.9.4-nightly-20150209:natives-linux" \
  "$LIBCACHE/lwjgl-platform-natives-linux.jar"
copy_local_lib "org.lwjgl.lwjgl" "lwjgl-platform" "2.9.4-nightly-20150209-arm64:natives-osx-arm64" \
  "$LIBCACHE/lwjgl-platform-natives-osx-arm64.jar"
copy_local_lib "net.java.jinput" "jinput-platform" "2.0.5:natives-osx" \
  "$LIBCACHE/jinput-platform-natives-osx.jar"
copy_local_lib "net.java.jinput" "jinput-platform" "2.0.5:natives-windows" \
  "$LIBCACHE/jinput-platform-natives-windows.jar"
copy_local_lib "net.java.jinput" "jinput-platform" "2.0.5:natives-linux" \
  "$LIBCACHE/jinput-platform-natives-linux.jar"

# ---------------------------------------------------------------- 3. 版本 patch
python3 - "$PACK" "$LIBCACHE" "$PACK_VERSION" "$VERSION_ID" <<'PY'
import hashlib, json, os, sys

pack, libcache, PACK_VERSION, VERSION_ID = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]

def sha1(path):
    h = hashlib.sha1()
    with open(path, 'rb') as f:
        for chunk in iter(lambda: f.read(1 << 20), b''):
            h.update(chunk)
    return h.hexdigest()

# ---------------- 随包携带的本地库 ----------------
# 顺序 = classpath 顺序, 必须与本机 launch-mite.sh 一致:
#   * com.mite:mite-client 必须排第一 —— FishModLoader 用"第一个含
#     net.minecraft.client.main.Main 的 jar"定位 Minecraft jar 并做重映射,
#     排在后面会被原版 client.jar 抢先, mixin 立刻失败。
#   * fishmodloader 排倒数第二 —— 它内置了 2012 年的旧 gson 与旧 guava,
#     排在真 gson/guava 前面会让 ModMenu 报
#     NoSuchMethodError: com.google.gson.JsonParser.parseReader。
#   * XMCL 解析版本时按 group:artifact 去重(同名只保留最后一个, packages/core/version.ts:545-556),
#     所以 guava 只能留一个版本: 保留 32.1.2-jre, 放在 fishmodloader 之前。
LOCAL = [
    ("com.mite:mite-client:1.6.4-MITE", None),
    ("net.sf.jopt-simple:jopt-simple:5.0.4", None),
    ("com.paulscode:codecjorbis:20101023", None),
    ("com.paulscode:codecwav:20101023", None),
    ("com.paulscode:libraryjavasound:20101123", None),
    ("com.paulscode:librarylwjglopenal:20100824", None),
    ("com.paulscode:soundsystem:20120107", None),
    ("argo:argo:2.25_fixed", None),
    ("org.bouncycastle:bcprov-jdk15on:1.47", None),
    ("com.google.guava:guava:32.1.2-jre", None),
    ("org.apache.commons:commons-lang3:3.14.0", None),
    ("commons-io:commons-io:2.15.1", None),
    ("net.java.jinput:jinput:2.0.5", None),
    ("net.java.jutils:jutils:1.0.0", None),
    ("com.google.code.gson:gson:2.10.1", None),
    ("it.unimi.dsi:fastutil:8.5.12", None),
    ("org.ow2.asm:asm:9.3", None),
    ("org.ow2.asm:asm-analysis:9.3", None),
    ("org.ow2.asm:asm-commons:9.3", None),
    ("org.ow2.asm:asm-tree:9.3", None),
    ("org.ow2.asm:asm-util:9.3", None),
    ("org.lwjgl.lwjgl:lwjgl:2.9.4-nightly-20150209", "lwjgl-2.9.4-nightly-20150209.jar"),
    ("org.lwjgl.lwjgl:lwjgl_util:2.9.4-nightly-20150209", "lwjgl_util-2.9.4-nightly-20150209.jar"),
    ("net.xiaoyu233.fishmodloader:fishmodloader:v3.4.4", None),
]
# natives 的本地副本 (坐标带 classifier)
LOCAL += [
    ("org.lwjgl.lwjgl:lwjgl-platform:2.9.4-nightly-20150209:natives-osx", "lwjgl-platform-natives-osx.jar"),
    ("org.lwjgl.lwjgl:lwjgl-platform:2.9.4-nightly-20150209:natives-windows", "lwjgl-platform-natives-windows.jar"),
    ("org.lwjgl.lwjgl:lwjgl-platform:2.9.4-nightly-20150209:natives-linux", "lwjgl-platform-natives-linux.jar"),
    ("org.lwjgl.lwjgl:lwjgl-platform:2.9.4-nightly-20150209-arm64:natives-osx-arm64", "lwjgl-platform-natives-osx-arm64.jar"),
    ("net.java.jinput:jinput-platform:2.0.5:natives-osx", "jinput-platform-natives-osx.jar"),
    ("net.java.jinput:jinput-platform:2.0.5:natives-windows", "jinput-platform-natives-windows.jar"),
    ("net.java.jinput:jinput-platform:2.0.5:natives-linux", "jinput-platform-natives-linux.jar"),
]

def maven_path(name):
    body = name.split('@')[0]
    parts = body.split(':')
    group, artifact, version = parts[0], parts[1], parts[2]
    classifier = parts[3] if len(parts) > 3 else ''
    gpath = group.replace('.', '/')
    fn = f"{artifact}-{version}" + (f"-{classifier}" if classifier else "") + ".jar"
    return f"{gpath}/{artifact}/{version}/{fn}"

libraries = []
# 1) MITE 客户端 jar 必须排第一 —— FishModLoader 用"第一个含
#    net.minecraft.client.main.Main 的 jar"来定位 Minecraft jar 并做重映射
libraries.append({"name": "com.mite:mite-client:1.6.4-MITE", "MMC-hint": "local"})

for name, _ in LOCAL[1:]:
    libraries.append({"name": name, "MMC-hint": "local"})

# 2) natives 条目(带 downloads.classifiers, 指向随包携带的同一个文件)
#    注意 legacy "natives" 映射的 key 必须是操作系统名(osx/windows/linux),
#    value 才是 classifier; packages/core/version.ts resolveLibrary 用
#    lib.natives[platform.name] 取 classifier, 取不到就整条丢弃。
def native_entry(artifact_version, natives_map, files, rules):
    """natives_map: {os: classifier}; files: {classifier: 随包文件名}"""
    cls = {}
    for os_name, classifier in natives_map.items():
        fn = files[classifier]
        cls[classifier] = {
            "path": maven_path(f"{artifact_version}:{classifier}"),
            "url": "https://libraries.minecraft.net/" + maven_path(f"{artifact_version}:{classifier}"),
            "sha1": sha1(os.path.join(libcache, fn)),
            "size": os.path.getsize(os.path.join(libcache, fn)),
        }
    return {
        "name": artifact_version,
        "downloads": {"classifiers": cls},
        "extract": {"exclude": ["META-INF/"]},
        "natives": natives_map,
        "rules": rules,
    }

X64 = [{"action": "allow", "os": {"name": "osx", "arch": "x64"}},
       {"action": "allow", "os": {"name": "windows"}},
       {"action": "allow", "os": {"name": "linux"}}]
ARM = [{"action": "allow", "os": {"name": "osx", "arch": "arm64"}}]

libraries.append(native_entry(
    "org.lwjgl.lwjgl:lwjgl-platform:2.9.4-nightly-20150209",
    {"osx": "natives-osx", "windows": "natives-windows", "linux": "natives-linux"},
    {"natives-osx": "lwjgl-platform-natives-osx.jar",
     "natives-windows": "lwjgl-platform-natives-windows.jar",
     "natives-linux": "lwjgl-platform-natives-linux.jar"},
    X64))
libraries.append(native_entry(
    "org.lwjgl.lwjgl:lwjgl-platform:2.9.4-nightly-20150209-arm64",
    {"osx": "natives-osx-arm64"},
    {"natives-osx-arm64": "lwjgl-platform-natives-osx-arm64.jar"},
    ARM))
libraries.append(native_entry(
    "net.java.jinput:jinput-platform:2.0.5",
    {"osx": "natives-osx", "windows": "natives-windows", "linux": "natives-linux"},
    {"natives-osx": "jinput-platform-natives-osx.jar",
     "natives-windows": "jinput-platform-natives-windows.jar",
     "natives-linux": "jinput-platform-natives-linux.jar"},
    X64))

patch = {
    "formatVersion": 1,
    "uid": "net.minecraft",
    "version": VERSION_ID,
    "name": f"MITE ITF-Reborn {PACK_VERSION}",
    # FishModLoader 的 relaunch 入口, 不是原版 Main
    "mainClass": "net.xiaoyu233.fml.relaunch.client.Main",
    # legacy 1.6.4 参数格式 (XMCL 会把 minecraftArguments 转成 arguments)
    "minecraftArguments": (
        "--username ${auth_player_name} --session ${auth_session} "
        "--version ${version_name} --gameDir ${game_directory} "
        "--assetsDir ${game_assets} --accessToken ${auth_access_token} --uuid ${auth_uuid}"
    ),
    "assets": "legacy",
    "assetIndex": {
        "id": "legacy",
        "sha1": "770572e819335b6c0a053f8378ad88eda189fc14",
        "size": 109634,
        "totalSize": 153475165,
        "url": "https://launchermeta.mojang.com/v1/packages/770572e819335b6c0a053f8378ad88eda189fc14/legacy.json",
    },
    "type": "release",
    "time": "2013-09-19T11:52:37-04:00",
    "releaseTime": "2013-09-19T11:52:37-04:00",
    "minimumLauncherVersion": 4,
    # 本机用的是 arm64 原生 openjdk@17; XMCL 会按此自动准备对应架构的 Java 17
    "compatibleJavaMajors": [17],
    "javaVersion": {"majorVersion": 17, "component": "java-runtime-gamma"},
    "libraries": libraries,
    # 必需 JVM 参数 (实例 vmOptions, 原样传给 JVM)
    "+jvmArgs": [
        "-Duser.language=en",
        "-Duser.country=US",
        "-Dfile.encoding=UTF-8",
    ],
}

os.makedirs(os.path.join(pack, 'patches'), exist_ok=True)
with open(os.path.join(pack, 'patches', 'net.minecraft.json'), 'w') as f:
    json.dump(patch, f, indent=2, ensure_ascii=False)

with open(os.path.join(pack, 'mmc-pack.json'), 'w') as f:
    json.dump({
        "formatVersion": 1,
        "components": [{"uid": "net.minecraft", "version": VERSION_ID}],
        "instance_type": "minecraft",
    }, f, indent=2)

with open(os.path.join(pack, 'instance.cfg'), 'w') as f:
    f.write(f"""[Instance]
name=MITE-ITF-Reborn-{PACK_VERSION}
iconKey=minecraft
OverrideCommands=false
MinMemAlloc=2048
MaxMemAlloc=4096
ShowConsole=false
LaunchMaximized=false
MinecraftWinHeight=720
MinecraftWinWidth=1280
""")
PY

# ---------------------------------------------------------------- 3.5 发布前安全检查
# 分享包绝不能带个人凭证。上面已经把两个凭证文件换成了空模板,
# 这里再断言一次 —— 防止以后改脚本时漏掉覆盖步骤, 悄悄把凭证发出去。
SEC_FAIL=0
LS="$PACK/minecraft/config/littleskin.properties"
if [ -f "$LS" ] && grep -qE '^(password|accessToken|account|profile|profileId)=[^[:space:]]' "$LS"; then
  echo "⚠️ 打包中止: config/littleskin.properties 仍有非空凭证" >&2
  SEC_FAIL=1
fi
NM="$PACK/minecraft/config/netmusic-player-vip-cookies.json"
if [ -f "$NM" ] && grep -qE '"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-' "$NM"; then
  echo "⚠️ 打包中止: config/netmusic-player-vip-cookies.json 仍含玩家 cookie" >&2
  SEC_FAIL=1
fi
MOD_COUNT="$(find "$PACK/minecraft/mods" -maxdepth 1 -type f -name '*.jar' | wc -l | tr -d ' ')"
if [ "$MOD_COUNT" -ne "$EXPECTED_MOD_COUNT" ]; then
  echo "⚠️ 打包中止: 包内 mod 数量为 $MOD_COUNT，预期 $EXPECTED_MOD_COUNT（见 share/pack.env）" >&2
  SEC_FAIL=1
fi
for kw in $FORBIDDEN_MOD_KEYWORDS; do
  if find "$PACK/minecraft/mods" -maxdepth 1 -type f -iname "*${kw}*" | grep -q .; then
    echo "⚠️ 打包中止: mods/ 里出现禁止进包的 mod: $kw" >&2
    SEC_FAIL=1
  fi
done
for rel in $FORBIDDEN_CONFIG_PATHS; do
  if [ -e "$PACK/minecraft/config/$rel" ]; then
    echo "⚠️ 打包中止: config/ 里出现禁止进包的路径: $rel" >&2
    SEC_FAIL=1
  fi
done
if find "$PACK/minecraft/config" -type f -name '*.log' | grep -q .; then
  echo "⚠️ 打包中止: config/ 里仍有日志文件（*.log）" >&2
  SEC_FAIL=1
fi
if [ "$SEC_FAIL" -ne 0 ]; then
  echo "分享包已中止生成, 请先清理个人凭证/禁止文件。" >&2
  exit 1
fi
echo "✔ 输入检查通过: $MOD_COUNT 个 mod / 无禁止 mod 与日志 / 凭证为空模板"

# ---------------------------------------------------------------- 4. 打包
# 用 python 的 zipfile 而不是 macOS 自带的 zip:
# Info-ZIP 会把非 ASCII 文件名按本地代码页(GBK)存进包, 解压出来是乱码。
python3 - "$WORK" "$ZIP" "$PACK_ID" <<'PY'
import os, sys, zipfile

work, zip_path, pack_id = sys.argv[1], sys.argv[2], sys.argv[3]
root = os.path.join(work, pack_id)
if os.path.exists(zip_path):
    os.remove(zip_path)
count = 0
with zipfile.ZipFile(zip_path, 'w', zipfile.ZIP_DEFLATED, compresslevel=6) as z:
    for base, dirs, files in os.walk(root):
        dirs[:] = [d for d in dirs if d != '.DS_Store']
        for name in sorted(files):
            if name == '.DS_Store':
                continue
            full = os.path.join(base, name)
            z.write(full, os.path.relpath(full, work))
            count += 1
print(f"已生成: {zip_path}")
print(f"大小: {os.path.getsize(zip_path) / 1024 / 1024:.0f}M")
print(f"文件数: {count}")
PY

# 对最终 zip 再做一次独立校验（mod 数量、禁止项、凭证、文档计数）
"$OUT_DIR/verify-pack.sh" "$ZIP"
