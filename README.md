# 易微联遥控 (SmartHomeRemote)

把**易微联 (eWeLink) 智能设备控制**与**电视遥控器 (兼容 Bytello Remote)** 整合到同一个 Android App 中：

- **统一设备首页**：仿照易微联首页风格，**「电视遥控器」作为设备卡片直接显示在首页设备列表**；
- **一键切换 & 返回**：点击「电视遥控器」卡片直接进入遥控器界面；点击遥控器左上角 **「← 返回易微联」** 或系统返回键即回到易微联首页；
- **易微联支持「自动 / 仅 LAN / 仅云端」切换**：
  - 云端登录（`v2/user/login` + `v2/device/thing`）自动拉取设备与 `deviceKey`；
  - 局域网 mDNS (`_ewelink._tcp`) 扫描直连 `8081` 端口 AES-CBC 加密控制；
- **电视遥控支持「IR 红外 / LAN 局域网」切换**：
  - **红外模式**：100% 复刻 CVTE `0x8890` 38kHz NEC 红外协议与全部 13 个按键；
  - **LAN 模式**：支持 `_share._tcp` mDNS 自动发现、6 位连接码（PIN 码）或 IP 直连、Protobuf WebSocket 控键与触控板光标。

## 编译安装

本项目已内置 `.github/workflows/build-apk.yml`，推送到 GitHub 后可由 GitHub Actions 云端自动编译并输出 `SmartHomeRemote.apk`。详细步骤见 [GITHUB_BUILD_GUIDE.md](GITHUB_BUILD_GUIDE.md)。
