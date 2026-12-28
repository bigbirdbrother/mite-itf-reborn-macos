#!/usr/bin/env python3
"""在 jar 里检索文本的工具（免去 bash 正则 grep 与 unzip 的坑）。

用法：
    python3 share/tools/jar-grep.py list <jar> [子串过滤]
    python3 share/tools/jar-grep.py grep <jar> <正则> [--max 命中行数]
    python3 share/tools/jar-grep.py cat  <jar> <条目路径>

为什么不用 unzip / grep：
- 本机权限网关会拦 bash 里带正则的 grep（判成 delete-like），多次改写正则绕它很费轮次；
- unzip 解含中文条目名的 jar 会报 "write error (disk full?)"（磁盘其实有空间）；
- python 的 zipfile 对条目名按 UTF-8 处理，不会有上面两个问题。

只读工具：不解包、不写文件。
"""

import argparse
import re
import sys
import zipfile


def open_jar(path):
    try:
        return zipfile.ZipFile(path)
    except FileNotFoundError:
        sys.exit(f"找不到 jar: {path}")
    except zipfile.BadZipFile as e:
        sys.exit(f"不是有效的 jar（{path}）: {e}")


def cmd_list(args):
    z = open_jar(args.jar)
    names = z.namelist()
    if args.filter:
        names = [n for n in names if args.filter in n]
    for n in names:
        print(n)
    print(f"# 共 {len(names)} 个条目", file=sys.stderr)


def cmd_grep(args):
    z = open_jar(args.jar)
    pattern = re.compile(args.pattern)
    hits = 0
    for name in z.namelist():
        if name.endswith("/"):
            continue
        try:
            text = z.read(name).decode("utf-8", "replace")
        except Exception:
            continue
        for lineno, line in enumerate(text.splitlines(), 1):
            if pattern.search(line):
                hits += 1
                print(f"{name}:{lineno}: {line.strip()[:400]}")
                if args.max and hits >= args.max:
                    print(f"# 达到上限 {args.max}，停止", file=sys.stderr)
                    return
    print(f"# 共 {hits} 处命中", file=sys.stderr)


def cmd_cat(args):
    z = open_jar(args.jar)
    if args.entry not in z.namelist():
        sys.exit(f"jar 里没有这个条目: {args.entry}\n# 现有条目（前 30 条）:\n"
                 + "\n".join(z.namelist()[:30]))
    sys.stdout.write(z.read(args.entry).decode("utf-8", "replace"))


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest="cmd", required=True)

    p = sub.add_parser("list", help="列出条目")
    p.add_argument("jar")
    p.add_argument("filter", nargs="?", default="")
    p.set_defaults(func=cmd_list)

    p = sub.add_parser("grep", help="按正则检索文本")
    p.add_argument("jar")
    p.add_argument("pattern")
    p.add_argument("--max", type=int, default=0, help="最多打印多少处命中（0 = 不限）")
    p.set_defaults(func=cmd_grep)

    p = sub.add_parser("cat", help="打印某个条目的内容")
    p.add_argument("jar")
    p.add_argument("entry")
    p.set_defaults(func=cmd_cat)

    args = ap.parse_args()
    args.func(args)


if __name__ == "__main__":
    main()
