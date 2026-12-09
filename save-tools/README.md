# 存档工具速查

两个脚本。**完整说明见游戏目录下 `MITE/saves/1.6.4/README.md`**
（存档仓库地址在项目根目录 `.env` 的 `MITE_SAVES_REPO`，模板见 `.env.example`）

```bash
# 存一版
./snapshot.sh "备注"

# 回档：列出全部版本，交互选一个
./restore.sh

# 回档：直接指定序号（1 = 最新）
./restore.sh 2

# 回档：也可用 commit 号
./restore.sh b2f7624

# 回档到别处试跑，不动正式存档
./restore.sh 2 --to ~/Desktop/试一下

# 游戏在跑时强制执行（不推荐）
./snapshot.sh "备注" --force
```

**规矩：存版和回档前先退出游戏。** 脚本会检测 MITE 是否在运行并拒绝执行。

工作原理、故障排查、磁盘占用等，见上面提到的完整 README。
