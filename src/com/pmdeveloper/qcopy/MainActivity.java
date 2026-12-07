package com.pmdeveloper.qcopy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Path;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.pmdeveloper.qcopy.CopyCanvasViews.CopyBackdropView;
import com.pmdeveloper.qcopy.CopyCanvasViews.CopyCanvasView;
import com.pmdeveloper.qcopy.CopyCanvasViews.SignaturePadView;
import com.pmdeveloper.qcopy.CopyModels.InkColor;
import com.pmdeveloper.qcopy.CopyModels.RedactBox;
import com.pmdeveloper.qcopy.CopyModels.RedactStyle;
import com.pmdeveloper.qcopy.CopyModels.WatermarkConfig;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private static final int REQ_PICK_IMAGE = 301;

    private CopyTheme theme;
    private boolean isThai;
    private DailyQuotaManager quotaManager;
    private ProEntitlementManager proManager;
    private AdMobRewardedManager adManager;

    private Bitmap loadedBitmap;
    private final List<RedactBox> redactions = new ArrayList<>();
    private final WatermarkConfig wmConfig = new WatermarkConfig();
    private Path savedSignatureNormalized;
    private boolean showSignature = true;
    private boolean redactTab = true;
    private RedactStyle redactStyle = RedactStyle.BLACK_BAR;

    private CopyCanvasView previewCanvas;
    private TextView statusPill;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        quotaManager = new DailyQuotaManager(this);
        adManager = new AdMobRewardedManager(this);
        proManager = new ProEntitlementManager(this, (isPro, price, msg) -> {
            if (msg != null) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            refreshTopStatus();
        });
        adManager.initAndRequestConsent(this);

        if (wmConfig.dateText.isEmpty()) {
            wmConfig.dateText = CopyCore.todayFormatted();
        }
        handleIncomingIntent(getIntent());
        rebuildUi();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIncomingIntent(intent);
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            Uri uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null) {
                loadImageFromUri(uri);
            }
        }
    }

    private void rebuildUi() {
        isThai = AppLang.isThai(this);
        boolean dark = AppLang.isDark(this);
        theme = new CopyTheme(dark);

        Window w = getWindow();
        w.setStatusBarColor(theme.surfaceBg);
        w.setNavigationBarColor(theme.surfaceBg);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        decor.setSystemUiVisibility(flags);

        FrameLayout root = new FrameLayout(this);
        root.addView(new CopyBackdropView(this, dark),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = CopyTheme.dp(this, 14f);
        col.setPadding(pad, CopyTheme.dp(this, 12f), pad, CopyTheme.dp(this, 10f));

        col.addView(buildTopBar());
        col.addView(buildPreviewCard());
        col.addView(buildModeTabs());
        col.addView(redactTab ? buildRedactControls() : buildWatermarkControls());
        col.addView(buildExportBar());

        root.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        syncPreview();
        refreshTopStatus();
    }

    private LinearLayout buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.bottomMargin = CopyTheme.dp(this, 10f);
        bar.setLayoutParams(barLp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_app_logo_3d);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(CopyTheme.dp(this, 36f), CopyTheme.dp(this, 36f));
        logoLp.rightMargin = CopyTheme.dp(this, 9f);
        bar.addView(logo, logoLp);

        TextView title = new TextView(this);
        title.setText("QCopy");
        title.setTextColor(theme.ink);
        title.setTextSize(19f);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bar.addView(title, titleLp);

        statusPill = new TextView(this);
        statusPill.setTextColor(theme.ink);
        statusPill.setTextSize(11.5f);
        statusPill.setBackground(theme.pillDrawable(this, false));
        int pH = CopyTheme.dp(this, 11f);
        int pV = CopyTheme.dp(this, 6f);
        statusPill.setPadding(pH, pV, pH, pV);
        statusPill.setOnClickListener(v -> showUpgradeOrAdDialog());
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillLp.rightMargin = CopyTheme.dp(this, 8f);
        bar.addView(statusPill, pillLp);

        FrameLayout menuBtn = new FrameLayout(this);
        menuBtn.setBackground(theme.pillDrawable(this, false));
        int sz = CopyTheme.dp(this, 42f);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(sz, sz);
        ImageView mIcon = new ImageView(this);
        mIcon.setImageResource(R.drawable.ic_menu);
        mIcon.setColorFilter(theme.ink);
        FrameLayout.LayoutParams icLp = new FrameLayout.LayoutParams(CopyTheme.dp(this, 22f), CopyTheme.dp(this, 22f), Gravity.CENTER);
        menuBtn.addView(mIcon, icLp);
        menuBtn.setOnClickListener(this::openOverflowMenu);
        bar.addView(menuBtn, mLp);
        return bar;
    }

    private LinearLayout buildPreviewCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardDrawable(this, 18f));
        int p = CopyTheme.dp(this, 10f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.bottomMargin = CopyTheme.dp(this, 10f);
        card.setLayoutParams(lp);

        previewCanvas = new CopyCanvasView(this);
        card.addView(previewCanvas, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return card;
    }

    private LinearLayout buildModeTabs() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = CopyTheme.dp(this, 8f);
        row.setLayoutParams(lp);

        LinearLayout tab1 = theme.buildSatinButton(this, R.drawable.ic_bar,
                AppLang.t(isThai, "ปิดข้อมูลบัตร", "Redact ID"), redactTab);
        LinearLayout.LayoutParams t1Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        t1Lp.rightMargin = CopyTheme.dp(this, 6f);
        tab1.setOnClickListener(v -> { redactTab = true; rebuildUi(); });
        row.addView(tab1, t1Lp);

        LinearLayout tab2 = theme.buildSatinButton(this, R.drawable.ic_edit,
                AppLang.t(isThai, "สำเนา & ลายเซ็น", "Watermark & Sign"), !redactTab);
        LinearLayout.LayoutParams t2Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        t2Lp.leftMargin = CopyTheme.dp(this, 6f);
        tab2.setOnClickListener(v -> { redactTab = false; rebuildUi(); });
        row.addView(tab2, t2Lp);
        return row;
    }

    private LinearLayout buildRedactControls() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardDrawable(this, 16f));
        int p = CopyTheme.dp(this, 10f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.bottomMargin = CopyTheme.dp(this, 8f);
        card.setLayoutParams(cLp);

        TextView tip = new TextView(this);
        tip.setText(AppLang.t(isThai,
                "ลากนิ้วทับเลขบัตร หลังบัตร หรือศาสนา เพื่อปิดบัง 100% ออฟไลน์",
                "Drag finger over photo, laser ID, or sensitive lines to redact offline"));
        tip.setTextColor(theme.muted);
        tip.setTextSize(12f);
        LinearLayout.LayoutParams tipLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tipLp.bottomMargin = CopyTheme.dp(this, 8f);
        card.addView(tip, tipLp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout loadBtn = theme.buildSatinButton(this, R.drawable.ic_photo,
                AppLang.t(isThai, "เลือกรูปบัตร", "Pick ID"), true);
        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f);
        b1Lp.rightMargin = CopyTheme.dp(this, 6f);
        loadBtn.setOnClickListener(v -> pickIdImage());
        row.addView(loadBtn, b1Lp);

        LinearLayout styleBtn = theme.buildSatinButton(
                this,
                redactStyle == RedactStyle.BLACK_BAR ? R.drawable.ic_bar : R.drawable.ic_blur,
                redactStyle == RedactStyle.BLACK_BAR
                        ? AppLang.t(isThai, "คาดดำ", "Black")
                        : AppLang.t(isThai, "เบลอ", "Blur"),
                false);
        LinearLayout.LayoutParams b2Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f);
        b2Lp.rightMargin = CopyTheme.dp(this, 6f);
        styleBtn.setOnClickListener(v -> {
            redactStyle = (redactStyle == RedactStyle.BLACK_BAR) ? RedactStyle.BLUR : RedactStyle.BLACK_BAR;
            rebuildUi();
        });
        row.addView(styleBtn, b2Lp);

        LinearLayout undoBtn = theme.buildSatinButton(this, R.drawable.ic_undo,
                AppLang.t(isThai, "ย้อน", "Undo"), false);
        LinearLayout.LayoutParams b3Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f);
        undoBtn.setOnClickListener(v -> {
            if (!redactions.isEmpty()) {
                redactions.remove(redactions.size() - 1);
                syncPreview();
            }
        });
        row.addView(undoBtn, b3Lp);

        card.addView(row);
        return card;
    }

    private LinearLayout buildWatermarkControls() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardDrawable(this, 16f));
        int p = CopyTheme.dp(this, 10f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.bottomMargin = CopyTheme.dp(this, 8f);
        card.setLayoutParams(cLp);

        EditText purposeInput = new EditText(this);
        purposeInput.setText(wmConfig.purposeText);
        purposeInput.setHint(AppLang.t(isThai, "วัตถุประสงค์ เช่น ใช้สำหรับสมัครงานเท่านั้น", "Purpose line"));
        purposeInput.setTextColor(theme.ink);
        purposeInput.setHintTextColor(theme.muted);
        purposeInput.setTextSize(13.5f);
        purposeInput.setSingleLine(true);
        purposeInput.setBackground(theme.pillDrawable(this, false));
        int ePad = CopyTheme.dp(this, 10f);
        purposeInput.setPadding(ePad, CopyTheme.dp(this, 8f), ePad, CopyTheme.dp(this, 8f));
        purposeInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                wmConfig.purposeText = s.toString();
                syncPreview();
            }
        });
        LinearLayout.LayoutParams inLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        inLp.bottomMargin = CopyTheme.dp(this, 7f);
        card.addView(purposeInput, inLp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout presetBtn = theme.buildSatinButton(this, R.drawable.ic_text,
                AppLang.t(isThai, "ข้อความสำเร็จรูป", "Presets"), false);
        LinearLayout.LayoutParams p1Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p1Lp.rightMargin = CopyTheme.dp(this, 6f);
        presetBtn.setOnClickListener(v -> openPresetPicker(purposeInput));
        row.addView(presetBtn, p1Lp);

        LinearLayout inkBtn = theme.buildSatinButton(this, R.drawable.ic_shield,
                isThai ? wmConfig.inkColor.labelTh : wmConfig.inkColor.labelEn, false);
        LinearLayout.LayoutParams p2Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f);
        p2Lp.rightMargin = CopyTheme.dp(this, 6f);
        inkBtn.setOnClickListener(v -> {
            InkColor[] vals = InkColor.values();
            wmConfig.inkColor = vals[(wmConfig.inkColor.ordinal() + 1) % vals.length];
            rebuildUi();
        });
        row.addView(inkBtn, p2Lp);

        LinearLayout sigBtn = theme.buildSatinButton(this, R.drawable.ic_edit,
                AppLang.t(isThai, "เซ็นชื่อ", "Sign"), true);
        LinearLayout.LayoutParams p3Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f);
        sigBtn.setOnClickListener(v -> openSignatureDialog());
        row.addView(sigBtn, p3Lp);

        card.addView(row);
        return card;
    }

    private LinearLayout buildExportBar() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout pngBtn = theme.buildSatinButton(this, R.drawable.ic_share,
                AppLang.t(isThai, "แชร์ PNG ไร้ EXIF", "Share Clean PNG"), true);
        LinearLayout.LayoutParams e1Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        e1Lp.rightMargin = CopyTheme.dp(this, 6f);
        pngBtn.setOnClickListener(v -> exportOutput(false));
        row.addView(pngBtn, e1Lp);

        LinearLayout pdfBtn = theme.buildSatinButton(this, R.drawable.ic_doc,
                AppLang.t(isThai, "ส่งออก PDF A4", "Export A4 PDF"), false);
        LinearLayout.LayoutParams e2Lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        e2Lp.leftMargin = CopyTheme.dp(this, 6f);
        pdfBtn.setOnClickListener(v -> exportOutput(true));
        row.addView(pdfBtn, e2Lp);

        return row;
    }

    private void pickIdImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, REQ_PICK_IMAGE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            loadImageFromUri(data.getData());
        }
    }

    private void loadImageFromUri(Uri uri) {
        try {
            Bitmap bmp = CopyExporter.loadNormalizedBitmap(this, uri);
            if (loadedBitmap != null && !loadedBitmap.isRecycled()) {
                loadedBitmap.recycle();
            }
            loadedBitmap = bmp;
            redactions.clear();
            syncPreview();
        } catch (Exception ex) {
            Toast.makeText(this, AppLang.t(isThai, "เปิดรูปไม่ได้: ", "Load failed: ") + ex.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void syncPreview() {
        if (previewCanvas == null) return;
        previewCanvas.bindState(
                loadedBitmap,
                redactions,
                wmConfig,
                savedSignatureNormalized,
                showSignature,
                redactTab,
                redactStyle,
                AppLang.t(isThai, "แตะ 'เลือกรูปบัตร' เพื่อเริ่มคาดเส้น", "Tap 'Pick ID' to load your card"),
                box -> {
                    redactions.add(box);
                    syncPreview();
                }
        );
    }

    private void openPresetPicker(EditText targetInput) {
        String[] choices = isThai ? CopyCore.PURPOSE_PRESETS_TH : CopyCore.PURPOSE_PRESETS_EN;
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "เลือกข้อความกำกับสำเนา", "Certification Purpose Presets"))
                .setItems(choices, (d, idx) -> {
                    wmConfig.purposeText = choices[idx];
                    targetInput.setText(choices[idx]);
                    syncPreview();
                })
                .show();
    }

    private void openSignatureDialog() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        int p = CopyTheme.dp(this, 14f);
        wrap.setPadding(p, p, p, p);

        SignaturePadView pad = new SignaturePadView(this, wmConfig.inkColor.argb);
        wrap.addView(pad, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, CopyTheme.dp(this, 190f)));

        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "เซ็นลายเซ็นลงบนสำเนา", "Draw Your Signature"))
                .setView(wrap)
                .setNeutralButton(AppLang.t(isThai, "ลบลายเซ็น", "Remove"), (d, w) -> {
                    savedSignatureNormalized = null;
                    showSignature = false;
                    syncPreview();
                })
                .setNegativeButton(AppLang.t(isThai, "ยกเลิก", "Cancel"), null)
                .setPositiveButton(AppLang.t(isThai, "ใช้ลายเซ็น", "Apply"), (d, w) -> {
                    if (pad.hasStroke()) {
                        savedSignatureNormalized = pad.exportNormalized();
                        showSignature = true;
                        syncPreview();
                    }
                })
                .show();
    }

    private void exportOutput(boolean asPdf) {
        if (loadedBitmap == null) {
            Toast.makeText(this, AppLang.t(isThai, "กรุณาเลือกรูปบัตรก่อนส่งออก", "Pick an ID card image first"),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (!quotaManager.tryConsume(proManager.isPro())) {
            showUpgradeOrAdDialog();
            return;
        }
        try {
            Bitmap rendered = CopyExporter.renderFlattened(
                    loadedBitmap, redactions, wmConfig, savedSignatureNormalized, showSignature);
            String stamp = String.valueOf(System.currentTimeMillis());
            String fileName = asPdf ? ("qcopy_safe_id_" + stamp + ".pdf") : ("qcopy_safe_id_" + stamp + ".png");
            File out = asPdf
                    ? CopyExporter.saveA4Pdf(this, rendered, fileName)
                    : CopyExporter.saveZeroExifPng(this, rendered, fileName);
            rendered.recycle();

            Uri shareUri = CopyShareProvider.buildUri(out.getName());
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType(asPdf ? "application/pdf" : "image/png");
            share.putExtra(Intent.EXTRA_STREAM, shareUri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, AppLang.t(isThai, "ส่งสำเนาปลอดภัย", "Share Safe Copy")));
            refreshTopStatus();
        } catch (Exception ex) {
            Toast.makeText(this, "Export error: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void openOverflowMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, AppLang.t(isThai, "เปลี่ยนภาษา: ไทย / EN", "Language: EN / ไทย"));
        popup.getMenu().add(0, 2, 1, AppLang.t(isThai, "สลับธีม: สว่าง / มืด", "Toggle Light / Dark Theme"));
        popup.getMenu().add(0, 3, 2, AppLang.t(isThai, "ปลดล็อก Pro (" + proManager.getPriceLabel(true) + ")",
                "Unlock Pro (" + proManager.getPriceLabel(false) + ")"));
        popup.getMenu().add(0, 4, 3, AppLang.t(isThai, "กู้คืนการซื้อ (Restore)", "Restore Purchase"));
        popup.getMenu().add(0, 5, 4, AppLang.t(isThai, "ล้างเส้นคาดทั้งหมด", "Clear All Redactions"));

        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    AppLang.toggleLang(this);
                    rebuildUi();
                    return true;
                case 2:
                    AppLang.toggleDark(this);
                    rebuildUi();
                    return true;
                case 3:
                    proManager.launchPurchaseFlow(this, isThai);
                    return true;
                case 4:
                    proManager.restorePurchases(true);
                    return true;
                case 5:
                    redactions.clear();
                    syncPreview();
                    return true;
                default:
                    return false;
            }
        });
        popup.show();
    }

    private void showUpgradeOrAdDialog() {
        if (proManager.isPro()) return;
        String price = proManager.getPriceLabel(isThai);
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "โควต้าส่งออกฟรีวันนี้หมดแล้ว", "Daily Export Limit Reached"))
                .setMessage(AppLang.t(isThai,
                        "ดูวิดีโอสั้นเพื่อรับสิทธิ์ส่งออกเพิ่ม +" + DailyQuotaManager.REWARD_BONUS_PACK + " ครั้งทันที หรืออัปเกรด Pro ถาวรเพียง " + price,
                        "Watch a short video for +" + DailyQuotaManager.REWARD_BONUS_PACK + " exports today, or unlock Pro forever for " + price))
                .setNegativeButton(AppLang.t(isThai, "ปลดล็อก Pro " + price, "Unlock Pro " + price),
                        (d, w) -> proManager.launchPurchaseFlow(this, isThai))
                .setPositiveButton(AppLang.t(isThai, "ดูโฆษณารับ +15 ครั้ง", "Watch Ad (+15)"), (d, w) -> {
                    adManager.showRewarded(this, new AdMobRewardedManager.RewardCallback() {
                        @Override
                        public void onRewardGranted() {
                            quotaManager.grantRewardBonus();
                            refreshTopStatus();
                            Toast.makeText(MainActivity.this,
                                    AppLang.t(isThai, "ได้รับสิทธิ์เพิ่ม +15 ครั้งแล้ว", "+15 exports granted"),
                                    Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onAdUnavailable() {
                            Toast.makeText(MainActivity.this,
                                    AppLang.t(isThai, "โฆษณายังไม่พร้อม โปรดรอสักครู่หรือเลือก Pro",
                                            "Ad still loading, please retry shortly or unlock Pro"),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                });
        b.show();
    }

    private void refreshTopStatus() {
        if (statusPill == null) return;
        if (proManager.isPro()) {
            statusPill.setText("PRO");
        } else {
            int rem = quotaManager.getRemainingQuota();
            statusPill.setText(AppLang.t(isThai, "เหลือ " + rem + " ครั้ง", rem + " left"));
        }
    }

    @Override
    protected void onDestroy() {
        if (proManager != null) proManager.destroy();
        if (loadedBitmap != null && !loadedBitmap.isRecycled()) loadedBitmap.recycle();
        super.onDestroy();
    }
}
