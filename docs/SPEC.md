# QCopy — Technical & Product Specification (`docs/SPEC.md`)

- **App ID:** `qcopy` (`com.pmdeveloper.qcopy`)
- **Product Name:** QCopy: Safe ID Copy & Sign / QCopy: คาดเส้นสำเนาบัตร
- **Engine:** `android-native` (Zero-Cloud Canvas Redaction, Dual-Line Thai/EN Certification Watermark, Zero-EXIF PNG & A4 PDF Export)
- **Monetization:**
  - **Pro Lifetime:** SKU `qcopy_pro_lifetime` (**฿49** / `$1.49` fallback, Google Play Billing `8.0.0+`, offline cache + Restore Purchase).
  - **AdMob Rewarded + UMP:** App ID `ca-app-pub-9345246520898076~6318984308`, Rewarded Unit `"QCopy Rewarded"` = `ca-app-pub-9345246520898076/6184746222` (+15 quota exports per rewarded ad).
  - **Daily Free Quota:** 8 safe copy exports/day.
- **Core Capabilities:**
  1. **Touch-Drag Privacy Redaction:** Blur or Solid-Black mask over ID photo/laser number/religion line on an interactive aspect-fitted preview (`CopyCanvasView`) with Undo & Clear controls.
  2. **PDPA-Compliant Dual-Line Watermark:** Classic `"สำเนาถูกต้อง"` + `"ใช้สำหรับ <purpose> เท่านั้น"` + optional date across parallel 28° security rules in Blue (`#1D4ED8`), Black (`#111827`), or Crimson (`#DC2626`) ink.
  3. **In-App Finger Signature + Zero-EXIF / A4 PDF Output:** Re-encodes image with stripped EXIF metadata as crisp PNG (`com.pmdeveloper.qcopy.share`) or centered A4 595x842 PDF ready for LINE/email.
- **Target Compliance:** `compileSdk 36`, `targetSdk 36`, `minSdk 26`, SAF photo picker (`ACTION_OPEN_DOCUMENT`, zero `READ_MEDIA_IMAGES`), R8 minified + shrunk, bilingual EN/TH.
