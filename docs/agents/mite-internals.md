# 查 MITE 与模组的内部事实

MITE 客户端是混淆过的、模组的内部行为也没有文档。写进规格、代码注释或 issue 的每一条
「MITE 内部事实」都必须有**可复现的证据**——一条能被下一个人重新跑出来的证据。

## 为什么需要这条规矩

反编译出来的是**字节码**，不是**语义**。只看 setter 会断错字段：

> 实例：`MITE` 的 `ItemFood` 构造器把 `"food/" + name` 传给 `Item(int, Material, String)`，
> 看起来像是在设「未本地化名」。实际上那个字符串进的是 **`iconString`（纹理名）**，
> `getUnlocalizedName()` 读的是另一个字段 `unlocalizedName`。
> 农夫乐事**从不**调 `setUnlocalizedName`，所以它的物品未本地化名恒为占位符 `"item.null"`。
> 按未本地化名匹配 → 一条都命不中 → 功能**静默失效**（日志干净、加载正常、就是不生效）。

这个错误曾经被写进规格、两条 ADR 和四个 issue，最后靠实现阶段的一条离线用例才发现。

## 三步拿到可靠结论

1. **看字节码，但要跟到 getter**：`javap -p -c` 之后，顺着 setter 找到它写的**字段**，
   再找读那个字段的 getter，看它返回什么。只看 setter 的一半就下结论 = 断错语义。
2. **用离线探针断言**（首选）：把真实游戏类加载起来，直接断言 getter 的返回值。
   - classpath 用 `.fml/remappedJars/1.6.4-MITE.jar-3.4.4.jar`（开发命名空间，扁平 `net.minecraft.*`）；
   - **坑**：`net.minecraft.Block` 的静态初始化必须先跑完（它经 `StatList` → `AchievementList`
     取 `Item` 的静态字段，而 `Item` 初始化又反过来依赖 `Block`，顺序反了会拿到 null）——
     用例里先 `Class.forName("net.minecraft.Block")`；
   - 探针放模组仓库的 `test/` 下，跟着 `test/run.sh` 一起跑，就成了**长期守卫**而不是一次性确认。
3. **交叉验证**：第三方模组的行为以它自己的 jar 为准（`share/tools/jar-grep.py` 检索它，
   `javap` 看它的加载器），不要靠名字猜。

## jar 文本检索的工具

```bash
python3 share/tools/jar-grep.py list  "mods/[农夫乐事]farmers-delight-1.0.1.jar" recipes
python3 share/tools/jar-grep.py grep  "mods/[农夫乐事]farmers-delight-1.0.1.jar" "wheat_dough"
python3 share/tools/jar-grep.py cat   "mods/[农夫乐事]farmers-delight-1.0.1.jar" \
    data/farmersdelight/recipes/_index.txt
```

两个坑（都已由该工具绕开）：本机权限网关会拦 bash 里带正则的 `grep`（判成 delete-like）；
`unzip` 解含中文条目名的 jar 会报 `write error (disk full?)`（磁盘其实有空间）。

## 命名词汇

MITE 里有三样容易混的名字，**别混用**：

| 名字 | 是什么 | 例 |
|---|---|---|
| 纹理名（`iconString`） | 图标/纹理标识串 | 农夫乐事面团 `farmersdelight:wheat_dough`、原生面团 `food/dough` |
| 未本地化名 | 显示名，多数模组会正经设置 | 农夫乐事的物品恒为 `"item.null"`（不可用） |
| itemID | 数字 id | 农夫乐事是运行时动态分配的，跨版本会漂移（不可作主键） |

注意**前缀因模组而异**：MITE 自带物品走 `food/` 前缀，农夫乐事的物品带自己的 mod 前缀
（`farmersdelight:`）。所以认物品要用**后缀**，不要写死整串。

项目自己的术语定义见根目录 `GLOSSARY.md`。
