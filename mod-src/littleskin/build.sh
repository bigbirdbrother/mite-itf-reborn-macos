#!/usr/bin/env bash
# 编译 LittleSkin Loader (MITE 1.6.4 + FishModLoader 3.4.4)
#
# 编译 classpath 用的是 .fml/remappedJars/ 里那份"开发用命名空间"的 MITE jar,
# 里面类名是扁平的 net/minecraft/*.class, 正好和运行时一致(游戏跑的就是这份 remapped jar)。
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SRC="$ROOT/mod-src/littleskin"
OUT="$ROOT/mod-src/littleskin/build"
GAME_JAR="$ROOT/.fml/remappedJars/1.6.4-MITE.jar-3.4.4.jar"
FML_JAR="$ROOT/libraries/net/xiaoyu233/fishmodloader/fishmodloader/v3.4.4/FishModLoader.jar"
GSON_JAR="$ROOT/libraries/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar"
VERSION="1.3.0"

for f in "$GAME_JAR" "$FML_JAR" "$GSON_JAR"; do
  [ -f "$f" ] || { echo "缺少依赖: $f"; exit 1; }
done

rm -rf "$OUT/classes"
mkdir -p "$OUT/classes"

echo "==> 编译 Java 源码"
find "$SRC/src/main/java" -name '*.java' > "$OUT/sources.txt"
# -proc:none: 关掉 mixin 的注解处理器。
# 它的作用是编译期校验 + 生成 refmap(混淆映射表)。MITE 的运行时跑的就是
# remapped jar(类名已经是 net/minecraft.* 这样的开发命名空间), 不需要 refmap,
# 和 mods/BreadSkin-1.6.0.jar 一样(它里面也没有 refmap)。
javac -nowarn -proc:none -encoding UTF-8 \
  -cp "$GAME_JAR:$FML_JAR:$GSON_JAR" \
  -d "$OUT/classes" \
  @"$OUT/sources.txt"

echo "==> 拷贝资源"
cp -R "$SRC/src/main/resources/." "$OUT/classes/"

echo "==> 打包"
jar --create --file "$OUT/LittleSkinLoader-$VERSION.jar" -C "$OUT/classes" .

echo "==> 安装到 mods/"
cp "$OUT/LittleSkinLoader-$VERSION.jar" "$ROOT/mods/LittleSkinLoader-$VERSION.jar"

echo "完成: $ROOT/mods/LittleSkinLoader-$VERSION.jar"
