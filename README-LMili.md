# Chunky — LMili 适配版

- 原仓：https://github.com/pop4959/Chunky （克隆时 HEAD `91637c3`，2026-12-18，版本 1.5）
- 协议：GPL-3.0，保留原仓 `LICENSE` 与署名（author: pop4959）
- 适配基准：MiliMCL/LMili-Plugin-Template 的 universal 调度抽象
  （PlatformDetector / SchedulerAdapter，LMili 统一调度、禁止自建线程）
- 在 LMili 上使用 **Bukkit 版 jar**（`Chunky-Bukkit-*.jar`，plugin.yml 入口）；
  Paper / Fabric / Forge / NeoForge / Sponge 模块未改动。

## 改动清单（改 5 个文件，新增 9 个文件）

新增适配层 `paperlib/src/main/java/org/popcraft/chunky/lmili/scheduler/`
（放 paperlib 是因为该模块已以 paper-api 编译，Folia 适配类需要 Paper 类型；
Bukkit 模块本来就依赖 paperlib）：

- `Platform` / `Cancellable` / `SchedulerAdapter` / `PlatformDetector` /
  `BukkitSchedulerAdapter` / `FoliaSchedulerAdapter` / `LMiliSchedulerAdapter`
  自模板复制并改包名；检测顺序 LMili → Folia → Paper → Bukkit。
- 模板外新增：`SchedulerAdapter.runAsyncRepeating`（异步重复任务，模板无此原语）
  及三平台实现；`Schedulers` 缓存持有者（`Schedulers.get(plugin)` /
  `Schedulers.isLMili()`）。
- `paperlib/build.gradle.kts`：加 `compileOnly("io.github.xucy10:lmili-api:26.2-R0.2")`。

调度调用改走适配层（原 Folia 路径保留，LMili 分支优先）：

- `ChunkyBukkit.onEnable`：continue-on-restart 任务，LMili/Bukkit 走
  `runDelayed`，Folia 仍走 `RegionizedServerInitEvent`。
- `BukkitPlayer.teleport`：实体延迟任务（重试传送、eject、addPassenger、
  回调执行器）LMili 走 `runDelayed` + `runForEntity`，Folia 仍走 entity
  scheduler，Bukkit 回退由 `scheduleSyncDelayedTask` 改 `runDelayed`。
- `BukkitWorld`：chunk ticket 增删 LMili 走 `runAt` / `runDelayed`+`runAt`
  （去掉 `CompletableFuture.delayedExecutor`），Folia 路径保留，Bukkit 回退
  改适配层；`getMainThreadExecutor` LMili 走 `runAt(区块位置)`；
  `isChunkGenerated` 的 `supplyAsync`（common pool）在 LMili 改 `runAsync`。

描述文件：

- `bukkit/src/main/resources/plugin.yml`：已有 `folia-supported: true`，
  新增 `mili-supported: true`。
- 新增 `bukkit/src/main/resources/lmili.json`：id `pop4959.chunky`，
  通用插件声明 `"mainClass":"org.popcraft.chunky.ChunkyBukkit"`，
  trust `LOCAL`，dependencies `[]`，version `1.5`。

## 已知限制（未改，如实记录）

- `common` 模块的生成引擎仍自建线程池：`TaskScheduler`（生成任务执行器）、
  `GenerationMap`、`RegionStatusReader`、`PlayerPauseTask` 的
  `delayedExecutor`，以及 `BukkitPlayer` 里 `thenAcceptAsync` 的 common pool。
  这些是跨平台核心逻辑，本次未替换为统一调度；在 LMili 上属于待处理项，
  不能宣称完全符合"禁止自建线程"。
- bStats（shaded）自带调度线程，未改。
- 构建产物需人工确认 shadow minimize 后 jar 内含
  `org/popcraft/chunky/lmili/scheduler/*` 与 `lmili.json`
  （适配类经反射字符串加载）。

## 验证结果

- 项目构建（Gradle）未完成：wrapper 需下载 Gradle 9.9.4，Java 经代理下载超时；
  未重试。构建命令（有网时）：`./gradlew --no-daemon -Dorg.gradle.jvmargs=-Xmx1g :chunky-bukkit:shadowJar`
  （删 `.git` 后版本号为 1.5.0，build number 取不到时为 0）。
- javac 验证通过：common + bukkit + paperlib + nbt 全部 153 个源码文件，
  classpath 为 paper-api 26.3.build.186-stable + lmili-api 26.3-R0.2
  （本地 jar）+ gson/brigadier/bungeecord-chat/bstats/guava/lz4/adventure，
  WorldBorder 两个类用最小 stub；179 个 class，适配层 13 个 class 齐全。
  注：真实构建 bukkit 模块以 spigot-api 编译，本次 javac 用 paper-api，
  差异点在上游已有代码，适配层本身只引用 Bukkit 类型签名。
- 未做 LMili 实机运行验证。
