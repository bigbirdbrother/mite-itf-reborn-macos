#!/usr/bin/env python3
"""分享包契约校验：打包前查暂存目录（check-stage），交付前查最终 zip（check-zip）。

契约常量（版本、资产名、mod 总数、禁止项）只从同目录上一级的 share/pack.env 读取，
调用方无需重复传常量。两个子命令执行同一套规则，失败汇总到 stderr 并以非零退出。

用法：
    python3 share/tools/pack-guard.py check-stage <暂存目录> [--game-dir DIR]
    python3 share/tools/pack-guard.py check-zip <zip> [--game-dir DIR]

GAME_DIR（文档 mod 计数所在仓库根）默认取本仓库根目录，可用 --game-dir 或 GAME_DIR 环境变量覆盖。
"""

import argparse
import json
import os
import re
import sys
import zipfile
from pathlib import Path

SHARE_DIR = Path(__file__).resolve().parent.parent
REPO_ROOT = SHARE_DIR.parent
PACK_ENV = SHARE_DIR / "pack.env"


def load_pack_env(path=PACK_ENV):
    """解析 pack.env（VAR=value 形式，支持 ${VAR} 展开与引号），不调用 bash。"""
    if not path.is_file():
        sys.exit(f"⚠️ 找不到契约常量文件: {path}")
    values = {}
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, val = line.split("=", 1)
        key = key.strip()
        val = val.strip()
        if len(val) >= 2 and val[0] == val[-1] and val[0] in "\"'":
            val = val[1:-1]
        val = re.sub(
            r"\$\{(\w+)\}|\$(\w+)",
            lambda m: values.get(m.group(1) or m.group(2), ""),
            val,
        )
        values[key] = val
    required = [
        "PACK_VERSION",
        "PACK_ID",
        "EXPECTED_MOD_COUNT",
        "FORBIDDEN_MOD_KEYWORDS",
        "FORBIDDEN_CONFIG_PATHS",
    ]
    missing = [k for k in required if not values.get(k)]
    if missing:
        sys.exit(f"⚠️ {path} 缺少常量: {', '.join(missing)}")
    try:
        values["EXPECTED_MOD_COUNT"] = int(values["EXPECTED_MOD_COUNT"])
    except ValueError:
        sys.exit(f"⚠️ {path} 中的 EXPECTED_MOD_COUNT 不是整数: {values['EXPECTED_MOD_COUNT']!r}")
    return values


def entries_from_zip(zip_path, pack_id):
    try:
        zf = zipfile.ZipFile(zip_path)
    except FileNotFoundError:
        sys.exit(f"⚠️ 找不到待校验的 zip: {zip_path}")
    except zipfile.BadZipFile as e:
        sys.exit(f"⚠️ 不是有效的 zip（{zip_path}）: {e}")
    names = zf.namelist()

    def read_suffix(suffix):
        hit = [n for n in names if n.endswith(suffix)]
        return zf.read(hit[0]).decode("utf-8", "ignore") if hit else None

    return names, read_suffix


def entries_from_stage(stage_dir, pack_id):
    if not os.path.isdir(stage_dir):
        sys.exit(f"⚠️ 找不到待校验的暂存目录: {stage_dir}")
    names = []
    for base, dirs, files in os.walk(stage_dir):
        dirs.sort()
        rel_base = os.path.relpath(base, stage_dir)
        for d in dirs:
            rel = d if rel_base == "." else os.path.join(rel_base, d)
            names.append(f"{pack_id}/{rel.replace(os.sep, '/')}/")
        for f in files:
            rel = f if rel_base == "." else os.path.join(rel_base, f)
            names.append(f"{pack_id}/{rel.replace(os.sep, '/')}")

    def read_suffix(suffix):
        hit = [n for n in names if n.endswith(suffix)]
        if not hit:
            return None
        rel = hit[0][len(pack_id) + 1:]
        path = os.path.join(stage_dir, *rel.split("/"))
        if not os.path.isfile(path):
            return None
        with open(path, encoding="utf-8", errors="ignore") as f:
            return f.read()

    return names, read_suffix


def check_contract(names, read_entry, env, game_dir, *, root_check, mode):
    expected_mods = env["EXPECTED_MOD_COUNT"]
    pack_id = env["PACK_ID"]
    errs = []

    if root_check:
        if not names:
            errs.append("zip 为空")
        bad_root = [n for n in names if not n.startswith(pack_id + '/')]
        if bad_root:
            errs.append(f"zip 顶层目录不是 {pack_id}/: {bad_root[0]}")

    mods = [n for n in names if re.match(r'^[^/]+/minecraft/mods/[^/]+\.jar$', n)]
    if len(mods) != expected_mods:
        errs.append(f"mod 数量为 {len(mods)}，预期 {expected_mods}（见 share/pack.env）")

    for kw in env["FORBIDDEN_MOD_KEYWORDS"].split():
        hits = [n for n in mods if kw.lower() in n.lower()]
        if hits:
            errs.append(f"出现禁止进包的 mod（{kw}）: {hits[:3]}")
    for rel in env["FORBIDDEN_CONFIG_PATHS"].split():
        hit = [n for n in names if f"/minecraft/config/{rel}" in n]
        if hit:
            errs.append(f"出现禁止进包的 config 路径（{rel}）: {hit[0]}")
    if any('/minecraft/mods-disabled/' in n for n in names):
        errs.append("包里出现了 mods-disabled/")
    logs = [n for n in names if '/minecraft/config/' in n and n.endswith('.log')]
    if logs:
        errs.append(f"config/ 里仍有日志文件: {logs[:3]}")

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
        header = "⚠️ 包体校验失败:" if mode == "zip" else "⚠️ 暂存目录校验失败:"
        print(header, file=sys.stderr)
        for e in errs:
            print(f"  - {e}", file=sys.stderr)
        return 1

    if mode == "zip":
        print(f"✔ 包体验证通过: {len(mods)} 个 mod / {len(names)} 个文件 / 无禁止项 / 凭证为空 / 文档计数一致")
    else:
        print(f"✔ 暂存目录校验通过: {len(mods)} 个 mod / 无禁止项 / 凭证为空 / 文档计数一致")
    return 0


def resolve_game_dir(cli_value):
    return cli_value or os.environ.get("GAME_DIR") or str(REPO_ROOT)


def cmd_check_zip(args, env):
    game_dir = resolve_game_dir(getattr(args, "game_dir", None))
    names, read_entry = entries_from_zip(args.zip, env["PACK_ID"])
    return check_contract(names, read_entry, env, game_dir, root_check=True, mode="zip")


def cmd_check_stage(args, env):
    game_dir = resolve_game_dir(getattr(args, "game_dir", None))
    names, read_entry = entries_from_stage(args.stage, env["PACK_ID"])
    return check_contract(names, read_entry, env, game_dir, root_check=False, mode="stage")


def main():
    ap = argparse.ArgumentParser(
        description=__doc__,
        formatter_class=argparse.RawDescriptionHelpFormatter,
    )
    ap.add_argument(
        "--game-dir",
        default=None,
        help="文档 mod 计数所在仓库根（默认本仓库根，也可用 GAME_DIR 环境变量覆盖）",
    )
    sub = ap.add_subparsers(dest="cmd", required=True)

    p = sub.add_parser("check-stage", help="校验打包前的暂存目录")
    p.add_argument("stage", help="暂存目录（打包脚本里的 $PACK）")
    p.add_argument("--game-dir", default=argparse.SUPPRESS, help="同全局 --game-dir")
    p.set_defaults(func=cmd_check_stage)

    p = sub.add_parser("check-zip", help="校验最终 zip 分享包")
    p.add_argument("zip", help="待校验的 zip 路径")
    p.add_argument("--game-dir", default=argparse.SUPPRESS, help="同全局 --game-dir")
    p.set_defaults(func=cmd_check_zip)

    args = ap.parse_args()
    env = load_pack_env()
    sys.exit(args.func(args, env))


if __name__ == "__main__":
    main()
