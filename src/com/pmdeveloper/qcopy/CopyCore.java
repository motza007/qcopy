package com.pmdeveloper.qcopy;

import com.pmdeveloper.qcopy.CopyModels.WatermarkConfig;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Pure-Java certification presets, date formatter, and parallel watermark string builder.
 */
public final class CopyCore {
    public static final String[] PURPOSE_PRESETS_TH = {
            "ใช้สำหรับสมัครงานเท่านั้น",
            "ใช้สำหรับเปิดบัญชีธนาคารเท่านั้น",
            "ใช้สำหรับทำสัญญาเช่าเท่านั้น",
            "ใช้สำหรับติดต่อราชการเท่านั้น",
            "ใช้สำหรับยื่นขอสินเชื่อเท่านั้น"
    };

    public static final String[] PURPOSE_PRESETS_EN = {
            "For Job Application Only",
            "For Bank Account Opening Only",
            "For Lease Agreement Only",
            "For Government Verification Only",
            "For KYC Identity Check Only"
    };

    private CopyCore() {}

    public static String todayFormatted() {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date());
    }

    public static String buildPrimaryLine(WatermarkConfig cfg) {
        if (cfg == null) return "สำเนาถูกต้อง";
        String hdr = (cfg.headerText == null || cfg.headerText.trim().isEmpty()) ? "สำเนาถูกต้อง" : cfg.headerText.trim();
        return hdr;
    }

    public static String buildPurposeWithDate(WatermarkConfig cfg) {
        if (cfg == null) return "";
        StringBuilder sb = new StringBuilder();
        if (cfg.purposeText != null && !cfg.purposeText.trim().isEmpty()) {
            sb.append(cfg.purposeText.trim());
        }
        if (cfg.dateText != null && !cfg.dateText.trim().isEmpty()) {
            if (sb.length() > 0) sb.append("  (");
            sb.append(cfg.dateText.trim());
            if (cfg.purposeText != null && !cfg.purposeText.trim().isEmpty()) sb.append(')');
        }
        return sb.toString();
    }
}
