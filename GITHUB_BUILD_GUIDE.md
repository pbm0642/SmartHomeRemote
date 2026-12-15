# GitHub 云端一键编译 APK 教程

本项目已经为你配置好 `.github/workflows/build-apk.yml`，无需在本地安装 Android Studio、JDK 或 Android SDK，直接传到 GitHub 即可免费云端编译生成可安装的 `.apk` 文件。

---

## 第一步：在 GitHub 创建仓库

1. 打开浏览器登录 [https://github.com](https://github.com)（没有账号先注册一个）。
2. 点击右上角 `+` 号 -> **New repository**。
3. **Repository name** 填 `SmartHomeRemote`（或其他任意英文名）。
4. 权限选 **Private**（私有，只给自己用）或 **Public** 都可以，然后点击 **Create repository**。

---

## 第二步：上传项目文件

下面两种方式任选一种即可：

### 方式 A：直接用命令推送（电脑装了 Git 的话最快）

在项目文件夹 `C:\Users\PBM\.gemini\antigravity\scratch\SmartHomeRemote` 中打开终端，依次执行（把下面的 `<你的用户名>` 换成你的 GitHub 用户名）：

```powershell
git init
git add .
git commit -m "Initial SmartHomeRemote app"
git branch -M main
git remote add origin https://github.com/<你的用户名>/SmartHomeRemote.git
git push -u origin main
```

### 方式 B：网页直接上传（不用装任何工具）

> 注意：用网页拖拽上传时，请确认把隐藏文件夹 `.github`（里面有 `workflows/build-apk.yml`）也一起选上；如果浏览器过滤了点号开头的隐藏文件夹，可以先在仓库里点 **Add file -> Create new file**，路径填 `.github/workflows/build-apk.yml`，再把本地的 `.github/workflows/build-apk.yml` 内容复制进去保存，其余文件直接拖进去上传即可。

1. 在新建好的空白仓库页面，点击 **uploading an existing file**。
2. 把 `SmartHomeRemote` 文件夹里的全部文件（`app`、`build.gradle.kts`、`settings.gradle.kts`、`gradle.properties`、`.gitignore`、`.github` 等）拖进去。
3. 页面底部点击 **Commit changes** 提交到 `main` 分支。

---

## 第三步：在 GitHub Actions 编译并下载 APK

1. 代码提交到 `main` 分支后，打开仓库顶部的 **Actions** 标签页。
   - 如果页面提示启用 Workflows，点绿色按钮启用；
   - 如果没有自动开始，点击左侧的 **Build Android APK** -> 右侧 **Run workflow** -> 绿色 **Run workflow** 手动触发。
2. 等待约 **2~4 分钟**，看到任务前面变成绿色对勾 `✓` 表示编译成功。
3. 点进该次构建记录，拉到页面最下方的 **Artifacts** 区域。
4. 点击 **SmartHomeRemote-APK** 下载压缩包，解压后里面的 `SmartHomeRemote.apk` 传到手机安装即可。

---

## 第四步：手机上怎么配置使用

1. **电视红外遥控（即装即用）**：打开 App 首页，直接点击顶部的 **「电视遥控器」** 卡片进入遥控界面，默认就是 **IR 红外模式**，无需联网即可遥控。
2. **电视切到 LAN 模式**：在遥控界面右上角点 **LAN**，然后点底部 **「连接电视」**，自动扫描同一 Wi-Fi 下的电视（或直接输入电视上显示的 6 位连接码 / IP）。
3. **返回易微联**：点击遥控界面左上角 **「← 返回易微联」**，或按手机系统返回键。
4. **易微联智能设备**：
   - **方法 1（云端 + LAN 自动）**：在底部 **「我的」** 标签页登录易微联账号并填写你在易微联开放平台（`dev.ewelink.cc`）免费创建的 `AppID` 与 `AppSecret`，登录即可同步设备列表与局域网 `deviceKey`；
   - **方法 2（纯局域网）**：在底部 **「局域网」** 标签页扫描 `_ewelink._tcp` 设备，或点首页右上角 `+` 手动添加设备 ID、IP 和 `deviceKey`，在首页顶部点模式胶囊即可在 **自动 / 仅 LAN / 仅云端** 之间切换。
