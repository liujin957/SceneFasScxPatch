# SceneFasScxPatch

给 **Scene**（`com.omarea.vtools`）的 **FAS 调速器**选项补上 `scx` 的 LSPosed 模块。

## 背景

Scene 的 FAS 设置页里「小核 / 中核 / 大核调速器」下拉框由 `a.q1.b()` 生成：它把系统实际支持的调速器（`/sys/devices/system/cpu/cpu0/cpufreq/scaling_available_governors`）和硬编码白名单

```
uag, walt, sugov_ext, schedutil, performance, conservative
```

求交集。所以即使内核支持 `scx`（例如 OnePlus 13 / ColorOS 17 的 `oplus_bsp_sched_ext`，sysfs 列表为 `scx walt conservative powersave performance schedutil`），FAS 里也看不到它；而「CPU 调度器控制」直接读 sysfs 原始列表，所以那里能看到。

## 模块做了什么

- 只对 `com.omarea.vtools` 生效，其它应用直接返回；
- Hook `a.q1.b(La/q1;)La/fz0;`，在其 `afterHookedMethod` 里取返回值（继承自 `qy0`，字段 `a` 是 `ArrayList`）；
- 先通过 `a.jv.d()` 或直接读 `/sys/devices/system/cpu/cpu0/cpufreq/scaling_available_governors` 确认内核确实支持 `scx`，再向选项列表追加 `"scx"`；
- 不改 APK、不改签名、不写系统文件。用户选中 `scx` 后，由 Scene 自己的逻辑把 `governor_little=scx`、`governor_middle=scx`、`governor_prime=scx` 写入 `features/fas.conf` 并下发给 `scene-daemon`。

## 为什么不直接改 APK

Scene 与 `scene-daemon` 的通信密钥是 APK 签名 MD5（`a50.j()` 使用 `a50.f`，来自 `o02.B()` 对签名的 MD5 计算）。`scene-daemon` 是固定二进制，只认原签名；重签 APK 后 daemon 无法解密指令，ROOT 相关功能会失效。因此采用 LSPosed 在内存里补选项的方案。

## 安装

1. 安装 `dist/SceneFasScxPatch.apk`（需允许安装未知来源应用）；
2. 打开 **LSPosed 管理器** → 模块 → 启用 **SceneFasScxPatch**；
3. 在模块的「作用域」里勾选 **Scene（com.omarea.vtools）**；
4. 强制停止 Scene 后重新打开（或重启手机）；
5. 进入 Scene → FAS 设置 → 小核 / 中核 / 大核调速器，下拉列表末尾出现 `scx`（仅当内核确实提供 `scx` 时出现）。

## 安全说明

- 清单中没有任何 `<uses-permission>`，没有 Activity / Service / Receiver / Provider，`debuggable=false`；
- dex 只有 `Hook` 和 `Hook$1` 两个类，唯一文件访问是只读 `/sys/devices/system/cpu/cpu0/cpufreq/scaling_available_governors`；
- 不联网、不读写外部存储、不读取联系人 / 短信 / 账号等隐私数据、不调用 root；
- 只修改内存中的选项列表，不落盘、不改系统属性、不改 SELinux；
- 若 Scene 更新后混淆名变化导致 hook 失败，代码已 `try/catch`，只写 Xposed 日志，不影响 Scene 正常运行，只是选项里没有 `scx`；
- 在 LSPosed 中关闭作用域或卸载模块后重启 Scene 即完全恢复。

## 校验值

- APK SHA-256：`da2d11bb966d176b50858d2c63cc3d1df1e6aba940f971d4249781f049915743`
- 签名证书 SHA-256：`bf1991c49eaf3323d4142d981600f47adb626c7169f69c95658c07a41fd81984`（自签，CN=SceneFasScxPatch）

## 构建

```bash
bash build.sh
```

依赖：`openjdk-17-jdk-headless`、`android-sdk-platform-23`、`android-sdk-build-tools`、`apksigner`、`zipalign`。首次运行会下载 `r8.jar` 并在缺少 `debug.keystore` 时生成自签密钥。

## 下载

- 直接下载 APK：https://raw.githubusercontent.com/liujin957/SceneFasScxPatch/main/dist/SceneFasScxPatch.apk
- 仓库地址：https://github.com/liujin957/SceneFasScxPatch
- 克隆仓库：`git clone https://github.com/liujin957/SceneFasScxPatch.git`

## 测试环境

- 设备：OnePlus 13（PJZ110）
- 系统：ColorOS 17 / Android 17，内核 `6.6.164-android15-8`
- Scene：N1 2026.12 Alpha3（versionCode 920261215）
- LSPosed：v2.2.3 (7982)
