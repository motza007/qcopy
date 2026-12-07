package com.pmdeveloper.qcopy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class CopyTheme {

    public final boolean dark;
    public final int surfaceBg;
    public final int frostedCard;
    public final int frostedSoft;
    public final int pillBg;
    public final int rimColor;
    public final int ink;
    public final int muted;
    public final int accentStart;
    public final int accentEnd;
    public final int accentLip;
    public final int neutralStart;
    public final int neutralEnd;
    public final int neutralLip;
    public final int successColor;
    public final int warnColor;

    public CopyTheme(boolean dark) {
        this.dark = dark;
        if (dark) {
            surfaceBg = 0xFF080D16;
            frostedCard = 0xD4121B2A;
            frostedSoft = 0xB8182538;
            pillBg = 0xCC1E2C42;
            rimColor = 0x29FFFFFF;
            ink = 0xFFF1F6FD;
            muted = 0xFF8EA3BD;
            accentStart = 0xFF2563EB;
            accentEnd = 0xFF1D4ED8;
            accentLip = 0xFF15389E;
            neutralStart = 0xFF233249;
            neutralEnd = 0xFF192538;
            neutralLip = 0xFF0E1624;
            successColor = 0xFF34D399;
            warnColor = 0xFFFBBF24;
        } else {
            surfaceBg = 0xFFF1F6FC;
            frostedCard = 0xD6FFFFFF;
            frostedSoft = 0xBFF7FBFF;
            pillBg = 0xE6FFFFFF;
            rimColor = 0xFFFFFFFF;
            ink = 0xFF0E1A2B;
            muted = 0xFF596B82;
            accentStart = 0xFF2563EB;
            accentEnd = 0xFF1D4ED8;
            accentLip = 0xFF15389E;
            neutralStart = 0xFFFFFFFF;
            neutralEnd = 0xFFE8F0FC;
            neutralLip = 0xFFC8D7EE;
            successColor = 0xFF059669;
            warnColor = 0xFFD97706;
        }
    }

    public static int dp(Context ctx, float dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    /** Frosted Liquid Glass card with translucent tint + whisper highlight rim */
    public Drawable cardDrawable(Context ctx, float radiusDp) {
        int r = dp(ctx, radiusDp);
        GradientDrawable body = new GradientDrawable();
        body.setShape(GradientDrawable.RECTANGLE);
        body.setCornerRadius(r);
        body.setColor(frostedCard);
        body.setStroke(dp(ctx, 1f), rimColor);
        return body;
    }

    /** 2.5D Satin Slab button (2dp underside bevel lip + smooth satin face, zero bubble glare) */
    public Drawable satinSlabDrawable(Context ctx, boolean primary, float radiusDp) {
        int r = dp(ctx, radiusDp);
        int lipPx = dp(ctx, 2f);

        GradientDrawable lip = new GradientDrawable();
        lip.setShape(GradientDrawable.RECTANGLE);
        lip.setCornerRadius(r);
        lip.setColor(primary ? accentLip : neutralLip);

        GradientDrawable face = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{primary ? accentStart : neutralStart, primary ? accentEnd : neutralEnd}
        );
        face.setShape(GradientDrawable.RECTANGLE);
        face.setCornerRadius(r);
        face.setStroke(dp(ctx, 0.75f), primary ? 0x33FFFFFF : (dark ? 0x24FFFFFF : 0xCCFFFFFF));

        LayerDrawable layers = new LayerDrawable(new Drawable[]{lip, face});
        layers.setLayerInset(1, 0, 0, 0, lipPx);
        return layers;
    }

    public Drawable pillDrawable(Context ctx, boolean active) {
        int r = dp(ctx, 20f);
        if (active) {
            return satinSlabDrawable(ctx, true, 20f);
        }
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(r);
        d.setColor(pillBg);
        d.setStroke(dp(ctx, 0.75f), rimColor);
        return d;
    }

    public LinearLayout buildSatinButton(Context ctx, int iconRes, String label, boolean primary) {
        LinearLayout btn = new LinearLayout(ctx);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(satinSlabDrawable(ctx, primary, 14f));
        int pxH = dp(ctx, 12f);
        int pxV = dp(ctx, 11f);
        btn.setPadding(pxH, pxV, pxH, pxV + dp(ctx, 1.5f));
        btn.setMinimumHeight(dp(ctx, 48f));
        btn.setClickable(true);
        btn.setFocusable(true);

        int fg = primary ? Color.WHITE : ink;
        if (iconRes != 0) {
            ImageView iv = new ImageView(ctx);
            iv.setImageResource(iconRes);
            iv.setColorFilter(fg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, 18f), dp(ctx, 18f));
            lp.rightMargin = dp(ctx, 7f);
            btn.addView(iv, lp);
        }

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(fg);
        tv.setTextSize(13.5f);
        tv.setMaxLines(1);
        tv.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        btn.addView(tv);
        return btn;
    }
}
