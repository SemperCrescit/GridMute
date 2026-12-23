# GridMute · 抖音推荐格屏蔽

GridMute 是一个用于抖音 Android 客户端的 Xposed 模块。它在搜索页识别并隐藏两列四行的推荐词，目标是保留搜索历史和热榜，让你打开搜索页时可以直接输入想找的内容。

## 为什么要屏蔽推荐格

为减少搜索页中猜测性推荐内容对用户搜索意图的干扰，GridMute 将相关推荐区域隐藏，仅保留搜索历史与热榜。

**v1.1** 新增对「猜你想搜」标题、「换一换」和菜单所在区域的识别。布局测试已通过，标题栏在不同设备、抖音版本上的实际表现仍待验证。

## 效果预览

<img src="docs/screenshot.jpg" width="280" alt="搜索页效果：推荐格已隐藏，保留搜索历史与热榜">

搜索历史与热榜保留，两列四行的推荐词区域被隐藏并留白。

> **隐藏不等于折叠。** 推荐区域会留白，下面的内容不会自动上移。从空白区域按下时，点击和整段滑动都会被拦截。需要滚动页面时，请从可见内容处起滑。

## 安装与启用

需要 Android 8.0（API 26）或更高版本，以及支持 Xposed API 82 或更高版本的框架，例如 LSPosed。仅适配抖音主应用 `com.ss.android.ugc.aweme`，不适用于抖音极速版或 TikTok。

1. 从本仓库的 **Releases** 下载并安装已签名的 `GridMute-1.1.apk`。不要安装文件名含 `unsigned` 的构建产物。
2. 在 LSPosed 的「模块」中启用「抖音推荐格屏蔽」，作用域只勾选 **抖音**。
3. 强制停止抖音后重新打开，进入搜索页，在尚未输入关键词时查看推荐区域。

模块没有桌面图标或设置页。要恢复原界面，在框架中停用模块，再强制停止并重新打开抖音。

## 工作原理与隐私

模块只在抖音主进程运行。进入 `SearchResultActivity` 后，模块会在布局变化后的绘制阶段检查 `SearchIntermediateView` 内的 Lynx 视图。

- **识别网格**：根据子视图的大小和位置判断八个格子是否齐全，不读取搜索词、历史记录或推荐词文本。
- **定位标题栏**：以网格为基准检查父容器及相邻视图的边界，尝试同时隐藏标题和操作按钮。
- **恢复视图**：将命中区域设为透明，并从无障碍导航中隐藏；布局变化后，对不再命中的视图恢复原有透明度和无障碍设置。

模块只改变本地显示和触摸行为，不会阻止抖音请求推荐数据，也不会删除搜索历史。识别依赖页面结构；如果抖音调整网格行列数、视图层级或尺寸，模块可能失效或误隐藏相邻内容。

## 排查与反馈

在 LSPosed 日志中搜索 `GridMute`：

| 日志 | 含义与下一步 |
| --- | --- |
| 没有相关日志 | 确认模块已启用、作用域正确，并在重启抖音后进入搜索页。 |
| `[GridMute] search attached` | 模块已监听页面。若没有后续匹配日志，请确认页面上是否有两列四行的推荐词。 |
| `[GridMute 1.1] matched section` | 当前页面至少成功识别过一次网格，不代表标题栏也一定匹配。 |

如果只有标题残留，或历史、热榜也被隐藏，请在 Issue 中提供 **抖音版本、Android 版本、框架版本、复现步骤**，并说明是否有搜索历史、清空输入框后能否复现。截图请遮挡账号、搜索词和历史记录；日志只需相关几行，不要上传完整视图转储。

## 开发与测试

### 只运行布局测试

只需 JDK 17，无需 Android SDK、Xposed 框架或签名密钥。在仓库根目录执行：

```bash
mkdir -p build/test
javac --release 8 -d build/test \
  src/io/github/sempercrescit/gridmute/Grid.java tests/Test.java
java -cp build/test io.github.sempercrescit.gridmute.Test < tests/boxes.dat
```

预期输出：

```text
layout groups checked=465, hits=1
```

测试使用 465 组匿名矩形数据，要求仅样本 `683` 命中，且移除一个格子后不再命中。父容器和标题栏使用模拟边界测试，不能替代真机测试。实机回归时建议分别检查有无搜索历史、输入联想、清空输入、切换榜单和返回搜索页的表现。

### 构建 APK

项目使用 Bash 脚本构建，不依赖 Gradle。以 Ubuntu 24.04 为例：

```bash
sudo apt update
sudo apt install openjdk-17-jdk-headless aapt zipalign \
  libapksig-java python3 dpkg
```

**仅克隆仓库不足以构建 APK。** Git 默认忽略 `tools/`。需要从配套的完整源码备份中提取该目录，放到 `build.sh` 同级，并确认以下文件与 [tools.sha256](tools.sha256) 一致：

| 文件 | 用途 |
| --- | --- |
| `tools/android.jar` | Android 编译接口和资源打包 |
| `tools/xp.jar` | Xposed API 编译接口 |
| `tools/r8.jar` | 使用 D8 生成 DEX |
| `tools/signer.deb` | 提供签名工具；未签名构建也会校验此文件 |

```bash
sha256sum -c tools.sha256
bash build.sh --unsigned
```

脚本会校验依赖、编译源码、执行布局测试、打包并对齐 APK。v1.1 的输出为 `build/GridMute-1.1-unsigned.apk`，**需签名后才能安装**。

不带参数的 `bash build.sh` 用于原作者发布，会检查原签名证书指纹。自行构建时请对未签名产物单独签名；不同签名的 APK 不能直接覆盖安装。请勿提交签名密钥或密码。

### 源码导航

- [Entry.java](src/io/github/sempercrescit/gridmute/Entry.java)：进程过滤、页面监听、视图隐藏与恢复、触摸拦截。
- [Grid.java](src/io/github/sempercrescit/gridmute/Grid.java)：网格、父容器与标题栏的几何判断。
- [Test.java](tests/Test.java) 与 [boxes.dat](tests/boxes.dat)：布局回归测试及样本。
- [AndroidManifest.xml](AndroidManifest.xml)、[xposed_init](assets/xposed_init) 与 [scope.xml](res/values/scope.xml)：模块声明、入口和默认作用域。
- [build.sh](build.sh)：构建、测试与签名验证。
