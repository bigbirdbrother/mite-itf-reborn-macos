#!/bin/bash
# 校验已生成的 XMCL 分享包（不重新打包）。
# 用法：./share/verify-pack.sh [zip路径]
# 规则实现统一在 share/tools/pack-guard.py，这里只转调 check-zip。
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=pack.env
source "$HERE/pack.env"
GAME_DIR="${GAME_DIR:-$(cd "$HERE/.." && pwd)}"
ZIP="${1:-$HERE/$PACK_ZIP}"

exec python3 "$HERE/tools/pack-guard.py" check-zip "$ZIP" --game-dir "$GAME_DIR"
