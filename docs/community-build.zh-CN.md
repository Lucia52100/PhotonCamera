# 社区摄影增强版：发布与验证说明

本分支 `feat/cinematic-photographer-workflow` 基于 `bjzhou/PhotonCamera`（基线提交 `916858e`），在 Lucia 的 fork `Lucia52100/PhotonCamera` 上发布。版本号为 `1.30.0`（`versionCode 180`），应用标签仍为 `com.hinnka.mycamera`，ABI 为 `arm64-v8a`，最低 Android 11（API 30），目标 API 36。

## 本分支实际改动

1. 新增可离线使用的拍摄计算器 Cine Kit，见 [Cine Kit 使用与公式说明](./cine-kit.zh-CN.md)。
2. 移除 `default / samsung / meitu / dev` 构建中的 Bugly SDK 依赖，并将所有 flavor 的 `BuglyHelper` 改为本地无操作边界；`PLog` 的本地日志不受影响。不会上传 Android ID、设备型号、场景、自定义用户字段或捕获的异常。
3. 上游自更新客户端替换为无操作实现：不再请求 `camera-api.hinnka.me` 版本接口，不下载安装 APK，`readyApk` 恒为空，设置页的检查更新入口不再显示。社区版通过 GitHub Releases 手动获取新版本。
4. 这些改动只针对崩溃遥测与厂商自更新通道，不代表应用所有网络能力都被移除：用户主动使用的 AI 配色、依赖下载或商店计费等上游功能未一并改写。

## 如何构建

环境：JDK 17、Android SDK（compileSdk 36、build-tools、NDK/CMake 已按项目配置）、Windows PowerShell；Gradle wrapper 自带，无需全局 Gradle。使用项目默认全局 Gradle 缓存，不创建项目内 `.gradle-home`。

签名属性从仓库外读取，例如本机 `F:\codexproject\REA\.work\signing\keystore.properties` 包含以下键（实际值不提交到 Git）：

```properties
RELEASE_STORE_FILE=<绝对路径>.jks
RELEASE_STORE_PASSWORD=<你的口令>
RELEASE_KEY_ALIAS=lucia-community
RELEASE_KEY_PASSWORD=<你的口令>
```

在环境已设置 `JAVA_HOME`、`ANDROID_HOME` 后，从 `PhotonCamera` 目录执行：

```powershell
$props = Get-Content ..\.work\signing\keystore.properties | Where-Object { $_ -match '=' }
.\gradlew.bat @(@('assembleDefaultRelease','--console=plain') + @($props | ForEach-Object { "-P$_" }))
```

输出：`app/build/outputs/apk/default/release/app-default-release.apk`。

不要提交 `.jks` 或口令文件。**请单独备份 `keystore.properties` 与 `.jks`**：社区版后续版本必须使用同一把私钥签名，否则 Android 不会接受覆盖升级。

## 已验证

- `compileDefaultDebugKotlin`：成功（18 个任务，最终修改后再次运行 BUILD SUCCESSFUL）。
- `assembleDefaultRelease`：成功，产出约 78.5 MB 的单个通用 arm64 APK；R8 压缩与资源收缩已执行。
- `apksigner verify --verbose --print-certs`：`Verifies`，APK Signature Scheme v2 为 true，1 个签名者。
- 签名证书 DN：`CN=Lucia PhotonCamera Community, OU=Community Fork, O=Lucia, C=CN`；公钥 RSA 3072 位。
- 独立 JUnit 运行 `CineKitMathTest`：`OK (15 tests)`。
- APK 内检查不存在 `bugly`/`tencent` 类路径条目；具体发布以 `SHA256SUMS.txt` 的摘要为准。

## 未验证 / 已知限制

- 未在实体 Android 设备或模拟器上完成 UI 交互、字体缩放、旋转、相机预览和实际拍摄验收；无法为本轮声称「已真机安装并拍照通过」。
- 上游完整 `testDefaultDebugUnitTest` 存在与本分支无关的历史测试编译错误，未作为通过门；没有删除或篡改那些测试。新增数学测试通过独立 JUnit 运行，不把整套单测误报为绿。
- 本社区版使用独立签名证书与上游/Google Play 的正式版不同，包名相同而签名不同，通常不能直接覆盖官方版本；若要尝试安装，请先自行备份数据并在必要时卸载官方版。升级前也应自行备份照片、配方与设置。
- 本 ABI 只含 `arm64-v8a`；32 位真机、x86 模拟器与 Google Play 商店版本不在本次 APK 验证范围。
