package com.pmdeveloper.qcopy;

import java.util.UUID;

/**
 * Pure-Java domain models for QCopy ID card redaction, parallel certification watermarks, and signing.
 */
public final class CopyModels {
    public enum RedactStyle { BLUR, BLACK_BAR }
    public enum InkColor {
        BLUE(0xFF1D4ED8, "Blue Ink", "หมึกน้ำเงิน"),
        BLACK(0xFF111827, "Black Ink", "หมึกดำ"),
        RED(0xFFDC2626, "Red Ink", "หมึกแดง");

        public final int argb;
        public final String labelEn;
        public final String labelTh;

        InkColor(int argb, String labelEn, String labelTh) {
            this.argb = argb;
            this.labelEn = labelEn;
            this.labelTh = labelTh;
        }
    }

    public static final class RedactBox {
        public final String id;
        public float left;
        public float top;
        public float right;
        public float bottom;
        public RedactStyle style;

        public RedactBox(float left, float top, float right, float bottom, RedactStyle style) {
            this.id = UUID.randomUUID().toString();
            float l = clamp01(Math.min(left, right));
            float r = clamp01(Math.max(left, right));
            float t = clamp01(Math.min(top, bottom));
            float b = clamp01(Math.max(top, bottom));
            if (r - l < 0.04f) r = clamp01(l + 0.08f);
            if (b - t < 0.03f) b = clamp01(t + 0.06f);
            this.left = l;
            this.top = t;
            this.right = r;
            this.bottom = b;
            this.style = style != null ? style : RedactStyle.BLACK_BAR;
        }
    }

    public static final class WatermarkConfig {
        public String headerText = "สำเนาถูกต้อง";
        public String purposeText = "ใช้สำหรับสมัครงานเท่านั้น";
        public String dateText = "";
        public float angleDeg = -28f;
        public int alpha = 190;
        public InkColor inkColor = InkColor.BLUE;
        public boolean dualParallelLines = true;
    }

    public static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private CopyModels() {}
}
