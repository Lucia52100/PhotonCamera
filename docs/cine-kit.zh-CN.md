# Cine Kit：拍摄前的曝光与景深计算器

Cine Kit 是 Lucia 社区分支 `1.30.0` 新增的摄影工作流工具，入口在相机的「工具箱」中。它只做拍摄前的计算，不会改动相机的出片像素、曝光参数、LUT 或照片文件；计算器和设置界面均提供简体中文与英文文案，数字使用统一格式。

## 能做什么

### 1. 快门角、帧率与目标快门时间

选择帧率 `23.976 / 24 / 25 / 30 / 50 / 60 fps` 和快门角 `45° / 90° / 144° / 180° / 216° / 270° / 360°`，立即换算目标曝光时间：

```text
target shutter (s) = shutter angle (°) / (360 × fps)
```

例如 24 fps、180° → 1/48 s。界面同时展示帧率、角度与换算后的相机式分数快门，直接回答「要凝固动作还是保留运动模糊」。

### 2. 从现场测光推导 ND 档位

输入「固定 ISO 与光圈时，不装 ND 能正确曝光的速度」作为基准快门，Cine Kit 给出保持目标快门所需的 ND 减光量：

```text
required stops = log2(target shutter / metered shutter without ND)
```

- 超过约半档且不超过 10.5 档：在常见整档 ND2、ND4、ND8、ND16、ND32、ND64、ND128、ND256、ND512、ND1024 中给出最近的一档。
- 同时给出装上该整档 ND 后，相对于「目标快门正确曝光」的亮度残差 `required stops - filter stops`；正数提示过亮，负数提示欠曝，并给出继续加减光、光圈、ISO 的方向。
- 目标比测光更快时需要减光；需要不到半档时不会硬推 ND2（否则会多减一档造成欠曝），而是提示用更细的快门角/光圈/ISO 微调；超过十档时提示叠加 ND。
- 测光结果已经比目标慢（现场不够亮）时提示开大光圈、提高 ISO 或补光，而不是建议加 ND。

这是测光推算器，不读取设备当前的实时测光值，也不会自动设定 ISO、光圈或快门。

### 3. 薄透镜景深估算

选择画幅参考：全画幅（1×）、Super 35（1.5×）、Micro Four Thirds（2×）、1 英寸（2.7×），再选择实际焦距 `14–200 mm` 预设、光圈 `f/0.95–f/22` 预设、传感器到被摄体的对焦距离 `0.25–100 m` 预设。结果包含：

- 对焦距离、近界、远界；对焦距离达到或超过超焦距时远界显示 `∞`。
- 超焦距与可用总景深；景深范围围绕对焦距离。
- 以全画幅 `30 µm` 为参考并按画幅裁切系数缩放弥散圈，`c = 30 µm / crop`。

```text
H = f² / (N × c) + f
near = s × (H − f) / (H + s − 2f)
far  = s × (H − f) / (H − s)     (s < H)
far  = ∞                          (s ≥ H)

f = 实际物理焦距；N = 光圈 f 值；c = 弥散圈；s = 对焦距离（单位一致）
```

注意这里输入的是镜头上标的实际焦距，不是全画幅等效焦距。这是均匀介质、忽略像差的薄透镜估算；微距呼吸、衍射、镜头像散、输出尺寸与观看距离都会影响实际观感，取景点应保留余量。

## 界面与实现

- 页面：`app/src/main/java/com/hinnka/mycamera/ui/camera/CineKitScreen.kt`，Material 3 Compose，暗色摄影工作台，顶部两个标签页，全部预设可点按，带增减控件的无障碍描述。
- 纯计算：`app/src/main/java/com/hinnka/mycamera/cine/CineKitMath.kt`，不依赖 Android 或 Compose，便于复核。
- 入口接线：`ToolboxScreen.kt` 新增卡片，`MainActivity.kt` 注册 `Routes.CINE_KIT` 并回到原导航栈。
- 国际化：`app/src/main/res/values/strings.xml` 与 `values-zh-rCN/strings.xml` 的 `cine_kit_*`。
- 单元测试：`app/src/test/java/com/hinnka/mycamera/cine/CineKitMathTest.kt`，15 项纯数学断言，覆盖快门角、整档/半档/超量程 ND、符号与残差、超焦距边界、近远界、较小画幅更严格弥散圈等。

## 验证记录与边界

- `gradlew compileDefaultDebugKotlin` 与后续 `gradlew assembleDefaultRelease` 均在本机成功；Release APK 的 v2 签名、包名/版本、原生 ABI 由工具另行验证。
- 项目的完整上游 `testDefaultDebugUnitTest` 当前会编译到若干历史遗留测试导致的错误（DNG、去雾、AI 评分等上游模块），因此本次数学计算通过独立 JUnit 4 运行得到 `OK (15 tests)`；未修改上游失败测试，也不把整套单测误报为通过。
- 尚未在实体 Android 设备上完成触控、旋转、不同字体缩放或低端机流畅度的 UI 实测；现有验证是编译、签名、静态实现审阅与纯数学单测，不宣称已完成真机拍照验收。

## 调色与修图：沿用上游已有能力

没有重复造轮子：本分支保留了 Photon Camera 上游已有的 LUT（`.cube` / `.png` / `.xmp`）、Deep Color Recipes（曝光、对比度、高光、阴影、饱和度、色温、色调；暗角、颗粒、褪色、漂白、Bloom、色散等）与 RAWs 等后期能力。Cine Kit 负责前期决策，上游调色/修图面板负责后期；两者不互抢参数，也不会把上游已有能力说成本次从零开发。
