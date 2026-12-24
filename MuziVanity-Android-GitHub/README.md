# 木子的梳妆台 Android
将本目录全部文件（含隐藏的 .github 目录）上传到 GitHub 仓库 main 分支。Actions → Build Android APK → Run workflow，成功后在运行详情 Artifacts 下载 MuziVanity-APK，解压后安装 APK。

默认生成 debug APK，适合首次试用。不同 GitHub runner 的 debug 签名可能不同，不能保证覆盖升级。长期使用请在首次安装前设置固定签名：在本机安装 JDK，运行 `keytool -genkeypair -keystore muzi.jks -alias muzi -keyalg RSA -keysize 2048 -validity 10000 -storetype PKCS12`，使用相同的密钥库和密钥密码。将密钥库 Base64 内容和密码分别设置为仓库 Actions secrets `KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`。不要提交密钥库。保管好签名密钥；以后保持包名和签名一致，升级前导出备份。

数据保存在应用私有 WebView 的 IndexedDB/localStorage，关闭 Android 自动备份。卸载或清除应用数据会删除记录。原网页数据不会自动迁移，请在原网页导出 JSON 后在 APP 恢复。导出时可选择手机本地目录；不要选云盘。AI 功能会向配置的外部服务发送识别请求，若要求数据完全不出手机，不要使用 AI 或外部搜索。原有 API 密钥仍使用本地 WebView 存储，并非硬件加密。

当前工程未实际编译或真机测试。首次安装后请验证添加照片、重启保留记录、飞行模式、导出及恢复、AI 联网（如需要）。


## Android photo input behavior

- The **拍照** button uses the Android camera app directly and returns the captured image to the app.
- The **选择照片** button opens the Android system photo picker/document picker.
- Camera output is written to the app's private external Pictures/camera directory through AndroidX FileProvider.
