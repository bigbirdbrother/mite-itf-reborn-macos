#!/usr/bin/env bash
# MITE + FishModLoader 启动脚本 (Apple Silicon arm64 原生版)
# 用法: ./launch-mite.sh [玩家名] [最大堆MB] [初始堆MB]
#   例: ./launch-mite.sh Player          (默认 4096M / 2048M)
#       ./launch-mite.sh Player 6144     (只改最大堆)
#
# ===== 这个版本是 arm64 原生的, 不是 Rosetta 转译 =====
# 原来的安装脚本只带 x86_64 的 native 库, 于是整个游戏只能跑在
# Rosetta 转译下(JVM 和 native 全是 x86_64)。实测类 Minecraft 负载
# (实体遍历 + 分配 + 数组拷贝)在转译下比原生慢 1.5~1.6 倍, 这才是
# "卡、fps低" 的主因。
# 现在改成:
#   JVM    : /opt/homebrew/opt/openjdk@17/bin/java  (arm64 原生, 17.0.17)
#   native : versions/1.6.4-MITE/1.6.4-MITE-natives-arm64/
#              liblwjgl.dylib / openal.dylib  -> 纯 arm64
#   LWJGL  : Java 端 jar 换成配套的 2.9.4
#            (2.9.2 与 2.9.4 的类集合完全相同, 627 个类无增减,
#             所以 MITE 侧不需要任何改动)
#
# 两个必须记住的坑:
#   1) native 和 LWJGL jar 的版本必须配套。实测把 2.9.2 的 jar 配上
#      2.9.4 的 native, 会在 AppKit Thread 直接 SIGSEGV 崩溃,
#      错误是 "SIGSEGV at pc=..., SEGV_ACCERR"。
#   2) native 来自社区维护的 arm64 分支
#      (Dungeons-Guide/lwjgl, release 2.9.4-20150209-mmachina.2-syeyoung.1,
#       里面含 2025-02 修的 macOS 窗口 resize 崩溃), 原始上游 LWJGL 2
#      从 2015 年就停止维护, 没有 arm64 版本。
#
# 手柄(jinput): arm64 版没有对应的 libjinput-osx.jnilib, 所以手柄功能
# 不可用; 键盘鼠标不受影响。如果你需要手柄, 换回 ./launch-mite-x64.sh。
#
# 想回退到旧的 Rosetta x86_64 版本: ./launch-mite-x64.sh
# 想自己重新编译 native(需要 ant + JDK8):
#   https://github.com/kusaanko/lwjgl2-minecraft-arm64  (专为 MC<1.7 做的 arm64 分支)
#   https://shadowfacts.net/2022/lwjgl-arm64             (从零编译 LWJGL2 arm64 的全过程)
set -u

# 游戏目录 = 本脚本所在目录, 整个项目可以搬到任意路径
GAME_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LIBS="$GAME_DIR/libraries"
MITE_JAR="$GAME_DIR/versions/1.6.4-MITE/1.6.4-MITE.jar"
NATIVES="$GAME_DIR/versions/1.6.4-MITE/1.6.4-MITE-natives-arm64"
ASSETS_DIR="$GAME_DIR/assets/virtual/legacy"
JAVA_BIN="/opt/homebrew/opt/openjdk@17/bin/java"

# 可选：本地私有配置（.env 不进版本库，模板见 .env.example）
if [ -f "$GAME_DIR/.env" ]; then
  set -a
  . "$GAME_DIR/.env"
  set +a
fi

PLAYER="${1:-${MITE_PLAYER:-Player}}"
# 测试环境: Apple Silicon / 16GB 内存 / 10 核(4P+6E)。
# 堆: 上限 4G, 初始 2G。理由见下方注释里的实测表, 别随手改大。
MEM="${2:-4096}"
XMS="${3:-2048}"
UUID="$(printf 'OfflinePlayer:%s' "$PLAYER" | {
  if command -v md5 >/dev/null 2>&1; then
    md5 2>/dev/null | awk '{print $NF}'
  elif command -v md5sum >/dev/null 2>&1; then
    md5sum | awk '{print $1}'
  elif command -v openssl >/dev/null 2>&1; then
    openssl dgst -md5 | awk '{print $NF}'
  else
    printf '%032d' 0
  fi
} | awk '{ s=$0; o=substr(s,1,12) "3" substr(s,14,3) "8" substr(s,18);
          printf "%s-%s-%s-%s-%s", substr(o,1,8), substr(o,9,4), substr(o,13,4), substr(o,17,4), substr(o,21,12) }')"

CP="$MITE_JAR:$LIBS/net/sf/jopt-simple/jopt-simple/5.0.4/jopt-simple-5.0.4.jar:$LIBS/com/paulscode/codecjorbis/20101023/codecjorbis-20101023.jar:$LIBS/com/paulscode/codecwav/20101023/codecwav-20101023.jar:$LIBS/com/paulscode/libraryjavasound/20101123/libraryjavasound-20101123.jar:$LIBS/com/paulscode/librarylwjglopenal/20100824/librarylwjglopenal-20100824.jar:$LIBS/com/paulscode/soundsystem/20120107/soundsystem-20120107.jar:$LIBS/argo/argo/2.25_fixed/argo-2.25_fixed.jar:$LIBS/org/bouncycastle/bcprov-jdk15on/1.47/bcprov-jdk15on-1.47.jar:$LIBS/com/google/guava/guava/32.1.2-jre/guava-32.1.2-jre.jar:$LIBS/org/apache/commons/commons-lang3/3.14.0/commons-lang3-3.14.0.jar:$LIBS/commons-io/commons-io/2.15.1/commons-io-2.15.1.jar:$LIBS/net/java/jinput/jinput/2.0.5/jinput-2.0.5.jar:$LIBS/net/java/jutils/jutils/1.0.0/jutils-1.0.0.jar:$LIBS/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar:$LIBS/it/unimi/dsi/fastutil/8.5.12/fastutil-8.5.12.jar:$LIBS/org/ow2/asm/asm/9.3/asm-9.3.jar:$LIBS/org/ow2/asm/asm-analysis/9.3/asm-analysis-9.3.jar:$LIBS/org/ow2/asm/asm-commons/9.3/asm-commons-9.3.jar:$LIBS/org/ow2/asm/asm-tree/9.3/asm-tree-9.3.jar:$LIBS/org/ow2/asm/asm-util/9.3/asm-util-9.3.jar:$LIBS/org/lwjgl/lwjgl/lwjgl/2.9.4-nightly-20150209-arm64/lwjgl-2.9.4.jar:$LIBS/org/lwjgl/lwjgl/lwjgl_util/2.9.4-nightly-20150209-arm64/lwjgl_util-2.9.4.jar:$LIBS/net/xiaoyu233/fishmodloader/fishmodloader/v3.4.4/FishModLoader.jar:$LIBS/com/google/guava/guava/28.0/guava-28.0.jar"

cd "$GAME_DIR" || exit 1
# arm64 JDK 是 Homebrew 装的 openjdk@17 (当前 17.0.17 arm64)。
# 万一 brew 升级/卸载导致路径失效, 这里给出明确提示而不是报一堆 Java 异常。
if [ ! -x "$JAVA_BIN" ]; then
  echo "找不到 arm64 JDK: $JAVA_BIN" >&2
  echo "  修复: brew install openjdk@17" >&2
  echo "  或者改用 Rosetta 版本: ./launch-mite-x64.sh" >&2
  exit 1
fi
# -Duser.language=en -Duser.country=US 是必需的, 不是可选优化:
# MITE 1.6.4 的 FontRenderer.charWidth 只有 256 项, 在中文 locale 下渲染
# 主菜单列表时会取到索引 7493 而抛 ArrayIndexOutOfBoundsException 直接崩游戏
# (实测: LANG=zh_CN.UTF-8 必崩; 加上这两个属性后同样环境稳定运行)。
# 系统 LANG 不受影响, 只改 JVM 内的 locale。游戏内语言仍可在设置里选中文。
# (原先还有一条 -Dmixin.debug.countInjections=true, 已于 2026-12-12 移除, 见下方说明)
#
# ===== 针对 Apple Silicon / 16GB / 10 核实测调优的 JVM 参数 =====
# 每条参数都是在本机跑基准测出来的, 不是抄来的通用模板。
# 基准负载: 纯分配压力(3000 万次 8KB 分配, 存活集只有 ~0.5MB),
# 每种配置跑 3 轮取中位数, 同一台机器交替执行。
# 下面这张表用 arm64 JDK 17.0.17 跑(现在的默认运行时), 最后一列是
# 同样负载在 Rosetta 转译的 x86_64 JRE 上的耗时 —— 原生快 31%~33%,
# GC 停顿也全面更短。
#
# -Xmx4096M            堆上限 4G。16GB 机器上这是安全值: 实测游戏运行
#                       期间(主菜单)堆用量只有 124MB~675MB, 4G 只是上限
#                       不会预占; 同时给 macOS 和其它应用留足内存 ——
#                       实测启动前/运行中 vm.swapusage 都是 3440M(增量 0),
#                       系统空闲内存 56% -> 57%, 没有任何内存压力上升。
# -Xms2048M            初始堆 2G(不是 4G)。实测结论与直觉相反:
#                         Xms    GC次数  p50    p90    p99    max    总耗时  转译耗时
#                         1G     235    0.26   0.33   0.47   0.52   3779ms  5472ms
#                         2G     120    0.34   0.42   0.63   0.96   3831ms  5531ms
#                         3G      82    0.41   0.60   1.03   1.03   3964ms  5769ms
#                         4G      64    0.48   0.70   2.65   2.65   4088ms  6100ms
#                       (3 轮交错重复实验取中位数; 同一配置在不同轮次之间
#                        有 +-8% 的抖动, 所以 1G/2G 的差距不算显著。)
#                       初始堆越大, G1 给的年轻代就越大, 回收次数少了但
#                       单次要搬的东西更多, 总吞吐反而慢 ~8%。
#                       2G 是实测里停顿与吞吐的平衡点。
#                       堆不够时 G1 自己在 GC 周期里扩到 4G, 实测全程
#                       0 次 Full GC, 不需要一开始就把堆顶满。
# -XX:+UseG1GC          本机默认就是 G1, 显式写出以免被别处的配置改掉。
# 下面几条的对比数字是在 Rosetta x86_64 JRE 上测的(那时游戏只能转译运行),
# 换成 arm64 原生后 GC 参数的取舍不变, 只是绝对数值更好看。
# -XX:MaxGCPauseMillis=30
#                       给 G1 一个 30ms 停顿目标, 把回收摊平到多帧。
#                       实测去掉后同一配置的停顿尾部明显变差:
#                       p99 从 1.9ms 涨到 5.3~8.9ms(3 轮实测)。
# -XX:ParallelGCThreads=4 / -XX:ConcGCThreads=2
#                       GC 线程从默认 9 个降到 4 个(本机 4 性能核 + 6 能效核)。
#                       实测 9 线程 -> 4 线程: 总耗时 6216ms -> 6127ms,
#                       p50 0.94ms -> 0.63ms, p99 2.52ms -> 1.88ms。
#                       原因是 GC 线程和渲染线程抢的是同一批核,
#                       帧率靠渲染线程, GC 用 4 个线程就够。
# -XX:+AlwaysPreTouch   启动时把初始堆的物理页全部 touch 一遍, 运行期不再
#                       触发缺页中断(缺页是"突然卡一下"的常见来源)。
#                       实测对 GC 停顿本身没有可测收益(总耗时 6197 vs
#                       6127ms, 在噪声范围内), 代价是 JVM 启动多约
#                       0.3 秒(实测 108ms -> 400ms), 属于"消除未知抖动"
#                       的保险项, 不是实测收益项。
# -XX:ReservedCodeCacheSize=256m
#                       本机默认 240m。FML + Mixin 会生成海量类, 代码缓存
#                       不够时 JVM 会打印 CodeCache is full 并降级 JIT
#                       (表现为越玩越卡)。给到 256m 留余量。
# -XX:MaxMetaspaceSize=512m
#                       不设上限的话元空间会一路涨, 之后每次元数据 GC 都要
#                       扫全部已加载类, 越玩越卡。512m 对这套 mod 组合够用
#                       (实测启动后元空间只用了 41MB)。
#
# 明确没有采用的(用 x86_64 JRE 实测排除, 免得以后被"优化建议"误导;
# 基线 = 上面的最终配置, 5876/5893ms):
#   -XX:+UseStringDeduplication  堆峰值一点没降(2052M vs 2052M), 总耗时在
#                                噪声范围内(5563/5736ms vs 5876/5893ms),
#                                没有收益, 不加。
#   -XX:+UseSerialGC             总耗时与 G1 持平(5484/5667ms), 但停顿次数
#                                约 2 倍(258 次 vs 120 次): 单次更短却更频繁,
#                                帧时间更碎, 不如 G1。
#   -XX:+UseZGC                  实测慢 35%(7799/7955ms vs 5876/5893ms),
#                                且在 Rosetta 转译环境下 ZGC 的并发 GC
#                                线程在转译层上额外开销很大。
#   -XX:+UseShenandoahGC         实测 3 次 5962/7207/8446ms, 中位数比 G1
#                                基线慢约 22%(最差一次慢 43%), 转译环境下
#                                没有优势。
#
# 关于 -Dmixin.debug.countInjections=true(已于 2026-12-12 移除, 原因如下):
# 这条参数原先是给 FML v3.4.3 兜底的 —— 当时有三个 loader mixin 在 MITE R196 上
# 是坏的(其中 MinecraftServerTrans 的 @Inject 描述符写死了混淆名 Ljv;, 即
# net/minecraft/ServerPlayer, 而 FML 自己已把 jar 重映射成 named, 描述符对不上)。
#   不开校验: 坏 mixin 被"静默应用", 产出的字节码有问题, 症状是 JVM 退出码 0、
#     零异常输出、游戏根本不启动(最难查的那种)。
#   开了校验: Mixin 检出它们无效, 打印 warning 后跳过不应用, 游戏正常启动。
# 现在不再需要它, 两个原因:
#   1) 加载器已换成 FishModLoader v3.4.4, 上游 bug 已修 —— MinecraftServerTrans 的
#      注入目标已是命名描述符 (Lnet/minecraft/ServerPlayer;)V, 整个 3.4.4 jar 里
#      已经没有 Ljv;。实测去掉这条参数后游戏正常启动。
#   2) 它比想象中危险: 该开关让 Mixin 对"实际注入次数少于预期"的注入一律报错,
#      连作者显式标了 require=0(找不到就跳过)的可选注入也不例外。例如暮色森林的
#      FontRendererMixin 正是 require=0, 目的是在"更好的游戏设置"用 @Overwrite
#      覆盖 FontRenderer.getCharWidth 时主动让路; 开了这条参数, 这种主动让路会被
#      判成致命错误 InvalidInjectionException, 游戏起不来(2026-12-12 实测)。
# 排查用: 万一出现"JVM 退出码 0、零异常输出、游戏不启动", 临时把
#   -Dmixin.debug.countInjections=true 加回 VM 参数, Mixin 会打印哪些 mixin 无效,
#   照着提示找加载器作者(Q 群 858391850)反馈; 用完记得去掉。
#
# mod 数量从 5 增加到 70 后, 元空间与 JIT 代码缓存需求显著上升。
# ReservedCodeCacheSize / MaxMetaspaceSize 原值 (256m/512m) 是按 5 个 mod
# 测的, 加载 70 个 mod 时可能触发 "CodeCache is full" 降级 JIT
# (表现为越玩越卡) 或元空间 GC 频繁扫类。这里各留出余量;
# 内存总占用不变 (堆仍是 4G 上限)。
exec "$JAVA_BIN" \
  -Xms"${XMS}M" \
  -Xmx"${MEM}M" \
  -XX:+UseG1GC \
  -XX:MaxGCPauseMillis=30 \
  -XX:ParallelGCThreads=4 \
  -XX:ConcGCThreads=2 \
  -XX:+AlwaysPreTouch \
  -XX:ReservedCodeCacheSize=384m \
  -XX:MaxMetaspaceSize=768m \
  -Duser.language=en \
  -Duser.country=US \
  -Dfile.encoding=UTF-8 \
  -Djava.library.path="$NATIVES" \
  -Dorg.lwjgl.librarypath="$NATIVES" \
  -cp "$CP" \
  net.xiaoyu233.fml.relaunch.client.Main \
  --username "$PLAYER" \
  --session "$UUID" \
  --version "1.6.4-MITE" \
  --gameDir "$GAME_DIR" \
  --assetsDir "$ASSETS_DIR" \
  --accessToken "$UUID" \
  --uuid "$UUID"
