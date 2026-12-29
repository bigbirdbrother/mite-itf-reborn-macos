# 打包与发布（Release Runbook）

版本号、资产名、预期 mod 数和禁止进包项统一在 `share/pack.env`；当前 `PACK_VERSION=17.3.5`、release tag `v17.3.5`、`EXPECTED_MOD_COUNT=103`。

分享包契约的唯一实现是 `share/tools/pack-guard.py`，入口 `check-stage`（打包前查暂存目录）与 `check-zip`（打包后查最终 zip），两个检查点跑同一套规则：打包脚本调 `check-stage`，`verify-pack.sh` 转调 `check-zip`。

## 一键流程

```bash
./share/release.sh
```

它依次执行：打包（含输入检查与包体校验）→ 独立校验 zip → 检查工作区干净且 `main` 已推送 → `gh release upload "$RELEASE_TAG" "$PACK_ZIP" --clobber` → 用远端资产大小确认上传成功。发布说明仍需按下面手动更新。

## 手动步骤

1. **先提交并推送**工作区，再打包（避免 tag 对应提交与包不一致）。
2. **打包**：`./share/build-xmcl-pack.sh`。脚本会把 `mods/`、`config/` 复制进包，自动剔除本地 AI 助手 mod/配置与 `spark/tmp*`，把凭证写成空模板；打包前调 `pack-guard.py check-stage` 校验暂存目录（mod 数、禁止项、凭证空模板、文档计数），打包后调 `verify-pack.sh`。
3. **独立校验**（可单独跑）：`./share/verify-pack.sh [zip路径]`（转调 `pack-guard.py check-zip`）。它会确认：
   - 包内恰好 `EXPECTED_MOD_COUNT` 个 mod；
   - 不包含 `FORBIDDEN_MOD_KEYWORDS` / `FORBIDDEN_CONFIG_PATHS`、`mods-disabled/`、`config/**/*.log`；
   - LittleSkin 与 NetMusic 凭证为空模板；
   - `README.md`、`README-advanced.md`、`share/使用说明.md` 中的 mod 总数与 `EXPECTED_MOD_COUNT` 一致。
4. **上传并覆盖 release 资产**：
   ```bash
   gh release upload v17.3.5 share/MITE-ITF-Reborn-17.3.5-xmcl.zip --clobber
   ```
   - `--clobber` 会先删除旧资产再上传，**上传完成前 release 上会暂时没有 zip**；因此务必先通过第 3 步校验再上传。
   - 102 MB 经本机代理上传约需 15~20 分钟，命令可能被工具超时转后台；**不要因未立刻看到资产就判定失败**，等进程结束或到 GitHub 页面确认。
5. **确认远端资产**（用合法字段，`gh release view --json` 没有 `updatedAt`，可用 `assets`）：
   ```bash
   gh release view v17.3.5 --json assets \
     --jq '.assets[] | {name, size, updatedAt}'
   ```
   远端 zip 的 `size` 应与 `wc -c < share/MITE-ITF-Reborn-17.3.5-xmcl.zip` 一致。
6. **更新发布说明**（保留旧内容，在顶部追加本次变更）：
   ```bash
   gh release view v17.3.5 --json body --jq .body > /tmp/old.md
   # 编辑 /tmp/new.md，顶部写本次新增/移除/注意事项，后面接 /tmp/old.md 内容
   gh release edit v17.3.5 --notes-file /tmp/new.md
   ```

## 发版前检查清单

- [ ] 工作区已提交并推送 `main`
- [ ] `./share/build-xmcl-pack.sh` 与 `./share/verify-pack.sh` 均通过
- [ ] 本次新增/移除 mod 后，已同步更新 `share/pack.env` 计数与文档中的 mod 总数
- [ ] release 资产已覆盖且大小一致，release notes 已追加本次变更
- [ ] 若改了版本号：同步 `share/pack.env`、`README.md`、`README-advanced.md`、`share/使用说明.md`、`AGENTS.md` 中的版本与资产名
