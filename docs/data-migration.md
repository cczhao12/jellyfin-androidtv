# 应用数据迁移（自编译版本替换官方版）

自编译的 APK 与官方版包名相同（`org.jellyfin.androidtv`），但签名不同，Android 不允许覆盖安装，只能先卸载。
卸载会删除 `/data/data/org.jellyfin.androidtv`，服务器地址、登录 token 和所有设置都会丢失。

root 设备可以把整个数据目录搬过去，实现无损迁移。数据实际很小：`shared_prefs`（服务器与登录凭据、界面/播放设置）、
`files/authentication_store.json`、`no_backup`（WorkManager 数据库）；占空间的主要是 `cache`（图片缓存），无需迁移。

## 步骤

```shell
# 1. 连接设备并确认 root
adb connect <设备IP>:5555
adb shell su -c id            # 应输出 uid=0(root)

# 2. 记录旧 UID（形如 uid:10043）
adb shell pm list packages -U org.jellyfin.androidtv

# 3. 停应用后备份（排除缓存，几百 KB）
adb shell am force-stop org.jellyfin.androidtv
adb shell su -c 'tar -czf /sdcard/jellyfin-data.tgz -C /data/data \
  --exclude=org.jellyfin.androidtv/cache \
  --exclude=org.jellyfin.androidtv/code_cache org.jellyfin.androidtv'
adb shell su -c 'tar -tzf /sdcard/jellyfin-data.tgz'   # 确认内容非空

# 4. 卸载官方版，安装自编译签名版
adb shell pm uninstall org.jellyfin.androidtv
adb install -r jellyfin-arm64-signed.apk

# 5. 查出新 UID（卸载重装后必然变化）
adb shell pm list packages -U org.jellyfin.androidtv

# 6. 还原数据，修正属主与 SELinux 标签（10xxx 换成上一步的新 UID）
adb shell am force-stop org.jellyfin.androidtv
adb shell su -c 'tar -xzf /sdcard/jellyfin-data.tgz -C /data/data'
adb shell su -c 'chown -R 10xxx:10xxx /data/data/org.jellyfin.androidtv'
adb shell su -c 'restorecon -RF /data/data/org.jellyfin.androidtv'

# 7. 校验并启动
adb shell su -c 'ls -lZ /data/data/org.jellyfin.androidtv/shared_prefs/'
adb shell monkey -p org.jellyfin.androidtv -c android.intent.category.LEANBACK_LAUNCHER 1

# 8. 迁移成功后删除设备上的备份（内含登录 token）
adb shell su -c 'rm -f /sdcard/jellyfin-data.tgz'
```

## 关键点

- **`chown` 不能省**：重装后系统分配新的 UID，属主不对时应用读不到自己的数据，表现为全新安装甚至启动崩溃。
- **`restorecon` 不能省**：SELinux 标签里的类别位与 UID 绑定，标签不匹配同样会被拒绝访问。
  `ls -lZ` 看到的应当是 `u:object_r:app_data_file:s0:cXX,...`，其中数字与 UID 尾数对应。
- 第 7 步的 `ls -lZ` 中，属主应为新 UID 对应的 `u0_aXX`。
- 若之前装的是 debug 版（包名 `org.jellyfin.androidtv.debug`），数据目录也相应换成
  `/data/data/org.jellyfin.androidtv.debug`，流程不变。
- 备份包里含登录 token，请勿外传；迁移完成后按第 8 步删除。
