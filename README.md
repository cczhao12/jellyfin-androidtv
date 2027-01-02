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

本仓库是 [jellyfin/jellyfin-androidtv](https://github.com/jellyfin/jellyfin-androidtv) 的个人定制分支，当前基线为上游 `master` 的 `e68c8f8`（2027-01-01，上游最新正式版为 `v0.20.3`）。定制改动全部在 `master` 上，Release 以 `custom-vX.Y.Z` 标签发布，APK 为 `arm64-v8a` 单架构、CI 内签名，同签名可直接覆盖安装。

> 当前版本：`custom-v0.21.18`

### 定制功能一览

| 功能 | 入口 | 默认 | 说明 |
| --- | --- | --- | --- |
| 播放时常显时钟 | 设置 → 自定义 → 显示时钟 → 播放时常显时钟 | 关 | 时钟独立于控制条常驻右上角；「显示时钟」设为「从不」或「仅在浏览时」时不生效；两套播放器均已适配 |
| 播放时常显进度条 | 设置 → 播放 → 播放时常显进度条 | 关 | 屏幕最底边 3dp 细进度条，不受控制条显隐影响；两套播放器均已适配 |
| 拖动进度条后确认播放 | 设置 → 播放 → 拖动进度条后确认播放 | 开 | 关闭后，播放状态下拖动停止约 1 秒自动跳到新位置续播；暂停状态下仍保持暂停，需确认键；两套播放器均已适配 |
| 转码输出分辨率与 STRM 转码码率 | 设置 → 播放 → 转码输出分辨率上限（第 4 项）；播放中控制条独立「分辨率上限」按钮；码率档位在设置/播放中画质菜单 | 自动 / 源码率与档位取低 | 转码时重写服务端转码 URL 的 `MaxWidth/MaxHeight` 为选定分辨率；STRM 等远程源另外把 `VideoBitrate` 上限设为 `min(源视频码率, 当前码率档位请求值)`（源码率缺失时用文件总码率 − 目标音频码率估算，都缺失则不改）；直连播放与 DirectStream 一律不动；码率档位为 40/20/10/7.5/5/2.5 Mbps（默认 40） |
| 音轨记忆与音轨优选 | 设置 → 播放 → 音轨优选策略 | 优先不转码 | 手动选轨按条目/剧集记忆；默认优先选择不需要转码的音轨（AAC > AC3 > MP3 > EAC3 > OPUS > FLAC > 其它 > DTS > TrueHD，≤2 声道加分） |
| 字幕自动载入与记忆 | 播放时自动生效；手动选择字幕即记忆 | 外部挂载字幕优先 | 片源有字幕时自动载入，优先级：外挂独立字幕（ass/srt/sub 等 `isExternal`）＞内嵌字幕；同档优先非强制、默认、中文；手动选轨按剧集/条目持久记忆（可记忆「无字幕」），未记忆时用全局最近选择兜底 |
| 播放信息按钮 | 播放中控制条「播放信息」按钮 | 按需显示 | 点击时查询一次服务端 `/Sessions`；不转码显示直接播放，转码显示当前总码率、转码帧率、转码分辨率、转码原因；不打开不请求 |
| 直连播放拖动对齐关键帧 | 无开关，自动生效 | 开 | 仅默认播放器（`VideoManager`）DirectPlay 生效；拖动时跳到最近的关键帧，避免部分 4K HEVC 片源在 RK3566 等硬解设备上直连 seek 卡死；转码/DirectStream 仍为精确 seek，新 Compose 播放器（`ExoPlayerBackend`）暂不受此项控制 |

### 各功能要点

**播放时常显时钟**：Leanback 播放器用 `vlc_player_interface.xml` 中的 `floatingClock`（`ClockUserView`），由 `updateFloatingClockVisibility()` 联动控制条显隐；Compose 播放器在 `VideoPlayerOverlay` 中常驻 `ToolbarClock`，并隐藏标题栏原时钟避免重影。偏好 key `pref_clock_always_visible_playback`。

**播放时常显进度条**：Leanback 播放器用 `vlc_player_interface.xml` 中的 `persistentProgress`（`ProgressBar` + `res/drawable/persistent_progress.xml` clip 进度），`CustomPlaybackOverlayFragment` 每 500ms 更新；Compose 播放器在 `VideoPlayerOverlay` 中自绘 `PersistentPlaybackProgress`。偏好 key `pref_progress_bar_always_visible_playback`。

**拖动进度条后确认播放**：Leanback 关闭开关时，由 `CustomPlaybackFragmentGlueHost.kt` 在停止拖动 1 秒后向 `fragment.view` 派发模拟 `DPAD_CENTER`，走与手动确认完全相同的路径，从而退出 seek 模式并应用位置（不能改成直接调用 `onSeekFinished()`，否则拖不动且需按返回解锁）；Compose 播放器由 `PlayerSeekbar.kt` 在停止拖动后重试 `unpause()`。偏好 key `pref_confirm_playback_after_seeking`（默认 `true`）。

**转码输出分辨率上限**：偏好 `pref_max_video_resolution`（AUTO/4K/1440p/1080p/720p）。`PlaybackManager.createStreamInfo()` 只对 `TRANSCODE` 分支调用 `applyResolutionLimit()`，**替换**转码 URL 里已有的 `MaxWidth/MaxHeight`（服务端只认第一个同名参数，追加无效）。不要在 `DeviceProfile` 里给宽高封顶，否则会把本来能直连的 4K 也判定为不支持。不要用 `PopupMenu.addSubMenu()` 做子菜单（Leanback 会把右键当快进）。

**STRM 转码码率与分辨率（0.21.16）**：服务端对远程源（`IsRemote`）不按码率/分辨率触发转码，但转码已触发时会用请求码率作编码目标，并在 `ResolutionNormalizer` 里按码率桶把 `MaxWidth` 往下压。`applyRemoteSourceBitrateLimit()` 只对 `TRANSCODE` 且 `source.isRemote` 生效：取 `min(URL 现有 VideoBitrate, 源码率估算)` 作为 `VideoBitrate` 上限（不低于 64k），其中源码率估算优先取视频流 `bitRate`，缺失时取 `mediaSource.bitrate − URL 里的 AudioBitrate`，两者都缺则不改。这样输出码率既不超过源码率，也不超过当前播放器选择的码率档位；当档位 ≥ 源码率时请求码率等于源码率，服务端走“不降分辨率”分支保留所选 `MaxWidth/MaxHeight`，档位低于源码率时按档位限制码率（服务端可能按码率桶再压所选分辨率）。码率档位列表与默认值见 `QualityProfiles.kt`（40/20/10/7.5/5/2.5，默认 40）；旧存储值（如 `100`）由 `UserPreferences` 迁移 `toVersion = 10` 归到 40，`getMaxBitrate()` 对非法值也兜底到默认值。

**音轨记忆与音轨优选**：`util/playback/AudioTrackSelector.kt` 按「语言+编码+声道」签名记录，键分 `i:<itemId>` 与 `s:<seriesId>`，仅用户手动选轨时写入，上限 200 条，存 `UserPreferences.audioTrackMemory`。`chooseDefaultAudioIndex()` 先查记忆再按策略打分（`PREFER_NO_TRANSCODE` / `PREFER_SURROUND` / `FOLLOW_DEVICE`）。`PlaybackController.setDefaultAudioIndex()` 接入该结果；注意 `onPlaybackStart()` 仅在 `eligibleAudioTrack < 0` 时才回退服务端默认，否则打分会被默认音轨顶掉。若某部剧被手动选轨「锁」住，再手动选回想要的音轨即可覆盖记忆。

**字幕自动载入与记忆（0.21.18）**：`SubtitleSelection.kt` 的 `SubtitleSelector.selectInitialSubtitle()` 在 `PlaybackController.buildExoPlayerOptions()` 发 PlaybackInfo 之前选好 `subtitleStreamIndex`，让服务端一次就按所选字幕处理（烧录/外挂），避免先按默认字幕起播后再重启。选择顺序：当前条目/剧集持久记忆（含「无字幕」）→ 全局最近一次手动选择（按语言、外挂/内嵌偏好匹配）→ 无记忆时自动默认：`isExternal` 外挂字幕优先于内嵌字幕，同档按非强制、默认、中文、索引排序。手动选字幕通过 `setSubtitleIndex()` 写入 `subtitle_memory` SharedPreferences（剧集用 `series:<seriesId>`，电影/其它用 `item:<itemId>`），内部续播/切换字幕不写入；原 `VideoQueueManager` 的内存字幕语言记忆已删除。仅额外开销是启动播放时一次本地偏好读取和几条字幕流排序；自动选中的字幕如果是外挂/内嵌字幕，会带来正常的字幕下载/渲染或转码烧录开销。

**播放信息按钮（0.21.18）**：默认（Leanback）播放器控制条新增 `PlaybackInfoAction`，点击时才请求一次 `GET /Sessions?deviceId=<当前设备>`，按当前条目匹配会话；`PlayMethod != TRANSCODE` 且无 `TranscodingInfo` 显示「直接播放」，否则显示当前码率（`TranscodingInfo.Bitrate` 总码率）、转码帧率、转码分辨率（`Width×Height`）和转码原因（常见 `TranscodeReason` 已中文化）。关闭对话框无后台轮询；不点击按钮不产生额外网络请求。

**直连播放拖动对齐关键帧（0.21.12）**：默认播放器 `VideoManager.java` 在 `setMediaStreamInfo()` 记录 `useKeyframeSeek = (streamInfo.getPlayMethod() == PlayMethod.DIRECT_PLAY)`，`seekTo()` 前设置 `SeekParameters.CLOSEST_SYNC`（DirectPlay）或 `SeekParameters.EXACT`（其他）。背景：部分 4K HEVC 10bit 60fps 片源（如《两京十五日》S01E02，HEVC Main10 L5.1、IDR_N_LP、3 音轨）在 RK3566 盒子上直连播放从头到尾正常，但拖动/快进后停在最后一帧转圈；本地直连同样复现，转码后正常，排除 STRM/网络/服务端。代价：拖动位置会对齐到最近关键帧，GOP 较长时偏差约 2～3 秒，不影响正常观看。注意：此改动位于 `CustomPlaybackOverlayFragment` 使用的 `VideoManager`，走 `PlaybackManager`/`ExoPlayerBackend` 的新 Compose 播放器不在此路径内。

### 主要改动文件

| 文件 | 说明 |
| --- | --- |
| `app/src/main/java/org/jellyfin/androidtv/preference/UserPreferences.kt` | 全部定制偏好定义（时钟、进度条、拖动确认、分辨率上限、音轨记忆/策略等） |
| `app/src/main/java/org/jellyfin/androidtv/preference/constant/MaxVideoResolution.kt` | 转码输出分辨率上限枚举 |
| `app/src/main/java/org/jellyfin/androidtv/preference/constant/AudioTrackStrategy.kt` | 音轨优选策略枚举 |
| `app/src/main/java/org/jellyfin/androidtv/util/playback/AudioTrackSelector.kt` | 音轨记忆与优选打分 |
| `app/src/main/java/org/jellyfin/androidtv/ui/playback/SubtitleSelection.kt` | 字幕自动选择、外挂优先与持久字幕记忆 |
| `app/src/main/java/org/jellyfin/androidtv/ui/playback/overlay/action/PlaybackInfoAction.kt` | 播放信息按钮与实时转码信息弹窗 |
| `app/src/main/java/org/jellyfin/androidtv/ui/settings/screen/customization/SettingsCustomizationClockScreen.kt` | 时钟开关设置行 |
| `app/src/main/java/org/jellyfin/androidtv/ui/settings/screen/playback/SettingsPlaybackScreen.kt`<br>`SettingsPlaybackPlayerScreen.kt`<br>`SettingsPlaybackAudioTrackStrategyScreen.kt` | 进度条、拖动确认、分辨率上限、音轨优选策略设置行 |
| `app/src/main/java/org/jellyfin/androidtv/ui/playback/CustomPlaybackOverlayFragment.java`<br>`app/src/main/res/layout/vlc_player_interface.xml`<br>`app/src/main/res/drawable/persistent_progress.xml` | 默认播放器常驻时钟、贴底进度条 |
| `app/src/main/java/org/jellyfin/androidtv/ui/playback/PlaybackController.java` | 拖动确认状态判定；音轨默认索引接入 `AudioTrackSelector` |
| `app/src/main/java/org/jellyfin/androidtv/ui/playback/overlay/CustomPlaybackFragmentGlueHost.kt`<br>`LeanbackOverlayFragment.java` | Leanback 停手 1 秒模拟确认键 |
| `app/src/main/java/org/jellyfin/androidtv/ui/playback/PlaybackManager.kt` | 转码 URL 的 `MaxWidth/MaxHeight` 替换（`applyResolutionLimit`） |
| `app/src/main/java/org/jellyfin/androidtv/ui/playback/VideoManager.java` | DirectPlay 拖动对齐关键帧（`SeekParameters.CLOSEST_SYNC`） |
| `app/src/main/java/org/jellyfin/androidtv/ui/player/video/VideoPlayerOverlay.kt`<br>`app/src/main/java/org/jellyfin/androidtv/ui/player/base/PlayerHeader.kt`<br>`app/src/main/java/org/jellyfin/androidtv/ui/player/video/VideoPlayerHeader.kt`<br>`app/src/main/java/org/jellyfin/androidtv/ui/player/base/PlayerSeekbar.kt` | Compose 播放器适配 |
| `app/src/main/java/org/jellyfin/androidtv/ui/playback/overlay/action/SelectResolutionAction.kt`<br>`SelectQualityAction.kt`<br>`SelectAudioAction.kt` | 播放中分辨率/画质/音轨菜单 |
| `app/build.gradle.kts` | `-PabiFilter` 构建参数，可只打包指定 ABI |
| `.github/workflows/build-release-apk.yaml` | 发版主流程（补丁守卫、签名、验签、Release） |
| `.github/workflows/build-arm64-apk.yaml` | debug 构建 |

### 版本记录

| 版本 | 内容 |
| --- | --- |
| `0.20.2` | 播放时常显时钟 |
| `0.20.3` | 播放时常显进度条 |
| `0.20.4` | 进度条改为贴底显示 |
| `0.20.5` | 加入「拖动进度条后确认播放」开关 |
| `0.20.6`～`0.21.2` | 拖动确认逻辑迭代（最终为停手 1 秒模拟确认键 / Compose 重试续播） |
| `0.21.4`～`0.21.8` | 转码输出分辨率上限（最终只改转码 URL，播放中独立菜单按钮） |
| `0.21.9`～`0.21.11` | 音轨记忆与音轨优选；0.21.11 修复服务端默认音轨覆盖打分结果 |
| `0.21.10` | 发版改为 push `custom-v*` 标签触发 |
| `0.21.12` | 直连播放拖动对齐关键帧（`SeekParameters.CLOSEST_SYNC`） |
| `0.21.13` | 同步上游 master 至 `9e7622f`（2026-12-29，129 个上游提交：新播放器倍速控制、章节边界与进度条吸附优化、视频队列起始索引与暂停进度刷新修复、多语言翻译等）；适配新版 `PlayerSeekbar` 并保留自动续播定制；手动 Run workflow 支持留空自动递增版本号 |
| `0.21.14` | 同步上游 master 至 `e68c8f8`（2027-01-01，19 个上游提交：媒体片段跳过体系（片头/片尾/预告/回顾/广告可设不处理/自动跳过/询问跳过，新播放器右下角「跳过」提示 8 秒自动隐藏，默认片头/片尾询问跳过）、缓冲状态跟踪（缓冲期间进度不再推进、Media Session 上报缓冲态、播放起点上报推迟到首次缓冲完成）、倍速菜单改用新 PopoverMenu、PlayPauseButton 焦点修复等）；融合 `VideoPlayerOverlay.kt` 冲突并保留常驻时钟/进度条定制 |
| `0.21.15` | STRM 转码策略：转码已触发时把远程源转码 URL 的 `VideoBitrate` 设为源视频码率（缺失时用总码率−目标音频码率），保证输出码率不高于源码率且服务端保留所选分辨率；码率档位改为 40/20/10/7.5/5/2.5 Mbps（默认 40，旧值 `100` 迁移到 40，小数档位显示适配） |
| `0.21.16` | 修正 STRM 转码码率：转码 URL 的 `VideoBitrate` 改为取 `min(源视频码率, 当前码率档位请求值)`，输出码率同时不超过源码率与播放器选定码率档位 |
| `0.21.17` | 设置页的码率档位与转码分辨率上限改为点击后立即写入偏好再返回，避免依赖延迟的 `rememberPreference` 写入导致默认设置未保存、开机播放未按默认档位/分辨率生效 |
| `0.21.18` | 新增字幕自动载入与持久字幕记忆（外挂独立字幕优先于内嵌字幕，按剧集/条目记忆，默认播放器）；新增播放信息按钮（转码时显示实时码率/帧率/分辨率/原因，直连显示直接播放）；清理原 `VideoQueueManager` 内存字幕记忆等冗余代码 |

下一版从 `0.21.19` 起；若上游已发布更高正式版，则取不低于上游的版本号。`versionCode` 由 `buildSrc` 按 `MA.MI.PA.PR` 自动计算。

### 构建与发版

**推荐：push 标签自动发版**（版本号唯一来源是标签，普通 push `master` 不发正式版，避免历史里每次合并都产生 Release）：

```bash
git commit -am "说明"
git push origin master
git tag -a custom-v0.21.14 -m "custom-v0.21.14"
git push origin custom-v0.21.14
```

工作流 `App / Build Release APK` 会：检查全部定制补丁 marker 是否仍在源码中（防止同步上游时丢失提交）→ 构建 `arm64-v8a` release → CI 内签名 → `apksigner verify` 验签 → 上传产物并自动发布同名 `custom-v<version>` GitHub Release，APK 作为附件。请勿复用已发布的标签号，升版本请递增最后一位。

**手动触发（自动发版）**：Actions → App / Build Release APK → Run workflow：

- `version` 留空：自动读取远端最大的 `custom-vX.Y.Z` 标签并递增补丁位（如 `0.21.13` → `0.21.14`），构建验签通过后由 Action 自动创建对应标签和 GitHub Release。
- 填入指定版本（如 `0.21.14`）：按指定版本构建并自动发布同名 Release（同名标签已存在时复用该标签并覆盖同名 APK 附件）。

**本地构建**：

```shell
# debug 包：包名带 .debug 后缀，可与正式版共存
./gradlew assembleDebug -PabiFilter=arm64-v8a -Pjellyfin.version=0.21.12

# release 包：产物未签名，需自行签名后再安装
./gradlew assembleRelease -PabiFilter=arm64-v8a -Pjellyfin.version=0.21.12
```

`-PabiFilter` 不传时仍按原版构建全部 ABI。

### 签名与安装

Release 在 CI 内直接签名并校验。仓库需要配置两个 Actions secrets（Settings → Secrets and variables → Actions）：

| Secret | 内容 |
| --- | --- |
| `JELLYFIN_KEYSTORE_B64` | JKS 密钥库的 base64 文本：`base64 -w0 jellyfin-release.jks` |
| `JELLYFIN_KEYSTORE_PASSWORD` | 密钥库密码，同时用作密钥密码（别名固定为 `jellyfin`） |

密钥文件不入库，工作流解码到 `$RUNNER_TEMP` 并在构建后删除。**签名密钥不能丢**，否则以后只能卸载重装。

同签名版本可直接覆盖安装（`adb install -r` 或直接安装 APK），应用数据保留。与官方版签名不同，从官方版切换过来必须先卸载官方版（会清空应用数据）；root 设备可参考 [docs/data-migration.md](docs/data-migration.md) 迁移服务器配置与登录态。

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
