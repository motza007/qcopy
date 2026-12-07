package com.pmdeveloper.qcopy;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import com.pmdeveloper.qcopy.CopyModels.RedactBox;
import com.pmdeveloper.qcopy.CopyModels.RedactStyle;
import com.pmdeveloper.qcopy.CopyModels.WatermarkConfig;

import java.util.List;

/**
 * Custom Canvas Views for QCopy:
 * 1. CopyBackdropView: Pastel Cobalt/Mint 3D ambient spheres behind frosted Liquid Glass cards.
 * 2. CopyCanvasView: Interactive ID card preview supporting touch-drag redaction + live watermark/signature preview.
 * 3. SignaturePadView: Responsive smooth finger-stroke signature pad.
 */
public final class CopyCanvasViews {

    private CopyCanvasViews() {}

    public static final class CopyBackdropView extends View {
        private final boolean dark;
        private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public CopyBackdropView(Context ctx, boolean dark) {
            super(ctx);
            this.dark = dark;
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            c.drawColor(dark ? 0xFF080D16 : 0xFFF1F6FC);

            // Soft 3D Sphere 1 (Top-left Cobalt Sky)
            float r1 = w * 0.48f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.12f, h * 0.14f, r1,
                    new int[]{dark ? 0x552563EB : 0x4460A5FA, 0x002563EB},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.12f, h * 0.14f, r1, orbPaint);

            // Soft 3D Sphere 2 (Mid-right Mint Cyan)
            float r2 = w * 0.44f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.88f, h * 0.46f, r2,
                    new int[]{dark ? 0x440EA5E9 : 0x4038BDF8, 0x000EA5E9},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.88f, h * 0.46f, r2, orbPaint);

            // Soft 3D Sphere 3 (Bottom-left Emerald Pearl)
            float r3 = w * 0.42f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.24f, h * 0.84f, r3,
                    new int[]{dark ? 0x3310B981 : 0x3334D399, 0x0010B981},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.24f, h * 0.84f, r3, orbPaint);
        }
    }

    public static final class CopyCanvasView extends View {
        public interface OnRedactAdded {
            void onAdded(RedactBox box);
        }

        private Bitmap baseBitmap;
        private List<RedactBox> redactions;
        private WatermarkConfig watermarkConfig;
        private Path signatureNormalized;
        private boolean showSignature = true;
        private boolean redactMode = true;
        private RedactStyle activeStyle = RedactStyle.BLACK_BAR;
        private OnRedactAdded onRedactAdded;

        private final RectF cardRect = new RectF();
        private final Paint emptyBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cardStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dragPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint blackBoxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint blurBoxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private float dragStartX, dragStartY, dragCurrX, dragCurrY;
        private boolean dragging;
        private String emptyHint = "Tap Load ID Card to begin";

        public CopyCanvasView(Context ctx) {
            super(ctx);
            emptyBgPaint.setColor(0x222563EB);
            cardStrokePaint.setStyle(Paint.Style.STROKE);
            cardStrokePaint.setStrokeWidth(3f);
            cardStrokePaint.setColor(0x662563EB);
            cardStrokePaint.setPathEffect(new DashPathEffect(new float[]{14f, 10f}, 0f));

            dragPaint.setStyle(Paint.Style.STROKE);
            dragPaint.setStrokeWidth(4f);
            dragPaint.setColor(0xFF2563EB);

            blackBoxPaint.setColor(0xEB0B0E14);
            blurBoxPaint.setColor(0xCC93C5FD);

            hintPaint.setColor(0xFF475569);
            hintPaint.setTextAlign(Paint.Align.CENTER);
            hintPaint.setTextSize(38f);
        }

        public void bindState(
                Bitmap bmp,
                List<RedactBox> redactions,
                WatermarkConfig wm,
                Path sigNormalized,
                boolean showSig,
                boolean redactMode,
                RedactStyle style,
                String emptyHint,
                OnRedactAdded listener
        ) {
            this.baseBitmap = bmp;
            this.redactions = redactions;
            this.watermarkConfig = wm;
            this.signatureNormalized = sigNormalized;
            this.showSignature = showSig;
            this.redactMode = redactMode;
            this.activeStyle = style;
            if (emptyHint != null) this.emptyHint = emptyHint;
            this.onRedactAdded = listener;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            if (baseBitmap == null) {
                RectF box = new RectF(18f, 18f, w - 18f, h - 18f);
                c.drawRoundRect(box, 24f, 24f, emptyBgPaint);
                c.drawRoundRect(box, 24f, 24f, cardStrokePaint);
                c.drawText(emptyHint, w * 0.5f, h * 0.52f, hintPaint);
                return;
            }

            float pad = 10f;
            float availW = w - pad * 2f;
            float availH = h - pad * 2f;
            float scale = Math.min(availW / baseBitmap.getWidth(), availH / baseBitmap.getHeight());
            float dw = baseBitmap.getWidth() * scale;
            float dh = baseBitmap.getHeight() * scale;
            float ox = (w - dw) * 0.5f;
            float oy = (h - dh) * 0.5f;
            cardRect.set(ox, oy, ox + dw, oy + dh);

            c.save();
            Path clip = new Path();
            clip.addRoundRect(cardRect, 18f, 18f, Path.Direction.CW);
            c.clipPath(clip);

            c.drawBitmap(baseBitmap, null, cardRect, null);

            if (redactions != null) {
                for (RedactBox rb : redactions) {
                    RectF rr = new RectF(
                            ox + rb.left * dw,
                            oy + rb.top * dh,
                            ox + rb.right * dw,
                            oy + rb.bottom * dh
                    );
                    c.drawRoundRect(rr, 6f, 6f, rb.style == RedactStyle.BLACK_BAR ? blackBoxPaint : blurBoxPaint);
                }
            }

            if (watermarkConfig != null) {
                c.save();
                c.translate(ox, oy);
                CopyExporter.drawWatermark(c, dw, dh, watermarkConfig);
                c.restore();
            }

            if (showSignature && signatureNormalized != null && !signatureNormalized.isEmpty()) {
                c.save();
                float sigW = dw * 0.28f;
                float sigH = dh * 0.16f;
                c.translate(ox + dw * 0.66f, oy + dh * 0.76f);
                Matrix sm = new Matrix();
                sm.setScale(sigW, sigH);
                Path mapped = new Path();
                signatureNormalized.transform(sm, mapped);
                Paint sigPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                sigPaint.setColor(watermarkConfig != null ? watermarkConfig.inkColor.argb : 0xFF1D4ED8);
                sigPaint.setStyle(Paint.Style.STROKE);
                sigPaint.setStrokeCap(Paint.Cap.ROUND);
                sigPaint.setStrokeJoin(Paint.Join.ROUND);
                sigPaint.setStrokeWidth(Math.max(3f, Math.min(dw, dh) * 0.008f));
                c.drawPath(mapped, sigPaint);
                c.restore();
            }

            if (dragging) {
                RectF dr = new RectF(
                        Math.min(dragStartX, dragCurrX),
                        Math.min(dragStartY, dragCurrY),
                        Math.max(dragStartX, dragCurrX),
                        Math.max(dragStartY, dragCurrY)
                );
                c.drawRoundRect(dr, 6f, 6f, activeStyle == RedactStyle.BLACK_BAR ? blackBoxPaint : blurBoxPaint);
                c.drawRoundRect(dr, 6f, 6f, dragPaint);
            }

            c.restore();
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (!redactMode || baseBitmap == null || cardRect.width() <= 0f) {
                return super.onTouchEvent(ev);
            }
            float x = Math.max(cardRect.left, Math.min(cardRect.right, ev.getX()));
            float y = Math.max(cardRect.top, Math.min(cardRect.bottom, ev.getY()));
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    dragStartX = dragCurrX = x;
                    dragStartY = dragCurrY = y;
                    dragging = true;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    dragCurrX = x;
                    dragCurrY = y;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    getParent().requestDisallowInterceptTouchEvent(false);
                    float l = (Math.min(dragStartX, x) - cardRect.left) / cardRect.width();
                    float t = (Math.min(dragStartY, y) - cardRect.top) / cardRect.height();
                    float r = (Math.max(dragStartX, x) - cardRect.left) / cardRect.width();
                    float b = (Math.max(dragStartY, y) - cardRect.top) / cardRect.height();
                    if (onRedactAdded != null) {
                        onRedactAdded.onAdded(new RedactBox(l, t, r, b, activeStyle));
                    }
                    invalidate();
                    return true;
                default:
                    return false;
            }
        }
    }

    public static final class SignaturePadView extends View {
        private final Path rawPath = new Path();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float lastX, lastY;

        public SignaturePadView(Context ctx, int inkColor) {
            super(ctx);
            paint.setColor(inkColor);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(7f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        public void setInkColor(int color) {
            paint.setColor(color);
            invalidate();
        }

        public void clear() {
            rawPath.reset();
            invalidate();
        }

        public boolean hasStroke() {
            return !rawPath.isEmpty();
        }

        public Path exportNormalized() {
            Path norm = new Path();
            int w = Math.max(1, getWidth());
            int h = Math.max(1, getHeight());
            Matrix m = new Matrix();
            m.setScale(1f / w, 1f / h);
            rawPath.transform(m, norm);
            return norm;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.drawColor(0x0A2563EB);
            canvas.drawPath(rawPath, paint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            float x = Math.max(0f, Math.min(getWidth(), ev.getX()));
            float y = Math.max(0f, Math.min(getHeight(), ev.getY()));
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    rawPath.moveTo(x, y);
                    lastX = x;
                    lastY = y;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    rawPath.quadTo(lastX, lastY, (x + lastX) * 0.5f, (y + lastY) * 0.5f);
                    lastX = x;
                    lastY = y;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    getParent().requestDisallowInterceptTouchEvent(false);
                    rawPath.lineTo(x, y);
                    invalidate();
                    return true;
                default:
                    return false;
            }
        }
    }
}
