# QCopy — Release Verification & QA Report (`docs/QA_REPORT.md`)

- **App ID:** `com.pmdeveloper.qcopy` (v1.0.0, `targetSdk 36`)
- **Signing Keystore:** `qcopy-release-upload.jks` (`alias: upload_key`, SHA-256 `C6:28:CF:05:B8:51:CF:24:4A:20:82:6B:4C:85:23:BA:2A:3F:C0:D1:23:10:9F:0D:77:08:76:FC:83:EE:B7:39`)

## Checks & Measured Results
1. **Pure-Java Unit Suite (`HostCopyLogicTest`):** `4 / 4 PASSED` (coordinate clamping/ordering, min tap box expansion, dual-line Thai/EN watermark + date builder, presets, ARGB ink values).
2. **Release Build & Verification (`gradle.bat assembleRelease bundleRelease`):**
   - `BUILD SUCCESSFUL` in 1m 32s (R8 minified + resource shrinking + `ic_app_logo_3d` + adaptive mipmaps).
   - `release_out/qcopy-release.aab`: 4,185,384 bytes (`jarsigner -verify` exit 0).
   - `release_out/qcopy-release.apk`: 2,391,027 bytes (`zipalign -c -P 16 4` exit 0, `apksigner verify` exit 0).
3. **Real-Device Install & Launch Check (`SM_G770F`, `adb-RF8N30L7JBE-qFTOoF._adb-tls-connect._tcp`):**
   - `adb install -r release_out/qcopy-release.apk`: `Performing Streamed Install` -> `Success`.
   - `adb shell am start -n com.pmdeveloper.qcopy/.MainActivity`: Started cleanly; `logcat` (`AndroidRuntime:E FATAL:E`) showed zero app crashes.
   - Note: Device physical keyguard lockscreen was engaged (`mDreamingLockscreen=true`), so interactive gesture/drag redaction walkthrough requires user unlock.
4. **Store Assets Generated:** `icon_512.png`, `feature_graphic_1024x500.png`, `screen_01_en.png`, `screen_01_th.png`, `screen_02_en.png`, `screen_02_th.png` in `playstore_assets/`.
