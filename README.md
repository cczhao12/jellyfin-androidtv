<h1 align="center">Jellyfin for Android TV</h1>
<h3 align="center">Part of the <a href="https://jellyfin.org">Jellyfin Project</a></h3>

---

<p align="center">
<img alt="Logo banner" src="https://raw.githubusercontent.com/jellyfin/jellyfin-ux/master/branding/SVG/banner-logo-solid.svg?sanitize=true"/>
<br/><br/>
<a href="https://github.com/jellyfin/jellyfin-androidtv">
<img alt="GPL 2.0 License" src="https://img.shields.io/github/license/jellyfin/jellyfin-androidtv.svg"/>
</a>
<a href="https://github.com/jellyfin/jellyfin-androidtv/releases">
<img alt="Current Release" src="https://img.shields.io/github/release/jellyfin/jellyfin-androidtv.svg"/>
</a>
<a href="https://translate.jellyfin.org/projects/jellyfin-android/jellyfin-androidtv/">
<img alt="Translation Status" src="https://translate.jellyfin.org/widgets/jellyfin-android/-/jellyfin-androidtv/svg-badge.svg"/>
</a>
<br/>
<a href="https://opencollective.com/jellyfin">
<img alt="Donate" src="https://img.shields.io/opencollective/all/jellyfin.svg?label=backers"/>
</a>
<a href="https://features.jellyfin.org">
<img alt="Feature Requests" src="https://img.shields.io/badge/fider-vote%20on%20features-success.svg"/>
</a>
<a href="https://matrix.to/#/+jellyfin:matrix.org">
<img alt="Chat on Matrix" src="https://img.shields.io/matrix/jellyfin:matrix.org.svg?logo=matrix"/>
</a>
<br/>
<a href="https://play.google.com/store/apps/details?id=org.jellyfin.androidtv">
<img width="153" alt="Jellyfin on Google Play" src="https://jellyfin.org/images/store-icons/google-play.png"/>
</a>
<a href="https://www.amazon.com/gp/aw/d/B07TX7Z725">
<img width="153" alt="Jellyfin on Amazon Appstore" src="https://jellyfin.org/images/store-icons/amazon.png"/>
</a>
<a href="https://f-droid.org/en/packages/org.jellyfin.androidtv/">
<img width="153" alt="Jellyfin on F-Droid" src="https://jellyfin.org/images/store-icons/fdroid.png"/>
</a>
<br/>
<a href="https://repo.jellyfin.org/releases/client/androidtv/">Download archive</a>
</p>

Jellyfin for Android TV is a Jellyfin client for Android TV, Nvidia Shield, and Amazon Fire TV devices. We welcome all contributions and pull
requests! If you have a larger feature in mind please open an issue so we can discuss the implementation before you start. 

## 个人定制说明（本 fork）

本仓库是 [jellyfin/jellyfin-androidtv](https://github.com/jellyfin/jellyfin-androidtv) 的个人定制分支，基线为上游 `master` 的
`68e3ab8`（2026-12-06），即官方 v0.20.1 之后的代码。

### 定制功能：播放时常显时钟

原版行为：播放界面右上角的时钟跟随播放控制条，控制条 5 秒后自动隐藏，时钟随之消失，只有暂停或重新唤出控制条时才看得到时间。

本分支新增了一个开关，开启后时钟独立于控制条常驻右上角：

> **设置 → 自定义 → 显示时钟 → 播放时常显时钟**

- 默认关闭，不改变原版行为。
- 遵循「显示时钟」的既有取值：把它设为「从不」或「仅在浏览时」时，本开关不生效。
- 两套播放器均已适配：默认的 ExoPlayer/Leanback 播放器，以及 Compose 播放重写。开启时标题栏内的时钟会被隐藏，避免同一位置出现两个时间。
- 中英文案已同步到 `values/strings.xml` 与 `values-zh-rCN/strings.xml`。

### 定制功能：播放时常显进度条

另一个开关位于 **设置 → 播放 → 播放时常显进度条**，默认关闭。开启后在屏幕**最底边**显示一条细进度条，宽度随屏幕自适应、紧贴边缘；
播放时持续更新，不受控制条显隐影响。两套播放器同样都已适配。
此开关独立于「显示时钟」的设置，时钟设为「从不」时进度条仍可正常常显。

### 定制功能：拖动进度条后确认播放

**设置 → 播放 → 拖动进度条后确认播放**，默认开启（保持原版行为：拖动后暂停，按确认键继续）。
关闭后，在**播放状态**下拖动进度条：拖动时画面暂停、可前后调整，停止移动约 1 秒后自动跳到新位置并继续播放，
无需再按确认键；之后可以继续拖动，不需要先按返回键。快进/快退同样不会要求确认。若调整进度前处于**暂停状态**，逻辑不变：仍然保持暂停，需要手动按确认键才播放。两套播放器均已适配。

改动文件：

| 文件 | 说明 |
| --- | --- |
| `app/src/main/java/org/jellyfin/androidtv/preference/UserPreferences.kt` | 新增 `clockAlwaysVisibleDuringPlayback` 偏好（默认 `false`） |
| `app/src/main/java/org/jellyfin/androidtv/ui/settings/screen/customization/SettingsCustomizationClockScreen.kt` | 时钟设置页新增开关行 |
| `app/src/main/java/org/jellyfin/androidtv/ui/settings/screen/playback/SettingsPlaybackScreen.kt` | 播放设置页新增进度条开关行 |
| `app/src/main/java/org/jellyfin/androidtv/ui/playback/CustomPlaybackOverlayFragment.java`<br>`app/src/main/res/layout/vlc_player_interface.xml` | 默认播放器的常驻时钟，随控制条显隐联动 |
| `app/src/main/java/org/jellyfin/androidtv/ui/player/video/VideoPlayerOverlay.kt`<br>`app/src/main/java/org/jellyfin/androidtv/ui/player/base/PlayerHeader.kt`<br>`app/src/main/java/org/jellyfin/androidtv/ui/player/video/VideoPlayerHeader.kt` | Compose 播放器适配，`PlayerHeader` 支持隐藏原有钟 |
| `app/build.gradle.kts` | 新增 `-PabiFilter` 构建参数，可只打包指定 ABI |

### 构建

`.github/workflows/build-arm64-apk.yaml`（debug）与 `build-release-apk.yaml`（release）只产出 `arm64-v8a` 单架构包，
可在 Actions 页面手动触发（Run workflow）。手动构建：

```shell
# debug 包：可直接安装，包名带 .debug 后缀，可与官方版共存
./gradlew assembleDebug -PabiFilter=arm64-v8a -Pjellyfin.version=0.21.2

# release 包：产物未签名，需自行签名后再安装
./gradlew assembleRelease -PabiFilter=arm64-v8a -Pjellyfin.version=0.21.2
```

`-PabiFilter` 不传时不生效，仍按原版构建全部 ABI。

「App / Build Release APK」支持手动触发，可填 `version` 输入（默认 `0.21.2`）。工作流在构建前检查定制补丁是否仍在源码中
（防止 fork 同步时丢掉提交），构建后用 `apksigner verify` 校验签名；通过后上传产物，并自动发布名为
`custom-v<version>` 的 GitHub Release（tag 同名），APK 直接作为 Release 附件。同一版本重复构建会更新该 Release 的附件。

### 版本号约定

非官方发布，版本号在上一版基础上递增，并且不低于上游最新正式版：

| 版本 | 内容 | versionCode |
| --- | --- | --- |
| `0.20.2` | 时钟常显 | 200299 |
| `0.20.3` | 加入进度条常显 | 200399 |
| `0.20.4` | 进度条改为贴底显示 | 200499 |
| `0.20.5` | 加入「拖动进度条后确认播放」开关 | 200599 |
| `0.20.6` | 修正自动续播判定（记录最近播放时间） | 200699 |
| `0.20.7` | 关闭开关时拖动不再暂停播放 | 200799 |
| `0.20.8` | 拖动后多次重试恢复播放（适配转码缓冲） | 200899 |
| `0.20.9` | 停止拖动后自动提交 seek，无需确认键 | 200999 |
| `0.21.0` | 恢复拖动暂停，停手 1 秒后自动续播 | 210099 |
| `0.21.1` | 模拟确认键，修复拖完无法再次拖动 | 210199 |
| `0.21.2` | 清理重复续播逻辑，Compose 改为拖动开始时取状态 | 210299 |

下一版用 `0.21.3`；若此时上游已发布更高版本，则取「上游版本 +1」。`versionCode` 由 `buildSrc` 按 `MA.MI.PA.PR` 计算。

### 同步上游后的发版流程

1. 网页端 **Sync fork → Update branch**（不要 force 覆盖）。同步是合并，会保留本 fork 的定制提交；若有冲突，
   在生成的 PR 中解决。
2. Actions → App / Build Release APK → Run workflow，在 `version` 中填上一版自定义版本 +1
   （当前为 `0.21.2`，下一版填 `0.21.3`），并确保不低于上游最新正式版。
3. 下载产物，用 `adb install -r` 覆盖安装。签名密钥不变，因此**不需要卸载**，应用数据也会保留。

版本号只是 APK 标签，决定不了功能；代码内容来自同步后的 master。若版本输入留空使用默认值，包依然包含定制功能，
只是设置里显示的版本号不会随上游更新。

### 签名与安装

「App / Build Release APK」工作流在 CI 内直接签名，产物 `app-release.apk` 可安装。仓库需要配置两个
Actions secrets（Settings → Secrets and variables → Actions → New repository secret）：

| Secret | 内容 |
| --- | --- |
| `JELLYFIN_KEYSTORE_B64` | JKS 密钥库的 base64 文本：`base64 -w0 jellyfin-release.jks` |
| `JELLYFIN_KEYSTORE_PASSWORD` | 密钥库密码，同时用作密钥密码（别名固定为 `jellyfin`） |

密钥文件本身不入库；工作流把它解码到 `$RUNNER_TEMP`，构建结束后删除。若要在本地签名：

```shell
BT=$ANDROID_HOME/build-tools/36.0.0
$BT/zipalign -c -p 4 app-release-unsigned.apk
$BT/apksigner sign --ks jellyfin-release.jks --ks-key-alias jellyfin \
  --ks-pass pass:YOUR_STORE_PASSWORD --key-pass pass:YOUR_KEY_PASSWORD \
  --out jellyfin-arm64-signed.apk app-release-unsigned.apk
$BT/apksigner verify --print-certs jellyfin-arm64-signed.apk
```

签名与官方版本不同，**无法覆盖安装**，必须先卸载官方版；卸载会清空应用数据。root 设备可参考
[docs/data-migration.md](docs/data-migration.md) 迁移服务器配置与登录态。

## Building

The app uses Gradle and requires the Android SDK. We recommend using Android Studio, which includes all required dependencies, for
development and building. For manual building without Android Studio make sure a compatible JDK and Android SDK are installed and in your
PATH, then use the Gradle wrapper (`./gradlew`) to build the project with the `assembleDebug` Gradle task to generate an apk file:

```shell
./gradlew assembleDebug
```

The task will create an APK file in the `/app/build/outputs/apk/debug` directory. This APK file uses a different app-id from our stable
builds and can be manually installed to your device.

## Branching

The `master` branch is the primary development branch and the target for all pull requests. It is **unstable** and may contain breaking
changes or unresolved bugs. For production deployments and forks, always use the latest `release-x.y.z` branch. Do not base production work
or long-lived forks on `master`.

Release branches are created at the start of a beta cycle and are kept up to date with each published release. Maintainers will cherry-pick
selected changes into release branches as needed for backports. These branches are reused for subsequent patch releases.

## Translating

Translations can be improved very easily from our [Weblate](https://translate.jellyfin.org/projects/jellyfin-android/jellyfin-androidtv)
instance. Look through the following graphic to see if your native language could use some work! We cannot accept changes to translation
files via pull requests.

<p align="center">
<a href="https://translate.jellyfin.org/engage/jellyfin-android/">
<img alt="Detailed Translation Status" src="https://translate.jellyfin.org/widgets/jellyfin-android/-/jellyfin-androidtv/multi-auto.svg"/>
</a>
</p>
