package com.pmdeveloper.qcopy;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;
import android.media.ExifInterface;
import android.net.Uri;

import com.pmdeveloper.qcopy.CopyModels.RedactBox;
import com.pmdeveloper.qcopy.CopyModels.RedactStyle;
import com.pmdeveloper.qcopy.CopyModels.WatermarkConfig;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

/**
 * Pure Android Canvas/PdfDocument compositor for QCopy:
 * - Reads SAF image with EXIF auto-rotation
 * - Applies blur/black-bar privacy redactions
 * - Renders parallel diagonal certification watermarks + user signature
 * - Exports Zero-EXIF PNG or centered A4 595x842 PDF
 */
public final class CopyExporter {

    private CopyExporter() {}

    public static Bitmap loadNormalizedBitmap(Context ctx, Uri uri) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(is, null, bounds);
        }
        int maxSide = 1800;
        int sample = 1;
        int w = bounds.outWidth;
        int h = bounds.outHeight;
        while ((w / sample) > maxSide || (h / sample) > maxSide) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap raw;
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            raw = BitmapFactory.decodeStream(is, null, opts);
        }
        if (raw == null) {
            throw new IllegalStateException("Cannot decode selected image");
        }
        int orientation = ExifInterface.ORIENTATION_NORMAL;
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            if (is != null) {
                ExifInterface exif = new ExifInterface(is);
                orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            }
        } catch (Throwable ignored) {}

        Matrix m = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                m.postRotate(90f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                m.postRotate(180f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                m.postRotate(270f);
                break;
            default:
                return raw.copy(Bitmap.Config.ARGB_8888, true);
        }
        Bitmap rotated = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), m, true);
        if (rotated != raw) {
            raw.recycle();
        }
        return rotated;
    }

    public static Bitmap renderFlattened(
            Bitmap src,
            List<RedactBox> redactions,
            WatermarkConfig wm,
            Path signatureNormalizedPath,
            boolean showSignature
    ) {
        Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(out);
        int w = out.getWidth();
        int h = out.getHeight();

        // 1. Apply Privacy Redactions (pixelated blur or solid black bar)
        Paint blackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        blackPaint.setColor(0xFF0B0E14);
        blackPaint.setStyle(Paint.Style.FILL);

        Paint blurTilePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        for (RedactBox box : redactions) {
            float l = box.left * w;
            float t = box.top * h;
            float r = box.right * w;
            float b = box.bottom * h;
            RectF rect = new RectF(l, t, r, b);
            if (box.style == RedactStyle.BLACK_BAR) {
                canvas.drawRoundRect(rect, 8f, 8f, blackPaint);
            } else {
                int ix = Math.max(0, Math.round(l));
                int iy = Math.max(0, Math.round(t));
                int iw = Math.max(4, Math.min(w - ix, Math.round(r - l)));
                int ih = Math.max(4, Math.min(h - iy, Math.round(b - t)));
                Bitmap patch = Bitmap.createBitmap(src, ix, iy, iw, ih);
                int tinyW = Math.max(2, iw / 16);
                int tinyH = Math.max(2, ih / 16);
                Bitmap tiny = Bitmap.createScaledBitmap(patch, tinyW, tinyH, true);
                Bitmap mosaic = Bitmap.createScaledBitmap(tiny, iw, ih, false);
                canvas.drawBitmap(mosaic, ix, iy, blurTilePaint);
                patch.recycle();
                tiny.recycle();
                mosaic.recycle();
            }
        }

        // 2. Dual-Line Security Watermark
        if (wm != null) {
            drawWatermark(canvas, w, h, wm);
        }

        // 3. Optional Finger Signature bottom-right inside card
        if (showSignature && signatureNormalizedPath != null && !signatureNormalizedPath.isEmpty()) {
            canvas.save();
            float sigW = w * 0.28f;
            float sigH = h * 0.16f;
            float ox = w * 0.66f;
            float oy = h * 0.76f;
            canvas.translate(ox, oy);
            Matrix sm = new Matrix();
            sm.setScale(sigW, sigH);
            Path mapped = new Path();
            signatureNormalizedPath.transform(sm, mapped);
            Paint sigPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            sigPaint.setColor(wm != null ? wm.inkColor.argb : 0xFF1D4ED8);
            sigPaint.setStyle(Paint.Style.STROKE);
            sigPaint.setStrokeCap(Paint.Cap.ROUND);
            sigPaint.setStrokeJoin(Paint.Join.ROUND);
            sigPaint.setStrokeWidth(Math.max(3f, Math.min(w, h) * 0.0055f));
            canvas.drawPath(mapped, sigPaint);
            canvas.restore();
        }

        return out;
    }

    public static void drawWatermark(Canvas canvas, float w, float h, WatermarkConfig wm) {
        String header = CopyCore.buildPrimaryLine(wm);
        String purpose = CopyCore.buildPurposeWithDate(wm);

        int baseRgb = wm.inkColor.argb & 0x00FFFFFF;
        int alpha = Math.max(60, Math.min(255, wm.alpha));
        int inkArgb = (alpha << 24) | baseRgb;
        int lineArgb = (Math.max(50, Math.round(alpha * 0.72f)) << 24) | baseRgb;

        float minDim = Math.min(w, h);
        float textSize = Math.max(18f, minDim * 0.056f);
        float subSize = Math.max(14f, minDim * 0.042f);

        Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(lineArgb);
        linePaint.setStrokeWidth(Math.max(2.2f, minDim * 0.0045f));

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(inkArgb);
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setTextSize(textSize);
        titlePaint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD));

        Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subPaint.setColor(inkArgb);
        subPaint.setTextAlign(Paint.Align.CENTER);
        subPaint.setTextSize(subSize);
        subPaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));

        canvas.save();
        canvas.translate(w * 0.5f, h * 0.5f);
        canvas.rotate(wm.angleDeg);

        float diag = (float) Math.hypot(w, h);
        float halfSpan = diag * 0.55f;
        float topLineY = -textSize * 1.1f;
        float botLineY = subSize * 1.35f;

        if (wm.dualParallelLines) {
            canvas.drawLine(-halfSpan, topLineY, halfSpan, topLineY, linePaint);
            canvas.drawLine(-halfSpan, botLineY, halfSpan, botLineY, linePaint);
        }
        canvas.drawText(header, 0f, -textSize * 0.18f, titlePaint);
        if (!purpose.isEmpty()) {
            canvas.drawText(purpose, 0f, subSize * 0.85f, subPaint);
        }
        canvas.restore();
    }

    public static File saveZeroExifPng(Context ctx, Bitmap rendered, String fileName) throws Exception {
        File out = new File(CopyShareProvider.getExportsDir(ctx), fileName);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            rendered.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
        }
        return out;
    }

    public static File saveA4Pdf(Context ctx, Bitmap rendered, String fileName) throws Exception {
        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
        PdfDocument.Page page = doc.startPage(info);
        Canvas c = page.getCanvas();
        c.drawColor(Color.WHITE);

        float margin = 42f;
        float maxW = 595f - margin * 2f;
        float maxH = 842f - margin * 2f;
        float scale = Math.min(maxW / rendered.getWidth(), maxH / rendered.getHeight());
        float dw = rendered.getWidth() * scale;
        float dh = rendered.getHeight() * scale;
        float left = (595f - dw) * 0.5f;
        float top = (842f - dh) * 0.5f;

        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        c.drawBitmap(rendered, null, new RectF(left, top, left + dw, top + dh), p);
        doc.finishPage(page);

        File out = new File(CopyShareProvider.getExportsDir(ctx), fileName);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            doc.writeTo(fos);
            fos.flush();
        } finally {
            doc.close();
        }
        return out;
    }
}
