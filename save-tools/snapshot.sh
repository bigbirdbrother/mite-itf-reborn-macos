#!/bin/bash
# ============================================================
#  MITE 存档快照 —— 把当前存档提交到 GitHub 私有仓库
#
#  用法：
#    ./snapshot.sh "备注"            存一版
#    ./snapshot.sh "备注" --force    游戏运行中也强制存（不推荐）
#
#  原理：
#    本地不保留 git 历史。每次在临时目录浅克隆（--depth=1）云端最新版本，
#    用当前存档覆盖进去后提交推送，临时目录随即销毁。
#    —— 本地磁盘恒定只有一份存档（约 4MB），完整历史全部在 GitHub。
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

MSG=""
FORCE=0
for a in "$@"; do
  case "$a" in
    --force) FORCE=1 ;;
    *) if [ -z "$MSG" ]; then MSG="$a"; fi ;;
  esac
done
[ -z "$MSG" ] && MSG="存档 $(date '+%Y-%m-%d %H:%M')"

# 游戏运行时会写入半截文件，存出来的档回档时不可靠 —— 先拦一道
if [ "$FORCE" -eq 0 ] && pgrep -f "net.xiaoyu233.fml.relaunch.client.Main" >/dev/null 2>&1; then
  echo "⚠  检测到 MITE 正在运行：存档可能只写了一半，这个回档点不可靠。"
  echo "   建议先退出游戏再存版。确实要继续请加 --force。"
  exit 1
fi

TMP="$(mktemp -d "${TMPDIR:-/tmp}/mite-snapshot.XXXXXX")"
# 清理失败不影响脚本结果；不要 cd 进临时目录，否则清理会被安全机制拦下
trap 'rm -rf "$TMP" >/dev/null 2>&1 || true' EXIT

REPO="$TMP/repo"

echo "→ 浅克隆云端最新版本…"
git clone -q --depth=1 "$REPO_URL" "$REPO"

echo "→ 同步当前存档…"
# 必须带 --delete：云端有、存档目录里已经没有的文件（回档后消失的区块等）
# 要从工作区删掉，git add -A 才能把它记为删除、真正同步到云端。
# --exclude 的文件（.git / .DS_Store / session.lock）受保护，不会被 --delete 删掉。
rsync -a --delete --exclude='.git' --exclude='.DS_Store' --exclude='session.lock' "$SAVE_DIR/" "$REPO/"

git -C "$REPO" add -A            # 同时记录新增、修改和删除
if git -C "$REPO" diff --cached --quiet; then
  echo "✓ 存档与云端最新版本一致，无需提交。"
  exit 0
fi

git -C "$REPO" commit -q -m "$MSG"

echo "→ 推送到 GitHub…"
if git -C "$REPO" push -q origin HEAD:main 2>"$TMP/push.err"; then
  :
else
  cat "$TMP/push.err" >&2
  if grep -q "shallow update not allowed" "$TMP/push.err"; then
    # 云端历史被改写过，浅克隆的边界提交在云端已不存在。
    # 完整克隆云端，把这一版存档作为新提交叠加上去——云端旧历史一点不丢。
    echo "→ 云端历史与本地边界不匹配，改为在云端最新历史上重新提交…"
    rm -rf "$REPO"
    git clone -q "$REPO_URL" "$REPO"
    rsync -a --delete --exclude='.git' --exclude='.DS_Store' --exclude='session.lock' "$SAVE_DIR/" "$REPO/"
    git -C "$REPO" add -A
    git -C "$REPO" commit -q -m "$MSG"
    git -C "$REPO" push -q origin HEAD:main
  else
    exit 1
  fi
fi

echo "✓ 已保存到 GitHub：$MSG"
git -C "$REPO" log -1 --format='   %h  %ad  %s' --date=format:'%Y-%m-%d %H:%M'
