# Shadow Client - Android 代理客户端

一款功能完整的 Android 代理客户端，类似 Shadowrocket，基于 sing-box 核心。

## 功能特性

- **多协议支持**: Shadowsocks, VMess, VLESS, Trojan, Hysteria2
- **订阅管理**: 支持导入订阅链接，自动定时更新
- **二维码扫描**: 通过摄像头或相册扫码添加节点
- **智能分流**: 全局代理、绕过局域网、绕过中国大陆、自定义规则
- **延迟测试**: TCP 握手延迟检测，批量测速
- **流量统计**: 实时速率显示，历史流量图表
- **桌面小组件**: Glance Widget 一键连接/断开
- **开机自启**: 设备重启后自动恢复连接
- **配置备份**: JSON 导入/导出

## 技术栈

- **语言**: Kotlin 2.1+
- **UI**: Jetpack Compose + Material 3 (Material You)
- **架构**: Clean Architecture + MVVM
- **代理内核**: [sing-box](https://github.com/SagerNet/sing-box)
- **DI**: Hilt
- **数据库**: Room
- **偏好存储**: DataStore
- **异步**: Coroutines + Flow
- **网络**: OkHttp + Retrofit
- **二维码**: ML Kit Barcode Scanning
- **小组件**: Glance
- **后台任务**: WorkManager

## 构建说明

### 前置条件

- Android Studio Ladybug (2024.2) 或更高版本
- JDK 17+
- Android SDK 35

### sing-box 核心集成

1. **方式一：使用预编译 AAR（推荐）**

   从 [sing-box releases](https://github.com/SagerNet/sing-box/releases) 下载 Android AAR 文件，
   放置到 `app/libs/` 目录下。

2. **方式二：从源码编译**

   需要 Go 1.21+ 和 gomobile：

   ```bash
   go install golang.org/x/mobile/cmd/gomobile@latest
   gomobile init

   git clone https://github.com/SagerNet/sing-box.git
   cd sing-box
   make lib_android
   ```

   编译产物复制到 `app/libs/`。

### GeoIP / GeoSite 数据文件

下载以下文件放到 `app/src/main/assets/`：

- [geoip.db](https://github.com/SagerNet/sing-geoip/releases)
- [geosite.db](https://github.com/SagerNet/sing-geosite/releases)

### 构建

```bash
# Debug 构建
./gradlew assembleDebug

# Release 构建（需要配置签名）
./gradlew assembleRelease
```

## 项目结构

```
com.shadow.client/
├── core/           # 核心基础设施
│   ├── database/   # Room 数据库、Entity、DAO
│   ├── datastore/  # DataStore 偏好存储
│   ├── di/         # Hilt DI 模块
│   ├── model/      # 领域模型
│   └── util/       # 工具类（链接解析、配置生成）
├── data/           # 数据层
│   ├── repository/ # Repository 实现
│   └── remote/     # 网络 API
├── domain/         # 领域层
│   └── usecase/    # 用例（Ping、订阅同步）
├── proxy/          # 代理引擎层
│   ├── ShadowVpnService   # VPN Service
│   ├── SingBoxManager      # sing-box 生命周期
│   └── TrafficMonitor      # 流量监控
└── ui/             # 表现层
    ├── components/ # 可复用 Compose 组件
    ├── navigation/ # 导航路由
    ├── screen/     # 各页面 Screen + ViewModel
    ├── theme/      # Material 3 主题
    └── widget/     # Glance 桌面小组件
```

## 注意事项

- 应用需要 VPN 权限才能正常工作
- 首次连接时系统会弹出 VPN 权限请求对话框
- 如果没有放入 sing-box AAR，应用将以模拟模式运行（UI 可正常使用，但不会实际代理流量）
- 各手机厂商可能需要手动将应用加入电池优化白名单以保持后台连接

## 许可证

MIT License
