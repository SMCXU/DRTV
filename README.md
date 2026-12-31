<div align="center">
  <img src="design/brand/banner.png" width="420" alt="多肉TV 黑金标志">
</div>

# 多肉TV

多肉TV 是基于 TVBox 的 Android 大屏影音应用，适合用电视遥控器操作。首页可以继续上次播放、搜索影片、浏览收藏，也可以直接进入卫视直播。

支持默认青蓝和多肉TV 黑金两套主题。亮框表示遥控器当前指向的位置，强调色文字和播放标记表示已选项目或正在播放的内容。

| 首页 | 影片详情 |
| --- | --- |
| ![首页推荐和继续播放](release/skins/screenshots/finalhome.png) | ![影片详情和选集](release/skins/screenshots/golddetail2.png) |
| **直播节目单** | **全屏播放** |
| ![直播中标记与当前焦点](release/skin-review/screens/epgdown.png) | ![播放进度条焦点](release/skin-review/screens/seek.png) |

## 第一次使用

1. **选择安装包。** 不确定电视是 32 位还是 64 位时，优先选择 ARM 通用版。自行编译请看下方的[本地构建](#本地构建)。
2. **配置片源。** 应用默认读取[内置配置](app/src/main/assets/builtin.json)。如需更换，进入「设置 → 首页与搜索 → 配置地址」，填写可信的配置地址。恢复内置配置可填入 `asset://builtin.json`。
3. **搜索与播放。** 在首页进入「搜索」，用屏幕键盘输入片名或拼音首字母，也可以选择远程搜索。打开详情后可以切换线路、选集或加入收藏。
4. **调整外观和声音。** 在设置页左侧选中「一键换肤」，按确认键切换主题，重启后保留选择。遥控器提示音可在「设置 → 通用设置」中开关。

| 默认青蓝 | 多肉TV 黑金 |
| --- | --- |
| ![默认主题](release/skins/screenshots/finalblue.png) | ![黑金主题](release/skins/screenshots/finalgold.png) |

## 遥控器操作

| 场景 | 按键 | 操作 |
| --- | --- | --- |
| 首页 | 菜单键短按 / 长按约 2 秒 | 切换站点 / 打开设置 |
| 全屏点播 | 确认键 | 暂停或继续播放 |
| 全屏点播 | 下键 | 显示控制栏，再向下可进入进度条 |
| 全屏点播 | 左右键 / 菜单键 | 调整播放进度 / 打开选集 |
| 卫视直播 | 上下键 / 数字键 | 切换频道 / 输入频道号后等待换台 |
| 卫视直播 | 确认键 → 右键 | 打开频道列表，再查看节目单 |
| 卫视直播 | 菜单键 | 调整线路、画面比例、播放解码等 |
| 直播节目单 | 返回键 | 逐层回到频道列表、播放画面 |
| 历史与收藏 | 首行按上键 | 进入管理区，可单项删除或清空全部 |
| 管理模式 | 返回键 | 退出管理并回到影片卡片 |
| 设置页 | 菜单键 | 从右侧选项回到左侧分类 |

直播频道及备用线路见 [satellite.json](app/src/main/assets/satellite.json)。如果已设置独立直播地址，应用优先使用该地址。节目单、回看及备用线路的可用性取决于频道和网络环境。

更多界面可查看[搜索键盘](release/skin-review/screens/keyfocus.png)、[收藏管理](release/skin-review/screens/editing.png)、[直播设置](release/skin-review/screens/tvoptions.png)和[播放设置](release/skin-review/screens/up2.png)。

## 本地构建

建议使用 JDK 11、Android SDK Platform 33 和 Gradle 7.5。项目使用 Android Gradle Plugin 7.2.2。仓库中的 Wrapper 当前指向 Gradle 8.5，下面的命令使用单独安装的 Gradle 7.5，请先用 `gradle --version` 确认版本。

```bash
git clone https://github.com/SMCXU/DRTV.git
cd DRTV
gradle :app:assembleJavaDebug
```

下载依赖需要网络连接。请通过 Android Studio 配置 SDK 路径，或在本机的 `local.properties` 中设置 `sdk.dir`。

| 构建版本 | Gradle 任务 | 最低 Android 版本 | 支持架构 |
| --- | --- | --- | --- |
| ARM 通用版 | `:app:assembleJavaDebug` | 4.4 | armeabi-v7a、arm64-v8a |
| ARM 32 位版 | `:app:assembleJava32Debug` | 4.4 | armeabi-v7a |
| ARM 64 位版 | `:app:assembleJava64Debug` | 5.0 | arm64-v8a |

调试包输出在 `app/build/outputs/apk/<版本>/debug/`。以安装通用版到已连接的 Android 设备为例：

```bash
adb install -r app/build/outputs/apk/java/debug/TVBox_debug-java.apk
```

覆盖安装要求应用包名和签名一致。卸载会清除本地数据，遇到签名冲突时请先备份。

## 配置参考

下面是 JSON 结构示例。空数组仅用于展示字段，实际配置请参考 [builtin.json](app/src/main/assets/builtin.json)。

```json
{
  "spider": "./your.jar",
  "wallpaper": "./api/img",
  "sites": [],
  "parses": [],
  "hosts": [],
  "lives": [],
  "rules": [],
  "doh": []
}
```

| 字段 | 说明 |
| --- | --- |
| `sites[].searchable`、`sites[].filterable` | 搜索和筛选开关，0 关闭，1 启用 |
| `sites[].playerType` | 0 系统播放器，1 IJK，2 EXO |
| `sites[].type` | 0 XML，1 JSON，3 JAR，4 远程接口 |
| `parses[].type` | 0 播放器嗅探，1 解析后返回直链 |
| `lives[].ua`、`epg`、`logo` | 自定义请求标识、节目单地址和台标地址 |

仅加载可信来源的配置和插件，并确保有权访问相关内容。

## 许可

本项目基于 TVBox 开发，使用 [GNU Affero General Public License v3.0](LICENSE)。感谢上游项目和开源社区的贡献。
