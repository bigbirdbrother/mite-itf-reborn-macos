#!/bin/bash
# 打包 → 校验 → 上传并确认 release 资产（发布说明仍需按 docs/release.md 手动更新）
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=pack.env
source "$HERE/pack.env"
GAME_DIR="$(cd "$HERE/.." && pwd)"
ZIP="$HERE/$PACK_ZIP"

cd "$GAME_DIR"

echo "== 1/4 打包（内含输入检查与包体校验） =="
"$HERE/build-xmcl-pack.sh"

echo "== 2/4 独立校验包体 =="
"$HERE/verify-pack.sh" "$ZIP"

echo "== 3/4 检查工作区与 main 是否已推送 =="
if [ -n "$(git status --porcelain)" ]; then
  echo "⚠️ 工作区不干净，请先提交并推送再发版" >&2
  exit 1
fi
git fetch origin main --quiet
if [ "$(git rev-parse HEAD)" != "$(git rev-parse origin/main)" ]; then
  echo "⚠️ 本地 main 与 origin/main 不一致，请先推送" >&2
  exit 1
fi

echo "== 4/4 上传 release（大包经代理可能很慢，可能被工具转后台） =="
gh release view "$RELEASE_TAG" >/dev/null
gh release upload "$RELEASE_TAG" "$ZIP" --clobber

LOCAL_SIZE="$(wc -c < "$ZIP" | tr -d ' ')"
REMOTE_SIZE="$(gh release view "$RELEASE_TAG" --json assets \
  --jq ".assets[] | select(.name == \"$PACK_ZIP\") | .size" | head -1)"
if [ "$LOCAL_SIZE" != "$REMOTE_SIZE" ]; then
  echo "⚠️ 上传后大小不一致: 本地 $LOCAL_SIZE / 远端 ${REMOTE_SIZE:-缺失}" >&2
  exit 1
fi
echo "✔ release $RELEASE_TAG 已更新 $PACK_ZIP（$REMOTE_SIZE 字节）"
echo "提示: 如本次功能有变，按 docs/release.md 更新 release notes。"
