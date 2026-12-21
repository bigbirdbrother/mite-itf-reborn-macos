#!/bin/bash
# 校验已生成的 XMCL 分享包（不重新打包）。
# 用法：./share/verify-pack.sh [zip路径]
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=pack.env
source "$HERE/pack.env"
GAME_DIR="${GAME_DIR:-$(cd "$HERE/.." && pwd)}"
ZIP="${1:-$HERE/$PACK_ZIP}"

if [ ! -f "$ZIP" ]; then
  echo "⚠️ 找不到待校验的 zip: $ZIP" >&2
  exit 1
fi

python3 - "$ZIP" "$EXPECTED_MOD_COUNT" "$PACK_ID" "$GAME_DIR" \
  "$FORBIDDEN_MOD_KEYWORDS" "$FORBIDDEN_CONFIG_PATHS" <<'PY'
import json, os, re, sys, zipfile

zip_path, expected_mods, pack_id, game_dir, forbidden_mods, forbidden_configs = (
    sys.argv[1], int(sys.argv[2]), sys.argv[3], sys.argv[4], sys.argv[5], sys.argv[6]
)
errs = []
z = zipfile.ZipFile(zip_path)
names = z.namelist()
if not names:
    errs.append("zip 为空")
bad_root = [n for n in names if not n.startswith(pack_id + '/')]
if bad_root:
    errs.append(f"zip 顶层目录不是 {pack_id}/: {bad_root[0]}")

mods = [n for n in names if re.match(r'^[^/]+/minecraft/mods/[^/]+\.jar$', n)]
if len(mods) != expected_mods:
    errs.append(f"mod 数量为 {len(mods)}，预期 {expected_mods}（见 share/pack.env）")

for kw in forbidden_mods.split():
    hits = [n for n in mods if kw.lower() in n.lower()]
    if hits:
        errs.append(f"出现禁止进包的 mod（{kw}）: {hits[:3]}")
for rel in forbidden_configs.split():
    hit = [n for n in names if f"/minecraft/config/{rel}" in n]
    if hit:
        errs.append(f"出现禁止进包的 config 路径（{rel}）: {hit[0]}")
if any('/minecraft/mods-disabled/' in n for n in names):
    errs.append("包里出现了 mods-disabled/")
logs = [n for n in names if '/minecraft/config/' in n and n.endswith('.log')]
if logs:
    errs.append(f"config/ 里仍有日志文件: {logs[:3]}")

def read_entry(suffix):
    hit = [n for n in names if n.endswith(suffix)]
    return z.read(hit[0]).decode('utf-8', 'ignore') if hit else None

ls = read_entry('/minecraft/config/littleskin.properties')
if ls is None:
    errs.append("缺少 config/littleskin.properties 空模板")
elif re.search(r'^(password|accessToken|account|profile|profileId)=\S', ls, re.M):
    errs.append("config/littleskin.properties 仍有非空凭证")

nm = read_entry('/minecraft/config/netmusic-player-vip-cookies.json')
if nm is None:
    errs.append("缺少 config/netmusic-player-vip-cookies.json 空模板")
else:
    if re.search(r'"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-', nm):
        errs.append("netmusic-player-vip-cookies.json 仍含玩家 cookie")
    try:
        data = json.loads(nm)
        players = data.get('players') if isinstance(data, dict) else None
        if players:
            errs.append("netmusic-player-vip-cookies.json 的 players 非空")
    except Exception as e:
        errs.append(f"netmusic-player-vip-cookies.json 不是合法 JSON: {e}")

docs = [
    ('README.md', rf'\|\s*mod 总数\s*\|\s*{expected_mods}\b'),
    ('README.md', rf'{expected_mods}\s*个\s*mod'),
    ('README-advanced.md', rf'已安装的 mod（{expected_mods} 个）'),
    ('share/使用说明.md', rf'{expected_mods}\s*个\s*mod'),
]
for rel, pat in docs:
    path = os.path.join(game_dir, rel)
    if not os.path.exists(path):
        errs.append(f"缺少文档 {rel}")
        continue
    text = open(path, encoding='utf-8').read()
    if not re.search(pat, text):
        errs.append(f"{rel} 中的 mod 总数与 EXPECTED_MOD_COUNT={expected_mods} 不一致")

if errs:
    print("⚠️ 包体校验失败:", file=sys.stderr)
    for e in errs:
        print(f"  - {e}", file=sys.stderr)
    sys.exit(1)
print(f"✔ 包体验证通过: {len(mods)} 个 mod / {len(names)} 个文件 / 无禁止项 / 凭证为空 / 文档计数一致")
PY
