# CarMusic-URV

为本田 UR-V 老车机（Android 4.2.2 / API 17）自研的在线音乐播放器，与 [StradaOS-URV](https://github.com/catboy1985q/StradaOS-URV) 配套使用。

## 功能

- 酷我在线曲库：搜索、排行榜/发现、歌手、歌单、收藏与最近播放
- 后台播放：`PlaybackService`（`START_STICKY` + 前台服务通知），切回桌面或 StradaOS 后继续播放
- 进程被杀后，从 StradaOS 主题点 ▶ 可通过媒体键拉起服务并恢复上次歌单与断点
- 歌词：内置 LRC 解析与独立歌词页，按播放进度实时滚动
- 媒体键 / RemoteControlClient：对接车机方向盘按键、耳机线控与 StradaOS 播放卡
- 与 StradaOS 的歌词桥接：每秒广播当前行、上下文与多行窗口，不读通知、不用无障碍

## 与 StradaOS 的歌词桥接协议

CarMusic 发送广播 `com.lenolang.carmusic.LYRIC`，附带：

| 字段 | 说明 |
| --- | --- |
| `line` / `prev` / `next` | 当前行与上下行（兼容旧版） |
| `lines` / `cur` | 当前行前后各 3 行（最多 7 行）与当前行下标 |
| `track` | 歌名 |
| `playing` | 是否播放中 |
| `position` / `duration` | 播放进度与总时长（毫秒） |

StradaOS 发送 `com.lenolang.carmusic.REQUEST_LYRIC` 时，CarMusic 立即回发一次当前歌词。

在 StradaOS 的 Halo Arco 主题中打开「显示歌词」即可看到左侧玻璃歌词卡；点击/拖动顶部把手可调整高度，展开后显示多行，无歌词时显示静态声波装饰。

## 编译

不依赖 Gradle / Android Studio，使用 JDK 8 + Android SDK 21.1.2 构建工具命令行编译（Java 7 源码，v1 签名，兼容 Android 4.2）：

```bash
bash build.sh
```

默认工具链路径可用环境变量覆盖：

- `CARMUSIC_TOOLCHAIN` / `CARMUSIC_JDK` / `CARMUSIC_SDK` / `CARMUSIC_ANDROID_JAR` / `CARMUSIC_BUILD_TOOLS`
- `CARMUSIC_KEYSTORE` / `CARMUSIC_KEY_ALIAS` / `CARMUSIC_KEY_PASS`

**签名注意**：已在车机安装的旧版本，覆盖安装必须使用同一份 keystore（签名 SHA-1 不一致会安装失败）。仓库不包含签名私钥，构建时请通过 `CARMUSIC_KEYSTORE` 指定你自己的 keystore；不指定则会在 `build/debug.keystore` 生成一份新调试密钥。

## 安装

1. 车机「设置 → 安全 → 未知来源」开启允许安装。
2. 下载 Release 中的 `CarMusic-v1.0.apk` 安装到车机。
3. 需联网（手机热点或 Wi-Fi）。
4. 搭配 StradaOS-URV 2.60.0 及以上版本可在 Halo Arco 主题中显示歌词。

## 协议与致谢

参见 [NOTICE.txt](NOTICE.txt)。
