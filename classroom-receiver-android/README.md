# 校园协同大屏通知系统 - 教室 Android 智能黑板接收端 APK (classroom-receiver-android)

## 1. 模块定位与职责
本模块是运行在教室原生 Android 智能黑板、安卓触控一体机或教学智能电视（如创维、TCL、海尔、希沃安卓版大屏，系统版本通常为 Android 7.1 ~ 13）上的接收端 App，覆盖约 30% 的教室大屏设备。
核心特性：
1. **全局系统悬浮窗置顶（SYSTEM_ALERT_WINDOW）**：
   - 无论黑板当前停留在安卓主屏、第三方白板画笔软件、视频播放器或浏览器中，新通知到来时以最高层级 Window 置顶弹出；
2. **开机通电自启守护（RECEIVE_BOOT_COMPLETED）**：
   - 智能黑板插电或早晨开机后，通过 BootReceiver 自动启动后台长连接 Foreground Service（前台保活服务）；
3. **音频焦点抢占与原生 TTS 播报**：
   - 调用 Android 原生 `TextToSpeech` 引擎进行普通话朗读；
   - 播报时通过 `AudioManager` 临时“闪避”调低背景多媒体音乐声音（Duck Audio），保证语音清晰传达；
4. **大屏触控极简交互**：
   - 专为大黑板大字号和远距离触控优化，点击屏幕任意透明遮罩区域一触关闭；
5. **免配置 6 位配对码激活**：
   - 新黑板安装 APK 后首次启动，居中弹窗展示大字号 6 位配对码及二维码，手机小程序一扫秒级绑定；
6. **展示成功自动回传 ACK**：
   - 屏幕展示成功并朗读完毕后，毫秒级将展示回执回传服务端。

## 2. 推荐技术选型
- **开发语言**：Kotlin / Java
- **构建系统**：Gradle (Android SDK 26 ~ 34，向下兼容至 Android 7.1)
- **UI 渲染**：Android 原生 View / Jetpack Compose（轻量级 WindowManager 悬浮窗）
- **长连接与网络**：OkHttp3 (WebSocket) / Eclipse Paho Android (MQTT)
- **本地持久化**：SharedPreferences / DataStore (存储 DeviceUUID、绑定的物理教室名)
- **保活机制**：Foreground Service + 开机广播 + 定时 AlarmManager 唤醒

## 3. 规划目录结构
```text
classroom-receiver-android/
├── app/
│   ├── src/main/
│   │   ├── java/com/campus/notice/receiver/
│   │   │   ├── service/             # 后台长连接守护服务 (KeepAliveService)
│   │   │   ├── receiver/            # 开机自启与网络状态广播监听器 (BootReceiver)
│   │   │   ├── window/              # 全局置顶悬浮窗管理 (NoticeFloatingWindowManager)
│   │   │   ├── tts/                 # Android 原生 TTS 语音播报与音频焦点控制
│   │   │   ├── net/                 # WSS/MQTT 通信客户端与心跳上报
│   │   │   └── ui/                  # 首次配对向导 Activity 与设置界面
│   │   ├── res/                     # 布局 XML、高对比度大字体、铃铛矢量图标
│   │   └── AndroidManifest.xml      # 权限声明 (悬浮窗、开机自启、网络权限)
│   └── build.gradle                 # App 构建脚本
├── build.gradle                     # 工程级构建脚本
└── README.md                        # 模块说明文档
```
