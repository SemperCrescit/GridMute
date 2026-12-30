# GridMute 1.7 · 搜索页仅保留历史

在 LSPosed 中启用模块，作用域选择抖音主应用，强制停止抖音后重新打开。可覆盖安装同一签名的本地版。

搜索中间页显示期间，在本地内存中绘制删除按钮所在的两条窄带，用叉号几何形状识别历史行。遮罩从最后一行下方延伸到中间页底部，拦截从中按下的触摸。没有检测到叉号或绘制失败时，遮住整个中间页，可能连历史一起遮住。输入框位于中间页外。无须手动框选，旧版框选设置不再生效。

不识别文本、不保存图片、不上传数据。遮罩不删除历史、不中断网络请求、不修改无障碍节点。日志 historyEnd 表示保留的中间页高度，sample 表示绘制异常。图标变化、不同主题或页面结构可能影响效果。

Entry.java 监听搜索页面，Band.java 绘制并维护遮罩，History.java 识别历史行。Grid.java 仅保留用于旧版样本回归。

## 开发与测试

### 只运行布局测试

只需 JDK 17，无需 Android SDK、Xposed 框架或签名密钥。在仓库根目录执行：

```bash
mkdir -p build/test
javac --release 8 -d build/test \
  src/io/github/sempercrescit/gridmute/Grid.java \
  src/io/github/sempercrescit/gridmute/History.java tests/Test.java
java -cp build/test io.github.sempercrescit.gridmute.Test < tests/boxes.dat
```

预期输出：

```text
layout groups checked=465, hits=1
```

测试覆盖无历史和一至三行历史的模拟删除图标。旧版网格测试使用 465 组匿名矩形数据，要求仅样本 `683` 命中，且移除一个格子后不再命中。父容器和标题栏使用模拟边界测试，不能替代真机测试。实机回归时建议分别检查有无搜索历史、输入联想、清空输入、逐条删除历史和返回搜索页的表现。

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

脚本会校验依赖、编译源码、执行布局测试、打包并对齐 APK。v1.7 的输出为 `build/GridMute-1.7-unsigned.apk`，**需签名后才能安装**。

不带参数的 `bash build.sh` 用于原作者发布，会检查原签名证书指纹。自行构建时请对未签名产物单独签名；不同签名的 APK 不能直接覆盖安装。请勿提交签名密钥或密码。
