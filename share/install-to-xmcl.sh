#!/bin/bash
# 把 MITE ITF-Reborn 17.3.4 整合包手动装进 XMCL —— 给"不支持整合包 patches 的旧版 XMCL"用
#
# 背景:
#   XMCL 的"拖入 zip 自动导入"依赖新版(0.7x)的 MultiMC patches 支持:
#   它会把 patches/net.minecraft.json 烘焙成一个独立版本 json, 并按 MMC-hint:local
#   把随包携带的库拷进共享 libraries/。旧版 XMCL(如 0.52.7)没有这些能力,
#   拖入 zip 只会得到一个没有 mainClass、没有依赖的空实例。
#   这个脚本手工完成同样的事情, 在旧版 XMCL 上同样能玩。
#
# 用法:
#   ./install-to-xmcl.sh [XMCL 游戏根目录]
#   不给参数时脚本会自己猜, 猜不到就打印候选目录让你选。
#
# 做完之后:
#   1) 打开 XMCL → 左侧「设置」→ 找到「游戏目录/存储」, 确认就是这个根目录
#   2) XMCL 的「版本」列表里应该出现 ITF-Reborn-17.3.4, 点它旁边的「安装」把资源装上
#      (legacy 资源约 150 MB, XMCL 从 resources.download.minecraft.net 下载)
#   3) 「添加实例」→ 版本选 ITF-Reborn-17.3.4 → 建实例
#   4) 实例的「VM 设置」里确认有这两条(没有就手动加):
#        -Duser.language=en
#        -Duser.country=US
#        -Dmixin.debug.countInjections=true
#      内存 2048~4096 MB, 分辨率 1280x720
#   5) 启动。LittleSkin 照旧在实例目录的 config/littleskin.properties 里填。
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
ZIP="${ZIP:-$HERE/MITE-ITF-Reborn-17.3.4-xmcl.zip}"
ROOT="${1:-}"

if [ ! -f "$ZIP" ]; then
  echo "找不到整合包 zip: $ZIP" >&2
  exit 1
fi

# ---- 猜 XMCL 游戏根目录(里面应该有 versions/ libraries/ instances/) ----
if [ -z "$ROOT" ]; then
  for c in \
    "$HOME/Game/mc" \
    "$HOME/Library/Application Support/xmcl" \
    "$HOME/.xmcl" \
    "$HOME/Library/Application Support/xmcl/game" ; do
    if [ -d "$c/versions" ] && [ -d "$c/libraries" ]; then ROOT="$c"; break; fi
  done
fi
if [ -z "$ROOT" ] || [ ! -d "$ROOT/versions" ] || [ ! -d "$ROOT/libraries" ]; then
  echo "用法: $0 <XMCL 游戏根目录>" >&2
  echo "提示: 根目录里应该同时有 versions/ 和 libraries/ 两个子目录。" >&2
  exit 1
fi
ROOT="$(cd "$ROOT" && pwd)"
echo "XMCL 游戏根目录: $ROOT"

WORK="$(mktemp -d)"
trap 'cd /; rm -rf "$WORK"' EXIT
python3 -c "
import zipfile,sys
zipfile.ZipFile('$ZIP').extractall('$WORK')
"
PACK="$WORK/MITE-ITF-Reborn-17.3.4-xmcl"

# ---- 1. 把随包携带的库拷进共享 libraries/ (保持 maven 目录结构) ----
if [ -d "$PACK/libraries" ]; then
  (cd "$PACK/libraries" && find . -type f -name '*.jar' -print0 | while IFS= read -r -d '' f; do
    mkdir -p "$ROOT/libraries/$(dirname "$f")"
    cp -f "$f" "$ROOT/libraries/$f"
  done)
  echo "库已拷入 $ROOT/libraries"
fi

# ---- 2. 生成版本 json + 把 MITE 客户端 jar 放到版本主 jar 位置 ----
python3 - "$PACK" "$ROOT" <<'PY'
import json, os, shutil, sys

pack, root = sys.argv[1], sys.argv[2]
patch = json.load(open(os.path.join(pack, 'patches', 'net.minecraft.json'), encoding='utf-8'))

# MITE 客户端 jar 必须独占"版本主 jar"这个位置:
# FishModLoader 用"classpath 上第一个含 net.minecraft.client.main.Main 的 jar"
# 定位 Minecraft jar, 若同时还存在第二份(例如作为普通库), 就会加载到没被重映射的
# 那一份 → rustedironcore 的 ClientMainMixin 立刻失败。
version_dir = os.path.join(root, 'versions', 'ITF-Reborn-17.3.4')
os.makedirs(version_dir, exist_ok=True)
shutil.copyfile(
    os.path.join(pack, 'libraries', 'com', 'mite', 'mite-client', '1.6.4-MITE',
                 'mite-client-1.6.4-MITE.jar'),
    os.path.join(version_dir, 'ITF-Reborn-17.3.4.jar'),
)

libs = [l for l in patch['libraries'] if l.get('name') != 'com.mite:mite-client:1.6.4-MITE']

version = {
    'id': 'ITF-Reborn-17.3.4',
    'type': 'release',
    'mainClass': patch['mainClass'],
    'clientVersion': 'ITF-Reborn-17.3.4',
    'assets': patch['assets'],
    'assetIndex': patch['assetIndex'],
    'releaseTime': patch['releaseTime'],
    'time': patch['time'],
    'minimumLauncherVersion': 4,
    'compatibleJavaMajors': patch['compatibleJavaMajors'],
    'javaVersion': patch['javaVersion'],
    'libraries': libs,
    # 这里用现代 arguments 形式, 因为旧的 minecraftArguments 形式无法带
    # 那两条必需 JVM 参数; 同时要自己补上 -cp ${classpath}。
    'arguments': {
        'jvm': [
            '-Djava.library.path=${natives_directory}',
            '-Dminecraft.launcher.brand=${launcher_name}',
            '-Dminecraft.launcher.version=${launcher_version}',
            '-Duser.language=en',
            '-Duser.country=US',
            '-Dfile.encoding=UTF-8',
            '-Dmixin.debug.countInjections=true',
            '-cp',
            '${classpath}',
        ],
        'game': [
            '--username', '${auth_player_name}',
            '--session', '${auth_session}',
            '--version', '${version_name}',
            '--gameDir', '${game_directory}',
            '--assetsDir', '${game_assets}',
            '--accessToken', '${auth_access_token}',
            '--uuid', '${auth_uuid}',
        ],
    },
}

with open(os.path.join(version_dir, 'ITF-Reborn-17.3.4.json'), 'w', encoding='utf-8') as f:
    json.dump(version, f, indent=2, ensure_ascii=False)
print('版本 json 已写入', os.path.join(version_dir, 'ITF-Reborn-17.3.4.json'))
PY

# ---- 3. 顺带把实例侧的东西准备好(可选: 说明文件) ----
echo
echo "完成。接下来在 XMCL 里:"
echo "  1) 版本列表里找到 ITF-Reborn-17.3.4, 点「安装」把 legacy 资源装上(约 150 MB)"
echo "  2) 添加实例 → 版本选 ITF-Reborn-17.3.4"
echo "  3) 实例 VM 设置里加上: -Duser.language=en -Duser.country=US -Dmixin.debug.countInjections=true"
echo "  4) 内存 2048~4096 MB, 分辨率 1280x720, 然后启动"
