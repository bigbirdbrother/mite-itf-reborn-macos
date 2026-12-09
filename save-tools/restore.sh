#!/bin/bash
# ============================================================
#  MITE 存档回档 —— 从 GitHub 私有仓库取回某个历史版本
#
#  用法：
#    ./restore.sh                        列出云端版本，交互选择后回档
#    ./restore.sh <序号>                 回档到正式存档目录（序号 1 = 最新）
#    ./restore.sh <commit>               同上，也可直接给 commit 号
#    ./restore.sh <序号> --to <目录>     回档到指定目录（不动正式存档，安全试跑）
#    ./restore.sh <序号> --force         游戏运行中也强制覆盖
#
#  原理：
#    用 partial clone（--filter=blob:none）只取提交历史，不整包下载存档；
#    选中版本后按需下载该版本的文件，覆盖回目标目录。
#    回档后请重新启动游戏。
#
#  云端仓库：见项目根目录 .env 的 MITE_SAVES_REPO（模板 .env.example）
# ============================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# 本地私有配置（.env 不进版本库，模板见 .env.example）
if [ -f "$SCRIPT_DIR/../.env" ]; then
  set -a
  . "$SCRIPT_DIR/../.env"
  set +a
fi
SAVE_DIR="${SAVE_DIR:-$(cd "$SCRIPT_DIR/.." && pwd)/MITE/saves/1.6.4}"
REPO_URL="${REPO_URL:-${MITE_SAVES_REPO:-git@github.com:YOUR_GITHUB_USER/mite-saves.git}}"
case "$REPO_URL" in
  *YOUR_GITHUB_USER*|*"你的GitHub用户名"*)
    echo "未配置存档仓库：请在项目根目录的 .env 中设置 MITE_SAVES_REPO（模板见 .env.example）" >&2
    exit 1
    ;;
esac

TARGET=""
DEST="$SAVE_DIR"
FORCE=0
while [ $# -gt 0 ]; do
  case "$1" in
    --to)    DEST="$2"; shift 2 ;;
    --force) FORCE=1; shift ;;
    -*)      echo "未知参数：$1"; exit 2 ;;
    *)       if [ -z "$TARGET" ]; then TARGET="$1"; fi; shift ;;
  esac
done

# 覆盖正式存档前必须确认游戏已退出，否则游戏内存里的数据会把回档结果盖回去
if [ "$DEST" = "$SAVE_DIR" ] && [ "$FORCE" -eq 0 ]; then
  if pgrep -f "net.xiaoyu233.fml.relaunch.client.Main" >/dev/null 2>&1; then
    echo "⚠  检测到 MITE 正在运行：回档会覆盖正在使用的存档，游戏退出时的写入会盖掉回档结果。"
    echo "   请先退出游戏（或加 --force）。"
    exit 1
  fi
fi

TMP="$(mktemp -d "${TMPDIR:-/tmp}/mite-restore.XXXXXX")"
# 清理失败不影响脚本结果
trap 'rm -rf "$TMP" >/dev/null 2>&1 || true' EXIT

echo "→ 读取云端版本列表…"
# 只取提交历史，文件内容按需下载，列版本很快
git clone -q --filter=blob:none "$REPO_URL" "$TMP/repo"

# 序号（纯数字）→ 对应的 commit；非数字 → 当作 commit 号
resolve_target() {
  case "$1" in
    *[!0-9]*) printf '%s' "$1" ;;
    *) git -C "$TMP/repo" log --format='%h' | sed -n "${1}p" ;;
  esac
}

if [ -z "$TARGET" ]; then
  echo "云端版本（序号 1 = 最新）："
  git -C "$TMP/repo" log --date=format:'%Y-%m-%d %H:%M' --format='%h  %ad  %s' | cat -n
  echo
  printf "请输入要回档的序号（回车取消）："
  read -r N || true
  [ -z "${N:-}" ] && { echo "已取消。"; exit 0; }
  case "$N" in
    *[!0-9]*) echo "无效的序号：${N}（请输入数字）"; exit 1 ;;
  esac
  TARGET="$(resolve_target "$N")"
  if [ -z "$TARGET" ]; then echo "无效的序号：${N}"; exit 1; fi
else
  ORIG="$TARGET"
  TARGET="$(resolve_target "$TARGET")"
  if [ -z "$TARGET" ]; then echo "找不到版本：${ORIG}"; exit 1; fi
fi

# 确认目标确实是仓库里的一个提交
if ! git -C "$TMP/repo" cat-file -e "${TARGET}^{commit}" 2>/dev/null; then
  echo "找不到版本：${TARGET}"
  exit 1
fi

echo "→ 取出该版本的文件…"
git -C "$TMP/repo" checkout -q "$TARGET"

echo "→ 写回目标目录…"
mkdir -p "$DEST"
# 这里需要 --delete：旧版本里没有、现在却多出来的文件必须删掉，否则世界状态是拼凑的
# README.md 是说明文档，不跟着存档回档（否则回一次档就把自己看的文档弄没了）
rsync -a --delete --exclude='.git' --exclude='.DS_Store' --exclude='session.lock' --exclude='README.md' "$TMP/repo/" "$DEST/"

echo "✓ 回档完成：$TARGET"
git -C "$TMP/repo" log -1 --format='   %h  %ad  %s' --date=format:'%Y-%m-%d %H:%M'
echo "   目标目录：$DEST"
echo "   现在可以启动游戏了。"
